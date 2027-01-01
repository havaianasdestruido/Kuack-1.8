// Deterministic harness for Bare Metal dynamic resolution (Frente 2, wave 2).
//
// What is measured vs modelled, explicitly:
// - MEASURED (Node/V8, this machine): cost of the controller decision
//   (update()) in ns/op, via the JS replica below.
// - MODELLED (arithmetic, no GPU): world pixels/frame and framebuffer
//   bytes per scale step at typical resolutions. Fragment work is
//   proportional to pixels only for the fragment-bound share of the frame;
//   no FPS number is claimed anywhere here.
// - SIMULATED (deterministic, seeded): hysteresis behaviour of the exact
//   controller logic under synthetic frametime series, where frametime =
//   fixedCpuMs + fragmentMs * scale^2 (plus seeded noise, and a vsync-
//   quantised variant). This validates step settling / non-oscillation of
//   the logic, not real browser frametime.
//
// The replica mirrors DynamicResolution.java constant for constant;
// tests/test_bare_metal_dynamic_resolution.py asserts the constants match
// the Java source so the replica cannot drift silently.
//
// Run: node perfbench/js/bench_dynamic_resolution.js
// Writes docs/perf/dynamic-resolution.json.

"use strict";
const fs = require("fs");
const path = require("path");
const { performance } = require("perf_hooks");

let failures = 0;
function check(cond, msg) { if (!cond) { failures++; console.log("FAIL:", msg); } }

// ---- replica of DynamicResolution.java (keep constants in sync) ----
const STEP_SCALES = [1.0, 0.875, 0.75, 0.625, 0.5];
const MAX_STEP = STEP_SCALES.length - 1;
const EMA_ALPHA = 0.08;
const MAX_FRAME_TIME_MS = 50.0;
const DOWNSCALE_ABOVE_MS = 18.0;
const UPSCALE_BELOW_MS = 14.0;
const WARMUP_FRAMES = 30;
const DOWNSCALE_SUSTAIN_FRAMES = 12;
const UPSCALE_SUSTAIN_FRAMES = 60;
const DOWNSCALE_COOLDOWN_FRAMES = 20;
const INITIAL_PROBE_INTERVAL_FRAMES = 120;
const MAX_PROBE_INTERVAL_FRAMES = 1440;
const FAILED_PROBE_WINDOW_FRAMES = 240;

class DynamicResolution {
  constructor() { this.reset(); }
  reset() {
    this.step = 0; this.emaMs = 0; this.emaInitialized = false;
    this.framesSeen = 0; this.framesSinceChange = 0;
    this.overFrames = 0; this.underFrames = 0;
    this.framesSinceUpscale = -1;
    this.probeIntervalFrames = INITIAL_PROBE_INTERVAL_FRAMES;
    this.changeCount = 0;
  }
  onResize() { this.framesSinceChange = 0; this.overFrames = 0; this.underFrames = 0; }
  update(frameTimeMs) {
    if (!(frameTimeMs > 0)) return this.step;
    let clamped = frameTimeMs > MAX_FRAME_TIME_MS ? MAX_FRAME_TIME_MS : frameTimeMs;
    if (clamped < 1.0) clamped = 1.0;
    if (!this.emaInitialized) { this.emaMs = clamped; this.emaInitialized = true; }
    else this.emaMs += EMA_ALPHA * (clamped - this.emaMs);
    ++this.framesSeen; ++this.framesSinceChange;
    if (this.framesSinceUpscale >= 0) ++this.framesSinceUpscale;
    if (this.emaMs > DOWNSCALE_ABOVE_MS) { ++this.overFrames; this.underFrames = 0; }
    else if (this.emaMs < UPSCALE_BELOW_MS) { ++this.underFrames; this.overFrames = 0; }
    else { this.overFrames = 0; this.underFrames = 0; }
    if (this.framesSeen <= WARMUP_FRAMES) return this.step;
    if (this.step < MAX_STEP && this.overFrames >= DOWNSCALE_SUSTAIN_FRAMES
        && this.framesSinceChange >= DOWNSCALE_COOLDOWN_FRAMES) {
      if (this.framesSinceUpscale >= 0 && this.framesSinceUpscale < FAILED_PROBE_WINDOW_FRAMES) {
        this.probeIntervalFrames = Math.min(MAX_PROBE_INTERVAL_FRAMES, this.probeIntervalFrames * 2);
      } else if (this.framesSinceUpscale >= FAILED_PROBE_WINDOW_FRAMES) {
        this.probeIntervalFrames = INITIAL_PROBE_INTERVAL_FRAMES;
      }
      ++this.step; this.framesSinceChange = 0; this.overFrames = 0;
      this.emaInitialized = false;
      this.framesSinceUpscale = -1; ++this.changeCount;
      return this.step;
    }
    if (this.step > 0 && this.underFrames >= UPSCALE_SUSTAIN_FRAMES
        && this.framesSinceChange >= this.probeIntervalFrames) {
      --this.step; this.framesSinceChange = 0; this.underFrames = 0;
      this.emaInitialized = false;
      this.framesSinceUpscale = 0; ++this.changeCount;
    }
    return this.step;
  }
}
function scaledDimension(display, step) {
  if (display <= 1 || step <= 0) return Math.max(1, display);
  return Math.max(1, Math.round(display * STEP_SCALES[step]));
}

