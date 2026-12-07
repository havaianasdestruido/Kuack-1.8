"""Native, client-side entity visibility culling wiring checks."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
GAME_SETTINGS = ROOT / "sources/main/java/net/minecraft/client/settings/GameSettings.java"
VIDEO_SETTINGS = ROOT / "sources/main/java/net/minecraft/client/gui/GuiVideoSettings.java"
RENDER_GLOBAL = ROOT / "sources/main/java/net/minecraft/client/renderer/RenderGlobal.java"
EN_US = ROOT / "sources/resources/assets/minecraft/lang/en_US.lang"
PT_BR = ROOT / "sources/setup/workspace_template/javascript/lang/pt_BR.lang"


class EntityCullingTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.settings = GAME_SETTINGS.read_text(encoding="utf-8")
        cls.video = VIDEO_SETTINGS.read_text(encoding="utf-8")
        cls.renderer = RENDER_GLOBAL.read_text(encoding="utf-8")

    def test_toggle_is_saved_and_available_in_video_options(self):
        self.assertIn("public boolean entityCulling = true;", self.settings)
        self.assertIn('if (astring[0].equals("entityCulling"))', self.settings)
        self.assertIn('printwriter.println("entityCulling:" + this.entityCulling);', self.settings)
        self.assertIn('ENTITY_CULLING("options.entityCulling", false, true)', self.settings)
        self.assertIn("GameSettings.Options.ENTITY_CULLING", self.video)

    def test_line_of_sight_culling_is_conservative_and_budgeted(self):
        self.assertIn("this.entityCullingBudget = 8;", self.renderer)
        self.assertIn("this.entityCullingFrame - entry.lastCheckFrame <= 10", self.renderer)
        self.assertIn("this.isSightLineBlocked(eyePosition, centerX, centerY, centerZ)", self.renderer)
        self.assertIn("this.isSightLineBlocked(eyePosition, box.maxX - insetX, centerY, centerZ)", self.renderer)
        self.assertIn(".getBlock().isOpaqueCube()", self.renderer)
        self.assertIn("this.mc.gameSettings.thirdPersonView != 0", self.renderer)
        self.assertIn("!entityOccluded && entity2 instanceof EntityWitherSkull", self.renderer)

    def test_english_and_portuguese_labels_exist(self):
        self.assertIn("options.entityCulling=Entity Culling", EN_US.read_text(encoding="utf-8"))
        self.assertIn("options.entityCulling=Corte de Entidades", PT_BR.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
