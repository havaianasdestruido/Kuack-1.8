"""Tests for the "Bare Metal" extreme-optimisation master toggle.

Bare Metal is a master toggle (default OFF) plus sub-toggles (default OFF)
that only take effect while the master is ON. Consumers gate through the
allocation-free helpers in BareMetal.java instead of reading the sub-fields
directly. All checks are source-level so they run without a JDK, following
test_global_lighting_toggle.py and test_performance_presets.py.
"""
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]
GAME_SETTINGS = ROOT / "sources/main/java/net/minecraft/client/settings/GameSettings.java"
BARE_METAL = ROOT / "sources/main/java/net/lax1dude/eaglercraft/v1_8/BareMetal.java"
PRESETS = ROOT / "sources/main/java/net/lax1dude/eaglercraft/v1_8/PerformancePresets.java"
PRESETS_GUI = ROOT / "sources/main/java/net/minecraft/client/gui/GuiPerformancePresets.java"
EN_US = ROOT / "sources/resources/assets/minecraft/lang/en_US.lang"
PT_BR = ROOT / "sources/setup/workspace_template/javascript/lang/pt_BR.lang"

# (field, enum entry, lang key, BareMetal helper)
TOGGLES = [
    ("bareMetal", "BARE_METAL", "options.bareMetal", "isEnabled"),
    ("bareMetalFlatLighting", "BARE_METAL_FLAT_LIGHTING",
     "options.bareMetal.flatLighting", "isFlatLightingEnabled"),
    ("bareMetalAggressiveCulling", "BARE_METAL_AGGRESSIVE_CULLING",
     "options.bareMetal.aggressiveCulling", "isAggressiveCullingEnabled"),
    ("bareMetalDynamicResolution", "BARE_METAL_DYNAMIC_RESOLUTION",
     "options.bareMetal.dynamicResolution", "isDynamicResolutionEnabled"),
    ("bareMetalCheapSky", "BARE_METAL_CHEAP_SKY",
     "options.bareMetal.cheapSky", "isCheapSkyEnabled"),
    ("bareMetalReducedFarTick", "BARE_METAL_REDUCED_FAR_TICK",
     "options.bareMetal.reducedFarTick", "isReducedFarTickEnabled"),
    ("bareMetalBudgetedMeshing", "BARE_METAL_BUDGETED_MESHING",
     "options.bareMetal.budgetedMeshing", "isBudgetedMeshingEnabled"),
    ("bareMetalParticleCap", "BARE_METAL_PARTICLE_CAP",
     "options.bareMetal.particleCap", "isParticleCapEnabled"),
]
EXTRA_LANG_KEYS = ["options.bareMetal.title", "options.bareMetal.note"]


def read(path):
    return Path(path).read_text(encoding="utf-8")


def parse_lang(path):
    entries = {}
    for line in read(path).splitlines():
        if line and not line.startswith("#") and "=" in line:
            key, _, value = line.partition("=")
            entries[key] = value
    return entries


class BareMetalOptionTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.settings = read(GAME_SETTINGS)
        cls.en_us = parse_lang(EN_US)
        cls.pt_br = parse_lang(PT_BR)

    def test_every_toggle_defaults_to_off(self):
        for field, _, _, _ in TOGGLES:
            self.assertRegex(self.settings,
                             r"public boolean %s\s*=\s*false;" % field, field)

    def test_every_toggle_is_a_boolean_option_labelled_by_a_lang_key(self):
        for _, enum, key, _ in TOGGLES:
            self.assertIn('%s("%s", false, true)' % (enum, key), self.settings)

    def test_clicking_an_option_flips_its_field(self):
        for field, enum, _, _ in TOGGLES:
            self.assertRegex(
                self.settings,
                r"if \(parOptions == GameSettings\.Options\.%s\) \{\s*"
                r"this\.%s = !this\.%s;" % (enum, field, field), enum)

    def test_master_and_flat_lighting_notify_the_renderer(self):
        # Flat lighting reuses the global-lighting lightmap path, so both
        # toggles must refresh a baked fullbright lightmap.
        for enum in ("BARE_METAL", "BARE_METAL_FLAT_LIGHTING"):
            block = re.search(
                r"if \(parOptions == GameSettings\.Options\.%s\) \{(.*?)\n\t\t\}" % enum,
                self.settings, re.DOTALL)
            self.assertIsNotNone(block, enum)
            self.assertIn("this.mc.entityRenderer.onGlobalLightingChanged();",
                          block.group(1), enum)

    def test_button_labels_read_the_fields(self):
        for field, enum, _, _ in TOGGLES:
            self.assertRegex(self.settings,
                             r"case %s:\s*return this\.%s;" % (enum, field), enum)

    def test_every_toggle_round_trips_through_saved_options(self):
        for field, _, _, _ in TOGGLES:
            self.assertIn('printwriter.println("%s:" + this.%s);' % (field, field),
                          self.settings, field)
            self.assertRegex(
                self.settings,
                r'if \(astring\[0\]\.equals\("%s"\)\) \{\s*'
                r'this\.%s = astring\[1\]\.equals\("true"\);\s*\}' % (field, field),
                field)

    def test_option_ordinals_stay_below_the_button_id_limit_and_unique(self):
        # Option ordinals double as GUI button ids, which must stay below 100.
        enum_body = re.search(
            r"public static enum Options \{(.*?)\n\n",
            self.settings, re.DOTALL).group(1)
        entries = re.findall(r'([A-Z0-9_]+)\("', enum_body)
        self.assertLess(len(entries), 100)
        self.assertEqual(len(entries), len(set(entries)))

    def test_performance_presets_do_not_touch_bare_metal(self):
        # Bare Metal is an orthogonal overlay: applying a preset must not
        # silently enable or disable it.
        self.assertNotIn("bareMetal", read(PRESETS))

    def test_english_and_portuguese_labels_exist(self):
        for key in [k for _, _, k, _ in TOGGLES] + EXTRA_LANG_KEYS:
            self.assertIn(key, self.en_us, "en_US missing " + key)
            self.assertTrue(self.en_us[key].strip(), "en_US blank " + key)
            self.assertIn(key, self.pt_br, "pt_BR missing " + key)
            self.assertTrue(self.pt_br[key].strip(), "pt_BR blank " + key)


class BareMetalHelperTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.helper = read(BARE_METAL)

    def test_sub_toggles_only_take_effect_with_the_master_on(self):
        for field, _, _, method in TOGGLES[1:]:
            self.assertRegex(
                self.helper,
                r"public static boolean %s\(GameSettings settings\) \{\s*"
                r"return settings != null && settings\.bareMetal && settings\.%s;\s*\}"
                % (method, field), method)

    def test_master_check_is_null_safe(self):
        self.assertRegex(
            self.helper,
            r"public static boolean isEnabled\(GameSettings settings\) \{\s*"
            r"return settings != null && settings\.bareMetal;\s*\}")

    def test_helper_is_allocation_free_and_teavm_compatible(self):
        self.assertNotIn("new ", self.helper)
        self.assertNotIn("java.lang.Thread", self.helper)
        self.assertNotIn("new Thread", self.helper)
        self.assertNotIn("java.util.concurrent", self.helper)
        self.assertNotIn("java.nio.file", self.helper)

    def test_budget_constants_and_limit_helpers(self):
        self.assertIn("public static final int PARTICLE_CAP_MAX = 250;", self.helper)
        self.assertIn("public static final int MAX_CHUNK_UPDATES_PER_FRAME = 1;",
                      self.helper)
        self.assertIn("public static final int FAR_TICK_INTERVAL = 4;", self.helper)
        self.assertIn("public static int particleLimit(GameSettings settings, int presetLimit)",
                      self.helper)
        self.assertIn("public static int chunkUpdateLimit(GameSettings settings, int presetLimit)",
                      self.helper)
        # Limits only tighten, never loosen the preset's own cap.
        self.assertIn("presetLimit > PARTICLE_CAP_MAX", self.helper)
        self.assertIn("presetLimit > MAX_CHUNK_UPDATES_PER_FRAME", self.helper)


class BareMetalGuiTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.gui = read(PRESETS_GUI)

    def test_bare_metal_entry_button_on_the_presets_screen(self):
        self.assertIn("BARE_METAL_BUTTON_ID", self.gui)
        self.assertIn("getKeyBinding(GameSettings.Options.BARE_METAL)", self.gui)

    def test_toggle_page_lists_master_and_every_sub_toggle(self):
        for _, enum, _, _ in TOGGLES:
            self.assertIn("GameSettings.Options." + enum, self.gui, enum)
        self.assertIn("options.bareMetal.title", self.gui)
        self.assertIn("options.bareMetal.note", self.gui)

    def test_gui_toggles_go_through_set_option_value(self):
        # Flipping + persistence stay in GameSettings, not duplicated in GUI.
        self.assertIn(
            "this.guiGameSettings.setOptionValue(BARE_METAL_OPTIONS[toggleIndex], 1);",
            self.gui)

    def test_gui_is_teavm_compatible(self):
        self.assertNotIn("java.lang.Thread", self.gui)
        self.assertNotIn("new Thread", self.gui)
        self.assertNotIn("java.util.concurrent", self.gui)
        self.assertNotIn("java.nio.file", self.gui)


if __name__ == "__main__":
    unittest.main()
