// HONEST SCOPE: no GPU/browser on the bench machine, so this measures ONLY
// the CPU cost of encoding one frame against mock WebGPU/WebGL objects that
// count calls and copy the same bytes the real APIs would copy
// (queue.writeBuffer staging copy, uniformMatrix4fv copy). It does NOT
// measure GPU time, driver submit cost, or FPS. Real numbers need the
// pilot page in a WebGPU browser (see ARCHITECTURE.md roteiro).
// Run: node perfbench/webgpu/bench_mock.js [out.json]
"use strict";
const fs = require("fs");
const Scene = require("./scene.js");
const M = require("./math.js");

function median(xs) { const s = [...xs].sort((a, b) => a - b); return s[s.length >> 1]; }
function timeIt(fn, frames) {
  fn(); // warmup
  const samples = [];
  for (let r = 0; r < 9; r++) {
    const t0 = process.hrtime.bigint();
    for (let i = 0; i < frames; i++) fn();
    samples.push(Number(process.hrtime.bigint() - t0) / 1e6 / frames);
  }
  return median(samples); // ms per frame
}

// --- mocks: count calls, copy bytes like the real staging paths ---
function mockWebGPU(nSections) {
  const calls = { writeBuffer: 0, setBindGroup: 0, setVertexBuffer: 0,
                  setIndexBuffer: 0, drawIndexed: 0, submit: 0 };
  const staging = new Uint8Array(Math.max(nSections * 256, 1 << 18));
  const uniformData = new Float32Array(nSections * 64);
  const pass = { setPipeline() {}, setViewport() {},
    setBindGroup() { calls.setBindGroup++; },
    setVertexBuffer() { calls.setVertexBuffer++; },
    setIndexBuffer() { calls.setIndexBuffer++; },
    drawIndexed() { calls.drawIndexed++; }, end() {} };
  const device = { queue: {
      writeBuffer(buf, off, data) { calls.writeBuffer++; staging.set(new Uint8Array(data.buffer, data.byteOffset || 0, data.byteLength), 0); },
      submit() { calls.submit++; } },
    createCommandEncoder: () => ({ beginRenderPass: () => pass, finish: () => ({}) }) };
  return { device, calls, uniformData };
}
function mockWebGL() {
  const calls = { uniformMatrix4fv: 0, bindVertexArray: 0, drawElements: 0 };
  const sink = new Float32Array(16);
  const stagingWl = new Uint8Array(1 << 18);
  const gl = { uniformMatrix4fv(loc, t, m) { calls.uniformMatrix4fv++; sink.set(m); },
    uniform1i() {}, uniform4f() {}, useProgram() {}, viewport() {}, enable() {},
    depthFunc() {}, cullFace() {}, frontFace() {}, clearColor() {}, clear() {},
    bindVertexArray() { calls.bindVertexArray++; },
    bindBuffer() {}, bufferSubData(t, o, data) { stagingWl.set(new Uint8Array(data.buffer, data.byteOffset||0, data.byteLength), 0); },
    drawElements() { calls.drawElements++; } };
  return { gl, calls };
}

const projView = M.multiply(M.perspective(1.15, 1.6, 0.1, 400),
                            M.lookAt([64, 52, 149], [64, 12, 64], [0, 1, 0]));
const view = M.lookAt([64, 52, 149], [64, 12, 64], [0, 1, 0]);

// real (not mock): scene build cost + sizes
const t0 = process.hrtime.bigint();
const scene = Scene.buildScene(8, 2, 8);
const sceneBuildMs = Number(process.hrtime.bigint() - t0) / 1e6;
const avgSectionBytes = Math.round(scene.totalBytes / scene.sections.length);
const oneSection = scene.sections[0].vertices; // for dynamic re-upload

