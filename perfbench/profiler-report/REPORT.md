# Kuack 1.8 — `?profiler=1` full breakdown

**What this is:** a CPU / RAM / frame-time breakdown of a real client session, taken from the
`?profiler=1` build while playing (menus → new world → walking, mining, inventory, chat →
sprint-flying to force chunk streaming). Method and raw capture: [`REFERENCE.md`](REFERENCE.md),
`raw/`, `analyse.py`.

**Environment, because it changes how you should read every number:** Chromium 138, **no GPU**,
WebGL on SwiftShader (software), 2 vCPU, render distance 4, Fast graphics, VSync on.
On a real GPU the red slice below mostly disappears — everything else stays.

---

## 1. The chart

![CPU and frame-time breakdown](../assets/cpu-breakdown.png)

Inside the ring: the thing being split — **239 ms** of main-thread work per frame, i.e. **4.2 fps**
in a static world on this GPU-less machine. Each arc is a non-overlapping top-level profiler
section. The 66 ms in `tick` is split into `level` / `animateTick` / the rest by its children
(normalised so the parts add up to the parent).

## 2. What each slice is (system → script → function)

| Slice | % / ms | Java system | Function that actually runs |
|---|---|---|---|
| **Blocking `glGetError`** | 28.4% · 68.0 ms | `Minecraft.checkGLError("Pre render")` in `Minecraft.runGameLoop`; backend `PlatformOpenGL._wglGetError → ctx.getError()` | **Not a bug in the game's logic.** The CPU profile shows **27.6 % of samples with 100 % children inside `checkGLError → glGetError`** — it is a *blocking* GPU synchronisation. Without a GPU the whole frame's draw+buffer work has to be rasterised by SwiftShader, so the flush stalls the JS main thread; the cost tracks how much was drawn. Measured directly: 3200 draws *issue* in 0.5 ms, the flush after them blocks **46.9 s**; forcing a full flush with a 1-pixel `readPixels` after a plain `clear` costs **132 ms**. |
| **`tick` — `level`** | 15.3% · 36.6 ms | `World.updateEntities`, `World.updateBlocks`/`playerCheckLight`, entity `onUpdate` | the 20 Hz simulation: every loaded entity's `onUpdate`/AI, block-tick queue, light checks |
| **`tick` — `animateTick`** | 8.9% · 21.4 ms | `WorldClient.doVoidFogParticles` (`World.animateTick`) | **a Kuack addition** — ambient "void fog" particle spawning around the player + `EaglercraftRandom` |
| **`display_update`** | 10.3% · 24.6 ms | `Display.update()` + `checkWindowResize` | present/blit of the frame, input polling, resize |
| **`gameRenderer`** | 9.6% · 22.9 ms | `EntityRenderer.func_181560_a` → `renderWorld` → `renderWorldPass` | the whole draw pass: frustum/culling, solid+cutout+translucent layers, entities, particles, sky, clouds, hand, then HUD |
| **`tick` — other** | 3.4% · 8.2 ms | `particles`, `textures` (animated atlas), `gameMode`, `pick` | particle physics, terrain texture animation, block-break progress, ray-trace target |
| **unattributed** | 24.0% · 57.5 ms | outside every section | loop bookkeeping and the parts of `EntityRenderer` between its sub-sections (matrix setup, fog, shader/state switching) — see §4 |

### Inside the two big ones

`gameRenderer` = 22.9 ms, of which `level` **21.9 ms** + `gui` **1.0 ms**.
Inside `level`, per frame: `terrain_setup`/culling ~0.3 ms, `terrain` (solid+cutout) ~0.6–0.9 ms,
`entities` ~0.8–1.3 ms, `particles` ~0.2–0.4 ms, `sky` ~0.2 ms, `clouds` ~0.3 ms, `translucent`
~0.3 ms, hand ~0.3 ms. **The individual render sub-sections are small — the cost is in issuing the
draws and getting them flushed (the red slice), not in the Java code that decides what to draw.**

`tick` = 66.1 ms. `level` 36.6 ms, of which entities are **~24 ms** and the rest is block ticks
and light. Per-entity it is small (`travel` 1–2 ms, `livingEntityBaseTick` 1–2.6 ms, `ai` ~1 ms,
`headTurn` ~0.5 ms) but there are ~55–65 entities in range and `tick` runs **once per 50 ms of
game time** — in this window the loop is slow enough that several ticks are simulated per frame.

## 3. When you actually move: streaming is the real client cost

Same client, player sprint-flying so new chunks load and mesh (`stream` window):

