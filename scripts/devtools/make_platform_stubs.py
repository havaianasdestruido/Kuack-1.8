#!/usr/bin/env python3
"""Generate body-less stubs of the browser platform API for compile checks.

sources/teavm/java holds the real browser implementation and imports TeaVM's
JSO bridge types (org.teavm.jso.*), whose jars are not vendored in this
repository. To typecheck sources/main/java with a plain javac we only need the
*public API* of the platform classes, not their bodies, so this script:

  1. copies the platform entry classes with every method body replaced by
     `throw null;`,
  2. adds empty declarations for every org.teavm.* type those files import,
  3. writes the result to /tmp/tc/stubs (never into the repository).

Run it through scripts/devtools/setup_toolchain.sh, which check_java.sh calls
out for.
"""
import os
import re
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
STUBS = "/tmp/tc/stubs"
TEAVM = os.path.join(ROOT, "sources", "teavm", "java")
INTERNAL = os.path.join(TEAVM, "net", "lax1dude", "eaglercraft", "v1_8", "internal")


def strip_bodies(src):
    """Replace method bodies with `throw null;` and drop annotations."""
    out = []
    i = 0
    n = len(src)
    depth = 0
    paren = 0
    sig_end = None
    mode = None  # None | 'line' | 'block' | 'str' | 'chr'
    while i < n:
        c = src[i]
        two = src[i:i + 2]
        if mode == 'line':
            out.append(c)
            if c == '\n':
                mode = None
            i += 1
            continue
        if mode == 'block':
            out.append(c)
            if two == '*/':
                out.append('/')
                i += 2
                mode = None
                continue
            i += 1
            continue
        if mode in ('str', 'chr'):
            out.append(c)
            if c == '\\':
                out.append(src[i + 1])
                i += 2
                continue
            if (mode == 'str' and c == '"') or (mode == 'chr' and c == "'"):
                mode = None
            i += 1
            continue
        if two == '//':
            mode = 'line'
            out.append(two)
            i += 2
            continue
        if two == '/*':
            mode = 'block'
            out.append(two)
            i += 2
            continue
        if c == '"':
            mode = 'str'
            out.append(c)
            i += 1
            continue
        if c == "'":
            mode = 'chr'
            out.append(c)
            i += 1
            continue
        if c == '@':
            # Annotations are irrelevant for signature checking; skip them whole.
            j = i + 1
            par = 0
            inner = None
            while j < n:
                ch = src[j]
                tw = src[j:j + 2]
                if inner in ('line', 'block', 'str', 'chr'):
                    if inner == 'line' and ch == '\n':
                        inner = None
                    elif inner == 'block' and tw == '*/':
                        inner = None
                        j += 2
                        continue
                    elif inner == 'str':
                        if ch == '\\':
                            j += 2
                            continue
                        if ch == '"':
                            inner = None
                    elif inner == 'chr':
                        if ch == '\\':
                            j += 2
                            continue
                        if ch == "'":
                            inner = None
                    j += 1
                    continue
                if tw == '//':
                    inner = 'line'
                    j += 2
                    continue
                if tw == '/*':
                    inner = 'block'
                    j += 2
                    continue
                if ch == '"':
                    inner = 'str'
                elif ch == "'":
                    inner = 'chr'
                elif ch == '(':
                    par += 1
                elif ch == ')':
                    par -= 1
                    if par == 0:
                        j += 1
                        break
                elif par == 0 and ch in ';{}':
                    break
                elif par == 0 and ch == '{':
                    break
                j += 1
            i = j
            continue
        if c == '(':
            paren += 1
        elif c == ')':
            paren -= 1
            if paren == 0 and depth == 1:
                sig_end = i
        elif c == '{':
            if depth == 1:
                head = src[max(src.rfind(';', 0, i), src.rfind('}', 0, i),
                               src.rfind('{', 0, i)) + 1:i]
                if re.search(r'\b(class|interface|enum)\b', head):
                    depth += 1
                    out.append(c)
                    sig_end = None
                    i += 1
                    continue
            if depth == 1 and sig_end is not None:
                d = 1
                j = i + 1
                inner = None
                while j < n and d > 0:
                    ch = src[j]
                    tw = src[j:j + 2]
                    if inner in ('line', 'block', 'str', 'chr'):
                        if inner == 'line' and ch == '\n':
                            inner = None
                        elif inner == 'block' and tw == '*/':
                            inner = None
                            j += 2
                            continue
                        elif inner == 'str':
                            if ch == '\\':
                                j += 2
                                continue
                            if ch == '"':
                                inner = None
                        elif inner == 'chr':
                            if ch == '\\':
                                j += 2
                                continue
                            if ch == "'":
                                inner = None
                        j += 1
                        continue
                    if tw == '//':
                        inner = 'line'
                        j += 2
                        continue
                    if tw == '/*':
                        inner = 'block'
                        j += 2
                        continue
                    if ch == '"':
                        inner = 'str'
                    elif ch == "'":
                        inner = 'chr'
                    elif ch == '{':
                        d += 1
                    elif ch == '}':
                        d -= 1
                    j += 1
                out.append('{ throw null; }')
                i = j
                sig_end = None
                continue
            depth += 1
            sig_end = None
        elif c == '}':
            depth -= 1
            sig_end = None
        out.append(c)
        i += 1
    return ''.join(out)


