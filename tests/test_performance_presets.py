"""Performance presets configuration, UI, persistence, and engine hook tests.

These tests are CI-friendly (no JDK required): they parse the Java source
files and language resources directly to verify preset definitions, ordering,
GameSettings serialization, GUI wiring, translation coverage, and rendering
hooks.
"""
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def rel(*parts):
    return os.path.join(ROOT, *parts)


def read(path):
    with open(path, "r", encoding="utf-8") as f:
        return f.read()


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


def parse_typed_array(java_src, elem_type, field_name):
    m = re.search(
        r"%s\s*=\s*new\s+%s\[\]\s*\{([^}]+)\}" % (
            re.escape(field_name), re.escape(elem_type)),
        java_src,
        re.DOTALL,
    )
    if not m:
        raise AssertionError("Could not find %s[] %s" % (elem_type, field_name))
    return [tok.strip() for tok in m.group(1).split(",") if tok.strip()]


def parse_int_array(java_src, field_name):
    return parse_typed_array(java_src, "int", field_name)


def parse_boolean_array(java_src, field_name):
    return [tok == "true" for tok in parse_typed_array(java_src, "boolean", field_name)]


def parse_string_array(java_src, field_name):
    m = re.search(
        r"%s\s*=\s*new\s+String\[\]\s*\{([^}]+)\}" % re.escape(field_name),
        java_src,
        re.DOTALL,
    )
    if not m:
        raise AssertionError("Could not find String[] %s" % field_name)
    return re.findall(r'"([^"]+)"', m.group(1))


class PerformancePresetsTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.presets_src = read(
            rel("sources", "main", "java", "net", "lax1dude", "eaglercraft",
                "v1_8", "PerformancePresets.java"))
        cls.game_settings_src = read(
            rel("sources", "main", "java", "net", "minecraft", "client",
                "settings", "GameSettings.java"))
        cls.video_gui_src = read(
            rel("sources", "main", "java", "net", "minecraft", "client",
                "gui", "GuiVideoSettings.java"))
        cls.presets_gui_src = read(
            rel("sources", "main", "java", "net", "minecraft", "client",
                "gui", "GuiPerformancePresets.java"))
        cls.shader_gui_src = read(
            rel("sources", "main", "java", "net", "lax1dude", "eaglercraft",
                "v1_8", "opengl", "ext", "deferred", "gui",
                "GuiShaderConfig.java"))
        cls.deferred_conf_src = read(
            rel("sources", "main", "java", "net", "lax1dude", "eaglercraft",
                "v1_8", "opengl", "ext", "deferred",
                "EaglerDeferredConfig.java"))
        cls.dh_gui_src = read(
            rel("sources", "main", "java", "net", "minecraft", "client",
                "gui", "GuiDistantHorizons.java"))
        cls.en_us = parse_lang(
            rel("sources", "resources", "assets", "minecraft", "lang",
                "en_US.lang"))

    def test_all_expected_presets_defined_in_order(self):
        self.assertIn("public static final int PRESET_FLEX = 7;",
                      self.presets_src)
        self.assertIn("public static final int PRESET_COUNT = 8;",
                      self.presets_src)
        keys = parse_string_array(self.presets_src, "KEYS")
        self.assertEqual(keys, [
            "bacteria",
            "abacus",
            "arduino_uno_r3",
            "toaster",
            "balanced",
            "high",
            "ultra",
            "flex",
        ])
        self.assertEqual(self.en_us["options.performancePreset.flex"],
                         "wow, is this some kind of flex?")

    def test_preset_tables_have_matching_length_and_monotonic_progression(self):
        expected_count = 8
        for name in ("KEYS", "LANG_KEYS", "TIER_LANG_KEYS", "DESC_LANG_KEYS"):
            self.assertEqual(len(parse_string_array(self.presets_src, name)),
                             expected_count, name)
        for name in ("RENDER_DISTANCE", "AMBIENT_OCCLUSION", "CLOUDS",
                     "PARTICLES", "FXAA", "MIPMAP_LEVELS", "MAX_PARTICLES",
                     "MAX_CHUNK_UPDATES"):
            self.assertEqual(len(parse_int_array(self.presets_src, name)),
                             expected_count, name)
        for name in ("FANCY_GRAPHICS", "BLOCK_ALTERNATIVES", "ENTITY_SHADOWS",
                     "FOG", "DYNAMIC_LIGHTS", "DISABLE_BLUR", "VIEW_BOBBING",
                     "FNAW_SKINS", "SHADERS", "TEXTURE_ANIMATIONS",
                     "SKY_EXTRAS", "STARS", "WEATHER_RENDER"):
            self.assertEqual(len(parse_boolean_array(self.presets_src, name)),
                             expected_count, name)
        self.assertEqual(len(parse_typed_array(
            self.presets_src, "long", "OVERLAY_REFRESH_MS")), expected_count)
        self.assertEqual(len(parse_typed_array(
            self.presets_src, "float", "TILE_ENTITY_DIST_SCALE")), expected_count)

        render_distances = [int(x) for x in parse_int_array(
            self.presets_src, "RENDER_DISTANCE")]
        max_particles = [int(x) for x in parse_int_array(
            self.presets_src, "MAX_PARTICLES")]
        mipmaps = [int(x) for x in parse_int_array(
            self.presets_src, "MIPMAP_LEVELS")]
        ao = [int(x) for x in parse_int_array(
            self.presets_src, "AMBIENT_OCCLUSION")]

        # Ultra low-end -> absolute maximum should be monotonically non-decreasing
        self.assertEqual(render_distances, sorted(render_distances))
        self.assertEqual(max_particles, sorted(max_particles))
        self.assertEqual(mipmaps, sorted(mipmaps))
        self.assertEqual(ao, sorted(ao))
        self.assertEqual(max_particles[0], 0)  # Bacteria disables particles
        self.assertGreater(render_distances[-1], render_distances[0])

    def test_flex_preset_maximizes_video_shaders_distant_horizons_and_minimap(self):
        # Vanilla render distance equals the GameSettings slider maximum (18 chunks)
        m = re.search(
            r'RENDER_DISTANCE\("options\.renderDistance",\s*true,\s*false,\s*[\d.]+F,\s*([\d.]+)F',
            self.game_settings_src)
        self.assertIsNotNone(m)
        max_render_dist = int(float(m.group(1)))
        render_distances = [int(x) for x in parse_int_array(
            self.presets_src, "RENDER_DISTANCE")]
        self.assertEqual(render_distances[7], max_render_dist)

        # Standard quality tables at max for PRESET_FLEX (index 7)
        self.assertTrue(parse_boolean_array(self.presets_src, "FANCY_GRAPHICS")[7])
        self.assertEqual(int(parse_int_array(self.presets_src, "AMBIENT_OCCLUSION")[7]), 2)
        self.assertEqual(int(parse_int_array(self.presets_src, "CLOUDS")[7]), 2)
        self.assertEqual(int(parse_int_array(self.presets_src, "PARTICLES")[7]), 0)
        self.assertEqual(int(parse_int_array(self.presets_src, "FXAA")[7]), 1)
        self.assertEqual(int(parse_int_array(self.presets_src, "MIPMAP_LEVELS")[7]), 4)
        self.assertTrue(parse_boolean_array(self.presets_src, "BLOCK_ALTERNATIVES")[7])
        self.assertTrue(parse_boolean_array(self.presets_src, "ENTITY_SHADOWS")[7])
        self.assertTrue(parse_boolean_array(self.presets_src, "FOG")[7])
        self.assertTrue(parse_boolean_array(self.presets_src, "DYNAMIC_LIGHTS")[7])
        self.assertFalse(parse_boolean_array(self.presets_src, "DISABLE_BLUR")[7])
        self.assertTrue(parse_boolean_array(self.presets_src, "VIEW_BOBBING")[7])
        self.assertTrue(parse_boolean_array(self.presets_src, "FNAW_SKINS")[7])
        shaders = parse_boolean_array(self.presets_src, "SHADERS")
        self.assertEqual(shaders, [False, False, False, False, False, False, False, True])
        self.assertIn("settings.shaders = SHADERS[presetId];", self.presets_src)
        self.assertIn("settings.fboEnable = true;", self.presets_src)

        # Every persisted option in EaglerDeferredConfig is enabled / maxed
        shader_fields = re.findall(
            r'output\.println\("shaders_deferred_(\w+):"\s*\+\s*(\w+)\);',
            self.deferred_conf_src)
        self.assertEqual(len(shader_fields), 14)
        for _, field in shader_fields:
            if field == "shadowsSun":
                self.assertIn("conf.shadowsSun = 4;", self.presets_src)
            else:
                self.assertIn("conf.%s = true;" % field, self.presets_src)

        # Distant Horizons enabled and set to maximum quality / distance / CPU budget
        for snippet in (
            "dh.enableRendering = true;",
            "dh.rendererMode = DistantHorizonsConfig.RENDERER_DEFAULT;",
            "dh.lodChunkRenderDistanceRadius = 4096;",
            "DistantHorizonsPresets.applyQualityPreset(DistantHorizonsPresets.QUALITY_EXTREME, dh);",
            "DistantHorizonsPresets.applyCpuLoadPreset(DistantHorizonsPresets.CPU_WHOLE_CPU, dh);",
            "dh.noiseDropoff = 0;",
            "dh.noiseSteps = 8;",
            "dh.enableCloudRendering = true;",
            "dh.overrideVanillaGraphicsSettings = true;",
            "dh.lodBiomeBlending = 5;",
            "dh.blocksToIgnore = DistantHorizonsConfig.BLOCKS_NONE;",
            "dh.lodShading = DistantHorizonsConfig.SHADING_ENABLED;",
            "dh.transparency = DistantHorizonsConfig.TRANSPARENCY_COMPLETE;",
            "dh.vanillaFadeMode = DistantHorizonsConfig.FADE_DOUBLE_PASS;",
            "dh.enableCaveCulling = false;",
            "dh.enableDistantGeneration = true;",
            "dh.distantGeneratorPlan = DistantHorizonsConfig.PLAN_CHUNKS;",
            "dh.distantGeneratorMode = DistantHorizonsConfig.MODE_INTERNAL_SERVER;",
            "dh.generationMaxChunkRadius = 0;",
            "dh.beaconRenderHeight = 2048;",
        ):
            self.assertIn(snippet, self.presets_src)

        # Xaero's Minimap visual/update quality maxed
        for snippet in (
            "minimap.minimapEnabled = true;",
            "minimap.safeMode = false;",
            "minimap.terrainSlopes = MinimapConfig.SLOPES_3D;",
            "minimap.antiAliasing = true;",
            "minimap.biomeBlending = true;",
            "minimap.caveDepth = 32;",
            "minimap.entityAmount = 1000;",
            "minimap.entityHeightLimit = 0;",
            "minimap.updateBudgetLevel = 3;",
        ):
            self.assertIn(snippet, self.presets_src)

    def test_flex_preset_runtime_reload_and_custom_transitions(self):
        # Unsupported GPUs keep shaders off without breaking preset application
        self.assertIn("EaglerDeferredPipeline.isSupported()",
                      self.game_settings_src)
        # Re-applying with shaders already enabled clears cache & reloads renderers
        self.assertIn("ShaderSource.clearCache();", self.game_settings_src)
        # Cached Distant Horizons LOD tiles are invalidated when flexing
        self.assertIn("DistantHorizonsAPI.renderer.configSerial++;",
                      self.game_settings_src)
        # Long button label ("wow, is this some kind of flex?") scales to fit
        self.assertIn("fitButtonLabel(btn);", self.presets_gui_src)
        # Editing shader or Distant Horizons settings transitions to Custom
        self.assertIn("mc.gameSettings.performancePreset = PerformancePresets.PRESET_CUSTOM;",
                      self.shader_gui_src)
        self.assertIn("markFlexPresetCustom();", self.dh_gui_src)

    def test_teavm_compatibility_no_threads_or_jvm_only_apis(self):
        for src in (self.presets_src, self.presets_gui_src):
            self.assertNotIn("java.lang.Thread", src)
            self.assertNotIn("new Thread", src)
            self.assertNotIn("java.util.concurrent", src)
            self.assertNotIn("java.nio.file", src)

    def test_en_us_translations_exist_for_all_preset_keys(self):
        required_keys = [
            "options.performancePreset",
            "options.performancePresetsButton",
            "options.performancePresets.title",
            "options.performancePresets.current",
            "options.performancePresets.summary",
            "options.performancePreset.custom",
            "options.performancePreset.custom.tier",
            "options.performancePreset.custom.desc",
        ]
        for key in parse_string_array(self.presets_src, "KEYS"):
            required_keys.extend([
                "options.performancePreset." + key,
                "options.performancePreset." + key + ".tier",
                "options.performancePreset." + key + ".desc",
            ])

        for lang_key in required_keys:
            self.assertIn(lang_key, self.en_us,
                          "en_US.lang is missing %s" % lang_key)
            self.assertTrue(self.en_us[lang_key].strip(),
                            "en_US.lang has empty value for %s" % lang_key)

    def test_game_settings_persistence_and_application(self):
        self.assertIn("public int performancePreset = PerformancePresets.DEFAULT_PRESET;",
                      self.game_settings_src)
        self.assertIn("public void applyPerformancePreset(int presetId)",
                      self.game_settings_src)
        self.assertIn('if (astring[0].equals("performancePreset")',
                      self.game_settings_src)
        self.assertIn('printwriter.println("performancePreset:" + PerformancePresets.getKey(this.performancePreset));',
                      self.game_settings_src)
        self.assertIn('PERFORMANCE_PRESET("options.performancePreset", false, false)',
                      self.game_settings_src)
        self.assertIn("isPresetManagedOption(parOptions)",
                      self.game_settings_src)

    def test_default_preset_is_arduino_uno_r3(self):
        self.assertIn("public static final int DEFAULT_PRESET = PRESET_ARDUINO_UNO_R3;",
                      self.presets_src)
        self.assertIn("public int performancePreset = PerformancePresets.DEFAULT_PRESET;",
                      self.game_settings_src)

    def test_default_preset_applied_only_without_explicit_choice(self):
        # First run (no saved options): apply default and persist it.
        self.assertIn("PerformancePresets.applyToSettings(PerformancePresets.DEFAULT_PRESET, this);",
                      self.game_settings_src)
        self.assertIn("this.saveOptions();", self.game_settings_src)
        # Saved options: track whether an explicit preset was found so the
        # default never overwrites a user's choice.
        self.assertIn("boolean presetFound = false;", self.game_settings_src)
        self.assertIn("presetFound = true;", self.game_settings_src)
        self.assertIn("if (!presetFound) {", self.game_settings_src)
        # Legacy saves with customized video settings are preserved as
        # Custom instead of being overwritten by the default.
        self.assertIn("this.performancePreset = PerformancePresets.PRESET_CUSTOM;",
                      self.game_settings_src)

    def test_gui_wiring(self):
        self.assertIn("new GuiPerformancePresets(this, this.guiGameSettings)",
                      self.video_gui_src)
        self.assertIn("options.performancePresetsButton",
                      self.video_gui_src)
        self.assertIn("this.guiGameSettings.applyPerformancePreset(presetId);",
                      self.presets_gui_src)

    def test_engine_performance_hooks_wired(self):
        hooks = {
            rel("sources", "main", "java", "net", "minecraft", "client",
                "particle", "EffectRenderer.java"): "PerformancePresets.getMaxParticles",
            rel("sources", "main", "java", "net", "minecraft", "client",
                "renderer", "texture", "TextureMap.java"): "PerformancePresets.areTextureAnimationsEnabled",
            rel("sources", "main", "java", "net", "minecraft", "client",
                "renderer", "RenderGlobal.java"): "PerformancePresets.shouldRenderSkyExtras",
            rel("sources", "main", "java", "net", "minecraft", "client",
                "renderer", "EntityRenderer.java"): "PerformancePresets.shouldRenderWeather",
            rel("sources", "main", "java", "net", "minecraft", "client",
                "renderer", "tileentity", "TileEntityRendererDispatcher.java"): "PerformancePresets.getTileEntityDistanceScale",
            rel("sources", "main", "java", "net", "lax1dude", "eaglercraft",
                "v1_8", "minecraft", "ChunkUpdateManager.java"): "PerformancePresets.getMaxChunkUpdatesPerFrame",
        }
        for path, expected in hooks.items():
            src = read(path)
            self.assertIn(expected, src, "%s missing %s" % (path, expected))


if __name__ == "__main__":
    unittest.main()
