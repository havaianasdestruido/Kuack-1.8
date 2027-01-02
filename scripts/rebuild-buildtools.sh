#!/usr/bin/env bash
# Rebuild the two prebuilt JARs the build depends on from their sources in this repo:
#
#   buildtools/BuildTools.jar   the headless/GUI compiler (CI runs this JAR directly)
#   buildtools/TeaVMBridge.jar  the TeaVM 0.17.1 bridge, loaded separately at transpile time
#
# Both are committed because the client build must work without a bootstrapping
# compile step. Run this (and commit the JARs) after touching buildtools/src or
# buildtools/teavm-bridge/src; tests/test_build_flags.py fails if the shipped JARs
# are stale. Requires a JDK 17 (JAVA_HOME or java on PATH) and no network access:
# BuildTools is compiled with the bundled ECJ, TeaVMBridge against the TeaVM jars
# already downloaded for a client build (TEAVM_JARS, see perfbench/teavm).
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/.." && pwd)"
JARS="${TEAVM_JARS:-/tmp/teavm-jars}"

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  JAVA="$JAVA_HOME/bin/java"
elif command -v java >/dev/null 2>&1; then
  JAVA="$(command -v java)"
else
  echo "Error: no java found. Set JAVA_HOME to a JDK 17." >&2
  exit 1
fi

"$JAVA" -version 2>&1 | head -1

OUT="$(mktemp -d "${TMPDIR:-/tmp}/kuack-buildtools.XXXXXX")"
trap 'rm -rf "$OUT"' EXIT

build_jar() {
  local srcdir=$1 out=$2 manifest=$3 classpath=$4 extra=$5
  local classes="$OUT/$(basename "$out" .jar)"
  mkdir -p "$classes"
  find "$srcdir" -name '*.java' > "$OUT/sources.txt"
  echo "==> compiling $(wc -l < "$OUT/sources.txt") files for $(basename "$out")"
  "$JAVA" -Xmx2g -cp "$ROOT/buildtools/deps/eclipse-formatter.jar" \
    org.eclipse.jdt.internal.compiler.batch.Main -proc:none -nowarn \
    -encoding UTF-8 -source 8 -target 8 -cp "$classpath" \
    -d "$classes" @"$OUT/sources.txt"
  if [ -n "$extra" ]; then
    cp -r "$extra"/* "$classes"/
  fi
  # Deterministic JAR: sorted entries and a fixed timestamp, so re-running this
  # script on unchanged sources produces a byte-identical file instead of a diff
  # in git every time.
  python3 - "$classes" "$manifest" "$out" <<'PYCODE'
import os, sys, zipfile
classes, manifest, out = sys.argv[1:4]
stamp = (1980, 2, 1, 0, 0, 0)
files = []
for root, _dirs, names in os.walk(classes):
    for name in names:
        path = os.path.join(root, name)
        files.append((os.path.relpath(path, classes).replace(os.sep, '/'), path))
files.sort()
with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as jar:
    info = zipfile.ZipInfo('META-INF/MANIFEST.MF', stamp)
    info.external_attr = 0o644 << 16
    info.compress_type = zipfile.ZIP_DEFLATED
    jar.writestr(info, open(manifest, 'rb').read())
    for name, path in files:
        info = zipfile.ZipInfo(name, stamp)
        info.external_attr = 0o644 << 16
        info.compress_type = zipfile.ZIP_DEFLATED
        jar.writestr(info, open(path, 'rb').read())
PYCODE
  echo "    wrote $out ($(wc -c < "$out") bytes)"
}

DEPS="$(find "$ROOT/buildtools/deps" -name '*.jar' ! -name '*-javadoc.jar' -printf '%p:' )"
build_jar "$ROOT/buildtools/src/main/java" "$ROOT/buildtools/BuildTools.jar" \
  "$ROOT/buildtools/MANIFEST.MF" "$DEPS" "$ROOT/buildtools/src/main/resources"

if [ ! -d "$JARS" ]; then
  echo "Error: TeaVM jars not found in $JARS (set TEAVM_JARS)." >&2
  echo "       python3 perfbench/teavm/fetch_teavm_jars.py $JARS" >&2
  exit 1
fi
printf 'Manifest-Version: 1.0\n' > "$OUT/bridge-manifest.mf"
TEAVM_CP="$(find "$JARS" -name '*.jar' -printf '%p:' )"
build_jar "$ROOT/buildtools/teavm-bridge/src/main/java" "$ROOT/buildtools/TeaVMBridge.jar" \
  "$OUT/bridge-manifest.mf" "$TEAVM_CP" ""

echo "Done. Commit buildtools/BuildTools.jar and buildtools/TeaVMBridge.jar."
