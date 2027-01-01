"""Tests for Bare Metal aggressive culling (RenderGlobal wiring).

The toggle is default OFF and must leave every dispatch decision identical
to vanilla/Kuack; ON tightens chunk-section frustum tests (2-block inset),
caps entity and tile-entity dispatch at 32 blocks, and adds an exact
block-box frustum test for tile entities. Checks are source-level (no JDK
needed), following test_bare_metal_toggle.py and test_entity_culling.py;
the behavioural differential lives in
perfbench/js/bench_aggressive_culling.js (OFF-identical over the synthetic
scene + 100k randomised cases, ON subset of OFF).
"""
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RENDER_GLOBAL = ROOT / "sources/main/java/net/minecraft/client/renderer/RenderGlobal.java"
ICAMERA = ROOT / "sources/main/java/net/minecraft/client/renderer/culling/ICamera.java"
FRUSTUM = ROOT / "sources/main/java/net/minecraft/client/renderer/culling/Frustum.java"
BENCH = ROOT / "perfbench/js/bench_aggressive_culling.js"
BENCH_JSON = ROOT / "docs/perf/aggressive-culling.json"


def read(path):
    return Path(path).read_text(encoding="utf-8")


def method_body(source, signature, next_signature):
    start = source.index(signature)
    end = source.index(next_signature, start)
    return source[start:end]


class AggressiveCullingWiringTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.rg = read(RENDER_GLOBAL)
        cls.render_entities = method_body(
            cls.rg, "public void renderEntities(",
            "public static interface EntityChunkCullAdapter")
        cls.setup_terrain = method_body(
            cls.rg, "public void setupTerrain(",
            "private boolean isPositionInRenderChunk(")

    def test_parameters_are_the_documented_ones(self):
        self.assertIn(
            "AGGRESSIVE_ENTITY_MAX_DISTANCE_SQ = 32.0D * 32.0D", self.rg)
        self.assertIn(
            "AGGRESSIVE_TILE_ENTITY_MAX_DISTANCE_SQ = 32.0D * 32.0D", self.rg)
        self.assertIn("AGGRESSIVE_CHUNK_FRUSTUM_INSET = 2.0D", self.rg)

    def test_toggle_is_read_once_per_call_through_bare_metal_gate(self):
        # Master+sub gating lives in BareMetal; consumers must not read the
        # raw sub-field (that would bypass the master toggle).
        self.assertNotIn("bareMetalAggressiveCulling", self.rg)
        self.assertEqual(
            self.rg.count("BareMetal.isAggressiveCullingEnabled(this.mc.gameSettings)"),
            2)  # renderEntities + setupTerrain

    def test_off_path_short_circuits_every_gate(self):
        # Entity gate: aggressiveCulling && ... (OFF never evaluates the cap).
        self.assertRegex(
            self.render_entities,
            r"boolean aggressiveCulled = aggressiveCulling\s*"
            r"&& this\.isAggressivelyCulledEntity\(entity2, renderViewEntity, d0, d1, d2\);")
        # Tile-entity gates: (!aggressiveCulling || !culled) && occlusion.
        self.assertEqual(
            self.render_entities.count(
                "(!aggressiveCulling\n\t\t\t\t\t\t\t\t|| !this.isAggressivelyCulledTileEntity"
                "(tileentity, camera, d0, d1, d2))")
            + self.render_entities.count(
                "(!aggressiveCulling\n\t\t\t\t\t\t\t|| !this.isAggressivelyCulledTileEntity"
                "(tileentity, camera, d0, d1, d2))"),
            2)
        # Chunk gate: OFF branch is the exact original frustum test.
        helper = method_body(self.rg, "private boolean isRenderChunkInFrustum(",
                             "private boolean isAggressivelyCulledEntity(")
        self.assertIn("if (!aggressiveCulling) {", helper)
        self.assertIn(
            "return camera.isBoundingBoxInFrustum(renderChunk.boundingBox);",
            helper)

    def test_entity_cap_exemptions_and_boundary(self):
        helper = method_body(self.rg, "private boolean isAggressivelyCulledEntity(",
                             "private boolean isAggressivelyCulledTileEntity(")
        for exempt in ("entity == renderViewEntity",
                       "entity instanceof EntityPlayer",
                       "entity.ignoreFrustumCheck",
                       "entity.riddenByEntity == this.mc.thePlayer"):
            self.assertIn(exempt, helper)
        self.assertIn(">= AGGRESSIVE_ENTITY_MAX_DISTANCE_SQ", helper)

    def test_entity_cap_runs_before_light_report_and_occlusion_query(self):
        body = self.render_entities
        self.assertLess(body.index("isAggressivelyCulledEntity"),
                        body.index("entity2.renderDynamicLightsEagler"))
        self.assertLess(body.index("isAggressivelyCulledEntity"),
                        body.index("entityCulling.shouldCullEntity"))
        # The wither-skull fallback must not resurrect a culled skull.
        self.assertIn("entity2 instanceof EntityWitherSkull && !aggressiveCulled",
                      body)

    def test_tile_entity_gate_exempts_beacon_and_tests_exact_block_box(self):
        helper = method_body(self.rg, "private boolean isAggressivelyCulledTileEntity(",
                             "private WorldClient theWorld;")
        self.assertIn("tileEntity instanceof TileEntityBeacon", helper)
        self.assertIn(">= AGGRESSIVE_TILE_ENTITY_MAX_DISTANCE_SQ", helper)
        self.assertIn("camera.isBoxInFrustum((double) pos.getX()", helper)
        # Block centre, matching TileEntity.getDistanceSq in the dispatcher.
        self.assertIn("(double) pos.getX() + 0.5D - camX", helper)

    def test_setup_terrain_uses_inset_test_at_both_frustum_sites(self):
        self.assertIn(
            "this.isRenderChunkInFrustum(camera, renderchunk1, aggressiveCulling)",
            self.setup_terrain)
        self.assertIn(
            "this.isRenderChunkInFrustum(camera, renderchunk2, aggressiveCulling)",
            self.setup_terrain)
        self.assertNotIn("isBoundingBoxInFrustum(renderchunk", self.setup_terrain)

    def test_toggling_invalidates_cached_render_infos(self):
        # setupTerrain caches renderInfos while the view is still; flipping
        # the toggle must force a rebuild.
        self.assertIn("if (aggressiveCulling != this.lastAggressiveCulling) {",
                      self.setup_terrain)
        self.assertIn("this.displayListEntitiesDirty = true;",
                      self.setup_terrain)

    def test_shadow_paraboloid_and_damaged_block_paths_untouched(self):
        shadow = method_body(self.rg, "public void renderShadowLODEntities(",
                             "public String getDebugInfoRenders")
        self.assertNotIn("aggressiveCulling", shadow)
        self.assertNotIn("AggressivelyCulled", shadow)
        damaged = method_body(self.rg, "this.preRenderDamagedBlocks();",
                              "this.postRenderDamagedBlocks();")
        self.assertNotIn("AggressivelyCulled", damaged)

    def test_icamera_box_method_is_declared_and_already_implemented(self):
        # Frustum is the only ICamera implementation and already had the
        # corner-based test; the interface declaration avoids allocating an
        # AxisAlignedBB (final fields) per inset test.
        self.assertIn(
            "boolean isBoxInFrustum(double minX, double minY, double minZ, "
            "double maxX, double maxY, double maxZ);", read(ICAMERA))
        self.assertIn("public boolean isBoxInFrustum(double parDouble1",
                      read(FRUSTUM))
        main = ROOT / "sources/main/java"
        impls = [p for p in main.rglob("*.java")
                 if "implements ICamera" in read(p)]
        self.assertEqual([p.name for p in impls], ["Frustum.java"])

    def test_bench_mirrors_production_parameters_and_evidence_exists(self):
        bench = read(BENCH)
        self.assertIn("AGGRESSIVE_ENTITY_MAX_DISTANCE_SQ = 32.0 * 32.0", bench)
        self.assertIn("AGGRESSIVE_TILE_ENTITY_MAX_DISTANCE_SQ = 32.0 * 32.0", bench)
        self.assertIn("AGGRESSIVE_CHUNK_FRUSTUM_INSET = 2.0", bench)
        self.assertTrue(BENCH_JSON.exists(),
                        "run: node perfbench/js/bench_aggressive_culling.js "
                        "--json docs/perf/aggressive-culling.json")


if __name__ == "__main__":
    unittest.main()
