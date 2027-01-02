// Equivalent terrain shaders. GLSL mirrors sources/resources/assets/eagler/glsl/core.{vsh,fsh}
// compiled with COMPILE_TEXTURE_ATTRIB+COMPILE_COLOR_ATTRIB+COMPILE_LIGHTMAP_ATTRIB
// +COMPILE_ENABLE_TEXTURE2D+COMPILE_ENABLE_LIGHTMAP+COMPILE_ENABLE_FOG
// +COMPILE_ENABLE_ALPHA_TEST (the chunk-section permutation), simplified where
// declared: texture/lightmap matrices are identity, fog is linear only.
// WGSL is the same math. Uniform block layout is shared by both backends:
//   mat4 mvp; mat4 modelView; vec4 fogColor; vec4 fogParams(start,end,alphaRef,pad);
//   vec4 colorMod;  = 176 bytes.
(function (global) {
  "use strict";
  var GLSL_VS = `#version 300 es
layout(location=0) in vec3 a_position3f;
layout(location=1) in vec4 a_color4f;
layout(location=2) in vec2 a_texture2f;
layout(location=3) in vec2 a_lightmap2f;
uniform mat4 u_mvp;
uniform mat4 u_modelView;
out vec4 v_color4f;
out vec2 v_texture2f;
out vec2 v_lightmap2f;
out vec4 v_position4f;
void main() {
  v_color4f = a_color4f;
  v_texture2f = a_texture2f;
  v_lightmap2f = a_lightmap2f / 256.0;
  v_position4f = u_modelView * vec4(a_position3f, 1.0);
  gl_Position = u_mvp * vec4(a_position3f, 1.0);
}`;
  var GLSL_FS = `#version 300 es
precision highp float;
in vec4 v_color4f;
in vec2 v_texture2f;
in vec2 v_lightmap2f;
in vec4 v_position4f;
uniform sampler2D u_samplerTexture;
uniform sampler2D u_samplerLightmap;
uniform vec4 u_fogColor;
uniform vec4 u_fogParams; // start, end, alphaRef, pad
uniform vec4 u_colorMod;
layout(location=0) out vec4 output4f;
void main() {
  vec4 color = v_color4f * u_colorMod;
  color *= texture(u_samplerTexture, v_texture2f);
  color *= texture(u_samplerLightmap, v_lightmap2f);
  if (color.a < u_fogParams.z) discard;
  float dist = length(v_position4f.xyz / v_position4f.w);
  float f = (dist - u_fogParams.x) / (u_fogParams.y - u_fogParams.x);
  color.rgb = mix(color.rgb, u_fogColor.rgb, clamp(f, 0.0, 1.0) * u_fogColor.a);
  output4f = color;
}`;
  var WGSL = `
struct Uniforms {
  mvp: mat4x4<f32>,
  modelView: mat4x4<f32>,
  fogColor: vec4<f32>,
  fogParams: vec4<f32>,
  colorMod: vec4<f32>,
};
@group(0) @binding(0) var<uniform> u: Uniforms;
@group(0) @binding(1) var atlasTex: texture_2d<f32>;
@group(0) @binding(2) var atlasSampler: sampler;
@group(0) @binding(3) var lightmapTex: texture_2d<f32>;
@group(0) @binding(4) var lightmapSampler: sampler;

struct VsIn {
  @location(0) position: vec3<f32>,
  @location(1) color: vec4<f32>,
  @location(2) texcoord: vec2<f32>,
  @location(3) lightmap: vec2<u32>,
};
struct VsOut {
  @builtin(position) clipPos: vec4<f32>,
  @location(0) color: vec4<f32>,
  @location(1) texcoord: vec2<f32>,
  @location(2) lightmapUv: vec2<f32>,
  @location(3) viewPos: vec4<f32>,
};
@vertex
fn vsMain(in: VsIn) -> VsOut {
  var out: VsOut;
  out.color = in.color;
  out.texcoord = in.texcoord;
  out.lightmapUv = vec2<f32>(in.lightmap) / 256.0;
  out.viewPos = u.modelView * vec4<f32>(in.position, 1.0);
  out.clipPos = u.mvp * vec4<f32>(in.position, 1.0);
  return out;
}
@fragment
fn fsMain(in: VsOut) -> @location(0) vec4<f32> {
  var color = in.color * u.colorMod;
  color *= textureSample(atlasTex, atlasSampler, in.texcoord);
  color *= textureSample(lightmapTex, lightmapSampler, in.lightmapUv);
  if (color.a < u.fogParams.z) { discard; }
  let dist = length(in.viewPos.xyz / in.viewPos.w);
  let f = (dist - u.fogParams.x) / (u.fogParams.y - u.fogParams.x);
  color = vec4<f32>(
    mix(color.rgb, u.fogColor.rgb, clamp(f, 0.0, 1.0) * u.fogColor.a),
    color.a);
  return color;
}`;
  var api = { GLSL_VS: GLSL_VS, GLSL_FS: GLSL_FS, WGSL: WGSL, UNIFORM_BYTES: 176 };
  global.KuackShaders = api;
  if (typeof module !== "undefined" && module.exports) module.exports = api;
})(typeof window !== "undefined" ? window : globalThis);
