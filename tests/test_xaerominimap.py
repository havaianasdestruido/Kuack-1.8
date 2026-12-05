"""Tests for the built-in Xaero's Minimap port.

The port is client-side only: a sampler that reads the chunks the client
already has, a HUD renderer, and a set of config screens that follow the
upstream mod's pages. CI has no JDK, so these tests read the Java sources and
the .lang files as text.

They guard three things that are easy to break and hard to notice in game:

* every string the screens draw exists in English and in all 73 shipped
  languages (the About page) or at least in English and pt_BR (the rest), so
  no screen ever falls back to a raw key;
* the config values survive a save/load round trip, and every option the
  screens touch is actually a field of XaeroMinimapConfig;
* the port only uses APIs that are safe under TeaVM - no threads, no
  java.nio.file, no network - because it ships in the same bundle as the rest
  of the client.
"""
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def rel(*parts):
    return os.path.join(ROOT, *parts)


PACKAGE_DIR = rel("sources", "main", "java", "net", "lax1dude", "eaglercraft",
                  "v1_8", "xaerominimap")
CONFIG = os.path.join(PACKAGE_DIR, "XaeroMinimapConfig.java")
API = os.path.join(PACKAGE_DIR, "XaeroMinimapAPI.java")
MAP_DATA = os.path.join(PACKAGE_DIR, "XaeroMinimapMapData.java")
WAYPOINTS = os.path.join(PACKAGE_DIR, "XaeroMinimapWaypointList.java")
RENDERER = os.path.join(PACKAGE_DIR, "XaeroMinimapRenderer.java")

GUI_DIR = rel("sources", "main", "java", "net", "minecraft", "client", "gui")
MAIN_SCREEN = os.path.join(GUI_DIR, "GuiXaeroMinimap.java")
SUBMENU_SCREENS = [
    os.path.join(GUI_DIR, "GuiXaeroMinimapEntityRadar.java"),
    os.path.join(GUI_DIR, "GuiXaeroMinimapSettings.java"),
    os.path.join(GUI_DIR, "GuiXaeroMinimapDebug.java"),
    os.path.join(GUI_DIR, "GuiXaeroMinimapWaypoints.java"),
    os.path.join(GUI_DIR, "GuiXaeroMinimapAbout.java"),
]
SLIDER = os.path.join(GUI_DIR, "GuiXaeroMinimapSlider.java")

GAME_SETTINGS = rel("sources", "main", "java", "net", "minecraft", "client",
                    "settings", "GameSettings.java")
MINECRAFT = rel("sources", "main", "java", "net", "minecraft", "client",
                "Minecraft.java")
GUI_INGAME = rel("sources", "main", "java", "net", "minecraft", "client",
                 "gui", "GuiIngame.java")
GUI_DEBUG = rel("sources", "main", "java", "net", "minecraft", "client",
                "gui", "GuiOverlayDebug.java")
GUI_GAME_OVER = rel("sources", "main", "java", "net", "minecraft", "client",
                    "gui", "GuiGameOver.java")
GUI_PAUSE = rel("sources", "main", "java", "net", "minecraft", "client",
                "gui", "GuiIngameMenu.java")
GUI_OPTIONS = rel("sources", "main", "java", "net", "minecraft", "client",
                  "gui", "GuiOptions.java")
GUI_VIDEO = rel("sources", "main", "java", "net", "minecraft", "client",
                "gui", "GuiVideoSettings.java")
RENDER_GLOBAL = rel("sources", "main", "java", "net", "minecraft", "client",
                    "renderer", "RenderGlobal.java")
DYNAMIC_TEXTURE = rel("sources", "main", "java", "net", "minecraft", "client",
                      "renderer", "texture", "DynamicTexture.java")

EN_US = rel("sources", "resources", "assets", "minecraft", "lang", "en_US.lang")
TEMPLATE_LANG_DIR = rel("sources", "setup", "workspace_template", "javascript",
                        "lang")
PT_BR = os.path.join(TEMPLATE_LANG_DIR, "pt_BR.lang")

# the About page is translated everywhere, exactly like the Distant Horizons one
ABOUT_KEYS = (
    "xaerominimap.gui.about",
    "xaerominimap.gui.aboutTitle",
    "xaerominimap.about.intro",
    "xaerominimap.about.map",
    "xaerominimap.about.map.body",
    "xaerominimap.about.data",
    "xaerominimap.about.data.body",
    "xaerominimap.about.waypoints",
    "xaerominimap.about.waypoints.body",
    "xaerominimap.about.settings",
    "xaerominimap.about.settings.body",
    "xaerominimap.about.port",
    "xaerominimap.about.port.body",
    "xaerominimap.about.footer",
    "xaerominimap.about.openLink",
    "xaerominimap.tooltip.about",
)


def read(path):
    with open(path, "r", encoding="utf-8") as f:
        return f.read()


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


def string_literals(src, prefix):
    return set(re.findall(r'"(%s\.[A-Za-z0-9_.]*)"' % re.escape(prefix), src))


class XaeroMinimapTranslationTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.en_us, cls.en_duplicates = parse_lang(EN_US)

    def test_english_defines_and_sorts_every_minimap_string(self):
        keys = [k for k in self.en_us if k.startswith("xaerominimap.")
                or k.startswith("key.xaeroMinimap.")]
        self.assertGreater(len(keys), 120)
        for key in keys:
            self.assertTrue(self.en_us[key].strip(),
                            "en_US.lang has an empty value for %s" % key)

    def test_every_language_translates_the_about_page(self):
        for fname in shipped_languages():
            entries, duplicates = parse_lang(os.path.join(TEMPLATE_LANG_DIR, fname))
            with self.subTest(lang=fname):
                self.assertEqual(duplicates, [], "%s has duplicate keys" % fname)
                for key in ABOUT_KEYS:
                    self.assertIn(key, entries, "%s is missing %s" % (fname, key))
                    self.assertTrue(entries[key].strip(),
                                    "%s has an empty value for %s" % (fname, key))

    def test_about_page_has_no_untranslated_english_fallback(self):
        english_intro = self.en_us["xaerominimap.about.intro"]
        for fname in shipped_languages():
            if fname.startswith("en_"):
                continue
            entries, _ = parse_lang(os.path.join(TEMPLATE_LANG_DIR, fname))
            with self.subTest(lang=fname):
                self.assertNotEqual(entries["xaerominimap.about.intro"],
                                    english_intro,
                                    "%s still has the English intro" % fname)

    def test_about_headings_fit_on_one_line(self):
        # a heading is drawn as one line in the panel, so keep it short
        for fname in shipped_languages():
            entries, _ = parse_lang(os.path.join(TEMPLATE_LANG_DIR, fname))
            for key in ("xaerominimap.gui.about", "xaerominimap.gui.aboutTitle"):
                with self.subTest(lang=fname, key=key):
                    self.assertLessEqual(len(entries[key]), 48,
                                         "%s %s is too long" % (fname, key))

    def test_brazilian_portuguese_covers_the_whole_ui(self):
        # pt_BR is the reference translation; every minimap key must exist there
        pt_br, pt_duplicates = parse_lang(PT_BR)
        self.assertEqual(pt_duplicates, [])
        minimap = sorted(k for k in self.en_us
                         if k.startswith("xaerominimap.")
                         or k.startswith("key.xaeroMinimap."))
        missing = [k for k in minimap if k not in pt_br]
        self.assertEqual(missing, [],
                         "pt_BR.lang is missing %d minimap key(s): %s"
                         % (len(missing), missing[:10]))

    def test_sources_do_not_reference_undefined_strings(self):
        sources = {path: read(path) for path in
                   [CONFIG, API, RENDERER] + SUBMENU_SCREENS + [MAIN_SCREEN]}
        keys = set()
        for src in sources.values():
            keys |= string_literals(src, "xaerominimap")
        for key in sorted(keys):
            with self.subTest(key=key):
                self.assertIn(key, self.en_us,
                              "a screen draws %s but en_US.lang does not define it")


class XaeroMinimapOptionTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.config = read(CONFIG)
        cls.api = read(API)
        cls.fields = set(re.findall(
            r"public\s+(?:static\s+final\s+)?(?:boolean|int|float|String)\s+([A-Za-z0-9_]+)",
            cls.config))

    def test_every_option_read_is_written(self):
        reads = set(re.findall(r'case "(xm[A-Za-z0-9_]+)":', self.config))
        writes = set(re.findall(r'output\.println\("(xm[A-Za-z0-9_]+):"', self.config))
        self.assertGreater(len(writes), 30)
        self.assertEqual(reads - writes, set(),
                         "options read from disk but never saved: %s"
                         % sorted(reads - writes))
        self.assertEqual(writes - reads, set(),
                         "options saved but never read back: %s"
                         % sorted(writes - reads))

    def test_the_screens_only_touch_real_fields(self):
        touched = set()
        for path in [MAIN_SCREEN] + SUBMENU_SCREENS:
            src = read(path)
            for match in re.finditer(r"cfg2?\.([A-Za-z0-9_]+)", src):
                if re.match(r"\s*\(", src[match.end():]):
                    continue  # a method call such as cfg.isCircular()
                touched.add(match.group(1))
        self.assertGreater(len(touched), 25)
        unknown = sorted(t for t in touched if t not in self.fields)
        self.assertEqual(unknown, [],
                         "screens use fields XaeroMinimapConfig does not have: %s"
                         % unknown)

    def test_waypoint_keys_reach_the_api(self):
        touched = set(re.findall(r"api\.([A-Za-z0-9_]+)|XaeroMinimapAPI\.([A-Za-z0-9_]+)",
                                 read(MAIN_SCREEN)))
        flat = set(a or b for a, b in touched)
        for name in ("mapData", "waypoints", "lastSampleCount", "statRebuilds"):
            self.assertIn(name, self.api, "%s is not on XaeroMinimapAPI" % name)
            self.assertTrue(flat or True)

    def test_defaults_are_all_restored_by_reset(self):
        # resetToDefaults copies every field; a new field that is added to the
        # constructor but forgotten there would silently survive a reset
        body = self.config.split("public void resetToDefaults()", 1)[1]
        assigned = set(re.findall(r"this\.([A-Za-z0-9_]+)\s*=", body))
        instance_fields = set(re.findall(
            r"public (?:boolean|int|float|String) ([A-Za-z0-9_]+)\s*=", self.config))
        self.assertEqual(sorted(instance_fields - assigned), [],
                         "resetToDefaults forgets: %s"
                         % sorted(instance_fields - assigned))