// Seeded PRNG (LCG) so every run is identical.
function makeRng(seed) {
  let s = seed >>> 0;
  return () => { s = (s * 1664525 + 1013904223) >>> 0; return s / 4294967296; };
}

// Simulate: load(frame) -> {cpuMs, fragmentMs}; frametime depends on the
// step the controller chose for that frame. Optional vsync quantisation.
function simulate(name, frames, load, opts = {}) {
  const rng = makeRng(opts.seed || 12345);
  const ctl = new DynamicResolution();
  const steps = [], emas = [], changes = [];
  let prevStep = 0, reversals = 0, lastDirection = 0;
  for (let f = 0; f < frames; f++) {
    const { cpuMs, fragmentMs } = load(f);
    const scale = STEP_SCALES[ctl.step];
    let ft = cpuMs + fragmentMs * scale * scale;
    if (opts.noise) ft *= 1 + (rng() * 2 - 1) * opts.noise;
    if (opts.vsyncMs) ft = Math.ceil(ft / opts.vsyncMs) * opts.vsyncMs;
    if (opts.spikeAt === f) ft = 500;
    const step = ctl.update(ft);
    steps.push(step); emas.push(+ctl.emaMs.toFixed(3));
    if (step !== prevStep) {
      const dir = Math.sign(step - prevStep);
      if (lastDirection !== 0 && dir !== lastDirection) reversals++;
      lastDirection = dir;
      changes.push({ frame: f, from: prevStep, to: step, scale: STEP_SCALES[step] });
      prevStep = step;
    }
  }
  const settleFrame = changes.length ? changes[changes.length - 1].frame : 0;
  const result = {
    name, frames, finalStep: ctl.step, finalScale: STEP_SCALES[ctl.step],
    changeCount: ctl.changeCount, reversals, settleFrame,
    probeIntervalFrames: ctl.probeIntervalFrames, changes,
  };
  console.log(`  ${name}: final scale ${result.finalScale} after ${result.changeCount} change(s), ` +
    `reversals=${reversals}, last change at frame ${settleFrame}`);
  return { result, steps, emas };
}

console.log("== hysteresis simulation (synthetic frametime, seeded) ==");
const heavy = () => ({ cpuMs: 6, fragmentMs: 20 });   // 26.0ms @1.0, 17.25 @0.75
const light = () => ({ cpuMs: 4, fragmentMs: 6 });    // 10.0ms @1.0
const sims = {};
sims.heavy = simulate("heavy constant (26ms @1.0)", 1800, heavy, { noise: 0.08 });
check(sims.heavy.result.finalScale === 0.75, "heavy settles at 0.75");
check(sims.heavy.result.reversals === 0, "heavy: no direction reversals");
check(sims.heavy.result.changeCount === 2, "heavy: exactly 2 downscales");

