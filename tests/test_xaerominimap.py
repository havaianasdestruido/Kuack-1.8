"""Xaero's Minimap port: translation, wiring and config tests.

The port adds a full config UI (main screen, Entity Radar / Waypoints / Chunk
Grid / Advanced submenus, waypoint editor and presets). Every label, value and
tooltip it draws comes from a language file, so a missing key shows up as a raw
key on screen - the same failure mode the gamepad, pt_BR and Distant Horizons
tests guard against.

English lives in sources/resources/assets/minecraft/lang/en_US.lang; the other
languages are served from sources/setup/workspace_template/javascript/lang/
(packed into minecraft_languages.zip). CI has no JDK, so this test reads the
.lang files and the Java sources as text.
"""
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

EN_US = os.path.join(ROOT, "sources", "resources", "assets", "minecraft",
                     "lang", "en_US.lang")
TEMPLATE_LANG_DIR = os.path.join(ROOT, "sources", "setup",
                                 "workspace_template", "javascript", "lang")
GUI_DIR = os.path.join(ROOT, "sources", "main", "java", "net", "minecraft",
                       "client", "gui")
PORT_DIR = os.path.join(ROOT, "sources", "main", "java", "net", "lax1dude",
                        "eaglercraft", "v1_8", "xaerominimap")

GUI_SCREENS = (
    "GuiXaeroMinimap.java",
    "GuiXaeroMinimapAdvanced.java",
    "GuiXaeroMinimapChunkGrid.java",
    "GuiXaeroMinimapEntityRadar.java",
    "GuiXaeroMinimapPresets.java",
    "GuiXaeroMinimapWaypointEditor.java",
    "GuiXaeroMinimapWaypointList.java",
    "GuiXaeroMinimapWaypoints.java",
)

# The six ready-made presets and the keys their buttons and tooltips need.
PRESET_NAMES = ("default", "minimal", "cave", "largeMap", "screenshot", "survival")

