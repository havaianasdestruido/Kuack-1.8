# Build-time measurements (compile speed, not game speed)

Every number here comes from a full `CompileLatestClientHeadless` run of this tree at
`b9ec5e7`, on 2 vCPU / 3 GB, JDK 17.0.9 (Temurin), TeaVM 0.9.2, `minifying: true`,
`writeSourceMap: false`, in-repo patched Minecraft sources. The workload is the real
one CI runs; nothing is extrapolated.

## Where the wall clock goes

One full build, phases timed from the compiler's own log (seconds from process start),
medians of three runs at `b9ec5e7`:

| Phase | Time | What it is |
|---|---:|---|
| pack `sources/resources` + `lang` → zips | 1.9 s | one-time zip of the 27 MB resource tree |
| **javac** (2460 sources → 4417 classes) | **17.6 s** | `JavaC.runJavaC`, one `javac` subprocess |
| **TeaVM** dependency analysis + codegen | **40.7 s** | `[TeaVMBridge] Analyzing dependencies… → Build complete` |
| EPKCompiler (`assets.epk`, `lang`) | 2.0 s | separate JVM, packs 26 MB of assets |
| offline download HTML generation | 1.5 s | embeds `classes.js` into two ~50 MB HTML files |
| **total** | **64.0 s** | |

So TeaVM is ~64% of the build, javac ~27%, packaging/offline ~9%. Nothing in the client
sources was touched, so any build-speed change has to come from those two compiler steps.

## What was kept

Both JARs were rebuilt from source and A/B-tested against the `HEAD` JARs, alternating
`base, new, base, new, base, new` on the same machine so drift cannot favour either side:

| Run | javac | TeaVM | total |
|---|---:|---:|---:|
| base 1 / 2 / 3 | 17.6 / 18.0 / 17.6 s | 40.7 / 40.8 / 40.6 s | 64.2 / 64.7 / 64.0 s |
| new 1 / 2 / 3 | 14.4 / 14.4 / 15.0 s | 41.6 / 40.7 / 39.8 s | 62.3 / 61.5 / 60.9 s |
| **median** | **17.6 → 14.4 s (−18%)** | 40.6 → 40.7 s (unchanged) | **64.0 → 61.5 s (−3.9%)** |

What produced the javac win:

| Change | Standalone javac measurement |
|---|---|
| `-XX:TieredStopAtLevel=1` for the javac JVM (C1 only) | 17.9 s → **13.5 s** |
| `-proc:none -Xlint:none -g:source,lines -encoding UTF-8` | 17.9 s → 16.8 s |
| the two together (what the build does) | 17.9 s → **14.4 s** in the real pipeline |

The JVM flag is worth more than any javac source-level flag: the build is a single one-shot
compile, so C2 never pays for itself. `-XX:+UseParallelGC` and `-XX:+UseG1GC` were measured
too and changed nothing (±1 s). `-encoding UTF-8` is a correctness fix as much as a speed
one: javac defaults to the platform charset, which is US-ASCII in a bare container, and the
patched sources contain non-ASCII comments, so the compile fails outright unless the
environment happens to be UTF-8 (as `ubuntu-latest` is; the workflow now pins `LC_ALL` too).

Configurable fast path (off by default, because it trades compile time for runtime):

| Setting | TeaVM | `classes.js` |
|---|---:|---:|
| `optimizationLevel: ADVANCED` (shipping default) | 40.7 s | 13.79 MB |
| `optimizationLevel: SIMPLE` | **31.0 s** (−24%) | 15.18 MB (+10%) |

SIMPLE is only worth it when you are iterating and do not care about the artifact (a CI run
that only needs the HTML files, or a local test build); it must not ship, because the emitted
JavaScript is both larger and slower to run.

## What was measured and rejected

