// WebGL2 baseline: same BLOCK buffers, same math as the WGSL path.
(function (global) {
  "use strict";
  function compile(gl, type, src) {
    var sh = gl.createShader(type);
    gl.shaderSource(sh, src); gl.compileShader(sh);
    if (!gl.getShaderParameter(sh, gl.COMPILE_STATUS))
      throw new Error("GLSL: " + gl.getShaderInfoLog(sh));
    return sh;
  }
  function makeTexture(gl, img, unit) {
    var tex = gl.createTexture();
    gl.activeTexture(gl.TEXTURE0 + unit);
    gl.bindTexture(gl.TEXTURE_2D, tex);
    gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, true); // match WebGPU v-origin
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA8, img.width, img.height, 0,
                  gl.RGBA, gl.UNSIGNED_BYTE, img.data);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.NEAREST);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.NEAREST);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    return tex;
  }
  function createWebGLRenderer(canvas, scene, atlas, lightmap) {
    var gl = canvas.getContext("webgl2", { antialias: false });
    if (!gl) throw new Error("WebGL2 indisponivel");
    var prog = gl.createProgram();
    gl.attachShader(prog, compile(gl, gl.VERTEX_SHADER, global.KuackShaders.GLSL_VS));
    gl.attachShader(prog, compile(gl, gl.FRAGMENT_SHADER, global.KuackShaders.GLSL_FS));
    gl.linkProgram(prog);
    if (!gl.getProgramParameter(prog, gl.LINK_STATUS))
      throw new Error("GLSL link: " + gl.getProgramInfoLog(prog));
    var loc = {};
    ["u_mvp", "u_modelView", "u_samplerTexture", "u_samplerLightmap",
     "u_fogColor", "u_fogParams", "u_colorMod"].forEach(function (n) {
      loc[n] = gl.getUniformLocation(prog, n);
    });
    var sections = scene.sections.map(function (s) {
      var vao = gl.createVertexArray();
      gl.bindVertexArray(vao);
      var vb = gl.createBuffer();
      gl.bindBuffer(gl.ARRAY_BUFFER, vb);
      gl.bufferData(gl.ARRAY_BUFFER, s.vertices, gl.STATIC_DRAW);
      var ib = gl.createBuffer();
      gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, ib);
      gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, s.indices, gl.STATIC_DRAW);
      var S = global.KuackScene.STRIDE;
      gl.enableVertexAttribArray(0);
      gl.vertexAttribPointer(0, 3, gl.FLOAT, false, S, 0);
      gl.enableVertexAttribArray(1);
      gl.vertexAttribPointer(1, 4, gl.UNSIGNED_BYTE, true, S, 12);
      gl.enableVertexAttribArray(2);
      gl.vertexAttribPointer(2, 2, gl.FLOAT, false, S, 16);
      gl.enableVertexAttribArray(3);
      gl.vertexAttribPointer(3, 2, gl.UNSIGNED_SHORT, false, S, 24); // float-converted, as FixedFunctionPipeline does
      return { vao: vao, indexCount: s.indices.length, sx: s.sx, sy: s.sy, sz: s.sz };
    });
    gl.bindVertexArray(null);
    makeTexture(gl, atlas, 0);
    makeTexture(gl, lightmap, 1);
    var tmpMvp = new Float32Array(16), tmpMv = new Float32Array(16);
    return {
      backend: "webgl",
      frame: function (projView, view) {
        gl.viewport(0, 0, canvas.width, canvas.height);
        gl.enable(gl.DEPTH_TEST); gl.depthFunc(gl.LEQUAL);
        gl.enable(gl.CULL_FACE); gl.cullFace(gl.BACK); gl.frontFace(gl.CCW);
        gl.clearColor(0.62, 0.74, 0.92, 1);
        gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
        gl.useProgram(prog);
        gl.uniform1i(loc.u_samplerTexture, 0);
        gl.uniform1i(loc.u_samplerLightmap, 1);
        gl.uniform4f(loc.u_fogColor, 0.62, 0.74, 0.92, 1);
        gl.uniform4f(loc.u_fogParams, 60, 190, 0.1, 0);
        gl.uniform4f(loc.u_colorMod, 1, 1, 1, 1);
        var draws = 0;
        for (var i = 0; i < sections.length; i++) {
          var s = sections[i];
          global.KuackMath.translated(projView, s.sx * 16, s.sy * 16, s.sz * 16, tmpMvp);
          global.KuackMath.translated(view, s.sx * 16, s.sy * 16, s.sz * 16, tmpMv);
          gl.uniformMatrix4fv(loc.u_mvp, false, tmpMvp);
          gl.uniformMatrix4fv(loc.u_modelView, false, tmpMv);
          gl.bindVertexArray(s.vao);
          gl.drawElements(gl.TRIANGLES, s.indexCount, gl.UNSIGNED_INT, 0);
          draws++;
        }
        gl.bindVertexArray(null);
        return draws;
      }
    };
  }
  var api = { createWebGLRenderer: createWebGLRenderer };
  global.KuackWebGL = api;
  if (typeof module !== "undefined" && module.exports) module.exports = api;
})(typeof window !== "undefined" ? window : globalThis);