sims.borderline = simulate("borderline (19ms @1.0)", 1800,
  () => ({ cpuMs: 4, fragmentMs: 15 }), { noise: 0.08 });
check(sims.borderline.result.finalScale === 0.875, "borderline settles at 0.875");
check(sims.borderline.result.reversals === 0, "borderline: no oscillation");

sims.vsync = simulate("heavy + vsync quantisation 16.67ms", 1800, heavy,
  { noise: 0.02, vsyncMs: 16.67 });
check(sims.vsync.result.reversals === 0, "vsync: no oscillation");
console.log(`    note: vsync quantisation settles at ${sims.vsync.result.finalScale} ` +
  `(one step lower than the unquantised 0.75: 17.25ms of work still misses a 16.67ms vsync)`);

sims.recovery = simulate("heavy 600f then light", 2400,
  (f) => (f < 600 ? heavy() : light()), { noise: 0.08 });
check(sims.recovery.result.finalScale === 1.0, "recovery probes back to 1.0");
check(sims.recovery.result.reversals === 1, "recovery: one direction change (down, then up)");

sims.hitch = simulate("steady 16.7ms + one 500ms hitch @300", 900,
  () => ({ cpuMs: 6.7, fragmentMs: 10 }), { noise: 0.03, spikeAt: 300 });
check(sims.hitch.result.changeCount === 0, "single hitch never changes scale");

sims.alternating = simulate("alternating heavy/light every 240f", 2400,
  (f) => (Math.floor(f / 240) % 2 === 0 ? heavy() : light()), { noise: 0.08 });
console.log(`    alternating: ${sims.alternating.result.changeCount} changes / 2400 frames ` +
  `(bounded by sustain+cooldown+probe, no per-second flipping)`);
check(sims.alternating.result.changeCount <= 12, "alternating: change count bounded");

// Failed-probe backoff: light enough to probe up, then heavy again soon.
sims.failedProbe = simulate("heavy, brief light (probe), heavy again", 3000,
  (f) => (f < 400 ? heavy() : f < 700 ? light() : heavy()), { noise: 0.05 });
console.log(`    failed-probe scenario: probe interval now ${sims.failedProbe.result.probeIntervalFrames} frames`);
check(sims.failedProbe.result.probeIntervalFrames === 240, "failed probe doubles probe interval 120 -> 240");
check(sims.failedProbe.result.finalScale === 0.75, "failed-probe scenario re-settles at 0.75");

// ---- pixel / framebuffer model ----
console.log("== pixel model (arithmetic, not GPU-measured) ==");
const resolutions = [[1280, 720], [1920, 1080], [2560, 1440], [3840, 2160]];
const pixelModel = [];
for (const [w, h] of resolutions) {
  for (let step = 0; step <= MAX_STEP; step++) {
    const sw = scaledDimension(w, step), sh = scaledDimension(h, step);
    const px = sw * sh, native = w * h;
    pixelModel.push({
      display: `${w}x${h}`, step, scale: STEP_SCALES[step],
      internalWidth: sw, internalHeight: sh, worldPixels: px,
      percentOfNative: +(100 * px / native).toFixed(2),
      pixelsSavedPercent: +(100 * (1 - px / native)).toFixed(2),
      // RGBA8 colour + DEPTH_COMPONENT24 (nominal 4+3 B/px; drivers may pad depth to 4)
      framebufferBytesNominal: px * 7,
      // the upscale blit itself touches every native pixel once (1 fetch + 1 write)
      blitPixels: native,
    });
  }
}
for (const row of pixelModel.filter(r => r.display === "1920x1080")) {
  console.log(`  1920x1080 scale ${row.scale}: ${row.internalWidth}x${row.internalHeight} = ` +
    `${(row.worldPixels / 1e6).toFixed(2)} Mpx (${row.pixelsSavedPercent}% fewer world pixels), ` +
    `FBO ~${(row.framebufferBytesNominal / 1048576).toFixed(1)} MiB`);
}
check(scaledDimension(1920, 0) === 1920 && scaledDimension(1080, 0) === 1080,
  "step 0 dimensions are native (OFF/1.0 identity)");
