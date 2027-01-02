// Node test: backend selection + fallback branches. Exit !=0 on failure.
// Run: node perfbench/webgpu/test_fallback.js
"use strict";
const assert = require("assert");
const { parseRenderer, selectBackend } = require("./select.js");

let passed = 0;
async function check(name, fn) {
  await fn(); passed++; console.log("ok - " + name);
}
function env(nav, webgpuImpl) {
  return {
    navigator: nav,
    createWebGPU: webgpuImpl || (async () => ({ backend: "webgpu" })),
    createWebGL: () => ({ backend: "webgl" })
  };
}
(async () => {
  await check("parse: default webgl", () => {
    assert.strictEqual(parseRenderer(""), "webgl");
    assert.strictEqual(parseRenderer("?foo=1"), "webgl");
    assert.strictEqual(parseRenderer("?renderer=webgpu"), "webgpu");
    assert.strictEqual(parseRenderer("?x=1&renderer=WEBGL"), "webgl");
    assert.strictEqual(parseRenderer("?renderer=vulkan"), "webgl");
  });
  await check("no param -> webgl, no fallback reason", async () => {
    const s = await selectBackend("", env({ gpu: {} }));
    assert.strictEqual(s.backend, "webgl");
    assert.strictEqual(s.fallbackReason, null);
  });
  await check("webgpu requested, navigator.gpu absent -> fallback", async () => {
    const s = await selectBackend("?renderer=webgpu", env({}));
    assert.strictEqual(s.backend, "webgl");
    assert.match(s.fallbackReason, /navigator\.gpu ausente/);
  });
  await check("webgpu requested, navigator undefined -> fallback", async () => {
    const s = await selectBackend("?renderer=webgpu", env(undefined));
    assert.strictEqual(s.backend, "webgl");
    assert.ok(s.fallbackReason);
  });
  await check("adapter null (createWebGPU throws) -> fallback with reason", async () => {
    const s = await selectBackend("?renderer=webgpu",
      env({ gpu: { requestAdapter: async () => null } },
          async () => { throw new Error("requestAdapter retornou null"); }));
    assert.strictEqual(s.backend, "webgl");
    assert.match(s.fallbackReason, /requestAdapter/);
  });
  await check("device/WGSL failure -> fallback", async () => {
    const s = await selectBackend("?renderer=webgpu",
      env({ gpu: { requestAdapter: async () => ({}) } },
          async () => { throw new Error("WGSL: 3:1 erro"); }));
    assert.strictEqual(s.backend, "webgl");
    assert.match(s.fallbackReason, /WGSL/);
  });
  await check("webgpu success -> webgpu, no fallback", async () => {
    const s = await selectBackend("?renderer=webgpu",
      env({ gpu: { requestAdapter: async () => ({}) } }));
    assert.strictEqual(s.backend, "webgpu");
    assert.strictEqual(s.fallbackReason, null);
  });
  console.log(passed + " checks passed");
})().catch((e) => { console.error("FAIL:", e); process.exit(1); });
