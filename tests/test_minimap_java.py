"""ECJ Java 8 compilation and execution tests for the native Xaero's Minimap port."""

import os
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN_JAVA = ROOT / "sources" / "main" / "java"
LWJGL_JAVA = ROOT / "sources" / "lwjgl" / "java"
XAERO_DIR = MAIN_JAVA / "net" / "lax1dude" / "eaglercraft" / "v1_8" / "xaerominimap"
DESKTOP_RUNTIME = ROOT / "sources" / "setup" / "workspace_template" / "desktopRuntime"
DEPS_DIR = ROOT / "buildtools" / "deps"
ECJ_JAR = DEPS_DIR / "eclipse-formatter.jar"
FIXTURE_JAVA = Path(__file__).resolve().parent / "fixtures" / "minimap" / "MinimapCoreFixture.java"

STUB_SOURCES = {
    "net/lax1dude/eaglercraft/v1_8/internal/PlatformRuntime.java": (
        "package net.lax1dude.eaglercraft.v1_8.internal;\n"
        "public class PlatformRuntime {\n"
        "    public static long randomSeed() { return 0x123456789L; }\n"
        "}\n"
    ),
    "net/minecraft/client/multiplayer/ServerData.java": (
        "package net.minecraft.client.multiplayer;\n"
        "public class ServerData {\n"
        "    public String serverName;\n"
        "    public String serverIP;\n"
        "    public ServerData(String name, String ip) { this.serverName = name; this.serverIP = ip; }\n"
        "}\n"
    ),
    "net/minecraft/world/storage/WorldInfo.java": (
        "package net.minecraft.world.storage;\n"
        "public class WorldInfo {\n"
        "    public String getWorldName() { return \"Test\"; }\n"
        "    public long getSeed() { return 42L; }\n"
        "    public boolean isOldEaglercraftRandom() { return false; }\n"
        "}\n"
    ),
    "net/minecraft/client/Minecraft.java": (
        "package net.minecraft.client;\n"
        "import net.minecraft.client.multiplayer.ServerData;\n"
        "public class Minecraft {\n"
        "    public ServerData serverData;\n"
        "    public ServerData getCurrentServerData() { return serverData; }\n"
        "}\n"
    ),
    "net/lax1dude/eaglercraft/v1_8/sp/SingleplayerServerController.java": (
        "package net.lax1dude.eaglercraft.v1_8.sp;\n"
        "import java.util.HashMap;\n"
        "import java.util.Map;\n"
        "import net.minecraft.world.storage.WorldInfo;\n"
        "public class SingleplayerServerController {\n"
        "    public static boolean spActive = false;\n"
        "    public static final Map<String, WorldInfo> saveListMap = new HashMap<String, WorldInfo>();\n"
        "    public static boolean isClientInEaglerSingleplayerOrLAN() { return spActive; }\n"
        "}\n"
    ),
}

COMMONS_STUBS = {
    "org/apache/commons/lang3/StringUtils.java": (
        "package org.apache.commons.lang3;\n"
        "public class StringUtils {\n"
        "    public static boolean isEmpty(CharSequence cs) { return cs == null || cs.length() == 0; }\n"
        "    public static boolean isNotEmpty(CharSequence cs) { return !isEmpty(cs); }\n"
        "    public static boolean isBlank(CharSequence cs) { return cs == null || cs.toString().trim().isEmpty(); }\n"
        "    public static String trimToEmpty(String s) { return s == null ? \"\" : s.trim(); }\n"
        "    public static String defaultString(String s) { return s == null ? \"\" : s; }\n"
        "}\n"
    ),
    "org/apache/commons/lang3/Validate.java": (
        "package org.apache.commons.lang3;\n"
        "public class Validate {\n"
        "    public static <T> T notNull(T object) { return object; }\n"
        "    public static <T> T notNull(T object, String message, Object... values) { return object; }\n"
        "    public static void isTrue(boolean expression, String message, Object... values) {}\n"
        "    public static void isTrue(boolean expression) {}\n"
        "}\n"
    ),
}


def _find_java_binary() -> str | None:
    env_home = os.environ.get("JAVA_HOME")
    if env_home:
        candidate = Path(env_home) / "bin" / "java"
        if candidate.is_file():
            return str(candidate)
    return shutil.which("java")


def _write_stubs(stub_root: Path, stubs: dict[str, str]) -> list[str]:
    files = []
    for rel, content in stubs.items():
        path = stub_root / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8")
        files.append(str(path))
    return files


