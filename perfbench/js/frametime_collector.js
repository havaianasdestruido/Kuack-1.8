/*
 * Coletor standalone de frametimes + núcleo do profiler overlay (Kuack-1.8).
 *
 * No navegador (sem build, sem tocar no cliente): abra o cliente, cole este
 * arquivo inteiro no console e rode:
 *     kuackBench.start({ label: "antes", warmupFrames: 300 });
 *     // jogue o cenário determinístico (ver docs/perf/BENCHMARK_HARNESS.md)
 *     kuackBench.stop();            // imprime resumo e guarda o resultado
 *     kuackBench.download();        // baixa kuack-bench-antes.json
 * Depois compare:  python3 perfbench/ab_harness.py antes.json depois.json
 *
 * Em Node (testes):  const { RingBuffer, summarize } = require("./frametime_collector.js");
 *
 * Percentil: nearest-rank, índice ceil(q*n)-1 — mesma definição de
 * perfbench/ab_harness.py. Não mudar um sem o outro.
 */
"use strict";

/* Ring buffer de capacidade fixa: push O(1), sem alocação depois de criado.
 * É o núcleo que o overlay em Java deve espelhar (float[] + head + count). */
function RingBuffer(capacity) {
  this.capacity = capacity;
  this.data = new Float64Array(capacity);
  this.head = 0;   // próximo índice de escrita
  this.count = 0;  // amostras válidas (<= capacity)
}
RingBuffer.prototype.push = function (v) {
  this.data[this.head] = v;
  this.head = (this.head + 1) % this.capacity;
  if (this.count < this.capacity) this.count++;
};
RingBuffer.prototype.toArray = function () {
  var out = new Array(this.count);
  var start = (this.head - this.count + this.capacity) % this.capacity;
  for (var i = 0; i < this.count; i++) out[i] = this.data[(start + i) % this.capacity];
  return out;
};
RingBuffer.prototype.clear = function () { this.head = 0; this.count = 0; };

function percentile(sorted, q) {
  if (!sorted.length) throw new Error("percentil de lista vazia");
  var idx = Math.max(0, Math.ceil(q * sorted.length) - 1);
  return sorted[Math.min(idx, sorted.length - 1)];
}

function summarize(samples) {
  if (!samples.length) throw new Error("sem amostras");
  var s = samples.slice().sort(function (a, b) { return a - b; });
  var mean = s.reduce(function (a, b) { return a + b; }, 0) / s.length;
  var variance = s.reduce(function (a, b) { return a + (b - mean) * (b - mean); }, 0) / s.length;
  return {
    n: s.length, mean: mean, median: percentile(s, 0.5),
    p95: percentile(s, 0.95), p99: percentile(s, 0.99),
    min: s[0], max: s[s.length - 1], stdev: Math.sqrt(variance),
  };
}

/* Acumulador de seções do overlay: begin/end por nome, sem alocação no
 * caminho quente além do mapa de nomes já vistos. Espelha o desenho Java
 * especificado em docs/perf/PROFILER_OVERLAY.md. */
function SectionAccumulator(nowFn) {
  this.now = nowFn || function () { return performance.now(); };
  this.sections = Object.create(null); // nome -> {calls, totalMs, maxMs, ring}
  this.stack = [];
}
SectionAccumulator.prototype.begin = function (name) {
  this.stack.push([name, this.now()]);
};
SectionAccumulator.prototype.end = function () {
  var top = this.stack.pop();
  if (!top) throw new Error("end() sem begin()");
  var dt = this.now() - top[1];
  var s = this.sections[top[0]] ||
    (this.sections[top[0]] = { calls: 0, totalMs: 0, maxMs: 0, ring: new RingBuffer(600) });
  s.calls++; s.totalMs += dt; if (dt > s.maxMs) s.maxMs = dt; s.ring.push(dt);
  return dt;
};
SectionAccumulator.prototype.snapshot = function (frames) {
  var out = {};
  for (var name in this.sections) {
    var s = this.sections[name];
    out[name] = {
      calls: s.calls, meanMsPerCall: s.totalMs / s.calls, maxMs: s.maxMs,
      meanMsPerFrame: frames ? s.totalMs / frames : null,
      p95MsPerCall: percentile(s.ring.toArray().sort(function (a, b) { return a - b; }), 0.95),
    };
  }
  return out;
};