# Every key the minimap draws, outside the presets (which are checked above).
CORE_KEYS = (
    "xaerominimap.gui.title",
    "xaerominimap.gui.videoSettingsEntry",
    "xaerominimap.gui.advanced",
    "xaerominimap.gui.advancedTitle",
    "xaerominimap.gui.reset",
    "xaerominimap.gui.entityRadar",
    "xaerominimap.gui.entityRadarTitle",
    "xaerominimap.gui.waypoints",
    "xaerominimap.gui.waypointsTitle",
    "xaerominimap.gui.chunkGrid",
    "xaerominimap.gui.chunkGridTitle",
    "xaerominimap.gui.presets",
    "xaerominimap.gui.presetsTitle",
    "xaerominimap.gui.presetsHint",
    "xaerominimap.gui.createWaypoint",
    "xaerominimap.gui.createWaypointTitle",
    "xaerominimap.gui.editWaypoint",
    "xaerominimap.gui.editWaypointTitle",
    "xaerominimap.gui.saveWaypoint",
    "xaerominimap.gui.deleteWaypoint",
    "xaerominimap.gui.deleteAllWaypoints",
    "xaerominimap.gui.manageWaypoints",
    "xaerominimap.gui.waypointListTitle",
    "xaerominimap.gui.waypointCount",
    "xaerominimap.gui.noWaypoints",
    "xaerominimap.gui.waypointName",
    "xaerominimap.gui.waypointColor",
    "xaerominimap.gui.waypointType",
    "xaerominimap.gui.waypointPresets",
    "xaerominimap.option.enableMinimap",
    "xaerominimap.option.minimapPosition",
    "xaerominimap.option.minimapSize",
    "xaerominimap.option.minimapOpacity",
    "xaerominimap.option.minimapScale",
    "xaerominimap.option.minimapShape",
    "xaerominimap.option.rotateMinimap",
    "xaerominimap.option.keepNorthUp",
    "xaerominimap.option.coordinatesMode",
    "xaerominimap.option.customColors",
    "xaerominimap.option.enforceWeather",
    "xaerominimap.option.alwaysShowPlayerArrow",
    "xaerominimap.option.entityRadar",
    "xaerominimap.option.hostileMobsRedTextures",
    "xaerominimap.option.showFlamesOnDangerousMobs",
    "xaerominimap.option.entityRadarInCaveMode",
    "xaerominimap.option.showFlowers",
    "xaerominimap.option.showItems",
    "xaerominimap.option.enableWaypoints",
    "xaerominimap.option.showWaypointsOnMinimap",
    "xaerominimap.option.showWaypointCoordinatesOnMinimap",
    "xaerominimap.option.showWaypointsInWorld",
    "xaerominimap.option.waypointScale",
    "xaerominimap.option.limitWaypointRenderDistance",
    "xaerominimap.option.waypointRenderDistance",
    "xaerominimap.option.debugWaypointsMode",
    "xaerominimap.option.chunkGrid",
    "xaerominimap.option.chunkGridEyeline",
    "xaerominimap.option.gridColor",
    "xaerominimap.option.gridOpacity",
    "xaerominimap.option.gridScale",
    "xaerominimap.option.caveMaps",
    "xaerominimap.option.caveDepth",
    "xaerominimap.option.showInfoPlate",
    "xaerominimap.option.showOptionsButton",
    "xaerominimap.option.debugProfiling",
    "xaerominimap.option.showF3Info",
    "xaerominimap.option.enableDebugKeybindings",
    "xaerominimap.option.showMinimapBorder",
    "xaerominimap.option.showNorthCompass",
    "xaerominimap.option.backgroundOpacity",
    "xaerominimap.option.showYCoordinate",
    "xaerominimap.option.showOverworldCoordsInNether",
    "xaerominimap.option.hideEntitiesInPushedOutAreas",
    "xaerominimap.value.on",
    "xaerominimap.value.off",
    "xaerominimap.value.topRight",
    "xaerominimap.value.topLeft",
    "xaerominimap.value.circle",
    "xaerominimap.value.square",
    "xaerominimap.value.size.small",
    "xaerominimap.value.size.medium",
    "xaerominimap.value.size.large",
    "xaerominimap.value.coords.auto",
    "xaerominimap.value.coords.hidden",
    "xaerominimap.value.coords.always",
    "xaerominimap.value.caveMaps.auto",
    "xaerominimap.value.caveMaps.disabled",
    "xaerominimap.value.caveMaps.caveOnly",
    "xaerominimap.value.caveMaps.depth",
    "xaerominimap.value.caveMaps.surface",
    "xaerominimap.value.gridColor.black",
    "xaerominimap.value.gridColor.white",
    "xaerominimap.value.gridColor.yellow",
    "xaerominimap.value.gridColor.red",
    "xaerominimap.value.gridColor.blue",
    "xaerominimap.value.gridColor.green",
    "xaerominimap.value.type.normal",
    "xaerominimap.value.type.deathpoint",
    "xaerominimap.value.type.hidden",
    "key.xaerominimap.toggle",
    "key.xaerominimap.menu",
    "key.xaerominimap.caveMode",
    "key.xaerominimap.waypoint",
)

# The 16 waypoint colours, in the order XaeroMinimapWaypoints.COLOR_NAMES lists
# them; GuiXaeroMinimapWaypointEditor builds the key from that name.
COLOR_KEYS = (
    "green", "cyan", "blue", "purple", "red", "pink", "yellow", "light_blue",
    "lime", "black", "gray", "dark_green", "dark_purple", "brown", "orange",
    "teal",
)

PRESET_KEYS = tuple("xaerominimap.preset.%s" % name for name in PRESET_NAMES) + \
    tuple("xaerominimap.preset.%s.desc" % name for name in PRESET_NAMES)


