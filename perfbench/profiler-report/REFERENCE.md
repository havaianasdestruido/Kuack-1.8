# Reference: how the `?profiler=1` numbers in this folder were produced

Everything here comes from **the real client running in a real browser**, driven through its
actual UI (menus, world creation, walking, mining, inventory) — not from a headless harness and
not from the `perfbench` JVM microbenchmarks. This file records the setup so the result can be
reproduced or challenged.

## What was measured

| Build | Purpose | Size |
|---|---|---|
| `dist/` at the base commit `decfb4e2`, production settings (`minifying: true`) | sanity check of the shipped artifact | `classes.js` 13.8 MB |
| same commit, rebuilt with `minifying: false`, `writeSourceMap: true` | readable Java symbol names in the CPU/heap profiles | `classes.js` 51.1 MB |

The unminified build changes **no game logic**; it only keeps method names. The frame-time and
memory totals were cross-checked against the minified build (both land in the same range), and
every percentage in `REPORT.md` comes from the unminified run because that is the only way to
attribute time/allocation to a *named* Java method.

## Runtime

| | |
|---|---|
| Browser | Chromium 138 (`@sparticuz/chromium`), headless shell, `--enable-unsafe-swiftshader` |
| WebGL | `ANGLE (Google, Vulkan 1.3.0 (SwiftShader Device (Subzero)), SwiftShader driver)`, WebGL 2.0 |
| Machine | 2 vCPU sandbox, 3.9 GB RAM, **no GPU** |
| Client settings | Fast graphics, render distance 4 chunks, VSync ON, max framerate unlimited, clouds fast, particles all |
| URL | `index.html?profiler=1` |

**The missing GPU matters.** All WebGL work is emulated on the CPU by SwiftShader, so GPU-bound
work appears on the same 2 cores as the game. The `getError` slice in the CPU chart is exactly
this effect: on a machine with a real GPU the driver queue drains asynchronously and that slice
mostly disappears. Every *other* slice (game logic, meshing, culling, HUD) is CPU work that is
present on any machine.

## Instrumentation, and where each number comes from

1. **In-client profiler** (`sources/main/java/net/lax1dude/eaglercraft/v1_8/FramePerformanceDebug.java`,
   enabled by `?profiler=1`). One report per 120 frames, containing:
   - `Frame window: … frame work avg / p95 / max; callback interval …`
   - `Estimated main-thread loop occupancy: %`
   - every Minecraft `Profiler` section (`profiler.root.*`) and every explicit stage span
     (`frame.*`, `render.*`, `world.*`) as **avg / p95 / max ms per frame**.
   Spans are *inclusive* and nest, so they are never summed; the partition in `REPORT.md` uses
   only the sections directly under `profiler.root`, which do not overlap.
2. **Chrome DevTools CPU profile** (`Profiler.start`, 150–200 µs sampling) over the same window,
   reduced to self-time and inclusive time per function (`raw/*-cpu.json`).
   `?profiler=1` itself costs samples (`Profiler.startSection`/`endSection`, `System.nanoTime`,
   `AbstractStringBuilder`), so those appear in the self-time list; they are reported, not hidden.
3. **Chrome DevTools heap sampling** (`HeapProfiler.startSampling`, 32 KiB interval) and
   `Runtime.getHeapUsage`, which separates the **V8 heap** (`usedSize`) from the **typed-array /
   ArrayBuffer backing store** (`backingStorageSize`). The second number is the real size of
   TeaVM's Java heap.
4. **Process memory**: `/proc/<pid>/smaps_rollup` of the client process (`Rss`, `Private_Dirty`,
   `Anonymous`), plus a measured blank-page baseline (`raw/blank-page.json`).

## Session shape

A single browser session, `New World` (survival, seed default), render distance 4. Three windows
were captured and are the basis of the report:

| Window | Workload | Length | File prefix |
|---|---|---|---|
| **static** | player idle, world fully meshed, nothing moving | ~100 s | `raw/m-static-*` |
| **stream** | sprint-fly forward continuously, turning, so chunks load + mesh | ~240 s | `raw/stream-*` |
| **named** | mixed play: walk, jump, mine (real clicks), open/close inventory, chat | ~300 s | `raw/named-*` |

## Reproduce

```bash
# 1. build (CI does exactly this; local build needs JDK17 + TeaVM jars + the licensed MC jar)
#    the command is in .github/workflows/build.yml, step "Compile client"

# 2. serve and open
python3 -m http.server 8000 --bind 0.0.0.0      # from dist/
#    then open  http://localhost:8000/index.html?profiler=1

# 3. in the browser console, after joining a world:
window.kuackProfiler.enable()                    # or just use ?profiler=1
#    every 120 frames a [KUACK-PROF] report is printed; the report contains the frame
#    work / p95 / max, the occupancy estimate and every profiler section.

# 4. reduce this folder's raw capture (no dependencies):
python3 analyse.py        # -> summary.json + the tables printed to stdout
python3 make_charts.py    # -> ../assets/cpu-breakdown.png, ../assets/ram-breakdown.png (needs matplotlib)
```

## Caveats stated up front

- **Browser APIs cannot report device CPU % or total RAM.** "CPU %" here means *share of the
  client's frame time* (the percentage of the 239 ms the main thread spends per frame), and
  "RAM" means the client process' resident set. Nothing is extrapolated to whole-device figures.
- **This sandbox has no GPU**, so absolute ms, absolute fps and the `getError` share are not
  representative of a gaming PC; the *composition* and the *relative* cost of the Java-side
  subsystems are.
- The instrumentation is sampled and inclusive; a section that is absent in a window counts as
  zero there, so percentages are normalised (see `scaled_split` in `analyse.py`).
- Absolute numbers also drift with world state (how many chunks are loaded, how many entities
  are nearby). The report quotes window-average values and says which window they came from.
