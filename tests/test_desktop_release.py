"""Offline packaging tests; no JDK or Windows runner required."""
import importlib.util
import os
import re
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location('desktop_build', ROOT / 'scripts/build-desktop.py')
desktop_build = importlib.util.module_from_spec(spec)
spec.loader.exec_module(desktop_build)


class DesktopLineCountTest(unittest.TestCase):
    def test_line_endings_and_invalid_splashes(self):
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory) / 'Game.java'
            for data, expected in ((b'', 0), (b'one', 1), (b'a\r\nb\rc\n', 3)):
                source.write_bytes(data)
                self.assertEqual(desktop_build.count_lines(source), expected)
            source.write_bytes(b'first\nsecond')
            self.assertEqual(desktop_build.count_lines(source), 2)
        for data in (b'no splash', b'1 lines of code!\n2 lines of code!\n'):
            with self.assertRaises(ValueError):
                desktop_build.splash_with_count(data, 9)


@unittest.skipIf(os.name == 'nt', 'the mock compiler is a POSIX script')
class DesktopReleaseTest(unittest.TestCase):
    def test_jar_contains_launcher_metadata_dependencies_natives_and_resources(self):
        with tempfile.TemporaryDirectory(prefix='kuack test ') as directory:
            temp = Path(directory)
            javac = temp / 'java'
            javac.write_text('''#!/usr/bin/env python3
import pathlib, sys
args = sys.argv[1:]
out = pathlib.Path(args[args.index('-d') + 1])
path = out / 'kuack/release/ReleaseLauncher.class'
path.parent.mkdir(parents=True)
path.write_bytes(b'mock class')
assert pathlib.Path(args[-1][1:]).is_file()
''')
            javac.chmod(0o755)
            output = temp / 'out dir' / 'client.jar'
            env = dict(os.environ, PATH=str(temp) + os.pathsep + os.environ['PATH'])
            subprocess.run([sys.executable, str(ROOT / 'scripts/build-desktop.py'),
                            '--output', str(output)], check=True, env=env, cwd=temp)
            with zipfile.ZipFile(output) as jar:
                self.assertIn(b'Main-Class: kuack.release.ReleaseLauncher', jar.read('META-INF/MANIFEST.MF'))
                self.assertIn('kuack/release/ReleaseLauncher.class', jar.namelist())
                with jar.open('desktop-runtime.zip') as runtime_data, zipfile.ZipFile(runtime_data) as runtime:
                    names = set(runtime.namelist())
                    self.assertIn('deps/lwjgl.jar', names)
                    self.assertIn('glfw.dll', names)
                    self.assertIn('libglfw.so', names)
                    self.assertIn('resources/pack.mcmeta', names)
                    splash_path = ROOT / 'sources/resources/assets/minecraft/texts/splashes.txt'
                    original = splash_path.read_bytes()
                    paths = list((ROOT / 'sources/main/java/net').rglob('*.java'))
                    paths += list((ROOT / 'sources/lwjgl/java').rglob('*.java'))
                    expected_count = sum(len(path.read_bytes().splitlines()) for path in paths)
                    expected = re.sub(rb'(?m)^[0-9]+ lines of code!(?=\r?$)',
                                      str(expected_count).encode() + b' lines of code!', original)
                    self.assertEqual(runtime.read('resources/assets/minecraft/texts/splashes.txt'), expected)
                    self.assertEqual(splash_path.read_bytes(), original)
                    self.assertNotIn('deps/CompileEPK.jar', names)


if __name__ == '__main__':
    unittest.main()
