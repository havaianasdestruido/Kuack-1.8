"""Static, generator, localization, and vanilla-wiring tests for Xaero's Minimap."""

import os
import re
import subprocess
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SCRIPTS = ROOT / "scripts" / "minimap"
sys.path.insert(0, str(SCRIPTS))

import about_translations  # noqa: E402
import config_spec  # noqa: E402
import custom_translations  # noqa: E402
import gen_minimap_translations  # noqa: E402
from test_pt_br_translations import parse_lang  # noqa: E402

MAIN_JAVA = ROOT / "sources" / "main" / "java"
XAERO_DIR = MAIN_JAVA / "net" / "lax1dude" / "eaglercraft" / "v1_8" / "xaerominimap"
CLIENT = MAIN_JAVA / "net" / "minecraft" / "client"
EN_US = Path(gen_minimap_translations.EN_US_PATH)
TEMPLATE_DIR = Path(gen_minimap_translations.TEMPLATE_DIR)


class MinimapGeneratorTests(unittest.TestCase):
    def _run_script(self, script, *args):
        return subprocess.run(
            [sys.executable, str(SCRIPTS / script), *args],
            cwd=str(ROOT), capture_output=True, text=True, check=False,
        )

    def test_config_generator_check(self):
        result = self._run_script("gen_minimap_config.py", "--check")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def test_config_generator_is_deterministic(self):
        path = XAERO_DIR / "MinimapConfig.java"
        before = path.read_bytes()
        written = self._run_script("gen_minimap_config.py")
        self.assertEqual(0, written.returncode, written.stderr)
        self.assertEqual(before, path.read_bytes(), "MinimapConfig.java regeneration must be byte-identical")

    def test_translation_generator_check(self):
        result = self._run_script("gen_minimap_translations.py", "--check")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)


class MinimapTranslationTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.en_us, cls.en_dup = parse_lang(str(EN_US))
        cls.template_files = sorted(
            f.name for f in TEMPLATE_DIR.iterdir() if f.name.endswith(".lang")
        )
        cls.templates = {
            f: parse_lang(str(TEMPLATE_DIR / f)) for f in cls.template_files
        }

    def test_template_inventory_is_74_languages(self):
        self.assertEqual(74, len(self.template_files))
        self.assertNotIn("en_US.lang", self.template_files)

    def test_en_us_no_duplicates_or_literal_newline_escapes(self):
        minimap_dups = [
            k for k in self.en_dup if k.startswith(gen_minimap_translations.GENERATED_PREFIXES)
        ]
        self.assertEqual([], minimap_dups)
        bad = [
            k for k, v in self.en_us.items()
            if k.startswith(gen_minimap_translations.GENERATED_PREFIXES)
            and ("\\n" in v or "\r" in v or not v.strip())
        ]
        self.assertEqual([], bad, "minimap en_US entries contain \\n/CR/blank values: %s" % bad)

    def test_all_java_referenced_keys_exist_in_en_us(self):
        required = gen_minimap_translations.collect_required_keys()
        missing = sorted(k for k in required if k not in self.en_us)
        self.assertEqual([], missing, "Java/config keys missing from en_US.lang: %s" % missing)
        java_literals = set()
        for path in XAERO_DIR.rglob("*.java"):
            src = path.read_text(encoding="utf-8")
            java_literals.update(re.findall(r'"(gui\.xaero_[a-zA-Z0-9_]+)"', src))
            java_literals.update(re.findall(r'"(minimap\.[a-zA-Z0-9_.]+)"', src))
        missing_java = sorted(k for k in java_literals if k not in self.en_us)
        self.assertEqual([], missing_java, "untranslated Java string keys: %s" % missing_java)

    def test_pt_br_covers_every_minimap_key_with_compatible_format_specifiers(self):
        pt_br, pt_dup = self.templates["pt_BR.lang"]
        self.assertEqual([], pt_dup)
        minimap_keys = [
            k for k in self.en_us
            if k.startswith(gen_minimap_translations.GENERATED_PREFIXES)
        ]
        self.assertGreaterEqual(len(minimap_keys), 480)
        missing = [k for k in minimap_keys if k not in pt_br or not pt_br[k].strip()]
        self.assertEqual([], missing, "pt_BR missing minimap keys: %s" % missing[:20])
        # Prose and option/group headings must genuinely be in Brazilian Portuguese;
        # zoom numbers ("1.5x") and proper nouns (Nether, Overworld) legitimately match.
        prose_keys = [
            k for k in minimap_keys
            if k.startswith("minimap.about.") or k.startswith("minimap.group.")
            or (k.startswith("minimap.gui.") and " " in self.en_us[k])
        ]
        untranslated = [k for k in prose_keys if pt_br[k].strip() == self.en_us[k].strip()]
        self.assertEqual([], untranslated, "pt_BR prose still in English: %s" % untranslated)
        for k in minimap_keys:
            self.assertEqual(
                gen_minimap_translations.format_specs(self.en_us[k]),
                gen_minimap_translations.format_specs(pt_br[k]),
                "pt_BR placeholder mismatch for %s: %r vs %r" % (k, self.en_us[k], pt_br[k]),
            )

    def test_all_74_languages_have_localized_about_page_and_valid_formats(self):
        self.assertEqual(
            set(self.template_files) - {"pt_BR.lang"},
            {lang + ".lang" for lang in about_translations.ABOUT_I18N},
        )
        for lang, about in about_translations.ABOUT_I18N.items():
            self.assertEqual(set(about_translations.ABOUT_KEY_ORDER), set(about), lang)
            if lang not in ("en_GB", "en_AU", "en_CA"):
                self.assertNotEqual(
                    custom_translations.EN_CUSTOM["minimap.about.intro"],
                    about["minimap.about.intro"],
                    "%s About intro must not be US English" % lang,
                )
            entries, dup = self.templates[lang + ".lang"]
            self.assertEqual([], dup, "%s has duplicate keys" % lang)
            for k, v in about.items():
                self.assertIn(k, entries, "%s missing %s" % (lang, k))
                self.assertEqual(v, entries[k])
            self.assertLessEqual(len(about["minimap.about.openLink"]), 20, lang)
            for heading in (
                "minimap.about.title", "minimap.about.features", "minimap.about.keys",
                "minimap.about.waypoints", "minimap.about.fairplay", "minimap.about.port",
            ):
                self.assertLessEqual(len(about[heading]), 56, "%s %s too wide" % (lang, heading))

        for fname, (entries, _) in self.templates.items():
            for k, v in entries.items():
                if k.startswith(gen_minimap_translations.GENERATED_PREFIXES) and k in self.en_us:
                    self.assertTrue(v.strip(), "%s has blank %s" % (fname, k))
                    self.assertNotIn("\\n", v, "%s %s has literal \\n" % (fname, k))
                    self.assertTrue(
                        gen_minimap_translations.format_compatible(self.en_us[k], v),
                        "%s %s has incompatible format specifiers: %r vs %r"
                        % (fname, k, self.en_us[k], v),
                    )

    def test_template_keys_sorted_and_lf_only(self):
        for fname in self.template_files:
            raw = (TEMPLATE_DIR / fname).read_bytes()
            self.assertNotIn(b"\r", raw, fname)
            self.assertTrue(raw.endswith(b"\n"), fname)
            keys = [
                line.split("=", 1)[0]
                for line in raw.decode("utf-8").split("\n")
                if "=" in line and not line.startswith("#")
            ]
            self.assertEqual(sorted(keys), keys, "%s keys must be sorted" % fname)

    def test_upstream_cc0_provenance(self):
        self.assertTrue((SCRIPTS / "UPSTREAM_TRANSLATIONS_LICENSE").is_file())
        provenance = (SCRIPTS / "UPSTREAM_TRANSLATIONS.md").read_text(encoding="utf-8")
        self.assertIn("CC0", provenance)
        self.assertIn("b65f24f746c7cd14a8b2065f83fac1cc3bcb15db", provenance)
        upstream_files = list((SCRIPTS / "upstream_lang").glob("*.lang"))
        self.assertEqual(28, len(upstream_files))


