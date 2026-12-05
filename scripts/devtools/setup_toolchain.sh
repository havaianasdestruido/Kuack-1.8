#!/bin/bash
# Bootstraps a working javac in /tmp/tc without network access to Maven/Adoptium:
#  - jdk4py wheel (PyPI)        -> a JRE 21 to run javac
#  - dataslope-tools-jar (npm)  -> real OpenJDK 8 tools.jar (javac 1.8.0_131)
#  - @tracecode/tracejvm (npm)  -> full Temurin 23 class library (jdk23.jar)
#  - relabel class headers to major 52 so javac 8 accepts the newer class library
set -eu
mkdir -p /tmp/tc && cd /tmp/tc
[ -x jre/bin/java ] || { pip download --quiet --no-deps --dest . jdk4py==21.0.2.1; \
  unzip -q -o jdk4py-*.whl -d jre_x && mv jre_x/jdk4py/java-runtime jre && rm -rf jre_x jdk4py-*.whl; }
[ -f tools.jar ] || { curl -s -o tools.tgz https://registry.npmjs.org/dataslope-tools-jar/-/dataslope-tools-jar-1.0.0.tgz; \
  tar xzf tools.tgz && mv package/tools.jar . && rm -rf package tools.tgz; }
[ -f jdk23.jar ] || { curl -s -o tjvm.tgz https://registry.npmjs.org/@tracecode/tracejvm/-/tracejvm-0.4.1.tgz; \
  mkdir -p tj && tar xzf tjvm.tgz -C tj && rm tjvm.tgz; \
  python3 -c "import zstandard" 2>/dev/null || pip install --quiet --break-system-packages zstandard; \
  python3 - <<'PY'
import zstandard, tarfile, glob
p = glob.glob('/tmp/tc/tj/package/runtime-release/*.tar.zst')[0]
tf = tarfile.open(fileobj=zstandard.ZstdDecompressor().stream_reader(open(p,'rb')), mode='r|')
for m in tf:
    if m.name.endswith('jdk23.jar'):
        data = tf.extractfile(m).read()
        if len(data) > 20000000:
            open('/tmp/tc/jdk23.jar','wb').write(data); break
PY
}
[ -f boot.jar ] || python3 - <<'PY'
import zipfile, struct
src = zipfile.ZipFile('/tmp/tc/jdk23.jar')
out = zipfile.ZipFile('/tmp/tc/boot.jar','w',zipfile.ZIP_STORED)
for zi in src.infolist():
    if not zi.filename.endswith('.class'): continue
    b = bytearray(src.read(zi.filename))
    if len(b) >= 8: b[6:8] = struct.pack('>H', 52)
    out.writestr(zi.filename, bytes(b))
out.close()
PY
echo "toolchain ready in /tmp/tc"

# --- Platform API stubs -------------------------------------------------------
# sources/teavm/java implements the browser platform against TeaVM's JSO bridge,
# whose jars are not vendored here. To typecheck sources/main/java we only need
# the *signatures* of those classes, so this generates body-less copies of the
# platform classes plus empty declarations for every TeaVM type they mention.
if [ ! -d /tmp/tc/stubs ]; then
  python3 "$(dirname "$0")/make_platform_stubs.py"
fi
echo "stubs ready in /tmp/tc/stubs"
