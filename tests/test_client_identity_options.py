"""Checks for client handshake identity/reporting controls and persistence."""
import os
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def read(*parts):
    with open(os.path.join(ROOT, *parts), encoding="utf-8") as source:
        return source.read()


class ClientIdentityOptionsTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.settings = read("sources", "main", "java", "net", "minecraft", "client",
                            "settings", "GameSettings.java")
        cls.handshake = read("sources", "main", "java", "net", "lax1dude", "eaglercraft",
                             "v1_8", "socket", "ConnectionHandshake.java")
        cls.menu = read("sources", "main", "java", "net", "minecraft", "client", "gui",
                        "GuiOptions.java")
        cls.screen = read("sources", "main", "java", "net", "minecraft", "client", "gui",
                          "GuiClientIdentityOptions.java")
        cls.lang = read("sources", "resources", "assets", "minecraft", "lang", "en_US.lang")

    def test_reporting_and_spoof_settings_default_and_persist(self):
        self.assertIn("public boolean reportCrackedStatus = true;", self.settings)
        self.assertIn("public boolean spoofOfficialClient = false;", self.settings)
        for key in ("reportCrackedStatus", "spoofOfficialClient"):
            self.assertIn('astring[0].equals("%s")' % key, self.settings)
            self.assertIn('println("%s:" + this.%s)' % (key, key), self.settings)

    def test_handshake_uses_opt_in_identity_override_and_cracked_marker(self):
        self.assertIn("mc.gameSettings.spoofOfficialClient", self.handshake)
        self.assertIn("EaglercraftVersion.projectOriginName : EaglercraftVersion.projectForkName", self.handshake)
        self.assertIn("mc.gameSettings.reportCrackedStatus", self.handshake)
        self.assertIn('clientVers += " (cracked)";', self.handshake)
        self.assertIn("d.writeBoolean(password != null);", self.handshake,
                      "The setting must not weaken or alter password/authentication negotiation")

    def test_controls_are_available_and_warn_about_responsible_use(self):
        self.assertIn("new GuiClientIdentityOptions", self.menu)
        self.assertIn("reportCrackedStatus = !this.gameSettings.reportCrackedStatus", self.screen)
        self.assertIn("spoofOfficialClient = !this.gameSettings.spoofOfficialClient", self.screen)
        self.assertIn("Follow server rules", self.lang)
        for key in ("kuack.identity.reportCracked", "kuack.identity.officialSpoof",
                    "kuack.identity.warning1", "kuack.identity.warning2"):
            self.assertIn(key + "=", self.lang)


if __name__ == "__main__":
    unittest.main()
