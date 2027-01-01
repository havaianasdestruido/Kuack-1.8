"""Tests for Bare Metal dynamic resolution (adaptive internal render scale).

Source-level checks (no JDK needed, same style as
test_bare_metal_toggle.py) plus a Python replica of the controller whose
constants are parsed out of DynamicResolution.java, so the logic tested
here is the logic shipped. perfbench/js/bench_dynamic_resolution.js runs
the same scenarios in Node and writes docs/perf/dynamic-resolution.json;
its constants are asserted against the Java source below.
"""
import json
import random
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DYNRES = ROOT / "sources/main/java/net/lax1dude/eaglercraft/v1_8/DynamicResolution.java"
FBO = ROOT / "sources/main/java/net/lax1dude/eaglercraft/v1_8/opengl/DynamicResolutionFramebuffer.java"
BARE_METAL = ROOT / "sources/main/java/net/lax1dude/eaglercraft/v1_8/BareMetal.java"
ENTITY_RENDERER = ROOT / "sources/main/java/net/minecraft/client/renderer/EntityRenderer.java"
MINECRAFT = ROOT / "sources/main/java/net/minecraft/client/Minecraft.java"
BENCH = ROOT / "perfbench/js/bench_dynamic_resolution.js"
BENCH_JSON = ROOT / "docs/perf/dynamic-resolution.json"


def read(path):
    return Path(path).read_text(encoding="utf-8")


def java_float(src, name):
    m = re.search(rf"{name}\s*=\s*([0-9.]+)F", src)
    assert m, name
    return float(m.group(1))


def java_int(src, name):
    m = re.search(rf"{name}\s*=\s*([0-9]+);", src)
    assert m, name
    return int(m.group(1))


class Controller:
    """Replica of DynamicResolution.update, constants from the Java source."""

    def __init__(self, consts):
        self.c = consts
        self.reset()

    def reset(self):
        c = self.c
        self.step = 0
        self.ema = 0.0
        self.ema_init = False
        self.frames_seen = 0
        self.since_change = 0
        self.over = 0
        self.under = 0
        self.since_upscale = -1
        self.probe = c["initial_probe"]
        self.changes = 0

    @property
    def scale(self):
        return self.c["scales"][self.step]

    def update(self, ft):
        c = self.c
        if not ft > 0:
            return self.step
        clamped = min(max(ft, 1.0), c["max_ft"])
        if not self.ema_init:
            self.ema, self.ema_init = clamped, True
        else:
            self.ema += c["alpha"] * (clamped - self.ema)
        self.frames_seen += 1
        self.since_change += 1
        if self.since_upscale >= 0:
            self.since_upscale += 1
        if self.ema > c["down_ms"]:
            self.over, self.under = self.over + 1, 0
        elif self.ema < c["up_ms"]:
            self.under, self.over = self.under + 1, 0
        else:
            self.over = self.under = 0
        if self.frames_seen <= c["warmup"]:
            return self.step
        if (self.step < len(c["scales"]) - 1 and self.over >= c["down_sustain"]
                and self.since_change >= c["down_cooldown"]):
            if 0 <= self.since_upscale < c["failed_window"]:
                self.probe = min(c["max_probe"], self.probe * 2)
            elif self.since_upscale >= c["failed_window"]:
                self.probe = c["initial_probe"]
            self.step += 1
            self.since_change = self.over = 0
            self.ema_init = False
            self.since_upscale = -1
            self.changes += 1
            return self.step
        if (self.step > 0 and self.under >= c["up_sustain"]
                and self.since_change >= self.probe):
            self.step -= 1
            self.since_change = self.under = 0
            self.ema_init = False
            self.since_upscale = 0
            self.changes += 1
        return self.step