| Section | static | streaming | × |
|---|---|---|---|
| frame work | 239 ms | **482 ms** | 2.0× |
| `tick` | 66.1 | **279.3** | **4.2×** |
| `tick.level` | 36.6 | **116.9** | 3.2× |
| `tick.level.entities[.tick]` | 24.7 | **71.6** | 2.9× |
| `tick.animateTick` | 21.4 | **42.8** | 2.0× |
| `gameRenderer.level.updatechunks` | 0.4 | **5.0** | 11.6× |
| `world.chunk_mesh_rebuild_and_upload` | 0.4 | **4.9** | 13× |
| `gameRenderer` | 22.9 | 18.0 | 0.8× |
| `preRenderErrors` | 68.0 | 48.0 | 0.7× |

So while moving, **58 % of the frame is the simulation tick**, dominated by entities and block
updates in freshly loaded chunks, plus chunk mesh building/upload. Rendering *per frame* does not
get more expensive; the simulation does, because range-checks, entity ticking and chunk
population run for newly streamed area.

## 4. Function level (CPU profile, unminified build)

Share of all samples, `static` window (122.5 s of samples; two JS threads — game loop 47.5 %,
the async/animation-frame driver 13.7 %):

| self % | function | meaning |
|---|---|---|
| **39.2 %** | `getError` | the blocking GL sync of §2 (inclusive: 27.6 %) |
| 23.3 % | `(program)` | V8 native/unattributed — JIT, IC misses, builtins |
| 6.4 % | `$rt_arraycls` | **TeaVM: lazily building the class object for every `new T[n]`** |
| 1.7 % | `(garbage collector)` | GC |
| 1.4 / 1.4 % | `Long_create`, `Long_lo` | `java.lang.Long` boxing in hot paths |
| 1.4 % | `jlr_Array_getLength` | TeaVM array-length helper |
| 1.25 % | `nlev_EaglercraftRandom_nextInt` | RNG (used heavily by `animateTick`) |
| 1.24 % | `$rt_exception` | TeaVM exception object construction |
| 1.0 % | `Long_shr` | more Long boxing |
| 0.6 % | `nmwc_Chunk_getBlockState` | block lookups |
| — | `Profiler.startSection`/`endSection`, `System.nanoTime`, `AbstractStringBuilder` | **cost of `?profiler=1` itself** |

In the `stream` window the Java-side work is unmasked: `$rt_arraycls` rises to **11.6 %** (chunk
arrays being allocated), `jl_String_equals`/`hashCode` + `HashMap.findNonNullKeyEntry` appear
(block/model registry lookups), `ChunkProviderClient.provideChunk` and
`WorldClient.doVoidFogParticles` show up. With symbol names available the heaviest *named* Java
functions in the mixed session are `BlockModelRenderer.renderModelStandard` /
`renderModel0` / `renderModelStandardQuads`, `RenderChunk.rebuildChunk` and
`VisGraph.func_178604_a` (visibility graph) — i.e. **the meshing path is the most expensive
named Java code in the client.**

Two generic TeaVM costs are visible everywhere and are *not* Kuack-specific logic:
`$rt_arraycls` (6–12 % of samples, pure allocation bookkeeping) and `Long` boxing
(`Long_create`/`Long_lo`/`Long_shr`/`Long_hi` ≈ 4–5 % combined).

## 5. RAM

![RAM breakdown](../assets/ram-breakdown.png)

Measured with `/proc/smaps_rollup` on the client process, `Runtime.getHeapUsage` and heap
sampling — one game tab, static world:

| Component | MiB | % | What it is |
|---|---|---|---|
| Chromium + SwiftShader | **852** | 65.6 % | the browser itself, the software WebGL rasteriser, JIT code, caches. Not Kuack's data. |
| **TeaVM typed-array backing** | **170** | 13.1 % | **the Java heap** — blocks/chunk arrays live here as `Int8Array`/`Int32Array` |
| **JS heap (live objects)** | **113** | 8.7 % | `Chunk`, `Entity`, `TileEntity`, NBT, lists — TeaVM objects |
| Browser baseline (measured blank page) | 164 | 12.6 % | empty page + empty 720p canvas in this same build |
| **total resident** | **1299** | 100 % | sum of RSS, `Private_Dirty` 1159 MiB → almost all of it is genuinely this tab |