const results = [];
for (const n of [16, 64, 256, 1024]) {
  const frames = n >= 1024 ? 1000 : 5000;
  for (const dynamic of [false, true]) {
    // WebGPU encode
    const wg = mockWebGPU(n);
    const tmpMvp = new Float32Array(16), tmpMv = new Float32Array(16);
    const dynOff = [0];
    const wgMs = timeIt(() => {
      for (let i = 0; i < n; i++) {
        M.translated(projView, (i % 32) * 16, 0, ((i / 32) | 0) * 16, tmpMvp);
        M.translated(view, (i % 32) * 16, 0, ((i / 32) | 0) * 16, tmpMv);
        M.writeUniforms(wg.uniformData, i * 64, tmpMvp, tmpMv);
      }
      wg.device.queue.writeBuffer(null, 0, wg.uniformData);
      if (dynamic) wg.device.queue.writeBuffer(null, 0, oneSection);
      const enc = wg.device.createCommandEncoder();
      const pass = enc.beginRenderPass();
      pass.setPipeline(); pass.setViewport();
      for (let i = 0; i < n; i++) {
        dynOff[0] = i * 256; pass.setBindGroup(0, null, dynOff);
        pass.setVertexBuffer(0, null);
        pass.setIndexBuffer(null, "uint32");
        pass.drawIndexed(3600);
      }
      pass.end();
      wg.device.queue.submit([enc.finish()]);
    }, frames);
    // WebGL encode
    const wl = mockWebGL();
    const wlMs = timeIt(() => {
      wl.gl.useProgram(); wl.gl.viewport(); wl.gl.clear();
      if (dynamic) { wl.gl.bindBuffer(); wl.gl.bufferSubData(0, 0, oneSection); }
      wl.gl.uniform1i(); wl.gl.uniform1i();
      wl.gl.uniform4f(); wl.gl.uniform4f(); wl.gl.uniform4f();
      for (let i = 0; i < n; i++) {
        M.translated(projView, (i % 32) * 16, 0, ((i / 32) | 0) * 16, tmpMvp);
        M.translated(view, (i % 32) * 16, 0, ((i / 32) | 0) * 16, tmpMv);
        wl.gl.uniformMatrix4fv(0, false, tmpMvp);
        wl.gl.uniformMatrix4fv(1, false, tmpMv);
        wl.gl.bindVertexArray(null);
        wl.gl.drawElements(4, 3600, 5125, 0);
      }
      wl.gl.bindVertexArray(null);
    }, frames);
    results.push({ sections: n, dynamicReuploadOneSection: dynamic,
      webgpuMockEncodeMsPerFrame: +wgMs.toFixed(4),
      webglMockEncodeMsPerFrame: +wlMs.toFixed(4),
      ratioWebglOverWebgpu: +(wlMs / wgMs).toFixed(2) });
    console.log(`n=${n} dynamic=${dynamic} webgpu=${wgMs.toFixed(4)}ms webgl=${wlMs.toFixed(4)}ms ratio=${(wlMs / wgMs).toFixed(2)}x`);
  }
}
const out = {
  scope: "CPU encode cost against MOCK WebGPU/WebGL objects in Node. No GPU, no driver, no FPS. Not a rendering benchmark.",
  machine: { node: process.version, platform: process.platform + " " + process.arch },
  sceneReal: { sections: scene.sections.length, quads: scene.totalQuads,
    vertices: scene.totalVertices, bufferBytes: scene.totalBytes,
    avgSectionBytes, buildMs: +sceneBuildMs.toFixed(2),
    vertexFormat: "BLOCK 28B: float32x3@0 unorm8x4@12 float32x2@16 uint16x2@24" },
  mockEncode: results,
  notMeasured: ["GPU frame time", "driver submit cost", "FPS",
                "real WebGPU vs WebGL2 in a browser"]
};
if (process.argv[2]) fs.writeFileSync(process.argv[2], JSON.stringify(out, null, 2) + "\n");
console.log(JSON.stringify(out.sceneReal));
