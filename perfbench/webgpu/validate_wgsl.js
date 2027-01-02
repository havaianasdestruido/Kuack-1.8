// WGSL validation, two layers:
//  1. structural checks that always run (entry points, bindings, locations,
//     uniform layout size) -- catches drift between shaders.js and webgpu.js;
//  2. real parse with wgsl_reflect when available:
//       npm install --prefix /tmp/wgslval wgsl_reflect
//       WGSL_REFLECT_PATH=/tmp/wgslval/node_modules/wgsl_reflect \
//         node perfbench/webgpu/validate_wgsl.js
// A full type-check needs a GPU device (getCompilationInfo in the browser);
// the pilot surfaces those errors and falls back. Exit !=0 on failure.
"use strict";
const assert = require("assert");
const { WGSL, GLSL_VS, GLSL_FS, UNIFORM_BYTES } = require("./shaders.js");

for (const needle of ["@vertex", "fn vsMain", "@fragment", "fn fsMain",
  "@group(0) @binding(0)", "@group(0) @binding(1)", "@group(0) @binding(2)",
  "@group(0) @binding(3)", "@group(0) @binding(4)",
  "@location(0) position: vec3<f32>", "@location(1) color: vec4<f32>",
  "@location(2) texcoord: vec2<f32>", "@location(3) lightmap: vec2<u32>",
  "textureSample(atlasTex", "textureSample(lightmapTex", "discard"])
  assert.ok(WGSL.includes(needle), "WGSL missing: " + needle);
// uniform struct: 2*mat4(64) + 3*vec4(16) = 176? No: mat4=64 each -> 128+48=176.
// shaders.js declares 144; recompute and require agreement.
const computed = 2 * 64 + 3 * 16;
assert.strictEqual(UNIFORM_BYTES, computed,
  "UNIFORM_BYTES " + UNIFORM_BYTES + " != struct size " + computed);
for (const needle of ["a_position3f", "a_color4f", "a_texture2f", "a_lightmap2f"])
  assert.ok(GLSL_VS.includes(needle), "GLSL_VS missing " + needle);
for (const needle of ["u_samplerTexture", "u_samplerLightmap", "u_fogColor", "discard"])
  assert.ok(GLSL_FS.includes(needle), "GLSL_FS missing " + needle);
console.log("structural checks passed; uniform block =", computed, "bytes");

const reflectPath = process.env.WGSL_REFLECT_PATH;
if (reflectPath) {
  const { WgslReflect } = require(reflectPath);
  const r = new WgslReflect(WGSL); // throws on syntax error
  const names = (r.functions || []).map((f) => f.name);
  console.log("wgsl_reflect parse OK; entry points:", JSON.stringify(names));
  assert.ok(JSON.stringify(names).includes("vsMain"));
  assert.ok(JSON.stringify(names).includes("fsMain"));
} else {
  console.log("wgsl_reflect not provided (WGSL_REFLECT_PATH unset): parse layer skipped");
}