def load_consts():
    src = read(DYNRES)
    scales = [float(x) for x in re.search(
        r"STEP_SCALES\s*=\s*\{([^}]+)\}", src).group(1).replace("F", "").split(",")]
    return {
        "scales": scales,
        "alpha": java_float(src, "EMA_ALPHA"),
        "max_ft": java_float(src, "MAX_FRAME_TIME_MS"),
        "down_ms": java_float(src, "DOWNSCALE_ABOVE_MS"),
        "up_ms": java_float(src, "UPSCALE_BELOW_MS"),
        "warmup": java_int(src, "WARMUP_FRAMES"),
        "down_sustain": java_int(src, "DOWNSCALE_SUSTAIN_FRAMES"),
        "up_sustain": java_int(src, "UPSCALE_SUSTAIN_FRAMES"),
        "down_cooldown": java_int(src, "DOWNSCALE_COOLDOWN_FRAMES"),
        "initial_probe": java_int(src, "INITIAL_PROBE_INTERVAL_FRAMES"),
        "max_probe": java_int(src, "MAX_PROBE_INTERVAL_FRAMES"),
        "failed_window": java_int(src, "FAILED_PROBE_WINDOW_FRAMES"),
    }


def simulate(consts, frames, load, noise=0.0, vsync=None, spike_at=None, seed=12345):
    rng = random.Random(seed)
    ctl = Controller(consts)
    reversals, last_dir, prev = 0, 0, 0
    for f in range(frames):
        cpu, frag = load(f)
        ft = cpu + frag * ctl.scale ** 2
        if noise:
            ft *= 1 + (rng.random() * 2 - 1) * noise
        if vsync:
            import math
            ft = math.ceil(ft / vsync) * vsync
        if spike_at == f:
            ft = 500.0
        step = ctl.update(ft)
        if step != prev:
            direction = 1 if step > prev else -1
            if last_dir and direction != last_dir:
                reversals += 1
            last_dir, prev = direction, step
    return ctl, reversals


class DynamicResolutionLogicTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.consts = load_consts()

    def test_steps_descend_to_bare_metal_floor(self):
        scales = self.consts["scales"]
        self.assertEqual(scales[0], 1.0)
        self.assertTrue(all(a > b for a, b in zip(scales, scales[1:])))
        floor = java_float(read(BARE_METAL), "DYNAMIC_RESOLUTION_MIN_SCALE")
        self.assertEqual(scales[-1], floor)

    def test_dead_band_around_60fps_budget(self):
        self.assertLess(self.consts["up_ms"], 1000 / 60)
        self.assertGreater(self.consts["down_ms"], 1000 / 60)

    def test_heavy_load_settles_without_oscillation(self):
        ctl, reversals = simulate(self.consts, 1800, lambda f: (6, 20), noise=0.08)
        self.assertEqual(ctl.scale, 0.75)
        self.assertEqual(ctl.changes, 2)
        self.assertEqual(reversals, 0)

    def test_borderline_settles_one_step_down(self):
        ctl, reversals = simulate(self.consts, 1800, lambda f: (4, 15), noise=0.08)
        self.assertEqual(ctl.scale, 0.875)
        self.assertEqual(reversals, 0)

    def test_vsync_quantisation_settles_without_oscillation(self):
        ctl, reversals = simulate(self.consts, 1800, lambda f: (6, 20),
                                  noise=0.02, vsync=16.67)
        self.assertEqual(ctl.scale, 0.625)  # 17.25ms of work misses vsync
        self.assertEqual(reversals, 0)

    def test_recovery_probes_back_to_native(self):
        ctl, reversals = simulate(
            self.consts, 2400, lambda f: (6, 20) if f < 600 else (4, 6), noise=0.08)
        self.assertEqual(ctl.scale, 1.0)
        self.assertEqual(reversals, 1)

    def test_single_hitch_never_changes_scale(self):
        ctl, _ = simulate(self.consts, 900, lambda f: (6.7, 10),
                          noise=0.03, spike_at=300)
        self.assertEqual(ctl.changes, 0)
        self.assertEqual(ctl.scale, 1.0)

    def test_extreme_load_stops_at_floor(self):
        ctl, _ = simulate(self.consts, 3000, lambda f: (30, 60))
        self.assertEqual(ctl.scale, 0.5)

    def test_failed_probe_doubles_probe_interval(self):
        ctl, _ = simulate(self.consts, 3000,
                          lambda f: (6, 20) if f < 400 else (4, 6) if f < 700 else (6, 20),
                          noise=0.05)
        self.assertEqual(ctl.probe, 2 * self.consts["initial_probe"])
        self.assertEqual(ctl.scale, 0.75)

    def test_invalid_input_ignored(self):
        ctl = Controller(self.consts)
        for ft in (float("nan"), 0.0, -5.0):
            self.assertEqual(ctl.update(ft), 0)


