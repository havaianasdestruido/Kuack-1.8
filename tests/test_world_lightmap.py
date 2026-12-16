"""Checks for the rendering-only world lightmap toggle."""
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def read(path):
    return (ROOT / path).read_text(encoding="utf-8")


class WorldLightmapTests(unittest.TestCase):
    def test_option_is_persisted_and_accessible(self):
        settings = read('sources/main/java/net/minecraft/client/settings/GameSettings.java')
        video = read('sources/main/java/net/minecraft/client/gui/GuiVideoSettings.java')
        self.assertIn('public boolean worldLightmap = true;', settings)
        self.assertIn('this.worldLightmap = !this.worldLightmap;', settings)
        self.assertIn('return this.worldLightmap;', settings)
        self.assertIn('this.worldLightmap = astring[1].equals("true");', settings)
        self.assertIn('println("worldLightmap:" + this.worldLightmap)', settings)
        self.assertIn('GameSettings.Options.WORLD_LIGHTMAP', video)
        self.assertIn('options.worldLightmap=World Lightmap', read('sources/resources/assets/minecraft/lang/en_US.lang'))

    def test_neutral_texture_is_uploaded_once_and_normal_lightmap_restored(self):
        renderer = read('sources/main/java/net/minecraft/client/renderer/EntityRenderer.java')
        method = renderer[renderer.index('private void updateLightmap('):renderer.index('private float getNightVisionBrightness(')]
        neutral = method[method.index('if (!this.mc.gameSettings.worldLightmap)'):method.index('if (this.fullbrightLightmapUploaded)')]
        self.assertIn('if (!this.fullbrightLightmapUploaded)', neutral)
        self.assertIn('Arrays.fill(this.lightmapColors, 0xffffffff)', neutral)
        self.assertIn('this.lightmapTexture.updateDynamicTexture()', neutral)
        self.assertIn('return;', neutral)
        self.assertIn('this.lightmapUpdateNeeded = true;', method[method.index('if (this.fullbrightLightmapUploaded)'):])


if __name__ == '__main__':
    unittest.main()