def parse_lang(path):
    keys = {}
    duplicates = []
    with open(path, "r", encoding="utf-8", newline="") as f:
        for raw in f:
            line = raw.rstrip("\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, _, value = line.partition("=")
            if key in keys:
                duplicates.append(key)
            keys[key] = value
    return keys, duplicates


def shipped_languages():
    return sorted(f for f in os.listdir(TEMPLATE_LANG_DIR) if f.endswith(".lang"))


def java_source(name):
    with open(os.path.join(GUI_DIR, name), "r", encoding="utf-8") as f:
        return f.read()


def read_port_file(name):
    with open(os.path.join(PORT_DIR, name), "r", encoding="utf-8") as f:
        return f.read()


class XaeroMinimapEnglish(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.en_us, cls.duplicates = parse_lang(EN_US)

    def test_no_duplicate_keys(self):
        # A key defined twice silently wins/loses depending on line order, so
        # the second definition is dead weight that hides the real one. Scoped
        # to the port's namespace: en_US.lang already carries unrelated
        # duplicate shader keys that predate this change.
        mine = sorted(k for k in self.duplicates
                      if k.startswith(("xaerominimap.", "key.xaerominimap.")))
        self.assertEqual(mine, [],
                         "en_US.lang defines these minimap keys twice: %s" % mine)

    def test_every_core_key_is_defined_and_not_blank(self):
        for key in CORE_KEYS + PRESET_KEYS + tuple(
                "xaerominimap.color." + c for c in COLOR_KEYS):
            with self.subTest(key=key):
                self.assertIn(key, self.en_us, "en_US.lang is missing %s" % key)
                self.assertTrue(self.en_us[key].strip(),
                                "en_US.lang has an empty value for %s" % key)

    def test_every_dotted_key_the_java_asks_for_is_defined(self):
        # every literal "xaerominimap.*" / "key.xaerominimap.*" string in the
        # port's Java must exist, otherwise the button draws a raw key
        pattern = re.compile(r'"(xaerominimap\.[A-Za-z0-9_.]+)"')
        wanted = set()
        for name in GUI_SCREENS:
            wanted.update(m.group(1) for m in pattern.finditer(java_source(name)))
        for name in os.listdir(PORT_DIR):
            if name.endswith(".java"):
                wanted.update(m.group(1)
                              for m in pattern.finditer(read_port_file(name)))
        # ignore the class-name false positives from the package path, and the
        # colour prefix that GuiXaeroMinimapWaypointEditor builds at runtime
        wanted = {k for k in wanted
                  if not k.startswith("xaerominimap.Xaero")
                  and k != "xaerominimap.color."}
        for key in sorted(wanted):
            with self.subTest(key=key):
                self.assertIn(key, self.en_us,
                              "Java asks for %s but en_US.lang does not define it" % key)

    def test_no_english_key_is_left_unreferenced(self):
        # the reverse of the check above: a key nothing reads is dead text that
        # still has to be translated, so flag it instead of letting it rot
        pattern = re.compile(r'"(xaerominimap\.[A-Za-z0-9_.]+)"')
        used = set()
        for name in GUI_SCREENS:
            used.update(m.group(1) for m in pattern.finditer(java_source(name)))
        for name in os.listdir(PORT_DIR):
            if name.endswith(".java"):
                used.update(m.group(1)
                            for m in pattern.finditer(read_port_file(name)))
        # colour names and preset keys are built by concatenation
        built = {"xaerominimap.color." + c for c in COLOR_KEYS}
        built.update(PRESET_KEYS)
        built.update("xaerominimap.preset." + n for n in PRESET_NAMES)
        # some keys are named outside the screens listed above: the key binds
        # live in GameSettings, and the two entries live in the options screens
        settings = os.path.join(ROOT, "sources", "main", "java", "net",
                                "minecraft", "client", "settings",
                                "GameSettings.java")
        with open(settings, "r", encoding="utf-8") as f:
            for m in re.finditer(r'"(key\.xaerominimap\.[A-Za-z0-9_.]+)"', f.read()):
                used.add(m.group(1))
        for name in ("GuiOptions.java", "GuiVideoSettings.java"):
            with open(os.path.join(GUI_DIR, name), "r", encoding="utf-8") as f:
                text = f.read()
            for m in re.finditer(r'"(xaerominimap\.[A-Za-z0-9_.]+)"', text):
                used.add(m.group(1))
        unused = sorted(k for k in self.en_us
                        if k.startswith(("xaerominimap.", "key.xaerominimap."))
                        and k not in used and k not in built)
        self.assertEqual(unused, [],
                         "en_US.lang defines keys no screen reads: %s" % unused)

    def test_preset_description_keys_are_longer_than_the_labels(self):
        # the preset buttons show the label and the tooltip shows the sentence,
        # so a swapped pair would look wrong on screen
        for name in PRESET_NAMES:
            with self.subTest(preset=name):
                label = self.en_us["xaerominimap.preset." + name]
                desc = self.en_us["xaerominimap.preset." + name + ".desc"]
                self.assertLessEqual(len(label), 32,
                                     "%s preset label is too long for its button" % name)
                self.assertGreater(len(desc), len(label),
                                   "%s preset description should be a sentence" % name)


class XaeroMinimapTranslations(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.en_us, _ = parse_lang(EN_US)

    def test_shipped_languages_either_translate_or_fall_back(self):
        # Only pt_BR is maintained in-repo (tests/test_pt_br_translations.py
        # enforces full coverage of it). The other template languages are
        # allowed to miss the port's keys: Locale falls back to en_US, so the
        # player sees English rather than a raw key. What must never happen is
        # a *blank* value, which would render an empty button.
        for fname in shipped_languages():
            entries, _ = parse_lang(os.path.join(TEMPLATE_LANG_DIR, fname))
            with self.subTest(lang=fname):
                for key in ("xaerominimap.gui.title",
                            "xaerominimap.gui.videoSettingsEntry",
                            "key.xaerominimap.toggle"):
                    if key in entries:
                        self.assertTrue(entries[key].strip(),
                                        "%s has a blank value for %s" % (fname, key))

    def test_template_files_stay_sorted(self):
        for fname in shipped_languages():
            with open(os.path.join(TEMPLATE_LANG_DIR, fname), "r",
                      encoding="utf-8", newline="") as f:
                text = f.read()
            with self.subTest(lang=fname):
                self.assertNotIn("\r", text)
                keys = [line.split("=", 1)[0]
                        for line in text.split("\n")
                        if line and not line.startswith("#") and "=" in line]
                self.assertEqual(keys, sorted(keys),
                                 "%s is not sorted by key" % fname)

    def test_portuguese_translates_every_port_key(self):
        # pt_BR is the maintained translation (tests/test_pt_br_translations.py
        # also enforces full en_US coverage); this check names the port's keys
        # so a partial revert points straight at the minimap
        entries, _ = parse_lang(os.path.join(TEMPLATE_LANG_DIR, "pt_BR.lang"))
        for key in CORE_KEYS + PRESET_KEYS + tuple(
                "xaerominimap.color." + c for c in COLOR_KEYS):
            with self.subTest(key=key):
                self.assertIn(key, entries, "pt_BR.lang is missing %s" % key)
                self.assertTrue(entries[key].strip(),
                                "pt_BR.lang has an empty value for %s" % key)

    def test_portuguese_is_actually_translated(self):
        # a copy of the English text is not a translation; spot-check the
        # strings that would be obvious on screen
        entries, _ = parse_lang(os.path.join(TEMPLATE_LANG_DIR, "pt_BR.lang"))
        for key in ("xaerominimap.option.enableMinimap",
                    "xaerominimap.value.caveMaps.surface",
                    "xaerominimap.gui.presets"):
            with self.subTest(key=key):
                self.assertNotEqual(entries[key], self.en_us[key],
                                    "pt_BR.lang still has the English text for %s" % key)


class XaeroMinimapWiring(unittest.TestCase):
    def test_options_button_is_wired(self):
        source = java_source("GuiOptions.java")
        self.assertIn("GuiXaeroMinimap", source)
        self.assertIn("showOptionsButton", source)

    def test_video_settings_button_is_wired(self):
        source = java_source("GuiVideoSettings.java")
        self.assertIn("GuiXaeroMinimap", source)
        self.assertIn("videoSettingsEntry", source)

    def test_keybinds_are_registered_and_unique(self):
        path = os.path.join(ROOT, "sources", "main", "java", "net", "minecraft",
                            "client", "settings", "GameSettings.java")
        with open(path, "r", encoding="utf-8") as f:
            source = f.read()
        for name in ("keyBindXmToggle", "keyBindXmMenu", "keyBindXmCaveMode",
                     "keyBindXmWaypoint"):
            self.assertIn(name, source, "GameSettings is missing %s" % name)
        codes = re.findall(r'keyBindXm\w+\s*=\s*new KeyBinding\([^,]+,\s*'
                           r'KeyboardConstants\.(KEY_\w+)', source)
        self.assertEqual(len(codes), 4, "expected four minimap key binds")
        self.assertEqual(len(codes), len(set(codes)),
                         "two minimap key binds share a default key: %s" % codes)

    def test_renderer_needs_no_api_instance(self):
        # the renderer used to be constructed with a null API and then call
        # instance methods on it, which threw on every HUD frame
        api = read_port_file("XaeroMinimapAPI.java")
        self.assertIn("new XaeroMinimapRenderer()", api)
        self.assertNotIn("new XaeroMinimapRenderer(null)", api)
        renderer = read_port_file("XaeroMinimapRenderer.java")
        self.assertNotIn("XaeroMinimapRenderer(XaeroMinimapAPI", renderer)
        self.assertNotIn("api.", renderer,
                         "the renderer should not hold an API instance")


class XaeroMinimapScreenLayout(unittest.TestCase):
    """The advanced screen overflows the shortest supported window if it grows."""

    def test_advanced_screen_rows_are_paged(self):
        source = java_source("GuiXaeroMinimapAdvanced.java")
        self.assertIn("ROWS_PER_PAGE", source,
                      "the advanced screen must page its rows")
        self.assertIn("pageCount()", source)
        match = re.search(r"ROWS_PER_PAGE\s*=\s*(\d+)", source)
        self.assertIsNotNone(match)
        rows_per_page = int(match.group(1))
        self.assertLessEqual(rows_per_page, 8,
                             "more than eight rows do not fit at 240px tall")

    def test_advanced_rows_do_not_run_past_the_footer(self):
        # mirror the layout maths from initGui: the shortest window is 240px,
        # where the first row is drawn at y=24 on a 19px step and the footer
        # starts at height-27
        source = java_source("GuiXaeroMinimapAdvanced.java")
        rows = re.search(r"ROWS\s*=\s*new int\[\]\s*\{(.*?)\};", source,
                         re.S)
        self.assertIsNotNone(rows, "advanced screen has no ROWS table")
        count = len([n for n in re.findall(r"ID_\w+", rows.group(1))])
        match = re.search(r"ROWS_PER_PAGE\s*=\s*(\d+)", source)
        per_page = int(match.group(1))
        for height in (240, 300, 480):
            first = 24 if height < 300 else 28
            step = 19 if height < 300 else 21
            drawn = min(per_page, count)
            bottom = first + step * (drawn - 1) + 20
            with self.subTest(height=height):
                self.assertLessEqual(bottom, height - 27,
                                     "advanced rows overlap the footer at %dpx"
                                     % height)
        self.assertGreaterEqual(count, 16,
                                "the advanced screen should expose the display "
                                "toggles, not just the original ten rows")


if __name__ == "__main__":
    unittest.main()
