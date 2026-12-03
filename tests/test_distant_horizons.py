"""Source-level regression checks for the browser-native distant terrain feature."""
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def read(*parts):
    with open(os.path.join(ROOT, *parts), "r", encoding="utf-8") as source:
        return source.read()


class DistantHorizonsIntegrationTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.settings = read("sources", "main", "java", "net", "lax1dude",
                            "eaglercraft", "v1_8", "DistantHorizonsSettings.java")
        cls.game_settings = read("sources", "main", "java", "net", "minecraft",
                                 "client", "settings", "GameSettings.java")
        cls.renderer = read("sources", "main", "java", "net", "minecraft",
                            "client", "renderer", "RenderGlobal.java")
        cls.scheduler = read("sources", "main", "java", "net", "lax1dude",
                             "eaglercraft", "v1_8", "minecraft", "ChunkUpdateManager.java")
        cls.entity_renderer = read("sources", "main", "java", "net", "minecraft",
                                   "client", "renderer", "EntityRenderer.java")
        cls.gui = read("sources", "main", "java", "net", "minecraft", "client",
                       "gui", "GuiDistantHorizons.java")
        cls.video_gui = read("sources", "main", "java", "net", "minecraft", "client",
                             "gui", "GuiVideoSettings.java")

    def test_settings_profiles_have_bounded_matching_tables(self):
        self.assertIn("PRESET_COUNT = 6", self.settings)
        distance_match = re.search(r"EXTRA_DISTANCES\s*=\s*\{([^}]+)\}", self.settings)
        budget_match = re.search(r"BUILD_BUDGETS\s*=\s*\{([^}]+)\}", self.settings)
        self.assertIsNotNone(distance_match)
        self.assertIsNotNone(budget_match)
        self.assertEqual(len(distance_match.group(1).split(",")), 6)
        self.assertEqual(len(budget_match.group(1).split(",")), 6)
        self.assertIn("Math.min(16", self.settings)

    def test_settings_are_persisted_and_legacy_saves_default_to_disabled(self):
        self.assertIn("distantHorizonsEnabled = false", self.game_settings)
        for key in ("distantHorizonsEnabled", "distantHorizonsDistance",
                    "distantHorizonsPreset", "distantHorizonsBuildBudget",
                    "distantHorizonsMultiplayer"):
            self.assertIn('astring[0].equals("%s")' % key, self.game_settings)
            self.assertIn('printwriter.println("%s:"' % key, self.game_settings)

    def test_extended_distance_allocates_and_culls_within_the_same_range(self):
        self.assertIn("getEffectiveViewDistanceChunks()", self.renderer)
        self.assertIn("new ViewFrustum(this.theWorld, this.viewDistanceChunks", self.renderer)
        self.assertIn("j = -this.viewDistanceChunks", self.renderer)
        self.assertIn("> this.viewDistanceChunks * 16", self.renderer)
        self.assertIn("distantHorizonsMultiplayer", self.renderer)
        self.assertIn("getViewDistanceChunks()", self.entity_renderer)

    def test_far_chunk_rebuilds_are_budgeted_and_remain_queued(self):
        self.assertIn("distantBuildBudget", self.scheduler)
        self.assertIn("distantUpdatesThisFrame >= distantBuildBudget", self.scheduler)
        self.assertIn("deferred.add(task)", self.scheduler)

    def test_video_menu_links_to_category_and_preset_screens(self):
        self.assertIn("new GuiDistantHorizons(this, this.guiGameSettings)", self.video_gui)
        for category in ("general", "graphics", "quality", "advanced", "multiplayer"):
            self.assertIn('"%s"' % category, self.gui)
        for preset in ("off", "fast", "balanced", "quality", "extreme", "custom"):
            self.assertIn('"%s"' % preset, self.settings)


if __name__ == "__main__":
    unittest.main()
