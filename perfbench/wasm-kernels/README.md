# WASM pilot kernels (wave 3, Frente 2)

Measured pilot for "full WebAssembly + WebGPU port": three hot, pure-arithmetic
cores extracted from the Java game code, implemented in C compiled to wasm32
(clang `-O3`, freestanding, no libc) with an identical JS twin as
fallback/baseline. One JS→WASM call per batch over typed arrays; no
per-element calls, no JS callbacks. This is **not** a whole-game WASM port
(see `docs/perf/BUNDLE_WASM_AUDIT.md` for why that is a different project).

## Kernels chosen, and what stayed out

| Kernel | Origin in the Java code | Batch layout |
|---|---|---|
| `ao` | `BlockModelRenderer.AmbientOcclusionFace.updateVertexBrightness` arithmetic tail + `getAoBrightness` + `getVertexBrightness` (`sources/main/java/net/minecraft/client/renderer/BlockModelRenderer.java`) | in: 25×f32 + 10×i32 per face; out: 4×f32 multipliers + 4×i32 brightness (g,h,i,j slot order) |
| `aabb` | `AxisAlignedBB.calculateX/Y/ZOffset` folded in `Entity.moveEntity` order (Y, offset, X, offset, Z) (`util/AxisAlignedBB.java`, `entity/Entity.java`) | in: entity box + delta + m collider boxes, f64; out: clamped delta f64×3 |
| `gamma` | `MipmapGammaBlend.blend` both branches + `encodeBlend/encodeComponent`, tables from `GeneratedGammaTables` (`client/renderer/texture/`) | in: 4×i32 ARGB per texel; out: 1×i32; tables resident |

Left out, deliberately:

- **Block-state/brightness gathers** feeding AO (`getBlockState`,
  `getMixedBrightnessForBlock`, `isTranslucent`) and **collider gathering**
  (`World.getCollidingBoundingBoxes`): virtual dispatch over chunk state and
  allocation, not arithmetic; they cannot cross a typed-array boundary
  faithfully, and HOTSPOTS.md already identifies allocation as that cost.
- **Light propagation** (`World.checkLightFor` and friends): stateful queue
  over the chunk graph with virtual calls per cell; no pure batch boundary
  without redesigning chunk storage. A future front could snapshot a
  18³ light volume into a typed array and propagate in WASM, but that is a
  data-layout change, not a kernel extraction.
