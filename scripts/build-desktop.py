#!/usr/bin/env python3
"""Compile the LWJGL client and package its runtime in one executable JAR."""
import argparse
import os
import re
from pathlib import Path
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parent.parent
RUNTIME = ROOT / 'sources/setup/workspace_template/desktopRuntime'
MAIN = 'kuack.release.ReleaseLauncher'
SPLASH_PATH = 'assets/minecraft/texts/splashes.txt'
SPLASH_LINE = re.compile(rb'(?m)^[0-9]+ lines of code!(?=\r?$)')


def count_lines(path):
    # Read each file once; CRLF is one line and a final unterminated line
    # still counts. No per-line objects or decoding are needed.
    data = path.read_bytes()
    return (data.count(b'\n') + data.count(b'\r') - data.count(b'\r\n')
            + bool(data and data[-1:] not in (b'\r', b'\n')))


def splash_with_count(data, count):
    if len(SPLASH_LINE.findall(data)) != 1:
        raise ValueError('Expected exactly one lines-of-code splash')
    return SPLASH_LINE.sub(str(count).encode('ascii') + b' lines of code!', data)


def build(output):
    output = output.resolve()
    output.parent.mkdir(parents=True, exist_ok=True)
    sources = sorted((ROOT / 'sources/main/java').rglob('*.java'))
    sources += sorted((ROOT / 'sources/lwjgl/java').rglob('*.java'))
    game_roots = (ROOT / 'sources/main/java/net', ROOT / 'sources/lwjgl/java')
    game_lines = sum(count_lines(source) for source in sources
                     if any(root in source.parents for root in game_roots))
    splash = splash_with_count((ROOT / 'sources/resources' / SPLASH_PATH).read_bytes(), game_lines)
    sources.append(ROOT / 'scripts/desktop/ReleaseLauncher.java')
    dependencies = sorted(p for p in RUNTIME.glob('*.jar')
                          if p.name not in ('CompileEPK.jar', 'MakeOfflineDownload.jar'))
    if not dependencies or not sources:
        raise RuntimeError('Desktop sources or dependencies are missing')
    with tempfile.TemporaryDirectory(prefix='kuack-build-') as tmp:
        tmp = Path(tmp)
        classes = tmp / 'classes'
        classes.mkdir()
        source_list = tmp / 'sources.txt'
        # Java argument files require quoting, including for paths containing spaces.
        source_list.write_text(''.join('"' + p.as_posix().replace('"', '\\"') + '"\n' for p in sources), encoding='utf-8')
        subprocess.run(['java', '-Xmx2g', '-cp', str(ROOT / 'buildtools/deps/eclipse-formatter.jar'),
                        'org.eclipse.jdt.internal.compiler.batch.Main', '-proc:none', '-nowarn',
                        '-encoding', 'UTF-8', '-source', '8', '-target', '8',
                        '-cp', os.pathsep.join(map(str, dependencies)), '-d', str(classes),
                        '@' + str(source_list)], check=True, cwd=ROOT)
        embedded = tmp / 'desktop-runtime.zip'
        with zipfile.ZipFile(embedded, 'w', zipfile.ZIP_DEFLATED) as archive:
            for dep in dependencies:
                archive.write(dep, 'deps/' + dep.name)
            for native in sorted(RUNTIME.iterdir()):
                if native.is_file() and (native.name.endswith(('.dll', '.so')) or native.name == 'libvulkan.so.1'):
                    archive.write(native, native.name)
            for resource in sorted((ROOT / 'sources/resources').rglob('*')):
                if resource.is_file():
                    relative = resource.relative_to(ROOT / 'sources/resources').as_posix()
                    if relative == SPLASH_PATH:
                        archive.writestr('resources/' + relative, splash)
                    else:
                        archive.write(resource, 'resources/' + relative)
        with zipfile.ZipFile(output, 'w', zipfile.ZIP_DEFLATED) as jar:
            jar.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\r\nMain-Class: ' + MAIN + '\r\n\r\n')
            for cls in sorted(classes.rglob('*.class')):
                jar.write(cls, cls.relative_to(classes).as_posix())
            jar.write(embedded, 'desktop-runtime.zip', compress_type=zipfile.ZIP_STORED)
    print('Built', output)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', type=Path, default=ROOT / 'dist-desktop/Kuack-1.8.jar')
    build(parser.parse_args().output)
