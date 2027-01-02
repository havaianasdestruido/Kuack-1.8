# WebGPU backend pilot — architecture map (wave 3, F3)

Pilot that proves the architecture, not a shipped backend. Default stays
WebGL2; WebGPU is opt-in via `?renderer=webgpu` with automatic fallback.

## 1. GL surface the terrain path actually uses

`PlatformOpenGL` (TeaVM layer) declares **113 methods / 103 distinct names**
(`_wgl*` + HDR checks). The chunk-section terrain path reaches it through
three classes only — `RenderGlobal`/`RenderChunk`/`ChunkRenderContainer`/
`RenderList`/`WorldVertexBufferUploader` call **zero** `_wgl*` directly:

| layer | distinct `_wgl*` | call sites | role |
|---|---|---|---|
| `EaglercraftGPU` | 25 | 43 | display lists = chunk sections, quad-index emulation, texture upload |
| `FixedFunctionPipeline` | 27 | 107 | core shader permutations, uniforms, attribs, draw |
| `GlStateManager` | 18 | 34 | state: blend/depth/cull/fog-adjacent, viewport, clear |
| **union (terrain-reachable)** | **68** | 184 | of 103 declared (101 distinct tokens codebase-wide) |

Per frame, per section, the hot path is tiny: `glCallList` →
`FixedFunctionPipeline.setupRenderDisplayList(attribs).update()` (uniform
uploads for matrices/fog/color) → bind VAO → `drawElements(TRIANGLES,
count + count/2, UNSIGNED_SHORT|INT)` with a shared quad-emulation index
buffer. Upload happens once per section rebuild: `glNewList` …
`renderBuffer` accumulates quads … `glEndList` does one
`bufferData(STATIC_DRAW)`. That maps cleanly to WebGPU: static vertex+index
buffers per section, one pipeline, one bind group, dynamic-offset uniforms,
one `drawIndexed` per section. The other ~35 `_wgl*` (framebuffers, HDR,
queries, texImage3D, instancing…) belong to deferred/post/entity paths and
are out of scope for a terrain-first backend.

## 2. Terrain shader + vertex format

Shader: `sources/resources/assets/eagler/glsl/core.{vsh,fsh}` compiled per
state permutation by `FixedFunctionShader`/`FixedFunctionPipeline`. Chunk
sections use `COMPILE_TEXTURE_ATTRIB + COMPILE_COLOR_ATTRIB +
COMPILE_LIGHTMAP_ATTRIB + COMPILE_ENABLE_TEXTURE2D + COMPILE_ENABLE_LIGHTMAP
+ COMPILE_ENABLE_FOG + COMPILE_ENABLE_ALPHA_TEST` (cutout layer). Uniforms:
`u_modelviewMat4f`, `u_projectionMat4f` (or combined), `u_textureMat4f01/02`,
`u_color4f`, `u_samplerTexture` (block atlas), `u_samplerLightmap`,
`u_alphaTestRef1f`, `u_fogParameters4f` (exp/linear, density, start, end),
`u_fogColor4f`.

Vertex format `VertexFormat.BLOCK` (`opengl/VertexFormat.java`), stride
**28 bytes**, section-local positions, quads (4 verts, index-expanded):

| offset | field | GL type | WebGPU format |
|---|---|---|---|
| 0 | position | float32x3 | `float32x3` |
| 12 | color (face shade/AO) | unorm8x4 | `unorm8x4` |
| 16 | texcoord (atlas) | float32x2 | `float32x2` |
| 24 | lightmap (block, sky; 0..240) | uint16x2, float-converted | `uint16x2` → `vec2<u32>` |

**Key finding: the buffer uploads to WebGPU unmodified** — every field has
an exact WebGPU vertex format. (`BLOCK_SHADERS`, stride 32, adds
`sint8x4` normal at 24 for the deferred pipeline; also mappable.)

## 3. Pilot design (`perfbench/webgpu/`)

- `scene.js` — deterministic voxel terrain (8×2×8 sections, 68 non-empty,
  24,156 quads, 3.29 MB buffers), exposed-face culling, procedural atlas +
  lightmap (no game assets), exact BLOCK packing.
- `shaders.js` — GLSL ES 3.00 mirroring the core permutation above and the
  equivalent WGSL; shared 176-byte uniform block (mvp, modelView, fogColor,
  fogParams, colorMod). Declared simplifications: identity texture/lightmap
  matrices, linear fog only, alpha-test ref fixed in fogParams.z.
- `webgpu.js` — adapter/device, canvas configure
  (`getPreferredCanvasFormat`), one render pipeline (depth24plus,
  less-equal, back-face cull CCW), one bind group (dynamic-offset uniform +
  atlas/lightmap texture+sampler), static per-section vertex/index buffers,
  per-frame `writeBuffer` of all section uniforms + one command encoder,
  `drawIndexed` per section. WGSL compile errors via `getCompilationInfo`
  throw → fallback. `device.lost` is logged (recovery = reload/fallback
  canvas swap, see below).
