"""Global lighting option wiring, persistence, rendering, and translations."""
import os
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def read(*parts):
    with open(os.path.join(ROOT, *parts), "r", encoding="utf-8") as source:
        return source.read()


def parse_lang(*parts):
    values = {}
    for line in read(*parts).splitlines():
        if line and not line.startswith("#") and "=" in line:
            key, _, value = line.partition("=")
            values[key] = value
    return values


def method_body(source, signature):
    start = source.index(signature)
    brace = source.index("{", start)
    depth = 0
    for index in range(brace, len(source)):
        if source[index] == "{":
            depth += 1
        elif source[index] == "}":
            depth -= 1
            if depth == 0:
                return source[brace + 1:index]
    raise AssertionError("Unterminated method: " + signature)


class GlobalLightingTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.settings = read("sources", "main", "java", "net", "minecraft", "client",
                            "settings", "GameSettings.java")
        cls.video_gui = read("sources", "main", "java", "net", "minecraft", "client",
                             "gui", "GuiVideoSettings.java")
        cls.renderer = read("sources", "main", "java", "net", "minecraft", "client",
                            "renderer", "EntityRenderer.java")
        cls.english = parse_lang("sources", "resources", "assets", "minecraft", "lang",
                                 "en_US.lang")
        cls.portuguese = parse_lang("sources", "setup", "workspace_template", "javascript",
                                    "lang", "pt_BR.lang")

    def test_video_settings_toggle_defaults_on_and_is_boolean(self):
        self.assertIn("public boolean enableGlobalLighting = true;", self.settings)
        self.assertIn('GLOBAL_LIGHTING("options.globalLighting", false, true)', self.settings)
        self.assertIn("GameSettings.Options.GLOBAL_LIGHTING", self.video_gui)
        self.assertIn("case GLOBAL_LIGHTING:\n\t\t\treturn this.enableGlobalLighting;", self.settings)

    def test_toggle_refreshes_lightmap_work(self):
        set_option = method_body(self.settings, "public void setOptionValue(")
        self.assertIn("this.enableGlobalLighting = !this.enableGlobalLighting;", set_option)
        self.assertIn("this.mc.entityRenderer.onGlobalLightingChanged();", set_option)
        changed = method_body(self.renderer, "public void onGlobalLightingChanged()")
        self.assertIn("this.lightmapUpdateNeeded = this.mc.gameSettings.enableGlobalLighting;", changed)

    def test_setting_is_saved_and_loaded(self):
        self.assertIn('astring[0].equals("globalLighting")', self.settings)
        self.assertIn('this.enableGlobalLighting = astring[1].equals("true");', self.settings)
        self.assertIn('printwriter.println("globalLighting:" + this.enableGlobalLighting);', self.settings)

    def test_disabled_setting_skips_lightmap_and_torch_updates(self):
        update_lightmap = method_body(self.renderer, "private void updateLightmap(float partialTicks)")
        self.assertIn("if (!this.mc.gameSettings.enableGlobalLighting)", update_lightmap)
        self.assertIn("this.lightmapUpdateNeeded = false;", update_lightmap)
        update_renderer = method_body(self.renderer, "public void updateRenderer()")
        self.assertIn("if (this.mc.gameSettings.enableGlobalLighting)", update_renderer)
        self.assertIn("this.updateTorchFlicker();", update_renderer)
        self.assertIn("this.disableLightmap();\n\t\t\treturn;", method_body(
            self.renderer, "public void enableLightmap()"))
        self.assertIn("disableLightmapStatic();\n\t\t\treturn;", method_body(
            self.renderer, "public static void enableLightmapStatic()"))

    def test_setting_has_english_and_brazilian_portuguese_labels(self):
        self.assertEqual(self.english["options.globalLighting"], "Global Lighting")
        self.assertEqual(self.portuguese["options.globalLighting"], "Iluminação Global")


if __name__ == "__main__":
    unittest.main()
