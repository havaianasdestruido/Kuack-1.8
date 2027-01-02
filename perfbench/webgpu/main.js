(function () {
  "use strict";
  var statusEl = document.getElementById("status");
  var statsEl = document.getElementById("stats");
  var holder = document.getElementById("holder");
  var scene = KuackScene.buildScene(8, 2, 8);
  var atlas = KuackScene.buildAtlas();
  var lightmap = KuackScene.buildLightmap();
  // A canvas locks to ONE context mode: a failed WebGPU attempt must be
  // thrown away before WebGL can use a canvas. Same constraint in the game.
  function freshCanvas() {
    holder.innerHTML = "";
    var c = document.createElement("canvas");
    c.width = 960; c.height = 600;
    holder.appendChild(c);
    return c;
  }
  KuackSelect.selectBackend(window.location.search, {
    navigator: window.navigator,
    createWebGPU: function () {
      return KuackWebGPU.createWebGPURenderer(freshCanvas(), scene, atlas, lightmap);
    },
    createWebGL: function () {
      return KuackWebGL.createWebGLRenderer(freshCanvas(), scene, atlas, lightmap);
    }
  }).then(function (sel) {
    var label = sel.backend === "webgpu"
      ? "Backend ativo: WebGPU" + (sel.renderer.adapterInfo ? " (" + sel.renderer.adapterInfo + ")" : "")
      : "Backend ativo: WebGL2" + (sel.fallbackReason
          ? " — fallback de WebGPU: " + sel.fallbackReason : "");
    statusEl.textContent = label;
    statusEl.className = sel.backend;
    document.title = "Kuack WebGPU pilot — " + sel.backend;
    var frames = 0, last = performance.now(), fps = 0, draws = 0;
    function tick(now) {
      var t = now / 1000;
      var cx = scene.sizeX / 2, cz = scene.sizeZ / 2;
      var eye = [cx + Math.cos(t * 0.12) * 85, 52, cz + Math.sin(t * 0.12) * 85];
      var view = KuackMath.lookAt(eye, [cx, 12, cz], [0, 1, 0]);
      var proj = KuackMath.perspective(1.15, 960 / 600, 0.1, 400);
      draws = sel.renderer.frame(KuackMath.multiply(proj, view), view);
      frames++;
      if (now - last >= 500) {
        fps = Math.round(frames * 1000 / (now - last));
        frames = 0; last = now;
        statsEl.textContent = scene.sections.length + " sections, " +
          scene.totalQuads.toLocaleString() + " quads, " + draws +
          " draw calls/frame, " + fps + " fps (medido neste navegador)";
      }
      requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  }).catch(function (e) {
    statusEl.textContent = "Erro fatal (nem WebGPU nem WebGL2): " + e.message;
    statusEl.className = "error";
  });
})();