- `webgl.js` — same scene/buffers/math on WebGL2 (`UNPACK_FLIP_Y_WEBGL`
  to match WebGPU's v-origin; lightmap attrib float-converted exactly like
  `FixedFunctionPipeline`).
- `select.js` + `main.js` — `?renderer=webgpu|webgl`, default WebGL; any
  failure (no `navigator.gpu`, null adapter, device/WGSL error) falls back
  to WebGL2 and the banner shows the active backend + fallback reason.
  **A canvas locks to one context mode**, so a failed WebGPU attempt's
  canvas is discarded before WebGL gets a fresh one. Same constraint will
  apply in the game: choose before the first `getContext("webgl2")`.

## 4. Validation (this machine)

No Chromium/Chrome/Firefox here (`which chromium chromium-browser
google-chrome google-chrome-stable firefox` → exit 1, no output), so **no
real WebGPU frame has run yet**. What is proven headlessly:

- `node --check` on every JS file — exit 0.
- `node perfbench/webgpu/test_fallback.js` — 7 checks (parse, absent
  `navigator.gpu`, undefined navigator, null adapter, WGSL failure,
  success) — exit 0.
- `node perfbench/webgpu/test_scene.js` — stride/packing ranges, index
  bounds, CCW winding vs outward normal, byte-determinism (sha256) — exit 0.
- WGSL: structural checks + real parse via `wgsl_reflect`
  (`npm install --prefix /tmp/wgslval wgsl_reflect`, then
  `WGSL_REFLECT_PATH=/tmp/wgslval/node_modules/wgsl_reflect node
  perfbench/webgpu/validate_wgsl.js`) — exit 0, entry points
  `vsMain`/`fsMain`. Full WGSL type-check needs a device
  (`getCompilationInfo`, wired in the pilot).
- Java skeleton compiles with `javac` 17 against a stub `JSBody`
  annotation (the real TeaVM JSO jar is not in this worktree) — exit 0.
  Not ECJ/TeaVM-validated; coordinator's build decides.

### Roteiro pro Pato validar no navegador dele (2 min)

```sh
cd <repo> && python3 -m http.server 8000
# abrir http://localhost:8000/perfbench/webgpu/?renderer=webgpu
#   banner verde "Backend ativo: WebGPU (...)" + terreno orbitando = OK
# abrir http://localhost:8000/perfbench/webgpu/?renderer=webgl
#   mesma cena no WebGL2; comparar visual e fps no contador
# sem parâmetro = WebGL2. Se WebGPU falhar, banner laranja mostra o motivo.
```

Screenshot/pixel-compare WebGL vs WebGPU só depois disso (ou com Chromium
headless `--enable-unsafe-webgpu --use-angle=swiftshader` numa máquina que
tenha um).

## 5. Numbers: measured vs mock vs not measured

`docs/perf/webgpu.json` + `docs/perf/webgpu.png`. **Mock only**: CPU encode
cost against fake WebGPU/WebGL objects in Node (call counting + same byte
copies). Median ms/frame, static buffers:

| sections | WebGPU mock | WebGL2 mock |
|---|---|---|
| 16 | 0.0029 | 0.0008 |
| 64 | 0.0205 | 0.0043 |
| 256 | 0.0602 | 0.0215 |
| 1024 | 0.2651 | 0.1182 |

The mock WebGPU encode is *slower* — it copies 256 B/section of uniforms
(dynamic-offset alignment) vs 128 B of matrices, and makes more calls per
draw. That says nothing about real frame time: WebGPU's expected win is
driver-side (pre-validated pipelines/bind groups, no per-draw state
validation), which a mock cannot measure. Dynamic re-upload of one section
per frame is in the JSON too. Real measured: scene build ~0.40 s in Node,
buffer sizes above. **Not measured: GPU time, submit cost, FPS, any real
browser number.** No FPS claim is made anywhere.

Optimization already noted for the real backend: pack only the section
origin (vec3) per draw and compute mvp in-shader from a shared
projView uniform — 16 B/section instead of 256 B stride.

## 6. Proposed game wiring (patch, not applied — touches existing files)

1. `PlatformWebGPU.selectRenderer()` (new, in
   `sources/teavm/.../internal/webgpu/`) called at boot **before** canvas
   context creation; if WebGPU: async adapter/device init, on any failure
   swap canvas + boot the existing WebGL2 path, surfacing the reason.
2. Terrain-only first: `EaglercraftGPU.glCallList/flushDisplayList` and
   `FixedFunctionPipeline.setupRenderDisplayList` dispatch to
   `WebGPUBackend.uploadSection/deleteSection/renderTerrain` for BLOCK
   display lists; everything else (entities, GUI, deferred) stays WebGL —
   which in practice means WebGPU mode needs those paths ported or a
   compositing story before it can be the game's only backend. Terrain
   pilot proves buffers/pipeline/uniforms; full-game is a bigger wave.
3. Keep `?renderer=webgl` as the escape hatch and default until browser
   numbers (roteiro above) say otherwise.