| Attempt | Result | Why it was not shipped |
|---|---|---|
| `setFastDependencyAnalysis(true)` | 12.5 s (−69%) | **breaks the build**: 2 hard errors, `Method {{m0}} is marked with @JSByRef, but does not return valid array type`, and only a 0-byte `classes.js` is written |
| TeaVM disk cache (`setCacheDirectory` + `setIncremental(true)`) | 37.4 s → 42.7 s on the second identical run | slower *with* the cache: 178 MB of cache I/O costs more than the 40 s analysis it replaces, and output is no longer byte-reproducible |
| `setAssertionsRemoved(true)` | 40.5 s vs 40.0 s | no measurable win (only 5 `assert` statements in the tree) and it deletes runtime checks; left as an opt-in config key, default `false` |
| two `javac` processes in parallel (half the files each) | 34.8 s vs 17.5 s | slower on 2 cores; each half still resolves the same 2460-source type graph |
| `-XDcompilePolicy=simple`, `-XDuseUnsharedTable` | 17.4 s / 17.6 s | noise |
| `-g:none` (`-g:source,lines` already drops the only expensive part) | 14.9 s vs 15.2 s | not worth losing the line tables a `writeSourceMap: true` build needs |
| `-XX:TieredStopAtLevel=1` on the *TeaVM* JVM | 43.2 s vs 40.0 s | TeaVM is a long-running, allocation-heavy batch job; C2 does pay there (the flag is kept for javac only) |
| `-Xmx6g` instead of `-Xmx3g` for the build JVM | no change | TeaVM's footprint fits well under 3g here |

## Correctness of the javac changes

`-g` only controls debug attributes, so the check is "same class files":

```sh
# baseline
javac -nowarn -encoding UTF-8 -source 8 -target 8 -cp <teavm jars> -d /tmp/a @srcs.txt
# new flags
javac -nowarn -proc:none -g:source,lines -Xlint:none -encoding UTF-8 \
      -source 8 -target 8 -cp <teavm jars> -d /tmp/b @srcs.txt
javap -v -p -cp /tmp/a some.Class | diff - <(javap -v -p -cp /tmp/b some.Class)   # empty
```

No `LocalVariableTable` exists in either build (MCP's sources are decompiled without local
variable names), so `-g:source,lines` loses nothing. TeaVM re-runs of the same inputs are
reproducible (same `classes.js` md5, `1349b678…` for the ADVANCED build of this tree) with
both flag sets, and the old and new full builds emit the same `classes.js` md5. `tests/`
does the cheap part of this check on every push: the shipped JARs must contain the flags
and config keys their sources declare.

## End-to-end CI check

The numbers above are local. The same push was also built by the real `Build client`
workflow (`ubuntu-latest`, 4-core runner, `actions/setup-java` JDK 17):

| | Compile job | `Compile client` step | `classes.js` |
|---|---:|---:|---:|
| before (run 47001659459, HEAD) | 91 s | 64 s | 13.79 MB |
| after (run 47011368734, this change) | 72 s | 43 s | 13.79 MB |

The `Compile client` step accounts for most of the 19 s the job saved (the javac flags);
the ffmpeg install step that used to run before it (13 s, including `apt-get update`) is
gone, and the licensed build inputs are restored from the cache instead of being fetched
from three hosts. The `classes.js` byte count is unchanged, and both artifacts
(`eaglercraft-web`, `eaglercraft-html`) are within 15 KB of the previous run.

## Reproduce

```sh
# 1. build inputs the way CI does (or let CI cache them)
export RUNNER_TEMP=/tmp/rt LC_ALL=C.UTF-8
mkdir -p "$RUNNER_TEMP"/{eagler-build,eagler-maven,dist}
# TeaVM 0.9.2 jars (coordinates in TeaVMBinaries.java):
python3 perfbench/teavm/fetch_teavm_jars.py "$RUNNER_TEMP/eagler-maven"

# 2. the exact config the workflow writes, then the exact command it runs
#    (copy the two steps out of .github/workflows/build.yml, steps
#     "Write headless compiler config" and "Compile client")

# 3. time it
time java -Xmx3g -Xss8m -Deaglercraft.TeaVMBridge=buildtools/TeaVMBridge.jar \
  -cp "buildtools/BuildTools.jar:buildtools/deps/*" \
  net.lax1dude.eaglercraft.v1_8.buildtools.gui.headless.CompileLatestClientHeadless \
  -y "$RUNNER_TEMP/eagler-build-config.json"
```

Per-phase timestamps: pipe the build into
`python3 -c 'import sys,time; t=time.time(); [sys.stdout.write("%6.1f %s" % (time.time()-t, l)) for l in sys.stdin]'`.

CI-side wins that are not JVM flags (see `.github/workflows/build.yml`): superseded pull
request runs are cancelled, the licensed build inputs and the TeaVM jars are cached, and
the web build no longer installs ffmpeg (only the MCP decompile path shells out to it,
and this repository builds from the in-repo patched sources).
