"""Offline packaging tests; no JDK or Windows runner required."""
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
import zipfile

ROOT = Path(__file__).resolve().parents[1]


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
                    self.assertNotIn('deps/CompileEPK.jar', names)


if __name__ == '__main__':
    unittest.main()
