"""Tests for the in-game profiler overlay (profiler level 2).

Structural checks (default OFF, ?profiler=2 wiring, draw-call hooks in both
PlatformOpenGL variants, HUD draw hook, no Bare Metal coupling) run without
a JDK, following test_bare_metal_toggle.py. When a JDK is available, the
pure statistics kernel is also compiled and its self-verification
(perfbench.ProfilerOverlayBench verify: ring wrap, nearest-rank percentiles
matching perfbench/js/frametime_collector.js, bucket mapping, snapshot JSON)
is executed for real.
"""
import json
import os
import re
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
V1_8 = ROOT / "sources/main/java/net/lax1dude/eaglercraft/v1_8"
FRAME_DEBUG = V1_8 / "FramePerformanceDebug.java"
OVERLAY = V1_8 / "ProfilerOverlay.java"
FRAME_STATS = V1_8 / "FrameStats.java"
GUI_INGAME = ROOT / "sources/main/java/net/minecraft/client/gui/GuiIngame.java"
TEAVM_RUNTIME = ROOT / "sources/teavm/java/net/lax1dude/eaglercraft/v1_8/internal/PlatformRuntime.java"
LWJGL_RUNTIME = ROOT / "sources/lwjgl/java/net/lax1dude/eaglercraft/v1_8/internal/PlatformRuntime.java"
TEAVM_GL = ROOT / "sources/teavm/java/net/lax1dude/eaglercraft/v1_8/internal/PlatformOpenGL.java"
LWJGL_GL = ROOT / "sources/lwjgl/java/net/lax1dude/eaglercraft/v1_8/internal/PlatformOpenGL.java"
BENCH_JSON = ROOT / "docs/perf/profiler-overlay-bench.json"
BENCH_PNG = ROOT / "docs/perf/profiler-overlay-bench.png"


def read(path):
    return path.read_text(encoding="utf-8")


class ProfilerOverlayWiringTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.frame_debug = read(FRAME_DEBUG)
        cls.overlay = read(OVERLAY)
        cls.frame_stats = read(FRAME_STATS)
        cls.gui = read(GUI_INGAME)
        cls.teavm_runtime = read(TEAVM_RUNTIME)
        cls.lwjgl_runtime = read(LWJGL_RUNTIME)

    def test_level2_query_and_console_api(self):
        # ?profiler=2 (and legacy perfDebug=2) selects the overlay level;
        # =1/true keeps the old console-only behaviour.
        self.assertIn("(?:perfDebug|profiler)=(1|2|true)", self.teavm_runtime)
        for fn in ("enable:", "disable:", "setLevel:", "getLevel:", "overlay:", "snapshot:"):
            self.assertIn(fn, self.teavm_runtime)
        self.assertIn("getFramePerformanceDebugLevel", self.teavm_runtime)
        self.assertIn("publishFramePerformanceSnapshot", self.teavm_runtime)

    def test_platform_api_parity(self):
        # Every platform variant must expose the same profiler API or the
        # common FramePerformanceDebug will not compile against it.
        for src in (self.teavm_runtime, self.lwjgl_runtime):
            self.assertIn("getFramePerformanceDebugLevel", src)
            self.assertIn("publishFramePerformanceSnapshot", src)
            self.assertIn("isFramePerformanceDebugEnabled", src)

    def test_default_off_and_not_behind_bare_metal(self):
        # No Bare Metal coupling: the overlay is a diagnostic tool toggle.
        self.assertNotIn("BareMetal", self.overlay)
        self.assertNotIn("BareMetal", self.frame_debug)
        # Desktop/LWJGL stays disabled, as before.
        self.assertRegex(
            self.lwjgl_runtime,
            r"getFramePerformanceDebugLevel\(\) \{\s*return 0;",
        )

    def test_off_path_is_one_branch_per_section(self):
        self.assertIn("if (!ENABLED) return;", self.frame_debug)
        # Overlay feed only runs at level >= 2.
        self.assertIn("if (LEVEL >= 2) ProfilerOverlay.onSection(name, elapsed);",
                      self.frame_debug)
        # HUD draw hook is a single visibility check when off.
        self.assertIn("if (ProfilerOverlay.isVisible())", self.gui)
        self.assertIn("renderGameOverlayCrosshairs", self.gui)

    def test_draw_call_hooks_in_both_gl_layers(self):
        for path in (TEAVM_GL, LWJGL_GL):
            src = read(path)
            for hook in ("onDrawArrays(count)", "onDrawArraysInstanced(count, instanced)",
                         "onDrawElements(count)", "onDrawElementsInstanced(count, instanced)"):
                self.assertIn(
                    "if (ProfilerOverlay.countingDraws) ProfilerOverlay." + hook, src,
                    "%s missing %s" % (path.name, hook),
                )

    def test_kernel_mirrors_js_collector_semantics(self):
        # Nearest-rank percentile, same definition as frametime_collector.js.
        self.assertIn("Math.ceil(q * (double) count) - 1", self.frame_stats)
        collector = read(ROOT / "perfbench/js/frametime_collector.js")
        self.assertIn("Math.ceil(q * sorted.length) - 1", collector)
        # Preallocated rings: 600 frame samples, 240 per bucket, 30-frame refresh.
        self.assertIn("FRAME_RING_CAPACITY = 600", self.overlay)
        self.assertIn("BUCKET_RING_CAPACITY = 240", self.overlay)
        self.assertIn("REFRESH_EVERY_FRAMES = 30", self.overlay)

    def test_bucket_sections_exist_in_client(self):
        # Every bucketed literal must be a real section wired in the client,
        # otherwise the panel would silently show zeros.
        client = ""
        for path in (ROOT / "sources/main/java").rglob("*.java"):
            client += read(path)
        for name in ("frame.simulation_ticks", "world.chunk_mesh_rebuild_and_upload",
                     "world.opaque_and_cutout_block_layers", "world.translucent_block_layer",
                     "world.entity_and_tile_entity_rendering", "render.entity_renderer_and_hud"):
            self.assertIn('beginSection("%s")' % name, client, name)
        self.assertIn('endStartSection("gui")', client)

    def test_snapshot_shape_for_ab_harness(self):
        self.assertIn(r'\"results\":[{\"label\":\"frame-interval\"', self.overlay)
        self.assertIn(r'\"drawCalls\"', self.overlay)
        self.assertIn(r'\"topSections\"', self.overlay)

    def test_bench_evidence_present(self):
        data = json.loads(read(BENCH_JSON))
        labels = [r["label"] for r in data["results"]]
        self.assertTrue(any("OFF" in label for label in labels))
        self.assertTrue(any("level 2" in label for label in labels))
        self.assertTrue(all(r["nsPerOp"] > 0 for r in data["results"]))
        self.assertTrue(BENCH_PNG.exists() and BENCH_PNG.stat().st_size > 1000)


def find_jdk_tool(name):
    java_home = os.environ.get("JAVA_HOME")
    candidates = []
    if java_home:
        candidates.append(Path(java_home) / "bin" / name)
    candidates.append(ROOT.parent / "jdk" / "bin" / name)
    found = shutil.which(name)
    if found:
        candidates.append(Path(found))
    for candidate in candidates:
        if candidate.exists():
            return str(candidate)
    return None


class ProfilerOverlayKernelTests(unittest.TestCase):
    def test_kernel_verify_on_jvm(self):
        javac = find_jdk_tool("javac")
        java = find_jdk_tool("java")
        if not javac or not java:
            self.skipTest("no JDK available")
        sources = [
            V1_8 / "internal/EnumPlatformType.java",
            ROOT / "perfbench/stubs/net/lax1dude/eaglercraft/v1_8/internal/PlatformRuntime.java",
            FRAME_STATS,
            OVERLAY,
            FRAME_DEBUG,
            ROOT / "perfbench/src/perfbench/ProfilerOverlayBench.java",
        ]
        with tempfile.TemporaryDirectory() as tmp:
            compile_run = subprocess.run(
                [javac, "-source", "8", "-target", "8", "-nowarn", "-d", tmp]
                + [str(s) for s in sources],
                capture_output=True, text=True, timeout=300,
            )
            self.assertEqual(compile_run.returncode, 0, compile_run.stderr)
            verify_run = subprocess.run(
                [java, "-cp", tmp, "perfbench.ProfilerOverlayBench", "verify"],
                capture_output=True, text=True, timeout=300,
            )
            self.assertEqual(verify_run.returncode, 0,
                             verify_run.stdout + verify_run.stderr)
            self.assertIn("ALL CHECKS PASSED", verify_run.stdout)


if __name__ == "__main__":
    unittest.main()
