"""Regression checks for opt-in network identity settings and packet wiring."""
import pathlib
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
JAVA = ROOT / "sources/main/java"


def source(path):
    return (JAVA / path).read_text(encoding="utf-8")


class NetworkIdentityTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.settings = source("net/minecraft/client/settings/GameSettings.java")
        cls.screen = source("net/minecraft/client/gui/GuiNetworkIdentity.java")
        cls.options = source("net/minecraft/client/gui/GuiOptions.java")
        cls.handshake = source("net/lax1dude/eaglercraft/v1_8/socket/ConnectionHandshake.java")
        cls.play = source("net/minecraft/client/network/NetHandlerPlayClient.java")
        cls.brand = source("net/minecraft/client/ClientBrandRetriever.java")
        cls.lang = (ROOT / "sources/resources/assets/minecraft/lang/en_US.lang").read_text(encoding="utf-8")

    def test_settings_default_off_and_round_trip(self):
        for name in ("spoofVanillaBrand", "spoofOfficialEaglerBrand"):
            self.assertIn("public boolean " + name + " = false;", self.settings)
            self.assertIn('astring[0].equals("' + name + '")', self.settings)
            self.assertIn('this.' + name + ' = astring[1].equals("true");', self.settings)
            self.assertIn('printwriter.println("' + name + ':" + this.' + name + ');', self.settings)
            self.assertIn('settings.' + name + ' = !settings.' + name, self.screen)
        self.assertEqual(self.screen.count("settings.saveOptions();"), 2)

    def test_handshake_spoofs_only_brand(self):
        self.assertIn('mc.gameSettings.spoofOfficialEaglerBrand', self.handshake)
        self.assertIn('? EaglercraftVersion.projectOriginName : EaglercraftVersion.projectForkName', self.handshake)
        self.assertIn('d.writeByte(clientBrand.length());', self.handshake)
        self.assertIn('d.writeBytes(clientBrand);', self.handshake)
        self.assertIn('String clientVers = EaglercraftVersion.projectOriginVersion;', self.handshake)
        self.assertIn('d.writeBoolean(password != null);', self.handshake)

    def test_vanilla_brand_only_in_remote_play_packet(self):
        self.assertIn('new C17PacketCustomPayload("MC|Brand"', self.play)
        self.assertIn('!this.netManager.isLocalChannel() && this.gameController.gameSettings.spoofVanillaBrand', self.play)
        self.assertIn('? "vanilla" : ClientBrandRetriever.getClientModName()', self.play)
        self.assertIn('return "eagler";', self.brand)

    def test_screen_is_accessible_and_warns(self):
        self.assertIn('new GuiNetworkIdentity(this, this.game_settings_1)', self.options)
        for key in ("options.networkIdentity", "options.networkIdentity.vanilla",
                    "options.networkIdentity.eagler", "options.networkIdentity.warning"):
            self.assertIn(key + "=", self.lang)
            self.assertIn('"' + key + '"', self.screen)
        self.assertIn('this.mc.displayGuiScreen(parent);', self.screen)
        self.assertIn('keyCode == 1', self.screen)
        self.assertIn('do not authenticate your account', self.lang)
        self.assertIn('may be banned', self.lang)


if __name__ == "__main__":
    unittest.main()
