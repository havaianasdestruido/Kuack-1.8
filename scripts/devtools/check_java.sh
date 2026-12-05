#!/bin/bash
# Compile-check sources/main/java with a real javac 8.
#
# The web client also compiles sources/teavm/java, which imports TeaVM's JSO
# bridge types; those jars are not vendored in this repository. This script
# therefore only proves that sources/main/java is free of Java errors, which is
# what a normal content change (GUI screens, config, rendering) touches. The
# platform layer is checked by the real build in .github/workflows/build.yml.
#
# It needs a toolchain in /tmp/tc; see scripts/devtools/setup_toolchain.sh.
#
# Usage: scripts/devtools/check_java.sh
#
# Exit status: 0 when sources/main/java compiled with no errors, 1 otherwise.
set -euo pipefail
cd "$(dirname "$0")/../.."

TC=/tmp/tc
if [ ! -x "$TC/jre/bin/java" ] || [ ! -f "$TC/tools.jar" ] || [ ! -f "$TC/boot.jar" ]; then
	echo "toolchain missing in $TC" >&2
	echo "run scripts/devtools/setup_toolchain.sh first" >&2
	exit 2
fi

list=$(mktemp)
trap 'rm -f "$list"' EXIT
find sources/main/java -name '*.java' >> "$list"
# Stubs of the browser platform API (TeaVM bridge types are not vendored here).
if [ -d "$TC/stubs" ]; then
	find "$TC/stubs" -name '*.java' >> "$list"
else
	echo "warning: $TC/stubs is missing, so sources/teavm/java API stubs are absent" >&2
fi

out=$(mktemp -d)
trap 'rm -rf "$out"; rm -f "$list"' EXIT

set +e
log=$("$TC/jre/bin/java" -Xmx4g -cp "$TC/tools.jar" com.sun.tools.javac.Main \
	-source 8 -target 8 -encoding UTF-8 -nowarn -proc:none -Xmaxerrs 5000 \
	-bootclasspath "$TC/boot.jar" -d "$out" @"$list" 2>&1)
set -e

errors=$(printf '%s\n' "$log" | grep -c 'error:' || true)
main_errors=$(printf '%s\n' "$log" | grep 'error:' | grep -c 'sources/main/java' || true)

if [ "$main_errors" -gt 0 ]; then
	printf '%s\n' "$log" | grep 'error:' | grep 'sources/main/java'
	echo "FAILED: $main_errors error(s) in sources/main/java" >&2
	exit 1
fi

echo "OK: sources/main/java compiled with no errors"
if [ "$errors" -gt 0 ]; then
	echo "note: $errors error(s) came from the TeaVM platform stubs, not from sources/main/java"
fi
