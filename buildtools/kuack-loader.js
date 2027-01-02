/*
 * Kuack 1.8 dual-target loader (TeaVM spike F3, 2027-01-02).
 *
 * One dist/ serves both targets:
 *   classes.js          TeaVM JAVASCRIPT target (fallback, Safari < 18.2)
 *   classes.wasm        TeaVM WEBASSEMBLY_GC target
 *   wasm-gc-runtime.js  TeaVM 0.17.1 WasmGC runtime (ES module, exports load)
 *   kuack-loader.js     this file (classic script, no build step)
 *
 * Selection, in order:
 *   1. ?target=js | ?target=wasmgc | ?target=auto   (query wins)
 *      (?wasm=1 already means the WasmKernels toggle, so it is NOT reused.)
 *   2. localStorage "kuack.target" (same pattern as kuack.perfDebug)
 *   3. auto: js for now. WasmGC is opt-in (?target=wasmgc) until the
 *      @Async suspension blocker found in the TeaVM 0.17.1 spike
 *      (docs/perf/TEAVM_UPGRADE_SPIKE.md) and the browser checklist pass;
 *      the probe result is still reported in __KUACK_TARGET__.
 * A forced wasmgc on an engine without WasmGC, and any failure while
 * loading/instantiating the wasm module BEFORE main() runs, falls back to
 * the JS target automatically. The chosen target and the reason are always
 * logged, exposed as window.__KUACK_TARGET__, and shown in a small badge.
 * If main() itself throws, there is NO fallback (the game already started;
 * ClientMain's __isEaglerX188Running guard would block a second start).
 *
 * Worker (singleplayer) contract, from ClientPlatformSingleplayer.java:
 * the integrated server is started by re-downloading the classes.js source
 * text and running main(["_worker_process_"]) in a classic Blob worker.
 * Therefore:
 *   - JS mode:     window.eaglercraftXClientScriptElement = the <script>
 *                  element that loaded classes.js (its .src is re-fetched).
 *                  Without this, tryResolveClassesSource() would resolve
 *                  the stack trace to kuack-loader.js and break.
 *   - WasmGC mode: window.eaglercraftXClientScriptURL = absolute URL of
 *                  classes.js, so the worker still runs the JS build
 *                  (hybrid: WasmGC client + JS integrated server). The IPC
 *                  protocol is postMessage {ch, dat:ArrayBuffer}, which is
 *                  target-agnostic. A WasmGC worker needs a module worker
 *                  and a Java-side change (F2), see worker-prototype/.
 *
 * window.eaglercraftXOpts must be set by the page BEFORE launch(), exactly
 * as today. The WasmGC runtime resolves page globals lazily via
 * new Function("return " + name), so the opts glue (@JSBody reading
 * window.eaglercraftXOpts) sees the same object in both targets.
 *
 * Optional page config: window.kuackLoaderConfig = { js, wasm, runtime }
 * with URLs relative to the page (defaults: classes.js, classes.wasm,
 * wasm-gc-runtime.js next to the page).
 */