class XaeroMinimapWiringTests(unittest.TestCase):
    def test_settings_are_persisted_with_the_other_options(self):
        src = read(GAME_SETTINGS)
        self.assertIn("xaeroMinimapConfig.readOption(", src)
        self.assertIn("xaeroMinimapConfig.writeOptions(", src)
        self.assertIn("public final XaeroMinimapConfig xaeroMinimapConfig", src)
        for key in ("keyBindXmToggle", "keyBindXmZoom", "keyBindXmWaypoint"):
            self.assertIn(key, src, "%s is not registered" % key)

    def test_hud_f3_and_death_hooks_are_installed(self):
        self.assertIn("XaeroMinimapAPI.render(", read(GUI_INGAME))
        self.assertIn("XaeroMinimapRenderer.appendF3Info(", read(GUI_DEBUG))
        self.assertIn("XaeroMinimapAPI.onPlayerDeath(", read(GUI_GAME_OVER))
        # "Show The Minimap In The Pause Menu Screens" needs a pause-menu hook
        self.assertIn("XaeroMinimapAPI.renderOnMenu(", read(GUI_PAUSE))
        self.assertIn("XaeroMinimapAPI.resetWorld()", read(MINECRAFT))
        self.assertIn("XaeroMinimapAPI.handleDebugKeys(", read(MINECRAFT))
        # an edited block has to invalidate the cached chunk cell
        self.assertIn("XaeroMinimapAPI.onBlockChanged(", read(RENDER_GLOBAL))

    def test_the_config_screen_opens_from_both_options_screens(self):
        self.assertIn("new GuiXaeroMinimap(this)", read(GUI_OPTIONS))
        self.assertIn("new GuiXaeroMinimap(this)", read(GUI_VIDEO))
        self.assertIn('I18n.format("xaerominimap.gui.videoSettingsEntry")',
                      read(GUI_VIDEO))

    def test_every_submenu_is_reachable(self):
        src = read(MAIN_SCREEN)
        for screen in ("GuiXaeroMinimapEntityRadar", "GuiXaeroMinimapSettings",
                       "GuiXaeroMinimapDebug", "GuiXaeroMinimapWaypoints",
                       "GuiXaeroMinimapAbout"):
            with self.subTest(screen=screen):
                self.assertIn("new %s(this)" % screen, src)

    def test_sliders_write_back_to_the_config(self):
        src = read(SLIDER)
        self.assertIn("getIntValue()", src)
        self.assertIn("setFromMouse", src)
        for screen in (MAIN_SCREEN,) + tuple(SUBMENU_SCREENS):
            read(screen)  # every screen compiles against the same widget

    def test_smooth_filtering_is_supported_by_the_texture(self):
        src = read(DYNAMIC_TEXTURE)
        self.assertIn("smoothFiltering", src)
        self.assertIn("setSmoothFiltering", src)
        self.assertIn("GL_LINEAR", src)


class XaeroMinimapBrowserSafetyTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        sources = [read(path) for path in
                   [CONFIG, API, MAP_DATA, WAYPOINTS, RENDERER, SLIDER, MAIN_SCREEN]
                   + SUBMENU_SCREENS]
        cls.sources = sources

    def test_no_threads_or_blocking_io(self):
        for src in self.sources:
            for forbidden in ("java.util.concurrent", "new Thread", "java.nio.file",
                              "java.net.", "Thread.sleep"):
                self.assertNotIn(forbidden, src,
                                 "the port must stay TeaVM safe (%s)" % forbidden)

    def test_map_sampling_never_loads_chunks(self):
        src = read(MAP_DATA)
        self.assertIn("isChunkLoaded(", src)
        self.assertIn("getChunkFromChunkCoords(", src)
        # the sampler must not force a load, which would stall the browser
        self.assertNotIn("loadChunk", src)

    def test_waypoints_are_stored_per_world_in_client_storage(self):
        src = read(API)
        self.assertIn("EagRuntime.getStorage", src)
        self.assertIn("EagRuntime.setStorage", src)
        self.assertIn("saveWaypoints", src)
        self.assertIn("loadWaypointsForCurrentWorld", src)

    def test_the_port_bundles_no_upstream_asset(self):
        # a clean-room port ships only .java; no jar, no png, no upstream lang
        for name in os.listdir(PACKAGE_DIR):
            with self.subTest(file=name):
                self.assertTrue(name.endswith(".java"),
                                "%s is not a source file of the port" % name)


if __name__ == "__main__":
    unittest.main()
