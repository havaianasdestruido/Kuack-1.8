// Minimal column-major mat4 (same convention as GLSL/WGSL mat4x4).
(function (global) {
  "use strict";
  function perspective(fovY, aspect, near, far) {
    var f = 1 / Math.tan(fovY / 2), m = new Float32Array(16);
    m[0] = f / aspect; m[5] = f;
    m[10] = (far + near) / (near - far); m[11] = -1;
    m[14] = 2 * far * near / (near - far);
    return m;
  }
  function lookAt(eye, center, up) {
    var z = norm(sub(eye, center)), x = norm(cross(up, z)), y = cross(z, x);
    var m = new Float32Array(16);
    m[0] = x[0]; m[1] = y[0]; m[2] = z[0];
    m[4] = x[1]; m[5] = y[1]; m[6] = z[1];
    m[8] = x[2]; m[9] = y[2]; m[10] = z[2];
    m[12] = -dot(x, eye); m[13] = -dot(y, eye); m[14] = -dot(z, eye);
    m[15] = 1;
    return m;
  }
  function sub(a, b) { return [a[0] - b[0], a[1] - b[1], a[2] - b[2]]; }
  function cross(a, b) { return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]; }
  function dot(a, b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
  function norm(a) { var l = Math.hypot(a[0], a[1], a[2]) || 1; return [a[0] / l, a[1] / l, a[2] / l]; }
  function multiply(a, b) { // a*b
    var m = new Float32Array(16);
    for (var c = 0; c < 4; c++) for (var r = 0; r < 4; r++) {
      var s = 0;
      for (var k = 0; k < 4; k++) s += a[k * 4 + r] * b[c * 4 + k];
      m[c * 4 + r] = s;
    }
    return m;
  }
  // out = base * T(tx,ty,tz): only last column changes.
  function translated(base, tx, ty, tz, out) {
    out.set(base);
    out[12] = base[0] * tx + base[4] * ty + base[8] * tz + base[12];
    out[13] = base[1] * tx + base[5] * ty + base[9] * tz + base[13];
    out[14] = base[2] * tx + base[6] * ty + base[10] * tz + base[14];
    out[15] = base[3] * tx + base[7] * ty + base[11] * tz + base[15];
    return out;
  }
  // Fill one 176-byte uniform block (see shaders.js) into Float32Array view.
  function writeUniforms(f32, offsetFloats, mvp, modelView) {
    f32.set(mvp, offsetFloats);
    f32.set(modelView, offsetFloats + 16);
    f32.set([0.62, 0.74, 0.92, 1.0], offsetFloats + 32);   // fogColor
    f32.set([60, 190, 0.1, 0], offsetFloats + 36);          // fog start/end/alphaRef
    f32.set([1, 1, 1, 1], offsetFloats + 40);               // colorMod
  }
  var api = { perspective: perspective, lookAt: lookAt, multiply: multiply,
              translated: translated, writeUniforms: writeUniforms };
  global.KuackMath = api;
  if (typeof module !== "undefined" && module.exports) module.exports = api;
})(typeof window !== "undefined" ? window : globalThis);
