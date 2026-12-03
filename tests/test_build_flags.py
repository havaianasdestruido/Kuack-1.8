"""Offline checks for the build-flag plumbing; no JDK, TeaVM or Minecraft files needed.

These pin the properties the build-speed work relies on, so a later edit cannot
silently reintroduce the slow/incorrect settings:

* javac gets an explicit `-encoding` (a bare container's platform charset is
  US-ASCII, and the patched sources contain non-ASCII comments - without this the
  compile job fails outright), and the passes that cannot change bytecode
  (`-proc:none`, `-Xlint:none`) are off;
* the javac subprocess runs C1-only (`-XX:TieredStopAtLevel=1`), which is the
  cheapest measured configuration for a single one-shot compile, and stays
  overridable for profiling;
* both compilers (headless CI and the GUI) can be asked for a different TeaVM
  optimization level, and the shipped default stays ADVANCED;
* the CI workflow keeps the cache/concurrency setup that makes reruns short.
"""
import os
import unittest
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVAC = os.path.join(ROOT, "buildtools", "src", "main", "java", "net", "lax1dude",
                     "eaglercraft", "v1_8", "buildtools", "gui", "JavaC.java")
HEADLESS = os.path.join(ROOT, "buildtools", "src", "main", "java", "net", "lax1dude",
                        "eaglercraft", "v1_8", "buildtools", "gui", "headless",
                        "CompileLatestClientHeadless.java")
GUI = os.path.join(ROOT, "buildtools", "src", "main", "java", "net", "lax1dude",
                   "eaglercraft", "v1_8", "buildtools", "gui", "CompileLatestClientGUI.java")
BRIDGE = os.path.join(ROOT, "buildtools", "teavm-bridge", "src", "main", "java", "net",
                      "lax1dude", "eaglercraft", "v1_8", "buildtools", "task", "teavm",
                      "TeaVMBridgeImpl.java")
WORKFLOW = os.path.join(ROOT, ".github", "workflows", "build.yml")


def read(path):
    with open(path, "r", encoding="utf-8") as handle:
        return handle.read()


class JavaCFlagsTest(unittest.TestCase):
    def setUp(self):
        self.source = read(JAVAC)

    def test_encoding_is_pinned(self):
        self.assertIn('"-encoding", "UTF-8"', self.source)

    def test_unneeded_compile_passes_are_disabled(self):
        self.assertIn('"-proc:none"', self.source)
        self.assertIn('"-Xlint:none"', self.source)
        # -g:source,lines keeps the line tables a source-map build needs while
        # skipping local-variable tables that nothing consumes.
        self.assertIn('"-g:source,lines"', self.source)

    def test_source_and_target_stay_java_8(self):
        # TeaVM 0.9.2's relocated ASM cannot read newer class files.
        self.assertIn('"-source", "1.8", "-target", "1.8"', self.source)

    def test_javac_jvm_is_c1_only_and_overridable(self):
        self.assertIn("-XX:TieredStopAtLevel=1", self.source)
        self.assertIn('System.getProperty(\n\t\t\t"eaglercraft.javac.jvmArgs"', self.source)
        # every JVM flag must be forwarded to the subprocess with javac's -J prefix
        self.assertIn('commandBuilder.add("-J" + flag)', self.source)


class ShippedJarTest(unittest.TestCase):
    """The committed JARs must match the sources: CI runs BuildTools.jar directly.

    `scripts/rebuild-buildtools.sh` regenerates them; forgetting to rebuild after a
    source edit is invisible in review but changes what CI actually executes, so the
    compiled constants are checked here.
    """

    def test_buildtools_jar_has_the_current_javac_flags(self):
        with zipfile.ZipFile(os.path.join(ROOT, "buildtools", "BuildTools.jar")) as jar:
            classes = b"".join(jar.read(name) for name in jar.namelist()
                               if name.endswith(".class"))
        for flag in (b"-XX:TieredStopAtLevel=1", b"-proc:none", b"-Xlint:none",
                     b"-g:source,lines", b"eaglercraft.javac.jvmArgs",
                     b"optimizationLevel"):
            self.assertIn(flag, classes, "BuildTools.jar is stale; run scripts/rebuild-buildtools.sh")

    def test_bridge_jar_supports_assertions_removed(self):
        with zipfile.ZipFile(os.path.join(ROOT, "buildtools", "TeaVMBridge.jar")) as jar:
            classes = b"".join(jar.read(name) for name in jar.namelist()
                               if name.endswith(".class"))
        self.assertIn(b"assertionsRemoved", classes,
                      "TeaVMBridge.jar is stale; run scripts/rebuild-buildtools.sh")

    def test_rebuild_script_is_executable_and_wired(self):
        script = os.path.join(ROOT, "scripts", "rebuild-buildtools.sh")
        self.assertTrue(os.access(script, os.X_OK))
        self.assertIn("buildtools/BuildTools.jar", read(script))
        self.assertIn("buildtools/TeaVMBridge.jar", read(script))


class OptimizationLevelTest(unittest.TestCase):
    def test_headless_default_is_advanced(self):
        source = read(HEADLESS)
        self.assertIn('optString("optimizationLevel", "ADVANCED")', source)
        self.assertIn('teavmArgs.put("optimizationLevel", optimizationLevel)', source)
        # an invalid value must fail the build instead of silently falling back
        self.assertIn("optimizationLevel must be one of", source)

    def test_assertions_removal_is_opt_in(self):
        source = read(HEADLESS)
        self.assertIn('optBoolean("assertionsRemoved", false)', source)
        self.assertIn('teavmArgs.put("assertionsRemoved", assertionsRemoved)', source)
        bridge = read(BRIDGE)
        self.assertIn("setAssertionsRemoved", bridge)
        # absent option must leave TeaVM's default (assertions kept) untouched
        self.assertIn('options.get("assertionsRemoved")', bridge)
        self.assertIn("!= null", bridge)

    def test_gui_can_override_level(self):
        self.assertIn('System.getProperty("eaglercraft.optimizationLevel", "ADVANCED")',
                      read(GUI))


class WorkflowTest(unittest.TestCase):
    def setUp(self):
        self.workflow = read(WORKFLOW)

    def test_superseded_pull_request_runs_are_cancelled(self):
        self.assertIn("concurrency:", self.workflow)
        self.assertIn("cancel-in-progress: ${{ github.event_name == 'pull_request' }}",
                      self.workflow)

    def test_build_inputs_are_cached(self):
        self.assertIn("Cache license-restricted build inputs", self.workflow)
        self.assertIn("eagler-inputs-", self.workflow)

    def test_teavm_cache_key_is_versioned(self):
        self.assertIn("teavm-0.9.2-", self.workflow)

    def test_optimization_level_is_a_variable_with_advanced_default(self):
        self.assertIn("vars.TEAVM_OPTIMIZATION_LEVEL || 'ADVANCED'", self.workflow)
        self.assertIn('--arg optimizationLevel "$OPTIMIZATION_LEVEL"', self.workflow)

    def test_config_passes_the_new_keys(self):
        self.assertIn("optimizationLevel: $optimizationLevel", self.workflow)
        self.assertIn("assertionsRemoved: false", self.workflow)

    def test_ffmpeg_install_is_not_in_the_web_build(self):
        # The web client is compiled from sources/resources; only the MCP decompile
        # path runs ffmpeg, and that path is not used by this workflow.
        self.assertNotIn("apt-get install -y ffmpeg", self.workflow)


if __name__ == "__main__":
    unittest.main()
