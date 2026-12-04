"""Regression checks for device/browser crash diagnostics in TeaVM ClientMain."""
import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]
CLIENT_MAIN = (
    ROOT
    / "sources/teavm/java/net/lax1dude/eaglercraft/v1_8/internal/teavm/ClientMain.java"
)


class CrashDeviceInfoTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.src = CLIENT_MAIN.read_text(encoding="utf-8")

    def test_crash_screen_reports_browser_os_locale_and_uptime(self):
        for expected in (
            'eaglercraft.browser = \\"',
            'eaglercraft.os = \\"',
            "timezone = ",
            "timezoneOffsetMinutes = ",
            "locale = ",
            "uptimeSeconds = ",
        ):
            self.assertIn(expected, self.src)

    def test_crash_screen_reports_extended_navigator_and_client_hints(self):
        for prop in (
            "languages",
            "appName",
            "appVersion",
            "oscpu",
            "maxTouchPoints",
            "onLine",
            "cookieEnabled",
            "doNotTrack",
            "webdriver",
            "pdfViewerEnabled",
        ):
            self.assertIn(prop, self.src)
        for prefix in (
            "window.navigator.userAgentData.platform = ",
            "window.navigator.userAgentData.mobile = ",
            "window.navigator.userAgentData.brands = ",
            "window.navigator.connection.effectiveType = ",
            "window.navigator.connection.type = ",
            "window.navigator.connection.downlink = ",
            "window.navigator.connection.rtt = ",
            "window.navigator.connection.saveData = ",
        ):
            self.assertIn(prefix, self.src)

    def test_crash_screen_reports_display_canvas_and_device_capabilities(self):
        for expected in (
            "canvas.width = ",
            "canvas.height = ",
            "canvas.clientWidth = ",
            "canvas.clientHeight = ",
            "window.visualViewport = ",
            "window.screen.orientation = ",
            "device.touchSupport = ",
            "device.pointer = ",
            "device.hover = ",
            "device.colorGamut = ",
            "device.dynamicRange = ",
            "device.prefersColorScheme = ",
            "device.prefersReducedMotion = ",
        ):
            self.assertIn(expected, self.src)

    def test_crash_screen_reports_runtime_environment_memory_and_features(self):
        for expected in (
            "isSecureContext",
            "crossOriginIsolated",
            "window.inIframe = ",
            "document.visibilityState = ",
            "document.hasFocus = ",
            "document.fullscreen = ",
            "document.pointerLocked = ",
            "performance.memory.usedJSHeapSize = ",
            "performance.memory.totalJSHeapSize = ",
            "performance.memory.jsHeapSizeLimit = ",
            "browser.features = ",
        ):
            self.assertIn(expected, self.src)

    def test_webgl_crash_info_includes_context_limits_and_extensions(self):
        for expected in (
            "webgl.contextSource = ",
            "webgl.isWebGL2 = ",
            "webgl.isContextLost = ",
            "webgl.version = ",
            "webgl.shadingLanguageVersion = ",
            "webgl.contextAttributes = ",
            "webgl.maxTextureSize = ",
            "webgl.maxCubeMapTextureSize = ",
            "webgl.maxRenderbufferSize = ",
            "webgl.maxViewportDims = ",
            "webgl.max3DTextureSize = ",
            "webgl.ext.anisotropic = ",
            "webgl.ext.floatLinear = ",
            "webgl.ext.loseContext = ",
        ):
            self.assertIn(expected, self.src)

    def test_incompatible_and_integrated_server_crash_screens_include_device_summary(self):
        self.assertIn('id=\\"crashDevice\\"', self.src)
        self.assertIn('querySelector("#crashDevice")', self.src)
        self.assertIn("BROWSER / DEVICE: ", self.src)

    def test_window_error_handler_guards_null_error_stack(self):
        self.assertIn("error == null || error.getStack() == null", self.src)

    def test_jsbody_annotations_match_parameter_counts_and_avoid_es2020_ops(self):
        pattern = re.compile(
            r'@JSBody\(\s*params\s*=\s*\{([^}]*)\}\s*,\s*script\s*=\s*"((?:[^"\\]|\\.)*)"\s*\)\s*'
            r'(?:public|private|protected)?\s*(?:static\s+)?native\s+\S+\s+\w+\(([^)]*)\);',
            re.DOTALL,
        )
        matches = list(pattern.finditer(self.src))
        self.assertGreater(len(matches), 15)
        for m in matches:
            params_str = m.group(1).strip()
            script_str = m.group(2)
            java_args_str = m.group(3).strip()

            js_params = (
                [p.strip() for p in params_str.split(",") if p.strip()]
                if params_str
                else []
            )
            java_args = (
                [a.strip() for a in java_args_str.split(",") if a.strip()]
                if java_args_str
                else []
            )
            self.assertEqual(
                len(js_params),
                len(java_args),
                f"Parameter mismatch for script {script_str[:60]!r}",
            )
            self.assertNotIn("?.", script_str)
            self.assertNotIn("??", script_str)


if __name__ == "__main__":
    unittest.main()
