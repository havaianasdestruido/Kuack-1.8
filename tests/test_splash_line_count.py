"""Exercise the shipped compiler's line count and the real EPK merge offline."""
import gzip
import os
from pathlib import Path
import shutil
import struct
import subprocess
import tempfile
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[1]
JAR = ROOT / 'buildtools/BuildTools.jar'
ECJ = ROOT / 'buildtools/deps/eclipse-formatter.jar'
EPK = ROOT / 'sources/setup/workspace_template/desktopRuntime/CompileEPK.jar'
PACKAGE = 'net.lax1dude.eaglercraft.v1_8.buildtools.gui'


@unittest.skipUnless(shutil.which('java') and os.name != 'nt', 'requires Java and a POSIX shell')
class SplashLineCountTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.java = shutil.which('java')
        # Compile a tiny driver against the shipped jar; ECJ is bundled, so javac
        # need not be installed. The fake compiler isolates discovery/counting.
        driver = self.root / 'Driver.java'
        driver.write_text('''import java.io.File;
import net.lax1dude.eaglercraft.v1_8.buildtools.gui.JavaC;
import net.lax1dude.eaglercraft.v1_8.buildtools.gui.SplashLines;
public class Driver {
  public static void main(String[] args) throws Exception {
    File root = new File(args[0]);
    JavaC.jdkHome = new File(root, "jdk");
    int result = JavaC.runJavaC(new File(root, "mc.jar"), new File(root, "classes"),
        new File(root, "tmp"), new String[0], new File(root, "sources/main/java"),
        new File(root, "sources/teavm/java"));
    if(result != 0) throw new RuntimeException("fake compiler failed");
    System.out.println("COUNT=" + JavaC.getGameSourceLines());
    SplashLines.createOverlay(root, new File(root, "tmp"), JavaC.getGameSourceLines());
  }
}''')
        subprocess.run([self.java, '-cp', str(ECJ), 'org.eclipse.jdt.internal.compiler.batch.Main',
                        '-proc:none', '-source', '8', '-target', '8', '-cp', str(JAR),
                        '-d', str(self.root), str(driver)], check=True, capture_output=True)
        fake = self.root / 'jdk/bin/javac'
        fake.parent.mkdir(parents=True)
        fake.write_text('#!/bin/sh\nexit 0\n')
        fake.chmod(0o755)
        self.splash = self.root / 'sources/resources/assets/minecraft/texts/splashes.txt'
        self.splash.parent.mkdir(parents=True)
        self.original = b'Other splash!\r\n4815162342 lines of code!\r\nBye!\r\n'
        self.splash.write_bytes(self.original)
        (self.root / 'sources/main/java').mkdir(parents=True)
        (self.root / 'sources/teavm/java').mkdir(parents=True)

    def write_source(self, path, data):
        path = self.root / path
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)

    def run_driver(self, check=True):
        return subprocess.run([self.java, '-cp', os.pathsep.join([str(self.root), str(JAR)]),
                               'Driver', str(self.root)], capture_output=True, text=True, check=check)

    def test_count_and_real_epk_overlay(self):
        # Includes an unterminated final line, empty file, CR-only and CRLF,
        # including CRLF split across the 16 KiB read-buffer boundary.
        self.write_source('sources/main/java/net/minecraft/Game.java', b'x' * 16383 + b'\r\ny\rfinal')
        self.write_source('sources/main/java/net/lax1dude/Empty.java', b'')
        self.write_source('sources/main/java/com/library/Lib.java', b'not\ngame\n')
        self.write_source('sources/main/java/net/minecraft/ignored.txt', b'not java\n')
        self.write_source('sources/teavm/java/net/Game.java', b'one\ntwo\n')
        with zipfile.ZipFile(self.root / 'mc.jar', 'w') as archive:
            archive.writestr('net/minecraft/', b'')
            archive.writestr('net/minecraft/Decompiled.java', b'one\r\ntwo\nlast')
            archive.writestr('not-java.txt', b'ignore\n')
        result = self.run_driver()
        self.assertIn('COUNT=8', result.stdout)
        overlay = self.root / 'tmp/splash-overlay/assets/minecraft/texts/splashes.txt'
        expected = self.original.replace(b'4815162342', b'8')
        self.assertEqual(overlay.read_bytes(), expected)
        self.assertEqual(self.splash.read_bytes(), self.original)

        # Compile with the same input order as production, and parse the real
        # output as EPKLoader does (last occurrence of a name wins).
        archive_path = self.root / 'resources.jar'
        with zipfile.ZipFile(archive_path, 'w') as archive:
            archive.writestr('assets/minecraft/texts/splashes.txt', b'jar copy')
        epk_path = self.root / 'assets.epk'
        inputs = os.pathsep.join([str(archive_path), str(self.root / 'sources/resources'),
                                  str(self.root / 'tmp/splash-overlay')])
        subprocess.run([self.java, '-jar', str(EPK), inputs, str(epk_path)],
                       check=True, capture_output=True)
        data = epk_path.read_bytes()
        data = gzip.decompress(data[data.index(b'\x1f\x8b\x08'):-8])
        pos, files = 0, {}
        while data[pos:pos + 4] != b'END$':
            kind = data[pos:pos + 4]
            pos += 4
            name_len = data[pos]
            pos += 1
            name = data[pos:pos + name_len].decode('ascii')
            pos += name_len
            length = struct.unpack_from('>I', data, pos)[0]
            pos += 4
            block = data[pos:pos + length]
            pos += length
            self.assertEqual(data[pos:pos + 1], b'>')
            pos += 1
            if kind == b'FILE':
                self.assertEqual(block[-1:], b':')
                files[name] = block[4:-1]
        self.assertEqual(files['assets/minecraft/texts/splashes.txt'], expected)

    def test_absent_and_duplicate_splash_fail(self):
        for text in (b'no splash\n', b'1 lines of code!\n2 lines of code!\n'):
            self.splash.write_bytes(text)
            result = self.run_driver(check=False)
            self.assertNotEqual(result.returncode, 0)
            self.assertIn('lines-of-code splash', result.stderr)
            self.assertEqual(self.splash.read_bytes(), text)

    def test_in_repo_without_decompiled_jar(self):
        self.write_source('sources/main/java/net/minecraft/Game.java', b'one\ntwo')
        self.write_source('sources/teavm/java/Game.java', b'one\n')
        self.assertIn('COUNT=3', self.run_driver().stdout)


if __name__ == '__main__':
    unittest.main()
