"""Tests for gamepad right-stick camera movement and deadzone configuration."""

import os
import re
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN_JAVA = ROOT / "sources" / "main" / "java"
TEAVM_JAVA = ROOT / "sources" / "teavm" / "java"
LWJGL_JAVA = ROOT / "sources" / "lwjgl" / "java"

GAMEPAD_PATH = MAIN_JAVA / "net" / "lax1dude" / "eaglercraft" / "v1_8" / "Gamepad.java"
MOUSE_PATH = MAIN_JAVA / "net" / "lax1dude" / "eaglercraft" / "v1_8" / "Mouse.java"
ENTITY_RENDERER_PATH = MAIN_JAVA / "net" / "minecraft" / "client" / "renderer" / "EntityRenderer.java"
MINECRAFT_PATH = MAIN_JAVA / "net" / "minecraft" / "client" / "Minecraft.java"
GAME_SETTINGS_PATH = MAIN_JAVA / "net" / "minecraft" / "client" / "settings" / "GameSettings.java"
GUI_CONTROLS_PATH = MAIN_JAVA / "net" / "minecraft" / "client" / "gui" / "GuiControls.java"
TEAVM_PLATFORM_INPUT_PATH = (
    TEAVM_JAVA / "net" / "lax1dude" / "eaglercraft" / "v1_8" / "internal" / "PlatformInput.java"
)
LWJGL_PLATFORM_INPUT_PATH = (
    LWJGL_JAVA / "net" / "lax1dude" / "eaglercraft" / "v1_8" / "internal" / "PlatformInput.java"
)

FIXTURES_DIR = Path(__file__).resolve().parent / "fixtures" / "gamepad"
ECJ_JAR = ROOT / "buildtools" / "deps" / "eclipse-formatter.jar"


def _find_java_binary() -> str | None:
    env_home = os.environ.get("JAVA_HOME")
    if env_home:
        candidate = Path(env_home) / "bin" / "java"
        if candidate.is_file():
            return str(candidate)
    return shutil.which("java")


class RightStickWiringTest(unittest.TestCase):
    """Static checks on right-stick camera look and deadzone wiring across layers."""

    def test_all_presets_enable_right_stick_camera_look(self) -> None:
        src = GAMEPAD_PATH.read_text(encoding="utf-8")
        for preset in (
            "PRESET_LEGACY_CONSOLE",
            "PRESET_XBOX",
            "PRESET_PLAYSTATION",
            "PRESET_NINTENDO_SWITCH",
        ):
            self.assertRegex(
                src,
                rf"PRESET_CAMERA_LOOK\[{preset}\]\s*=\s*true;",
                f"{preset} must enable right-stick camera look",
            )

    def test_gamepad_does_not_truncate_right_stick_to_int_virtual_mouse(self) -> None:
        src = GAMEPAD_PATH.read_text(encoding="utf-8")
        self.assertNotIn(
            "mouseAddVirtualDelta",
            src,
            "Gamepad should expose floating-point camera deltas rather than int-truncating into mouseAddVirtualDelta",
        )
        self.assertIn("applyRadialDeadzone(", src)
        self.assertIn("public static void pollCameraLook(", src)

    def test_entity_renderer_polls_gamepad_with_deadzone_every_frame(self) -> None:
        src = ENTITY_RENDERER_PATH.read_text(encoding="utf-8")
        self.assertRegex(
            src,
            re.compile(
                r"Gamepad\.pollCameraLook\(\s*"
                r"this\.mc\.gameSettings\.gamepadPreset\s*,\s*"
                r"this\.mc\.gameSettings\.gamepadEnabled\s*,\s*"
                r"this\.mc\.gameSettings\.gamepadLookEnabled\s*,\s*"
                r"this\.mc\.gameSettings\.gamepadLookInvert\s*,\s*"
                r"this\.mc\.gameSettings\.gamepadDeadzone\s*,\s*"
                r"true\s*,\s*dtSeconds\s*\)\s*;",
                re.DOTALL,
            ),
        )
        self.assertIn("Gamepad.consumeCameraLookDX()", src)
        self.assertIn("Gamepad.consumeCameraLookDY()", src)
        self.assertIn("Display.isActive() || gamepadActive", src)

    def test_deadzone_setting_clamped_and_saved_when_controls_closes(self) -> None:
        gs_src = GAME_SETTINGS_PATH.read_text(encoding="utf-8")
        self.assertIn("this.gamepadDeadzone = Gamepad.clampDeadzone(parFloat1);", gs_src)
        self.assertIn(
            "this.gamepadDeadzone = Gamepad.clampDeadzone(this.parseFloat(astring[1]));",
            gs_src,
        )
        controls_src = GUI_CONTROLS_PATH.read_text(encoding="utf-8")
        self.assertRegex(
            controls_src,
            r"public\s+void\s+onGuiClosed\(\)\s*\{\s*this\.options\.saveOptions\(\);\s*\}",
        )

    def test_platform_input_implementations_expose_gamepad_metadata_and_synthetic_mouse(self) -> None:
        for path in (TEAVM_PLATFORM_INPUT_PATH, LWJGL_PLATFORM_INPUT_PATH):
            src = path.read_text(encoding="utf-8")
            for method in (
                "public static int gamepadGetAxisCount(int index)",
                "public static boolean gamepadIsStandardMapping(int index)",
                "public static boolean mouseIsSyntheticEvent()",
            ):
                self.assertIn(method, src, f"{path} missing {method}")

        mc_src = MINECRAFT_PATH.read_text(encoding="utf-8")
        self.assertIn("!Mouse.isSyntheticEvent()", mc_src)
        mouse_src = MOUSE_PATH.read_text(encoding="utf-8")
        self.assertIn("public static boolean isSyntheticEvent()", mouse_src)


class RightStickBehaviourTest(unittest.TestCase):
    """Compiles Gamepad.java with ECJ and runs GamepadRightStickCheck."""

    def test_gamepad_right_stick_behaviour(self) -> None:
        java = _find_java_binary()
        if java is None:
            self.skipTest("no java runtime on PATH")
        if not ECJ_JAR.is_file():
            self.skipTest(f"ECJ jar missing at {ECJ_JAR}")

        sources = [
            str(GAMEPAD_PATH),
            str(FIXTURES_DIR / "PlatformInput.java"),
            str(FIXTURES_DIR / "GamepadRightStickCheck.java"),
        ]
        with tempfile.TemporaryDirectory() as out_dir:
            compile_proc = subprocess.run(
                [
                    java,
                    "-cp",
                    str(ECJ_JAR),
                    "org.eclipse.jdt.internal.compiler.batch.Main",
                    "-1.8",
                    "-proc:none",
                    "-nowarn",
                    "-d",
                    out_dir,
                    *sources,
                ],
                capture_output=True,
                text=True,
                check=False,
            )
            self.assertEqual(
                compile_proc.returncode,
                0,
                f"ECJ failed to compile Gamepad.java:\n{compile_proc.stdout}\n{compile_proc.stderr}",
            )

            run_proc = subprocess.run(
                [java, "-cp", out_dir, "net.lax1dude.eaglercraft.v1_8.GamepadRightStickCheck"],
                capture_output=True,
                text=True,
                check=False,
            )
            self.assertEqual(
                run_proc.returncode,
                0,
                f"GamepadRightStickCheck failed:\n{run_proc.stdout}\n{run_proc.stderr}",
            )
            self.assertEqual(run_proc.stdout.strip(), "OK")


if __name__ == "__main__":
    unittest.main()