def copy_stubbed(src_dir, dst_dir, names):
    os.makedirs(dst_dir, exist_ok=True)
    for name in sorted(names):
        src = os.path.join(src_dir, name)
        if not os.path.isfile(src):
            continue
        with open(src, encoding='utf-8') as f:
            text = f.read()
        with open(os.path.join(dst_dir, name), 'w', encoding='utf-8') as f:
            f.write(strip_bodies(text))


def add_empty_decls(root, seen=None):
    """Create `public interface X { }` for every org.teavm / platform type used."""
    if seen is None:
        seen = set()
    made = 0
    refs = set()
    for dirpath, _, filenames in os.walk(root):
        for fn in filenames:
            if not fn.endswith('.java'):
                continue
            with open(os.path.join(dirpath, fn), encoding='utf-8') as f:
                text = f.read()
            for m in re.finditer(r'import\s+(?:static\s+)?(org\.teavm\.[A-Za-z0-9_.]+);', text):
                refs.add(m.group(1))
    for full in refs:
        parts = full.split('.')
        if not parts[-1] or not parts[-1][0].isupper():
            continue  # package or wildcard import
        cls, pkg = parts[-1], '.'.join(parts[:-1])
        if (pkg, cls) in seen:
            continue
        seen.add((pkg, cls))
        d = os.path.join(root, *pkg.split('.'))
        os.makedirs(d, exist_ok=True)
        p = os.path.join(d, cls + '.java')
        if not os.path.exists(p):
            with open(p, 'w', encoding='utf-8') as f:
                f.write(f'package {pkg};\npublic interface {cls} {{ }}\n')
            made += 1
    return made


def main():
    if os.path.isdir(STUBS):
        shutil.rmtree(STUBS)
    os.makedirs(STUBS)

    platform_dir = os.path.join(STUBS, 'net', 'lax1dude', 'eaglercraft', 'v1_8', 'internal')
    names = [n for n in os.listdir(INTERNAL) if n.startswith('Platform') and n.endswith('.java')]
    copy_stubbed(INTERNAL, platform_dir, names)

    buffer_src = os.path.join(INTERNAL, 'buffer')
    if os.path.isdir(buffer_src):
        copy_stubbed(buffer_src, os.path.join(platform_dir, 'buffer'),
                     os.listdir(buffer_src))

    for sub in (('sp', 'internal'), ('sp', 'server', 'internal')):
        src = os.path.join(TEAVM, 'net', 'lax1dude', 'eaglercraft', 'v1_8', *sub)
        dst = os.path.join(STUBS, 'net', 'lax1dude', 'eaglercraft', 'v1_8', *sub)
        if os.path.isdir(src):
            copy_stubbed(src, dst, [n for n in os.listdir(src) if n.endswith('.java')])

    for _ in range(40):
        if add_empty_decls(STUBS) == 0:
            break
    print('stubs written to', STUBS)


if __name__ == '__main__':
    sys.exit(main())
