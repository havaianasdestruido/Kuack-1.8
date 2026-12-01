# Opt-in browser frame diagnostics

The client has a partial, sampled, console-only frame profiler for diagnosing production performance. It is **off by default** and does not send telemetry or persist frame data. Browser diagnostics are enabled only in the TeaVM/browser runtime; desktop/LWJGL deliberately leaves them disabled.

## Enable

Use any of the following:

- Add `?profiler=1` (or the legacy `?perfDebug=1`) to the client URL.
- After the client starts, run `window.kuackProfiler.enable()` or `window.kuackProfiler.disable()` in the console. Changes take effect at the next game-loop frame; re-enabling starts a fresh sample window.
- In the browser console run `localStorage.setItem('kuack.perfDebug', '1')`, then reload.

To disable the persistent setting for future loads, run `localStorage.removeItem('kuack.perfDebug')`. `window.kuackProfiler.disable()` stops collection on the next frame; it does not remove the query parameter or the persistent setting.

By default, one report is emitted per 120 frames. The browser adapter can be configured before the client initializes with `window.__KUACK_FRAME_PERF__ = { enabled: true, reportEvery: 60 }`; `reportEvery` is clamped to 30–600 frames. Query-string and localStorage activation use the default window.

## What the report contains

- Frame work and callback-interval averages, p95, and maximum in milliseconds.
- An estimated main-thread loop-occupancy percentage against observed callback intervals.
- CPU-side timing for major game-loop work: timer/pause handling, scheduled tasks, simulation ticks, network/local-server polling, audio listener update, framebuffer preparation, renderer/HUD, overlays, display/input/resize, frame limiting, and cursor bookkeeping.
- Timings for **all existing Minecraft `Profiler` sections** (the built-in section collector is automatically enabled while diagnostics are active), plus explicit world-render scopes for chunk visibility/culling, chunk mesh rebuild/upload, opaque/cutout/translucent layers, entities and tile entities, particles, sky/cloud/weather, hand rendering, and other composition work. Reports retain at most 512 distinct scopes per session.
- Best-effort browser/device context: visibility, viewport, pixel ratio, processor-core/device-memory hints, and JavaScript heap metrics if the browser exposes them.

The stage spans are inclusive and can nest; **do not add their durations together**. The report sorts the slowest accumulated spans first, and lists average / p95 / max per frame for the sample window. A scope that did not run in a frame counts as zero for that frame.

## Measurement limits and interpretation

Browser APIs do not expose portable whole-device CPU utilization or total system RAM. The occupancy percentage is a main-thread loop-time estimate against observed frame intervals, not an OS CPU reading; synchronous waits can inflate it. `performance.memory` is a Chromium-specific JavaScript-heap estimate, not total process, WebAssembly, GPU, or native memory. Missing browser metrics are reported as unavailable rather than guessed.

These timers measure CPU-side work submitted by the renderer. WebGL work is asynchronous, so they **do not measure GPU execution time**. Use browser performance tooling / WebGL timer-query support where available for GPU-bound investigations. DevTools, console rendering, background-tab throttling, thermal/power management, refresh-rate changes, and this instrumentation itself can perturb timing. Compare repeated runs under the same conditions; use the report to locate likely hot paths, then validate with a browser profiler.

This is opt-in production diagnostic instrumentation, not a substitute for a dedicated sampling profiler. It does not capture arbitrary statements or every method with no existing profiler scope; those need an explicit scope added around the code being investigated.

## Measured breakdown

A full CPU / RAM / frame-time breakdown taken with this profiler from a real client session
(menus, world creation, mining, chunk streaming) is in
[`profiler-report/REPORT.md`](profiler-report/REPORT.md). It includes the reduction scripts
(`profiler-report/analyse.py`), the raw captures (`profiler-report/raw/`) and the exact runtime
setup (`profiler-report/REFERENCE.md`), including the caveat that the capture machine has no GPU.

## Remaining gaps

This is not yet the complete `kuackProfiler` API: snapshot, top, reset, setInterval and setThreshold are not implemented. It does not yet report per-element timings, network bytes, worker timing, GL counters or GPU timer queries, long tasks, allocation rates, or frame threshold warnings. The interval is a frame count, not seconds. Java heap memory is not available: the TeaVM runtime memory methods return constants. No browser benchmark or overhead measurement is provided by this document.