class DynamicResolutionWiringTests(unittest.TestCase):
    """OFF (or scale 1.0) must be the original path; HUD/mouse untouched."""

    @classmethod
    def setUpClass(cls):
        cls.er = read(ENTITY_RENDERER)
        cls.mc = read(MINECRAFT)
        cls.fbo = read(FBO)
        cls.dyn = read(DYNRES)

    def test_gate_is_bare_metal_helper_not_raw_field(self):
        self.assertIn("BareMetal.isDynamicResolutionEnabled(this.mc.gameSettings)", self.er)
        self.assertNotIn("bareMetalDynamicResolution", self.er)

    def test_off_destroys_framebuffer_and_resets(self):
        self.assertIn("dynamicResolutionFramebuffer.destroy()", self.er)
        self.assertIn("dynamicResolution.reset()", self.er)

    def test_reduced_only_below_native_step(self):
        # isReduced() is step > 0; step 0 bypasses the framebuffer entirely.
        self.assertRegex(self.dyn, r"boolean isReduced\(\) \{\s*return this\.step > 0;")
        self.assertIn("if (!this.dynamicResolution.isReduced())", self.er)

    def test_shaders_never_wrapped(self):
        # Deferred pipeline owns display-sized targets.
        update = self.er.split("private boolean updateDynamicResolution()")[1]
        update = update.split("public void resetDynamicResolutionTimer")[0]
        self.assertIn("if (this.mc.gameSettings.shaders)", update)

    def test_fxaa_suppressed_only_while_reduced(self):
        self.assertIn("boolean fxaa = !dynamicResolutionReduced && !this.mc.gameSettings.shaders",
                      self.er)
        self.assertIn("EffectPipelineFXAA.begin(this.mc.displayWidth, this.mc.displayHeight)",
                      self.er)

    def test_world_pass_viewport_falls_back_to_display_size(self):
        self.assertIn("if (this.dynamicResolutionActive) {", self.er)
        self.assertIn("GlStateManager.viewport(0, 0, this.dynamicResolutionWidth, "
                      "this.dynamicResolutionHeight);", self.er)
        # original viewport line still present for the inactive path
        self.assertIn("GlStateManager.viewport(0, 0, this.mc.displayWidth, "
                      "this.mc.displayHeight);", self.er)

    def test_blit_restores_native_viewport_before_hud(self):
        blit = self.er.split("private void blitDynamicResolution()")[1]
        blit = blit.split("private void renderWorldPass")[0]
        self.assertIn("dynamicResolutionFramebuffer.endRender()", blit)
        self.assertIn("GlStateManager.viewport(0, 0, this.mc.displayWidth, "
                      "this.mc.displayHeight);", blit)

    def test_hud_and_mouse_still_use_display_size(self):
        # Overlay framebuffer and mouse mapping were not touched.
        self.assertIn("this.overlayFramebuffer.beginRender(mc.displayWidth, mc.displayHeight)",
                      self.er)
        self.assertIn("Mouse.getX() * l / this.mc.displayWidth", self.er)
        self.assertIn("i1 - Mouse.getY() * i1 / this.mc.displayHeight - 1", self.er)

    def test_resize_only_resets_timer(self):
        resize = self.mc.split("private void resize(int width, int height)")[1]
        resize = resize.split("public MusicTicker")[0]
        self.assertIn("resetDynamicResolutionTimer()", resize)
        self.assertIn("new ScaledResolution(this)", resize)

    def test_framebuffer_lazy_realloc_no_leak(self):
        # Same objects reallocated on size change; destroy frees all three.
        self.assertIn("if (currentWidth != width || currentHeight != height)", self.fbo)
        self.assertIn("_wglDeleteFramebuffer(framebuffer)", self.fbo)
        self.assertIn("_wglDeleteRenderbuffer(depthBuffer)", self.fbo)
        self.assertIn("GlStateManager.deleteTexture(framebufferColor)", self.fbo)
        # Linear upscale + 24-bit depth (world precision), unlike overlay.
        self.assertIn("GL_TEXTURE_MAG_FILTER, GL_LINEAR", self.fbo)
        self.assertIn("_GL_DEPTH_COMPONENT24", self.fbo)

    def test_logic_class_has_no_gl_or_allocation_in_update(self):
        self.assertNotIn("import", self.dyn.split("public final class")[0]
                         .split("*/")[-1])
        update = self.dyn.split("public int update(float frameTimeMs)")[1]
        update = update.split("public int getStep()")[0]
        self.assertNotIn("new ", update)