class MinimapJavaCompileTest(unittest.TestCase):
    def setUp(self) -> None:
        self.java = _find_java_binary()
        if not self.java or not ECJ_JAR.is_file():
            self.skipTest("Java runtime or ECJ (eclipse-formatter.jar) not available")

    def test_core_engine_fixture_compiles_and_passes(self) -> None:
        with tempfile.TemporaryDirectory(prefix="kuack-minimap-core-") as tmp:
            tmp_path = Path(tmp)
            stub_root = tmp_path / "stubs"
            out_dir = tmp_path / "classes"
            out_dir.mkdir()
            stub_files = _write_stubs(stub_root, STUB_SOURCES)
            real_files = [
                str(MAIN_JAVA / "net" / "lax1dude" / "eaglercraft" / "v1_8" / "EaglercraftRandom.java"),
                str(XAERO_DIR / "MinimapConfig.java"),
                str(XAERO_DIR / "MinimapMath.java"),
                str(XAERO_DIR / "MinimapLayout.java"),
                str(XAERO_DIR / "FairPlayState.java"),
                str(XAERO_DIR / "WorldIdentity.java"),
                str(XAERO_DIR / "Waypoint.java"),
                str(XAERO_DIR / "WaypointShareCodec.java"),
                str(XAERO_DIR / "WaypointStore.java"),
                str(FIXTURE_JAVA),
            ]
            compile_cmd = [
                self.java, "-Xmx1g", "-cp", str(ECJ_JAR),
                "org.eclipse.jdt.internal.compiler.batch.Main",
                "-8", "-proc:none", "-encoding", "UTF-8", "-nowarn",
                "-d", str(out_dir),
            ] + stub_files + real_files
            compiled = subprocess.run(compile_cmd, capture_output=True, text=True, timeout=120)
            self.assertEqual(0, compiled.returncode, compiled.stdout + "\n" + compiled.stderr)

            ran = subprocess.run(
                [self.java, "-cp", str(out_dir), "tests.minimap.MinimapCoreFixture"],
                capture_output=True, text=True, timeout=60,
            )
            self.assertEqual(0, ran.returncode, ran.stdout + "\n" + ran.stderr)
            self.assertIn("MINIMAP_CORE_OK", ran.stdout)

    def test_full_client_compiles_under_java8(self) -> None:
        """Compiles all main client sources (minimap + vanilla hooks) for Java 8."""
        runtime_jars = sorted(
            p for p in DESKTOP_RUNTIME.glob("*.jar") if "javadoc" not in p.name
        )
        if not runtime_jars:
            self.skipTest("desktopRuntime LWJGL jars not present")
        extra_jars = [DEPS_DIR / "json-20220320.jar", DEPS_DIR / "commons-io-2.11.0.jar"]
        classpath = os.pathsep.join([str(p) for p in runtime_jars + extra_jars if p.is_file()])

        with tempfile.TemporaryDirectory(prefix="kuack-minimap-full-") as tmp:
            tmp_path = Path(tmp)
            stub_root = tmp_path / "stubs"
            out_dir = tmp_path / "classes"
            out_dir.mkdir()
            _write_stubs(stub_root, COMMONS_STUBS)
            sources = sorted(str(p) for p in MAIN_JAVA.rglob("*.java"))
            argfile = tmp_path / "sources.txt"
            argfile.write_text("\n".join(sources) + "\n", encoding="utf-8")
            cmd = [
                self.java, "-Xmx3g", "-cp", str(ECJ_JAR),
                "org.eclipse.jdt.internal.compiler.batch.Main",
                "-8", "-proc:none", "-encoding", "UTF-8", "-nowarn", "-maxProblems", "100",
                "-cp", classpath,
                "-sourcepath", os.pathsep.join([str(MAIN_JAVA), str(LWJGL_JAVA), str(stub_root)]),
                "-d", str(out_dir),
                "@" + str(argfile),
            ]
            result = subprocess.run(cmd, capture_output=True, text=True, timeout=300)
            self.assertEqual(
                0, result.returncode,
                "Full client ECJ compile failed:\n" + result.stdout[-8000:] + "\n" + result.stderr[-2000:],
            )
            self.assertTrue((out_dir / "net" / "lax1dude" / "eaglercraft" / "v1_8" / "xaerominimap"
                             / "MinimapAPI.class").is_file())
            self.assertTrue((out_dir / "net" / "minecraft" / "client" / "Minecraft.class").is_file())


if __name__ == "__main__":
    unittest.main()
