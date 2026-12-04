"""Distant Horizons "About" screen translation and wiring tests.

The About screen (GuiDistantHorizonsAbout) explains how the Distant Horizons
port works. Every sentence it draws comes from a language file, so a missing
key shows up as a raw key on screen - the same failure mode the gamepad and
pt_BR tests guard against.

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
ABOUT_SCREEN = os.path.join(ROOT, "sources", "main", "java", "net",
                            "minecraft", "client", "gui",
                            "GuiDistantHorizonsAbout.java")
MAIN_SCREEN = os.path.join(ROOT, "sources", "main", "java", "net",
                           "minecraft", "client", "gui",
                           "GuiDistantHorizons.java")

# keys the About page itself draws (title, intro, five sections, footer, and
# the label/tooltip of the button that opens the upstream project)
ABOUT_KEYS = (
    "distanthorizons.gui.aboutTitle",
    "distanthorizons.about.intro",
    "distanthorizons.about.what",
    "distanthorizons.about.what.body",
    "distanthorizons.about.data",
    "distanthorizons.about.data.body",
    "distanthorizons.about.draw",
    "distanthorizons.about.draw.body",
    "distanthorizons.about.settings",
    "distanthorizons.about.settings.body",
    "distanthorizons.about.port",
    "distanthorizons.about.port.body",
    "distanthorizons.about.footer",
    "distanthorizons.about.openLink",
    "distanthorizons.about.openLink.tooltip",
)

# the button that opens the screen from the Distant Horizons config screen
ENTRY_KEY = "distanthorizons.gui.about"


def parse_lang(path):
    keys = {}
    with open(path, "r", encoding="utf-8", newline="") as f:
        for raw in f:
            line = raw.rstrip("\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, _, value = line.partition("=")
            keys[key] = value
    return keys


def shipped_languages():
    return sorted(f for f in os.listdir(TEMPLATE_LANG_DIR) if f.endswith(".lang"))


class DistantHorizonsAboutTranslations(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.en_us = parse_lang(EN_US)

    def test_english_defines_every_about_key(self):
        for key in ABOUT_KEYS + (ENTRY_KEY,):
            self.assertIn(key, self.en_us, "en_US.lang is missing %s" % key)
            self.assertTrue(self.en_us[key].strip(),
                            "en_US.lang has an empty value for %s" % key)

    def test_every_shipped_language_translates_the_about_page(self):
        for fname in shipped_languages():
            entries = parse_lang(os.path.join(TEMPLATE_LANG_DIR, fname))
            with self.subTest(lang=fname):
                for key in ABOUT_KEYS + (ENTRY_KEY,):
                    self.assertIn(key, entries, "%s is missing %s" % (fname, key))
                    self.assertTrue(entries[key].strip(),
                                    "%s has an empty value for %s" % (fname, key))

    def test_about_button_label_fits_the_config_screen(self):
        # the About button is 100 units wide next to Reset and Done; keep the
        # label short so it does not spill over the button texture
        for fname in shipped_languages():
            entries = parse_lang(os.path.join(TEMPLATE_LANG_DIR, fname))
            with self.subTest(lang=fname):
                self.assertLessEqual(len(entries[ENTRY_KEY]), 20,
                                     "%s %s is too long for the button" %
                                     (fname, ENTRY_KEY))

    def test_about_page_has_no_untranslated_english_fallback(self):
        # a shipped translation must differ from en_US at least in the intro,
        # so a copy of the English text does not silently pass as translated
        english_intro = self.en_us["distanthorizons.about.intro"]
        for fname in shipped_languages():
            if fname.startswith("en_"):
                continue
            entries = parse_lang(os.path.join(TEMPLATE_LANG_DIR, fname))
            with self.subTest(lang=fname):
                self.assertNotEqual(entries["distanthorizons.about.intro"],
                                    english_intro,
                                    "%s still has the English intro" % fname)

    def test_section_headings_are_short_enough_to_draw(self):
        # headings are drawn next to an 11 pixel badge; keep them to one line
        for fname in shipped_languages():
            entries = parse_lang(os.path.join(TEMPLATE_LANG_DIR, fname))
            for key in ("distanthorizons.about.what", "distanthorizons.about.data",
                        "distanthorizons.about.draw",
                        "distanthorizons.about.settings",
                        "distanthorizons.about.port"):
                with self.subTest(lang=fname, key=key):
                    self.assertLessEqual(len(entries[key]), 56,
                                         "%s %s is too long for one line" %
                                         (fname, key))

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


class DistantHorizonsAboutWiring(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        with open(ABOUT_SCREEN, "r", encoding="utf-8") as f:
            cls.about = f.read()
        with open(MAIN_SCREEN, "r", encoding="utf-8") as f:
            cls.main = f.read()

    def test_screen_references_every_translation_key(self):
        for key in ABOUT_KEYS:
            if key == "distanthorizons.about.openLink.tooltip":
                # drawn as the tooltip of the config screen's About button
                self.assertIn('"%s"' % key, self.main)
                continue
            self.assertIn('"%s"' % key, self.about,
                          "GuiDistantHorizonsAbout does not use %s" % key)

    def test_screen_is_scrllable_and_closes_back_to_the_config_screen(self):
        self.assertIn("Mouse.getEventDWheel()", self.about)
        self.assertIn("KEY_PRIOR", self.about)
        self.assertIn("KEY_NEXT", self.about)
        self.assertIn("displayGuiScreen(this.parentGuiScreen)", self.about)

    def test_config_screen_opens_the_about_screen(self):
        self.assertIn('I18n.format("distanthorizons.gui.about")', self.main)
        self.assertIn("new GuiDistantHorizonsAbout(this)", self.main)
        self.assertRegex(self.main, re.compile(r"ID_ABOUT"))

    def test_upstream_link_is_confirmed_before_opening(self):
        self.assertIn("GuiConfirmOpenLink", self.about)
        self.assertIn("EagRuntime.openLink", self.about)
        self.assertIn("gitlab.com/distant-horizons-team/distant-horizons",
                      self.about)


if __name__ == "__main__":
    unittest.main()