class BenchArtifactTests(unittest.TestCase):
    def test_bench_constants_match_java(self):
        bench = read(BENCH)
        consts = load_consts()
        pairs = [
            ("EMA_ALPHA", consts["alpha"]), ("MAX_FRAME_TIME_MS", consts["max_ft"]),
            ("DOWNSCALE_ABOVE_MS", consts["down_ms"]),
            ("UPSCALE_BELOW_MS", consts["up_ms"]),
            ("WARMUP_FRAMES", consts["warmup"]),
            ("DOWNSCALE_SUSTAIN_FRAMES", consts["down_sustain"]),
            ("UPSCALE_SUSTAIN_FRAMES", consts["up_sustain"]),
            ("DOWNSCALE_COOLDOWN_FRAMES", consts["down_cooldown"]),
            ("INITIAL_PROBE_INTERVAL_FRAMES", consts["initial_probe"]),
            ("MAX_PROBE_INTERVAL_FRAMES", consts["max_probe"]),
            ("FAILED_PROBE_WINDOW_FRAMES", consts["failed_window"]),
        ]
        for name, value in pairs:
            m = re.search(rf"const {name} = ([0-9.]+);", bench)
            self.assertIsNotNone(m, name)
            self.assertEqual(float(m.group(1)), float(value), name)
        self.assertIn("const STEP_SCALES = [1.0, 0.875, 0.75, 0.625, 0.5];", bench)

    def test_bench_json_pixel_model_and_simulations(self):
        data = json.loads(read(BENCH_JSON))
        row = next(r for r in data["pixelModel"]
                   if r["display"] == "1920x1080" and r["step"] == 2)
        self.assertEqual((row["internalWidth"], row["internalHeight"]), (1440, 810))
        self.assertEqual(row["pixelsSavedPercent"], 43.75)
        native = next(r for r in data["pixelModel"]
                      if r["display"] == "1920x1080" and r["step"] == 0)
        self.assertEqual(native["worldPixels"], 1920 * 1080)
        self.assertEqual(data["simulations"]["heavy"]["finalScale"], 0.75)
        self.assertEqual(data["simulations"]["heavy"]["reversals"], 0)
        self.assertEqual(data["simulations"]["hitch"]["changeCount"], 0)
        self.assertLess(data["decisionCostNsPerOp"], 1000)
        self.assertIn("notMeasured", data["method"])


if __name__ == "__main__":
    unittest.main()