check(pixelModel.find(r => r.display === "1920x1080" && r.step === 4).worldPixels === 960 * 540,
  "0.5 step at 1080p is exactly 960x540");

// ---- decision cost (measured, V8 replica) ----
console.log("== controller decision cost (measured, Node/V8 replica) ==");
function benchDecision() {
  const ctl = new DynamicResolution();
  const iters = 2000000;
  let sink = 0;
  for (let i = 0; i < 200000; i++) sink += ctl.update(10 + (i % 23)); // warmup
  let best = Infinity;
  for (let r = 0; r < 5; r++) {
    ctl.reset();
    const t0 = performance.now();
    for (let i = 0; i < iters; i++) sink += ctl.update(10 + (i % 23));
    const dt = performance.now() - t0;
    if (dt < best) best = dt;
  }
  return { nsPerOp: +(best * 1e6 / iters).toFixed(2), sink };
}
const decision = benchDecision();
console.log(`  update(): ${decision.nsPerOp} ns/op (best of 5 x 2M, sink=${decision.sink})`);
check(decision.nsPerOp < 1000, "decision cost well under 1us/frame");

const out = {
  generatedBy: "node perfbench/js/bench_dynamic_resolution.js",
  method: {
    measured: "controller update() ns/op in Node/V8 replica (best of 5 runs of 2M calls)",
    modelled: "world pixels/frame + framebuffer bytes per step (arithmetic); fragment work scales with pixels only for the fragment-bound share; upscale blit touches native pixels once",
    simulated: "seeded synthetic frametime series through the exact controller logic (frametime = cpuMs + fragmentMs*scale^2, +/- noise, optional vsync quantisation)",
    notMeasured: "browser FPS / GPU frametime on real hardware — no such number is claimed",
  },
  constants: {
    stepScales: STEP_SCALES, emaAlpha: EMA_ALPHA, maxFrameTimeMs: MAX_FRAME_TIME_MS,
    downscaleAboveMs: DOWNSCALE_ABOVE_MS, upscaleBelowMs: UPSCALE_BELOW_MS,
    warmupFrames: WARMUP_FRAMES, downscaleSustainFrames: DOWNSCALE_SUSTAIN_FRAMES,
    upscaleSustainFrames: UPSCALE_SUSTAIN_FRAMES,
    downscaleCooldownFrames: DOWNSCALE_COOLDOWN_FRAMES,
    initialProbeIntervalFrames: INITIAL_PROBE_INTERVAL_FRAMES,
    maxProbeIntervalFrames: MAX_PROBE_INTERVAL_FRAMES,
    failedProbeWindowFrames: FAILED_PROBE_WINDOW_FRAMES,
  },
  decisionCostNsPerOp: decision.nsPerOp,
  pixelModel,
  simulations: Object.fromEntries(Object.entries(sims).map(([k, v]) => [k, v.result])),
  // step trace for the chart (heavy then recovery share the heavy prefix shape)
  traces: {
    heavySteps: sims.heavy.steps,
    recoverySteps: sims.recovery.steps,
  },
};
const outPath = path.join(__dirname, "..", "..", "docs", "perf", "dynamic-resolution.json");
fs.writeFileSync(outPath, JSON.stringify(out, null, 2) + "\n");
console.log(`wrote ${path.relative(process.cwd(), outPath)}`);

if (failures) { console.log(`${failures} CHECK(S) FAILED`); process.exit(1); }
console.log("ALL CHECKS PASSED");