/* Contador de draw calls: o overlay Java incrementa nos 4 pontos de
 * PlatformOpenGL._wglDrawArrays/_wglDrawElements (+Instanced). Aqui fica a
 * mesma estrutura para o coletor JS e para os testes. */
function DrawCallCounter() { this.reset(); }
DrawCallCounter.prototype.reset = function () {
  this.drawArrays = 0; this.drawElements = 0;
  this.drawArraysInstanced = 0; this.drawElementsInstanced = 0;
  this.vertices = 0; this.indices = 0;
};
DrawCallCounter.prototype.total = function () {
  return this.drawArrays + this.drawElements +
         this.drawArraysInstanced + this.drawElementsInstanced;
};

var api = { RingBuffer: RingBuffer, percentile: percentile, summarize: summarize,
            SectionAccumulator: SectionAccumulator, DrawCallCounter: DrawCallCounter };

if (typeof module !== "undefined" && module.exports) {
  module.exports = api;
}

/* ---- Parte navegador: coletor via requestAnimationFrame ---- */
if (typeof window !== "undefined" && typeof requestAnimationFrame === "function") {
  var state = null;
  window.kuackBench = {
    start: function (opts) {
      opts = opts || {};
      state = {
        label: opts.label || "run",
        warmupFrames: opts.warmupFrames == null ? 300 : opts.warmupFrames,
        capacity: opts.capacity || 36000, // 10 min a 60 fps
        ring: new RingBuffer(opts.capacity || 36000),
        seen: 0, last: null, running: true,
        startedAt: new Date().toISOString(),
        context: {
          userAgent: navigator.userAgent,
          devicePixelRatio: window.devicePixelRatio,
          viewport: [window.innerWidth, window.innerHeight],
          hardwareConcurrency: navigator.hardwareConcurrency || null,
          deviceMemory: navigator.deviceMemory || null,
        },
      };
      var loop = function (t) {
        if (!state || !state.running) return;
        if (state.last != null) {
          state.seen++;
          // Warmup descartado: JIT/shader compile/atlas não são o cenário.
          if (state.seen > state.warmupFrames) state.ring.push(t - state.last);
        }
        state.last = t;
        requestAnimationFrame(loop);
      };
      requestAnimationFrame(loop);
      console.log("[kuackBench] coletando '" + state.label + "' (warmup " +
                  state.warmupFrames + " frames). kuackBench.stop() encerra.");
    },
    stop: function () {
      if (!state) { console.warn("[kuackBench] nada coletando"); return null; }
      state.running = false;
      var samples = state.ring.toArray();
      var result = {
        label: state.label, unit: "ms", kind: "frametime_raf",
        startedAt: state.startedAt, warmupFrames: state.warmupFrames,
        context: state.context,
        stats: samples.length ? summarize(samples) : null,
        // Formato aceito direto pelo ab_harness.py (results[].samples):
        results: [{ label: state.label, unit: "ms", samples: samples }],
        frametimes_ms: samples,
      };
      window.kuackBench.lastResult = result;
      console.log("[kuackBench] " + state.label + ":", result.stats);
      state = null;
      return result;
    },
    download: function () {
      var r = window.kuackBench.lastResult;
      if (!r) { console.warn("[kuackBench] rode start/stop antes"); return; }
      var blob = new Blob([JSON.stringify(r)], { type: "application/json" });
      var a = document.createElement("a");
      a.href = URL.createObjectURL(blob);
      a.download = "kuack-bench-" + r.label + ".json";
      a.click();
      URL.revokeObjectURL(a.href);
    },
    lastResult: null,
  };
}