class MinimapVanillaWiringTests(unittest.TestCase):
    def _read_client(self, rel):
        return (CLIENT / rel).read_text(encoding="utf-8")

    def test_minecraft_lifecycle_hooks(self):
        src = self._read_client("Minecraft.java")
        for call in (
            "MinimapAPI.init(this);",
            "MinimapAPI.onResourcesReloaded()",
            "MinimapAPI.tick(this);",
            "MinimapAPI.recordDeathpoint(this);",
            "MinimapAPI.onLaunchIntegratedServer(folderName, worldName);",
            "MinimapAPI.resetWorld(",
        ):
            self.assertIn(call, src)
        self.assertIn("registerReloadListener", src)

    def test_entity_renderer_hud_normal_and_deferred_world_waypoints(self):
        src = self._read_client(Path("renderer") / "EntityRenderer.java")
        self.assertIn("MinimapAPI.renderMinimapOverlay(this.mc,", src)
        self.assertIn('endStartSection("xaerominimap.waypoints")', src)
        # Deferred-shader pipeline renders waypoints after renderWorldBorder.
        border_idx = src.index("mc.renderGlobal.renderWorldBorder(entity, partialTicks);")
        deferred_idx = src.index('endStartSection("xaeroWaypoints")', border_idx)
        self.assertGreater(deferred_idx, border_idx)
        self.assertIn("MinimapAPI.renderWorldWaypoints(this.mc, partialTicks);", src[deferred_idx:])

    def test_chunk_network_atlas_and_chat_hooks(self):
        self.assertIn("MinimapAPI.onBlockRangeChanged(",
                      self._read_client(Path("renderer") / "RenderGlobal.java"))
        self.assertIn("MinimapAPI.onChunkUnloaded(parInt1, parInt2);",
                      self._read_client(Path("multiplayer") / "ChunkProviderClient.java"))
        net = self._read_client(Path("network") / "NetHandlerPlayClient.java")
        for call in (
            "MinimapAPI.onJoinWorld(this.gameController,",
            "MinimapAPI.onServerTeleport(d0, d1, d2);",
            "IChatComponent chatComponent = MinimapAPI.processChatPacket(packetIn);",
        ):
            self.assertIn(call, net)
        self.assertIn("getUploadedSprites()",
                      self._read_client(Path("renderer") / "texture" / "TextureMap.java"))
        self.assertIn("MinimapAPI.handleClickEvent(clickevent)",
                      self._read_client(Path("gui") / "GuiScreen.java"))

    def test_keybinds_and_menu_entries(self):
        gs = self._read_client(Path("settings") / "GameSettings.java")
        self.assertEqual(18, gs.count('"key.categories.xaerominimap"'))
        for field, default_key in (
            ("keyBindXmSettings", "KEY_Y"), ("keyBindXmEnlarge", "KEY_Z"),
            ("keyBindXmNewWaypoint", "KEY_B"), ("keyBindXmWaypoints", "KEY_U"),
            ("keyBindXmZoomIn", "KEY_I"), ("keyBindXmZoomOut", "KEY_O"),
            ("keyBindXmQuickWaypoint", "KEY_ADD"),
        ):
            self.assertIn(field, gs)
            self.assertIn("KeyboardConstants." + default_key, gs)
        self.assertIn("minimapConfig.readOption(", gs)
        self.assertIn("minimapConfig.writeOptions(", gs)

        self.assertIn("parGuiButton.id == 121", self._read_client(Path("gui") / "GuiOptions.java"))
        self.assertIn("parGuiButton.id == 203", self._read_client(Path("gui") / "GuiVideoSettings.java"))
        pause = self._read_client(Path("gui") / "GuiIngameMenu.java")
        self.assertIn("new GuiButton(8,", pause)
        self.assertIn("new GuiButton(9,", pause)
        self.assertIn("MinimapAPI.appendF3Info(", self._read_client(Path("gui") / "GuiOverlayDebug.java"))

    def test_ten_gui_screens_present(self):
        gui_dir = XAERO_DIR / "gui"
        screens = [
            "GuiMinimapScreen.java", "GuiMinimapSettings.java", "GuiMinimapPosition.java",
            "GuiMinimapEditWaypoint.java", "GuiMinimapWaypoints.java", "GuiMinimapAbout.java",
            "GuiMinimapTextPrompt.java", "GuiMinimapSlider.java", "GuiMinimapOptionButton.java",
            "MinimapGuiUtil.java",
        ]
        for s in screens:
            self.assertTrue((gui_dir / s).is_file(), s)

    def test_config_spec_matches_generated_option_count(self):
        self.assertEqual(8, len(config_spec.GROUPS))
        self.assertGreaterEqual(len(config_spec.OPTIONS), 120)
        for o in config_spec.OPTIONS:
            if o["type"] == config_spec.T_ENUM:
                self.assertEqual(len(o["values"]) - 1, o["max"], o["field"])
            if o["type"] in (config_spec.T_ENUM, config_spec.T_INT, config_spec.T_FLOAT):
                self.assertLessEqual(o["min"], o["default"], o["field"])
                self.assertLessEqual(o["default"], o["max"], o["field"])
        radar_slugs = {c[0] for c in config_spec.RADAR_CATEGORIES}
        self.assertIn("players", radar_slugs)
        self.assertIn("hostile", radar_slugs)