- **`EntityRenderer.updateLightmap`**: 256 iterations once per tick, already
  CSE-optimised (FINDINGS #13); batching it across the boundary would cost
  more in marshalling than the whole computation.

## Equivalence (bit-exact, no tolerance)

The JS twin applies `Math.fround` wherever Java/C use float32 and both sides
run the same operation order with FP contraction off
(`-ffp-contract=off`, no fast-math), so results must agree **bit for bit**;
NaN outputs are compared by class (payloads are not portable). Deterministic
seeds (mulberry32), realistic + edge inputs (touching boxes, ±0, infinities,
denormals, NaN weights, alpha 0/95/96/97/255, sentinel brightness 0, …):

- AO: 250,000 faces → 1,000,000 multiplier + 1,000,000 brightness elements, 0 mismatches (4,574 NaN-class elements in the edge set).
- AABB: 240,000 sweeps (m = 0/1/8/27, realistic + edge) → 720,000 f64 elements, 0 mismatches.
- Gamma: 1,200,000 texels (both branches, realistic + edge) → 1,200,000 i32 elements, 0 mismatches. Tables are parsed from the shipped `GeneratedGammaTables.java` constants (TeaVM selection: `GAMMA_2_2_TEAVM`, component encode reuses blend tables), so the pilot runs the exact tables the game ships.

## Benchmark

Node v24.22.1, AMD EPYC 9D25 (4 vCPU VM), 2027-01-01. Warmup, then 21
interleaved samples (JS/WASM order alternates), median/p95 per batch.
**WASM time includes marshalling**: copying input typed arrays into linear
memory and outputs back, every call. Gamma tables are resident (written
once); `gamma-naive` copies the ~6 KiB of tables per call so that cost is
visible too. Raw data: `docs/perf/wasm-kernels.json`; chart:
`docs/perf/wasm-kernels.png`.

| Kernel | Batch | JS med ms | JS p95 | WASM med ms | WASM p95 | Speedup | JS ns/elem | WASM ns/elem |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| ao | 256 | 0.0117 | 0.0119 | 0.0052 | 0.0053 | 2.26x | 45.8 | 20.3 |
| ao | 4096 | 0.1886 | 0.1952 | 0.0820 | 0.0837 | 2.30x | 46.0 | 20.0 |
| ao | 65536 | 4.1258 | 4.3536 | 1.7683 | 1.8223 | 2.33x | 63.0 | 27.0 |
| ao-teavmjs | 4096 | 0.1184 | 0.1214 | 0.0821 | 0.0832 | 1.44x | 28.9 | 20.0 |
| ao-teavmjs | 65536 | 3.1152 | 3.1771 | 1.7573 | 2.8650 | 1.77x | 47.5 | 26.8 |
| aabb | 100 | 0.0052 | 0.0056 | 0.0031 | 0.0031 | 1.68x | 51.6 | 30.6 |
| aabb | 4000 | 1.4621 | 1.4784 | 1.3179 | 1.3388 | 1.11x | 365.5 | 329.5 |
| aabb | 65536 | 24.9948 | 25.7665 | 23.3011 | 25.1033 | 1.07x | 381.4 | 355.5 |
| gamma-naive | 1024 | 0.0268 | 0.0295 | 0.0175 | 0.0180 | 1.53x | 26.2 | 17.0 |
| gamma-naive | 65536 | 6.8423 | 6.9445 | 4.9049 | 4.9636 | 1.39x | 104.4 | 74.8 |
| gamma-naive | 1048576 | 110.0931 | 116.3808 | 79.1905 | 85.2024 | 1.39x | 105.0 | 75.5 |
| gamma | 1024 | 0.0268 | 0.0278 | 0.0169 | 0.0173 | 1.59x | 26.2 | 16.5 |
| gamma | 65536 | 6.7381 | 6.7744 | 4.8543 | 4.9082 | 1.39x | 102.8 | 74.1 |
| gamma | 1048576 | 107.7229 | 108.8484 | 78.5104 | 79.1365 | 1.37x | 102.7 | 74.9 |
| gamma-teavmjs | 65536 | 5.8592 | 5.9073 | 4.8528 | 4.9247 | 1.21x | 89.4 | 74.0 |
| gamma-teavmjs | 1048576 | 94.7349 | 95.7490 | 79.0735 | 79.6380 | 1.20x | 90.3 | 75.4 |

Reading the numbers honestly:

- The headline JS baseline is the **bit-exact twin** (`Math.fround` per
  float32 op). The game actually runs TeaVM-emitted JS, where float lowers
  to plain doubles; the `*-teavmjs` rows are that closer baseline (not
  bit-exact vs Java float). Against it, AO still wins 1.44–1.77x and gamma
  1.20–1.21x. AABB is float64 in both, so its row is already the real one:
  **1.07–1.11x at realistic/large batches — a narrow win, within the noise
  band of a loaded machine.** In earlier runs of this same harness under CPU
  contention, AABB at 65536 measured 0.94x and gamma-teavmjs at 65536
  measured 0.50–0.68x (a loss, recorded here per FINDINGS #2 practice);
  margins this small should not be quoted without the machine state.
- Marshalling is the tax: AABB input is 456 B/sweep at m=8, AO 140 B/face in
  + 32 B out. A production caller that gathers inputs **directly into WASM
  linear memory** (instead of gathering into JS arrays and copying) would
  remove most of that tax; the pilot API does not, and the numbers above
  include it.
- Gamma only runs at atlas load/reload, not per frame (HOTSPOTS.md); its
  win shortens F3+T, it does not raise FPS. AO runs per chunk-section
  rebuild; AABB per entity/particle tick. Those are the two that matter
  for frame time, and AO is the clear one.

## Sizes and the binary decision

- `kernels.wasm`: **4,209 bytes**; gzip −9: ~1.87 KB; base64: 5,612 chars.
- The `.wasm` binary does **not** enter the repo (binaries do not pass the
  push-files route). Checked in instead: `kernels.c` + `build.sh` + the wasm
  embedded as base64 text (`kernels_wasm_base64.js` here, and
  `WasmKernelsBase64.java` with `BASE64` + verbatim `kernels.js` for the
  loader). `build.sh --check` rebuilds and fails if the embedded copies are
  stale. `build/kernels.wasm` is a local artifact for the Node harness.

## Integration (behind a toggle, not wired into hot paths)

`sources/teavm/java/net/lax1dude/eaglercraft/v1_8/internal/wasm/WasmKernels.java`
+ generated `WasmKernelsBase64.java`. Inert unless the URL carries `?wasm=1`
(or `wasm=true`) **and** `WasmKernels.initIfEnabled()` is called. It
evaluates the embedded `kernels.js`, decodes/instantiates the wasm, and
stores a unified batch API at `window.__KUACK_WASM_KERNELS__.api`
(`ao/aabb/gamma` over typed arrays); if WebAssembly is unavailable or
instantiation fails, the same API is backed by the identical JS twin
(`mode: 'js'`). Caveat: the loader uses `new Function(...)` to evaluate the
embedded JS; a strict CSP without `unsafe-eval` would block it (mode
`MODE_ERROR`) — shipping `kernels.js` as a plain script asset is the
alternative if that ever matters.

Not wired into `BlockModelRenderer` / `Entity.moveEntity` / `TextureUtil`
because those files belong to other fronts in this wave. Proposed wiring,
in order of expected value:

1. **AO (do first).** In `ChunkUpdateManager`'s meshing loop, when
   `WasmKernels.getMode() != MODE_OFF`, gather each face's 9 AO values,
   9 brightness values, weighted flag and 16 quad-bound weights into
   preallocated `Float32Array`/`Int32Array` scratch (the gathers stay in
   Java), call `api.ao(...)` once per section rebuild, then scatter
   multipliers/brightness through `VertexTranslations` as today. Fallback
   mode runs the same gather/scatter with JS math, so the A/B is one flag.
2. **AABB.** In `Entity.moveEntity`, only when the collider list is already
   materialised: pack entity box + delta + colliders into a scratch
   `Float64Array` (pad to a fixed m, e.g. 8/16/27 buckets with far-away
   boxes), one `api.aabb(...)` call replaces the three fold loops. Batch
   across particles (up to ~4,000/tick) is where this pays; per-entity
   single sweeps should stay in Java (marshalling a 456 B input to save
   ~35 ns is a loss). Measure in-game before enabling by default: the
   isolated margin is 1.07–1.11x.
3. **Gamma.** In `TextureUtil.generateMipmapData`, replace the per-texel
   `MipmapGammaBlend.blend` loop with one `api.gamma(...)` per mip level,
   tables built once from `GeneratedGammaTables`. Atlas-load only; do it
   for completeness, not FPS.

Each wiring step needs its own before/after in-game measurement (PROMPT.md)
before the toggle default changes; this pilot only proves the kernels are
bit-exact and faster in isolation, marshalling included.

## Reproduce

```sh
./perfbench/wasm-kernels/build.sh            # clang -> build/kernels.wasm + embedded base64
./perfbench/wasm-kernels/build.sh --check    # embedded copies up to date?
node perfbench/wasm-kernels/test.js          # equivalence + smoke, exit != 0 on failure
node perfbench/wasm-kernels/harness.js       # equivalence + benchmark -> docs/perf/wasm-kernels.json
python3 perfbench/wasm-kernels/make_chart.py # -> docs/perf/wasm-kernels.png
```