So the **game's own data is ~283 MiB (22 %)**: 170 MiB of Java arrays + 113 MiB of Java objects.
Streaming grows the Java side: typed-array backing went **101 → 172 MiB** (+71 MiB) when chunks
streamed in, and the JS heap went **123 → 300 MiB** by the end of a long mixed session (the
`performance.memory.totalJSHeapSize` reading). GC measured at 1.7–3.4 % of samples.

Heap-sampling by allocation site is dominated by plumbing rather than gameplay:
`$rt_ustr` (TeaVM `String` → JS string conversion, **18 %**), `$rt_suspending` (async
continuation objects, **11 %**), `AbstractStringBuilder.toString`, `Int8Array`/`subarray`
(buffers), i.e. **string/boxing/continuation churn**, not entity data. Absolute retained sizes
in a 32 KiB-interval sample are small (single-digit MiB), so treat these as *rates*, not totals.

## 6. What actually composes "100 %" of the client's CPU

```
100 % of main-thread frame work  (239 ms static / 482 ms streaming)
├─ GPU sync stall        28.4 % / 10.0 %   ← sandbox-only, glGetError flush (no GPU here)
├─ simulation tick       27.6 % / 58.0 %   ← entities, block ticks, animateTick, particles
│    ├─ level            15.3 / 24.3   (entities, blocks, light)
│    ├─ animateTick       8.9 /  8.9   (void-fog particles)
│    └─ rest of tick      3.4 / 24.8   (particles, textures, gameMode)
├─ display present       10.3 % /  6.3 %
├─ world+HUD render       9.6 % /  3.7 %
└─ unattributed          24.0 % / 21.9 %   ← loop + EntityRenderer internals between sections
```

And of the **whole 2-thread profile**, the game loop accounts for 47.5 % of samples; the rest is
the animation-frame/async driver (13.7 %), GC and V8 internals. The client never starves the
event loop: reported occupancy is **~100 %**, i.e. it uses every millisecond it is given and
fps is set by how long a frame takes, not by waiting.

## 7. Honest conclusion

1. **The dominant CPU cost in this environment is the GPU-less `glGetError` flush** (28 %), not
   game code. Any measurement on this machine must not be used to claim renderer speedups.
2. **Real, hardware-independent client cost is the 20 Hz tick and chunk streaming**: 27.6 % of a
   static frame and 58 % of a moving frame, with `animateTick`'s void-fog particles alone
   costing 8.9 % of *every* frame.
3. **The most expensive named Java code is the block model mesher** (`BlockModelRenderer`,
   `RenderChunk.rebuildChunk`, `VisGraph`), which is exactly where `perfbench` already has
   benchmarks.
4. **Cheap-looking wins exist at the TeaVM boundary**: `$rt_arraycls` 6–12 % of samples and
   `Long` boxing ~4–5 % are pure overhead of the JS translation, and `$rt_ustr`/`$rt_suspending`
   dominate allocation sites.
5. **Memory is dominated by the browser, not the game** (852 + 164 MiB of 1299 MiB). The game
   itself is ~283 MiB, of which the streaming chunk-growth (+71 MiB of typed-array backing) is
   the part that scales with play time.

## 8. Two observations about the profiler itself

- `FRAME_DIAGNOSTICS.md` says *"Java heap memory is not available: the TeaVM runtime memory
  methods return constants."* That is true for the Java-side accessors, but the browser **does**
  expose the number to JavaScript, and it is the important one on TeaVM:
  `Runtime.getHeapUsage()` returns `usedSize` (V8 heap) **and `backingStorageSize`**, the
  ArrayBuffer/typed-array backing store that *is* TeaVM's Java heap. In this session that was
  **113 MiB + 170 MiB**, a ~60 % difference in the memory picture.
- The occupancy line is **~100 %** on this machine, so `Estimated main-thread loop occupancy`
  cannot be used as headroom; it saturates as soon as a frame takes longer than the display
  interval. It is a valid "is the loop saturated" flag, not a utilisation gauge.

## 9. Limits of these numbers

- No GPU: absolute ms/fps and the `getError` share are not a gaming PC's numbers.
- `?profiler=1` adds measurable overhead (`Profiler.startSection`/`endSection`,
  `System.nanoTime`, string builder ≈ 1.6–2 % of samples) and prints 120-frame reports.
- Browser APIs expose neither device CPU % nor total process RAM to the page; the RAM split
  above is from the OS, and the residual "Chromium + SwiftShader" is measured by subtraction
  against a measured blank page, not guessed.
- Frame time varies with world state; values are window averages from the prefix named in
  [`REFERENCE.md`](REFERENCE.md) and can be re-derived with `analyse.py`.
