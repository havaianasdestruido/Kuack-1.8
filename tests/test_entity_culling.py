"""Correctness and render-scope checks for native Entity Culling."""

import os
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "sources" / "main" / "java"
EC_PACKAGE = MAIN / "net" / "lax1dude" / "eaglercraft" / "v1_8" / "entityculling"
ECJ = ROOT / "buildtools" / "deps" / "eclipse-formatter.jar"
FIXTURE = ROOT / "tests" / "fixtures" / "entityculling" / "EntityCullingFixture.java"


def read(relative):
    return (ROOT / relative).read_text(encoding="utf-8")


class EntityCullingWiringTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.render_global = read("sources/main/java/net/minecraft/client/renderer/RenderGlobal.java")
        cls.render_manager = read("sources/main/java/net/minecraft/client/renderer/entity/RenderManager.java")
        cls.settings = read("sources/main/java/net/minecraft/client/settings/GameSettings.java")
        cls.video = read("sources/main/java/net/minecraft/client/gui/GuiVideoSettings.java")
        cls.debug = read("sources/main/java/net/minecraft/client/gui/GuiOverlayDebug.java")

    def test_main_world_loop_culls_entities_and_tile_entities(self):
        start = self.render_global.index("public void renderEntities(")
        end = self.render_global.index("public static interface EntityChunkCullAdapter", start)
        method = self.render_global[start:end]
        self.assertIn("entityCulling.beginFrame", method)
        self.assertIn("entityCulling.shouldCullEntity", method)
        self.assertIn("entityCulling.shouldCullTileEntity", method)
        self.assertIn("renderEntityName", method)

    def test_dynamic_lights_are_reported_before_occlusion_rejection(self):
        start = self.render_global.index("public void renderEntities(")
        end = self.render_global.index("public static interface EntityChunkCullAdapter", start)
        method = self.render_global[start:end]
        self.assertLess(method.index("entity2.renderDynamicLightsEagler"),
                        method.index("entityCulling.shouldCullEntity"))

    def test_gui_and_nested_entity_dispatch_are_not_culled(self):
        start = self.render_manager.index("public boolean doRenderEntity(")
        end = self.render_manager.index("private void renderDebugBoundingBox", start)
        method = self.render_manager[start:end]
        self.assertNotIn("entityCulling", method)
        self.assertNotIn("shouldCull", method)

    def test_shadow_and_paraboloid_passes_keep_their_existing_behavior(self):
        start = self.render_global.index("public void renderShadowLODEntities(")
        middle = self.render_global.index("public void renderParaboloidTileEntities(", start)
        end = self.render_global.index("public String getDebugInfoRenders", middle)
        self.assertNotIn("entityCulling", self.render_global[start:end])

    def test_damaged_block_special_render_is_not_silently_removed(self):
        start = self.render_global.index("this.preRenderDamagedBlocks();")
        end = self.render_global.index("this.postRenderDamagedBlocks();", start)
        damaged = self.render_global[start:end]
        self.assertIn("renderTileEntity", damaged)
        self.assertNotIn("shouldCullTileEntity", damaged)

    def test_settings_persist_and_video_entry_opens_native_screen(self):
        self.assertIn("public final EntityCullingConfig entityCullingConfig", self.settings)
        self.assertIn("entityCullingConfig.readOption", self.settings)
        self.assertIn("entityCullingConfig.writeOptions", self.settings)
        self.assertIn("parGuiButton.id == 204", self.video)
        self.assertIn("new GuiEntityCulling(this)", self.video)

    def test_f3_overlay_has_culling_diagnostics(self):
        self.assertIn("getEntityCullingDebugInfo", self.debug)

    def test_provider_never_loads_a_chunk(self):
        provider = (EC_PACKAGE / "WorldVoxelProvider.java").read_text(encoding="utf-8")
        self.assertLess(provider.index("chunkExists"), provider.index("getChunkFromChunkCoords"))
        self.assertNotIn("world.getBlockState", provider)
        self.assertNotIn("provideChunk", provider)

    def test_core_is_bounded_and_threadless(self):
        core = (EC_PACKAGE / "OcclusionCulling.java").read_text(encoding="utf-8")
        engine = (EC_PACKAGE / "EntityCullingEngine.java").read_text(encoding="utf-8")
        self.assertNotIn("new Thread", core)
        self.assertNotIn("BitSet", core)
        self.assertIn("MAX_TARGET_VOXELS", core)
        self.assertIn("MAX_CELL_VISITS", core)
        self.assertIn("MAX_QUERIES_PER_FRAME", engine)

    def test_entity_culling_strings_exist_in_every_locale(self):
        en = read("sources/resources/assets/minecraft/lang/en_US.lang")
        english = {line.partition("=")[0]: line.partition("=")[2]
                   for line in en.splitlines()
                   if line.startswith("entityculling.") and "=" in line}
        lang_dir = ROOT / "sources/setup/workspace_template/javascript/lang"
        locales = sorted(lang_dir.glob("*.lang"))
        self.assertEqual(74, len(locales))
        for path in locales:
            with self.subTest(locale=path.name):
                content = path.read_text(encoding="utf-8")
                entries = {line.partition("=")[0]: line.partition("=")[2]
                           for line in content.splitlines()
                           if line.startswith("entityculling.") and "=" in line}
                self.assertEqual(set(english), set(entries))
                self.assertTrue(all(value.strip() for value in entries.values()))

        pt = read("sources/setup/workspace_template/javascript/lang/pt_BR.lang")
        self.assertIn("entityculling.gui.title=Oclusão de Entidades", pt)
        self.assertIn("entityculling.debug.stats=%s ocultos, %s testados, %s adiados, %s ms de orçamento", pt)

    def test_entity_culling_translation_generator_is_current(self):
        result = subprocess.run(
            ["python3", "scripts/entityculling/gen_translations.py", "--check"],
            cwd=ROOT, capture_output=True, text=True, timeout=30,
        )
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)


class EntityCullingJavaFixtureTest(unittest.TestCase):
    def setUp(self):
        java_home = os.environ.get("JAVA_HOME")
        self.java = str(Path(java_home) / "bin" / "java") if java_home else shutil.which("java")
        if not self.java or not Path(self.java).is_file() or not ECJ.is_file():
            self.skipTest("Java runtime or ECJ (eclipse-formatter.jar) not available")

    def test_production_core_fixture(self):
        files = [
            EC_PACKAGE / "OcclusionCulling.java",
            EC_PACKAGE / "EntityCullingEngine.java",
            EC_PACKAGE / "EntityCullingConfig.java",
            FIXTURE,
        ]
        with tempfile.TemporaryDirectory(prefix="kuack-entity-culling-") as tmp:
            out = Path(tmp) / "classes"
            out.mkdir()
            command = [
                self.java, "-Xmx1g", "-cp", str(ECJ),
                "org.eclipse.jdt.internal.compiler.batch.Main",
                "-8", "-proc:none", "-encoding", "UTF-8", "-nowarn",
                "-d", str(out),
            ] + [str(path) for path in files]
            compiled = subprocess.run(command, capture_output=True, text=True, timeout=120)
            self.assertEqual(0, compiled.returncode, compiled.stdout + "\n" + compiled.stderr)
            ran = subprocess.run(
                [self.java, "-cp", str(out), "tests.entityculling.EntityCullingFixture"],
                capture_output=True, text=True, timeout=60,
            )
            self.assertEqual(0, ran.returncode, ran.stdout + "\n" + ran.stderr)
            self.assertIn("ENTITY_CULLING_OK", ran.stdout)


if __name__ == "__main__":
    unittest.main()
