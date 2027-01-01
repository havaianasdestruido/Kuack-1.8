"""Tests for the "Global Lighting" video toggle.

The toggle removes the global lightmap for performance: the lightmap update is
skipped, the lightmap texture is baked fullbright, and the lightmap texture
unit is no longer enabled so world shaders stop fetching it. All checks are
source-level so they run without a JDK.
"""
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]
GAME_SETTINGS = ROOT / "sources/main/java/net/minecraft/client/settings/GameSettings.java"
ENTITY_RENDERER = ROOT / "sources/main/java/net/minecraft/client/renderer/EntityRenderer.java"
VIDEO_GUI = ROOT / "sources/main/java/net/minecraft/client/gui/GuiVideoSettings.java"
EN_US = ROOT / "sources/resources/assets/minecraft/lang/en_US.lang"
PT_BR = ROOT / "sources/setup/workspace_template/javascript/lang/pt_BR.lang"

OPTION_KEY = "options.globalLighting"


def read(path):
    return Path(path).read_text(encoding="utf-8")


def parse_lang(path):
    entries = {}
    for line in read(path).splitlines():
        if line and not line.startswith("#") and "=" in line:
            key, _, value = line.partition("=")
            entries[key] = value
    return entries


class GlobalLightingOptionTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.settings = read(GAME_SETTINGS)
        cls.video = read(VIDEO_GUI)
        cls.en_us = parse_lang(EN_US)
        cls.pt_br = parse_lang(PT_BR)

    def test_option_is_a_boolean_toggle_labelled_by_a_lang_key(self):
        self.assertIn(
            'GLOBAL_LIGHTING("%s", false, true)' % OPTION_KEY, self.settings)

    def test_defaults_to_on_so_lighting_is_unchanged_for_existing_players(self):
        self.assertRegex(self.settings,
                         r"public boolean globalLighting\s*=\s*true;")

    def test_clicking_the_option_flips_the_field_and_notifies_the_renderer(self):
        self.assertRegex(
            self.settings,
            r"if \(parOptions == GameSettings\.Options\.GLOBAL_LIGHTING\) \{\s*"
            r"this\.globalLighting = !this\.globalLighting;\s*"
            r"if \(this\.mc\.entityRenderer != null\) \{\s*"
            r"this\.mc\.entityRenderer\.onGlobalLightingChanged\(\);\s*"
            r"\}\s*\}")

    def test_button_label_reads_the_field(self):
        self.assertRegex(
            self.settings,
            r"case GLOBAL_LIGHTING:\s*return this\.globalLighting;")

    def test_option_round_trips_through_saved_options(self):
        self.assertIn('printwriter.println("globalLighting:" + this.globalLighting);',
                      self.settings)
        self.assertRegex(
            self.settings,
            r'if \(astring\[0\]\.equals\("globalLighting"\)\) \{\s*'
            r'this\.globalLighting = astring\[1\]\.equals\("true"\);\s*\}')

    def test_option_is_on_the_video_settings_screen(self):
        arr = re.search(
            r"private static final GameSettings\.Options\[\] videoOptions\s*=\s*"
            r"new GameSettings\.Options\[\]\s*\{(.*?)\};",
            self.video, re.DOTALL)
        self.assertIsNotNone(arr, "GuiVideoSettings.videoOptions not found")
        entries = re.findall(r"GameSettings\.Options\.([A-Z_0-9]+)", arr.group(1))
        self.assertIn("GLOBAL_LIGHTING", entries)
        self.assertEqual(len(entries), len(set(entries)),
                         "the same option is listed twice on the video screen")

    def test_option_ordinal_stays_below_the_button_id_limit(self):
        # Option ordinals double as GUI button ids, which must stay below 100.
        enum_body = re.search(
            r"public static enum Options \{(.*?)\n\n",
            self.settings, re.DOTALL).group(1)
        self.assertLess(len(re.findall(r'([A-Z0-9_]+)\("', enum_body)), 100)

    def test_english_label_exists(self):
        self.assertIn("eaglercraft.options.globalLighting", self.en_us)
        self.assertTrue(self.en_us["eaglercraft.options.globalLighting"].strip())

    def test_portuguese_label_exists(self):
        # Locale.loadLocaleData also registers the stripped key, so the
        # eaglercraft.-prefixed entry is enough for "options.globalLighting".
        self.assertIn("eaglercraft.options.globalLighting", self.pt_br)
        self.assertTrue(self.pt_br["eaglercraft.options.globalLighting"].strip())


class GlobalLightingRendererTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.renderer = read(ENTITY_RENDERER)

    def test_lightmap_enable_is_gated_by_the_setting(self):
        start = self.renderer.index("public void enableLightmap() {")
        end = self.renderer.index("public static void disableLightmapStatic()", start)
        method = self.renderer[start:end]
        self.assertIn("if (!this.mc.gameSettings.globalLighting || BareMetal.isFlatLightingEnabled(this.mc.gameSettings))", method)
        self.assertLess(method.index("if (!this.mc.gameSettings.globalLighting || BareMetal.isFlatLightingEnabled(this.mc.gameSettings))"),
                        method.index("GlStateManager.enableTexture2D()"),
                        "the gate must come before the texture unit is enabled")

    def test_static_lightmap_enable_is_gated_by_the_setting(self):
        start = self.renderer.index("public static void enableLightmapStatic() {")
        end = self.renderer.index("/**", start)
        method = self.renderer[start:end]
        self.assertIn("!minecraft.gameSettings.globalLighting", method)
        self.assertLess(method.index("!minecraft.gameSettings.globalLighting"),
                        method.index("GlStateManager.enableTexture2D()"),
                        "the gate must come before the texture unit is enabled")

    def test_lightmap_update_is_skipped_while_lighting_is_removed(self):
        start = self.renderer.index("private void updateLightmap(float partialTicks) {")
        end = self.renderer.index("private float getNightVisionBrightness", start)
        method = self.renderer[start:end]
        self.assertIn("if (!this.mc.gameSettings.globalLighting || BareMetal.isFlatLightingEnabled(this.mc.gameSettings))", method)
        self.assertLess(
            method.index("if (!this.mc.gameSettings.globalLighting || BareMetal.isFlatLightingEnabled(this.mc.gameSettings))"),
            method.index("if (this.lightmapUpdateNeeded)"),
            "the gate must come before the per-frame update")
        # While gated off, the pending update flag is cleared and the fullbright
        # bake is requested so nothing recomputes or re-uploads the lightmap.
        gated = method[:method.index("if (this.lightmapUpdateNeeded)")]
        self.assertIn("this.lightmapUpdateNeeded = false;", gated)
        self.assertIn("this.bakeFullbrightLightmap();", gated)

    def test_toggling_bakes_a_fullbright_lightmap_and_disables_the_unit(self):
        start = self.renderer.index("public void onGlobalLightingChanged() {")
        end = self.renderer.index("private void bakeFullbrightLightmap()", start)
        method = self.renderer[start:end]
        # Turning lighting off bakes fullbright and disables the texture unit;
        # turning it back on forces a normal recompute on the next frame.
        self.assertIn("this.bakeFullbrightLightmap();", method)
        self.assertIn("this.disableLightmap();", method)
        self.assertIn("this.lightmapUpdateNeeded = true;", method)

    def test_fullbright_bake_fills_the_lightmap_white_and_uploads_it(self):
        start = self.renderer.index("private void bakeFullbrightLightmap() {")
        end = self.renderer.index("private void updateLightmap(", start)
        method = self.renderer[start:end]
        self.assertIn("Arrays.fill(this.lightmapColors, -1);", method)
        self.assertIn("this.lightmapTexture.updateDynamicTexture();", method)
        # The bake is done once until the setting changes again.
        self.assertIn("if (this.globalLightmapBaked)", method)


if __name__ == "__main__":
    unittest.main()
