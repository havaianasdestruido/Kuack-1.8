// Backend selection: ?renderer=webgpu|webgl (default webgl, the shipping
// path). WebGPU is opt-in and ANY failure falls back to WebGL with a reason
// string the page shows. Pure logic + injected environment so Node can test
// every branch without a browser (test_fallback.js).
(function (global) {
  "use strict";
  function parseRenderer(search) {
    var m = /[?&]renderer=(webgpu|webgl)\b/i.exec(search || "");
    return m ? m[1].toLowerCase() : "webgl";
  }
  // env: { navigator, createWebGPU: async () => renderer, createWebGL: () => renderer }
  // Resolves { backend: "webgpu"|"webgl", renderer, requested, fallbackReason|null }
  async function selectBackend(search, env) {
    var requested = parseRenderer(search);
    if (requested !== "webgpu") {
      return { backend: "webgl", renderer: env.createWebGL(),
               requested: requested, fallbackReason: null };
    }
    try {
      var nav = env.navigator;
      if (!nav || !nav.gpu) throw new Error("navigator.gpu ausente (sem WebGPU neste navegador/contexto)");
      if (typeof nav.gpu.requestAdapter !== "function")
        throw new Error("navigator.gpu.requestAdapter ausente");
      var renderer = await env.createWebGPU(); // adapter+device+pipeline inside
      if (!renderer) throw new Error("createWebGPU retornou vazio");
      return { backend: "webgpu", renderer: renderer,
               requested: requested, fallbackReason: null };
    } catch (e) {
      return { backend: "webgl", renderer: env.createWebGL(),
               requested: requested,
               fallbackReason: String((e && e.message) || e) };
    }
  }
  var api = { parseRenderer: parseRenderer, selectBackend: selectBackend };
  global.KuackSelect = api;
  if (typeof module !== "undefined" && module.exports) module.exports = api;
})(typeof window !== "undefined" ? window : globalThis);