class MinimapRadarPresetTests(unittest.TestCase):
    """Radar presets: Players Only, Players + Hostile Mobs, All Entities."""

    @classmethod
    def setUpClass(cls):
        cls.preset_opt = next(
            o for o in config_spec.OPTIONS if o["field"] == "radarPreset"
        )
        cls.config_java = (XAERO_DIR / "MinimapConfig.java").read_text(encoding="utf-8")
        cls.settings_java = (XAERO_DIR / "gui" / "GuiMinimapSettings.java").read_text(
            encoding="utf-8"
        )

    def test_preset_option_is_first_radar_row(self):
        self.assertEqual("xmRadarPreset", self.preset_opt["key"])
        self.assertEqual(config_spec.GROUP_RADAR, self.preset_opt["group"])
        self.assertEqual(config_spec.T_ENUM, self.preset_opt["type"])
        self.assertEqual(0, self.preset_opt["default"])
        self.assertEqual(
            [
                "minimap.value.radarPreset.custom",
                "minimap.value.radarPreset.players",
                "minimap.value.radarPreset.playersHostile",
                "minimap.value.radarPreset.all",
            ],
            self.preset_opt["values"],
        )
        radar_fields = [
            o["field"] for o in config_spec.OPTIONS if o["group"] == config_spec.GROUP_RADAR
        ]
        self.assertEqual("radarPreset", radar_fields[0])

    def test_preset_table_masks_match_categories(self):
        slugs = [c[0] for c in config_spec.RADAR_CATEGORIES]
        self.assertEqual(
            ["players", "friendly", "hostile", "tamed", "items", "other"], slugs
        )
        presets = {slug: (mask, frames) for slug, mask, frames in config_spec.RADAR_PRESETS}
        self.assertEqual(["custom", "players", "playersHostile", "all"], list(presets))
        self.assertIsNone(presets["custom"][0])
        self.assertEqual(
            (True, False, False, False, False, False), presets["players"][0]
        )
        self.assertEqual(
            (True, False, True, False, False, False), presets["playersHostile"][0]
        )
        self.assertEqual((True,) * len(slugs), presets["all"][0])
        self.assertTrue(presets["all"][1], "All Entities must include item frames")
        for mask, _ in presets.values():
            if mask is not None:
                self.assertEqual(len(slugs), len(mask))

    def test_generated_config_has_preset_api(self):
        for needle in (
            "RADAR_PRESET_CUSTOM = 0",
            "RADAR_PRESET_PLAYERS = 1",
            "RADAR_PRESET_PLAYERS_HOSTILE = 2",
            "RADAR_PRESET_ALL = 3",
            "RADAR_PRESET_COUNT = 4",
            "public int getRadarPreset()",
            "public void applyRadarPreset(int preset)",
            "public void syncRadarPreset()",
            "setRadarEnabledMask(true, false, false, false, false, false)",
            "setRadarEnabledMask(true, false, true, false, false, false)",
            "setRadarEnabledMask(true, true, true, true, true, true)",
            "xmRadarPreset:",
        ):
            self.assertIn(needle, self.config_java)

    def test_gui_applies_preset_and_syncs_on_manual_toggle(self):
        self.assertIn("def.id == MinimapConfig.OPT_RADAR_PRESET", self.settings_java)
        self.assertIn("cfg.applyRadarPreset(", self.settings_java)
        self.assertIn("this.cfg.syncRadarPreset();", self.settings_java)

    def test_preset_translations_exist(self):
        keys = [
            "minimap.option.radarPreset",
            "minimap.tooltip.radarPreset",
            "minimap.value.radarPreset.custom",
            "minimap.value.radarPreset.players",
            "minimap.value.radarPreset.playersHostile",
            "minimap.value.radarPreset.all",
        ]
        for key in keys:
            self.assertIn(key, custom_translations.EN_CUSTOM, key)
            self.assertIn(key, custom_translations.PT_CUSTOM, key)
            self.assertNotEqual(
                custom_translations.EN_CUSTOM[key],
                custom_translations.PT_CUSTOM[key],
                key,
            )


if __name__ == "__main__":
    unittest.main()
