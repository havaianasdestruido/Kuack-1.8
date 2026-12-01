import pathlib
import shutil
import subprocess
import tempfile
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
JAVA = ROOT / 'sources/main/java'
PKG = JAVA / 'net/lax1dude/eaglercraft/v1_8'


class ClientIdentityTests(unittest.TestCase):
    @unittest.skipUnless(shutil.which("java") and shutil.which("javac"), "requires JDK")
    def test_identity_values(self):
        # Exercise the actual Java implementation with both choices.
        with tempfile.TemporaryDirectory() as tmp:
            runner = pathlib.Path(tmp) / 'IdentityTest.java'
            runner.write_text('''
import net.lax1dude.eaglercraft.v1_8.ClientIdentity;
public class IdentityTest {
    public static void main(String[] args) {
        if (!ClientIdentity.getMinecraftBrand(true).equals("eagler") ||
            !ClientIdentity.getMinecraftBrand(false).equals("vanilla") ||
            !ClientIdentity.getEaglerHandshakeBrand(true).equals("Kuack") ||
            !ClientIdentity.getEaglerHandshakeBrand(false).equals("EaglercraftX"))
            throw new AssertionError("incorrect identity");
    }
}
''')
            subprocess.run(['javac', '-d', tmp, str(PKG / 'EaglercraftVersion.java'),
                            str(PKG / 'ClientIdentity.java'), str(runner)], check=True)
            subprocess.run(['java', '-cp', tmp, 'IdentityTest'], check=True)

    def test_setting_and_network_wiring(self):
        settings = (JAVA / 'net/minecraft/client/settings/GameSettings.java').read_text()
        self.assertIn('boolean reportCrackedClient = true', settings)
        self.assertIn('this.reportCrackedClient = !this.reportCrackedClient', settings)
        self.assertIn('return this.reportCrackedClient;', settings)
        self.assertIn('astring[0].equals("reportCrackedClient")', settings)
        self.assertIn('"reportCrackedClient:" + this.reportCrackedClient', settings)
        self.assertIn('REPORT_CRACKED_CLIENT("options.reportCrackedClient", false, true)', settings)
        options = (JAVA / 'net/minecraft/client/gui/GuiOptions.java').read_text()
        self.assertIn('GameSettings.Options.REPORT_CRACKED_CLIENT', options)
        brand = (JAVA / 'net/minecraft/client/ClientBrandRetriever.java').read_text()
        self.assertIn('ClientIdentity.getMinecraftBrand(reportCrackedClient)', brand)
        handshake = (PKG / 'socket/ConnectionHandshake.java').read_text()
        self.assertIn('ClientIdentity.getEaglerHandshakeBrand(reportCrackedClient)', handshake)
        self.assertIn('d.writeBoolean(password != null)', handshake)
        lang = (ROOT / 'sources/resources/assets/minecraft/lang/en_US.lang').read_text()
        self.assertIn('options.reportCrackedClient=', lang)


if __name__ == '__main__':
    unittest.main()