(function (global) {
  "use strict";

  // Minimal module with a struct type: (module (type (struct (field i8))))
  // Same probe as GoogleChromeLabs/wasm-feature-detect (detectors/gc).
  // Validates only on engines with WasmGC; 15 bytes, synchronous, no I/O.
  var WASMGC_PROBE = new Uint8Array([
    0, 97, 115, 109, 1, 0, 0, 0, 1, 5, 1, 95, 1, 120, 0
  ]);

  function supportsWasmGC(wa) {
    try {
      return !!wa && typeof wa.validate === "function" &&
        wa.validate(WASMGC_PROBE) === true;
    } catch (e) {
      return false;
    }
  }

  // Pure decision function (unit-tested in Node).
  // requested: "js" | "wasmgc" | "auto" | null; gc: boolean.
  function chooseTarget(requested, gc) {
    if (requested === "js") {
      return { target: "js", reason: "override-js" };
    }
    if (requested === "wasmgc") {
      return gc
        ? { target: "wasmgc", reason: "override-wasmgc" }
        : { target: "js", reason: "override-wasmgc-unsupported-fallback" };
    }
    return gc
      ? { target: "js", reason: "auto-js-wasmgc-optin" }
      : { target: "js", reason: "auto-no-wasmgc" };
  }

  function parseRequested(search, stored) {
    var m = /(?:^|[?&])target=(js|wasmgc|auto)(?:&|$)/i.exec(search || "");
    if (m) return m[1].toLowerCase();
    if (stored === "js" || stored === "wasmgc" || stored === "auto") {
      return stored;
    }
    return null;
  }

  function createLoader(env) {
    env = env || {};
    var win = env.window || global;
    var doc = env.document || global.document;
    var loc = env.location || global.location || { search: "", href: "" };
    var wa = "WebAssembly" in env ? env.WebAssembly : global.WebAssembly;
    var log = env.console || global.console;
    var fetchFn = env.fetch || (typeof global.fetch === "function"
      ? global.fetch.bind(global) : null);
    var importModule = env.importModule || function (url) {
      // Dynamic import from a classic script; URL resolved by the page.
      return Function("u", "return import(u)")(url);
    };

    function storedTarget() {
      try {
        var ls = env.localStorage || global.localStorage;
        return ls ? ls.getItem("kuack.target") : null;
      } catch (e) {
        return null;
      }
    }

    function config() {
      var c = win.kuackLoaderConfig || {};
      return {
        js: c.js || "classes.js",
        wasm: c.wasm || "classes.wasm",
        runtime: c.runtime || "wasm-gc-runtime.js"
      };
    }

    function absolute(url) {
      try {
        return new URL(url, loc.href).href;
      } catch (e) {
        return url;
      }
    }

    function report(state) {
      win.__KUACK_TARGET__ = state;
      var msg = "[kuack-loader] target=" + state.target +
        " reason=" + state.reason +
        " requested=" + (state.requested || "auto") +
        " wasmGC=" + state.wasmGC;
      if (state.detail) msg += " detail=" + state.detail;
      if (log && log.info) log.info(msg);
      showBadge(state);
      return state;
    }

    function showBadge(state) {
      try {
        if (!doc || !doc.createElement || !doc.documentElement) return;
        var el = doc.getElementById && doc.getElementById("kuack-target-badge");
        if (!el) {
          el = doc.createElement("div");
          el.id = "kuack-target-badge";
          el.style.cssText = "position:fixed;right:6px;bottom:6px;z-index:2147483647;" +
            "font:11px/1.4 monospace;color:#fff;background:rgba(0,0,0,.55);" +
            "padding:2px 7px;border-radius:3px;pointer-events:none;user-select:none";
          doc.documentElement.appendChild(el);
        }
        el.textContent = "Kuack: " + state.target + " (" + state.reason + ")";
      } catch (e) { /* badge is best-effort, never block the game */ }
    }

    function loadScript(url) {
      return new Promise(function (resolve, reject) {
        var el = doc.createElement("script");
        el.type = "text/javascript";
        el.src = url;
        el.onload = function () { resolve(el); };
        el.onerror = function () {
          reject(new Error("failed to load script " + url));
        };
        (doc.head || doc.documentElement).appendChild(el);
      });
    }

    function runJs(state) {
      var cfg = config();
      return loadScript(cfg.js).then(function (el) {
        // Worker source resolution (see header). Must be set before main().
        win.eaglercraftXClientScriptElement = el;
        if (typeof win.main !== "function") {
          throw new Error(cfg.js + " loaded but window.main is not a function");
        }
        report(state);
        win.main(); // same call as the current index.html (args.length == 0)
        return state;
      });
    }

    function runWasmGC(state) {
      var cfg = config();
      // Hybrid worker: integrated server keeps running the JS build.
      win.eaglercraftXClientScriptURL = absolute(cfg.js);
      return importModule(absolute(cfg.runtime)).then(function (runtime) {
        if (!runtime || typeof runtime.load !== "function") {
          throw new Error(cfg.runtime + " does not export load()");
        }
        var loadPromise;
        if (wa && typeof wa.compileStreaming === "function") {
          // Streaming path; needs Content-Type: application/wasm.
          loadPromise = runtime.load(absolute(cfg.wasm)).catch(function (err) {
            // Wrong MIME type / no streaming: retry once with raw bytes.
            // TeaVM runtime compileModule() accepts a BufferSource.
            if (!fetchFn) throw err;
            if (log && log.warn) {
              log.warn("[kuack-loader] streaming load failed, retrying with bytes: " + err);
            }
            return fetchFn(absolute(cfg.wasm))
              .then(function (r) {
                if (!r.ok) throw new Error("fetch " + cfg.wasm + " HTTP " + r.status);
                return r.arrayBuffer();
              })
              .then(function (bytes) { return runtime.load(bytes); });
          });
        } else if (fetchFn) {
          loadPromise = fetchFn(absolute(cfg.wasm))
            .then(function (r) {
              if (!r.ok) throw new Error("fetch " + cfg.wasm + " HTTP " + r.status);
              return r.arrayBuffer();
            })
            .then(function (bytes) { return runtime.load(bytes); });
        } else {
          loadPromise = runtime.load(absolute(cfg.wasm));
        }
        return loadPromise;
      }).then(function (teavm) {
        var main = teavm && teavm.exports && teavm.exports.main;
        if (typeof main !== "function") {
          throw new Error(cfg.wasm + " instantiated but exports.main missing");
        }
        report(state);
        main([]); // MainClass: args.length == 0 -> client
        return state;
      });
    }

    // Returns a Promise for the final state {target, reason, ...}.
    // Rejects only when no target could start (JS load failed, or main threw).
    function launch() {
      var gc = supportsWasmGC(wa);
      var requested = parseRequested(loc.search, storedTarget());
      var decision = chooseTarget(requested, gc);
      var state = {
        target: decision.target,
        reason: decision.reason,
        requested: requested,
        wasmGC: gc
      };
      if (decision.target === "js") {
        return runJs(state);
      }
      // runWasmGC reports right before main(); after that, no fallback.
      return runWasmGC(state).catch(function (err) {
        if (win.__KUACK_TARGET__ && win.__KUACK_TARGET__.target === "wasmgc") {
          throw err; // main() threw: game already started, do not restart
        }
        var fallback = {
          target: "js",
          reason: "wasm-load-failed-fallback",
          requested: requested,
          wasmGC: gc,
          detail: String(err && err.message ? err.message : err)
        };
        if (log && log.warn) {
          log.warn("[kuack-loader] WasmGC load failed, falling back to JS: " + fallback.detail);
        }
        return runJs(fallback);
      });
    }

    return {
      launch: launch,
      supportsWasmGC: function () { return supportsWasmGC(wa); }
    };
  }

  var api = {
    WASMGC_PROBE: WASMGC_PROBE,
    supportsWasmGC: supportsWasmGC,
    chooseTarget: chooseTarget,
    parseRequested: parseRequested,
    createLoader: createLoader,
    launch: function () { return createLoader().launch(); }
  };

  global.KuackLoader = api;
  if (typeof module !== "undefined" && module.exports) {
    module.exports = api; // Node tests
  }
})(typeof window !== "undefined" ? window : globalThis);
