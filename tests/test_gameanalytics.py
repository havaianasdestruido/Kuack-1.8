"""Checks for the GameAnalytics integration.

The client sends every gameplay event to GameAnalytics through the official
JavaScript SDK (v5). The SDK is vendored in the repository, the keys come from
GitHub Actions secrets at build time, and the generated HTML must be a page that
works without any network dependency on a CDN.

`configure()` below mirrors the "Configure GameAnalytics" step of
`.github/workflows/build.yml`; the tests run the real templates through it so a
template edit and a workflow edit cannot drift apart without failing here.
"""
import json
import os
import re
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

WORKFLOW = os.path.join(ROOT, ".github", "workflows", "build.yml")
SDK = os.path.join(ROOT, "sources", "setup", "workspace_template", "javascript",
                   "vendor", "GameAnalytics.min.js")
SDK_LICENSE = SDK.replace(".min.js", ".LICENSE.txt")

HTML_SNIPPET_TEMPLATES = [
    os.path.join(ROOT, "buildtools", "production-index.html"),
    os.path.join(ROOT, "buildtools", "production-index-ext.html"),
    os.path.join(ROOT, "sources", "setup", "workspace_template", "javascript", "index.html"),
]

# Templates whose output is a standalone file that is downloaded and opened from
# disk, so the SDK tag has to be inlined instead of pointing at a .js file.
STANDALONE_TEMPLATES = [
    os.path.join(ROOT, "sources", "setup", "workspace_template", "javascript",
                 "OfflineDownloadTemplate.txt"),
    os.path.join(ROOT, "sources", "setup", "workspace_template", "javascript",
                 "SignedClientTemplate.txt"),
    os.path.join(ROOT, "sources", "resources", "SignedClientTemplate.txt"),
]

GAME_KEY = "0123456789abcdef0123456789abcdef"
SECRET_KEY = "0123456789abcdef0123456789abcdef01234567"

SDK_TAG = '<script src="GameAnalytics.min.js" async></script>'
WORKSPACE_SDK_TAG = '<script src="vendor/GameAnalytics.min.js" async></script>'


def read(path):
    with open(path, "r", encoding="utf-8", newline="") as f:
        return f.read()


def configure(html, game_key, secret_key, build_version="kuack-1"):
    """Mirror of the "Configure GameAnalytics" workflow step."""
    sdk = read(SDK)
    if len(sdk) < 50000:
        raise ValueError("GameAnalytics.min.js looks truncated")
    if "</script" in sdk.lower():
        raise ValueError("GameAnalytics.min.js cannot be inlined")
    if not re.fullmatch(r"[A-Za-z0-9]{32}", game_key):
        game_key = ""
    if not re.fullmatch(r"[A-Za-z0-9]{40}", secret_key):
        secret_key = ""
    if not re.fullmatch(r"[A-Za-z0-9._-]{1,32}", build_version):
        build_version = "kuack"
    if "{{GAMEANALYTICS_GAME_KEY}}" not in html:
        return html
    if SDK_TAG not in html:
        raise ValueError("GameAnalytics SDK tag is missing")
    html = html.replace(SDK_TAG, '<script type="text/javascript">\n' + sdk + '\n</script>')
    return (html.replace("{{GAMEANALYTICS_GAME_KEY}}", game_key)
                .replace("{{GAMEANALYTICS_SECRET_KEY}}", secret_key)
                .replace("{{GAMEANALYTICS_BUILD}}", build_version))


class TemplateTest(unittest.TestCase):
    def test_no_google_analytics_left_anywhere(self):
        markers = ("googletagmanager", "GTM-NQGGWVMZ", "gtag(", "dataLayer", "{{GTAG}}")
        for path in HTML_SNIPPET_TEMPLATES + STANDALONE_TEMPLATES:
            template = read(path)
            for marker in markers:
                self.assertNotIn(marker, template, "%s still contains %r"
                                 % (os.path.basename(path), marker))

    def test_templates_load_the_vendored_sdk_and_the_placeholders(self):
        for path in HTML_SNIPPET_TEMPLATES + STANDALONE_TEMPLATES:
            template = read(path)
            # Only the workspace index.html is served next to the vendored file;
            # the standalone templates inline the SDK at build time.
            tag = WORKSPACE_SDK_TAG if path.endswith(os.path.join("javascript", "index.html")) \
                else SDK_TAG
            self.assertIn(tag, template, path)
            self.assertIn('{{GAMEANALYTICS_GAME_KEY}}', template, path)
            self.assertIn('{{GAMEANALYTICS_SECRET_KEY}}', template, path)
            self.assertIn('{{GAMEANALYTICS_BUILD}}', template, path)
            # the command queue stubs lets the SDK be configured before it loads
            self.assertIn("w.GameAnalytics.q = w.GameAnalytics.q || []", template, path)

    def test_workspace_template_points_at_the_vendored_file(self):
        template = read(os.path.join(
            ROOT, "sources", "setup", "workspace_template", "javascript", "index.html"))
        self.assertIn('<script src="vendor/GameAnalytics.min.js" async></script>', template)

    def test_standalone_templates_are_inlined_into_a_working_page(self):
        for path in STANDALONE_TEMPLATES:
            configured = configure(read(path), GAME_KEY, SECRET_KEY)
            self.assertNotIn(SDK_TAG, configured, path)
            self.assertNotIn("{{GAMEANALYTICS", configured, path)
            self.assertIn(GAME_KEY, configured, path)
            self.assertIn(SECRET_KEY, configured, path)
            self.assertIn("scope.GameAnalytics=GameAnalytics", configured, path)

    def test_missing_secrets_blank_the_keys_instead_of_breaking_the_page(self):
        for path in STANDALONE_TEMPLATES:
            configured = configure(read(path), "", "", "")
            self.assertNotIn("{{GAMEANALYTICS", configured, path)
            self.assertIn('"initialize", "", ""', configured, path)
            self.assertIn('GameAnalyticsBuild = "kuack"', configured, path)

    def test_invalid_keys_are_dropped(self):
        configured = configure(read(STANDALONE_TEMPLATES[0]), "short", "also-short")
        self.assertIn('"initialize", "", ""', configured)
        self.assertNotIn("also-short", configured)


class SdkTest(unittest.TestCase):
    def test_vendored_sdk_is_the_expected_mit_build(self):
        sdk = read(SDK)
        self.assertGreater(len(sdk), 50000, "the SDK looks truncated")
        self.assertIn("scope.GameAnalytics=GameAnalytics", sdk)
        self.assertIn("addDesignEvent", sdk)
        self.assertNotIn("</script", sdk.lower(),
                         "the SDK cannot be inlined into an HTML page")
        self.assertIn("MIT License", read(SDK_LICENSE))
        self.assertIn("Game Analytics", read(SDK_LICENSE))

    def test_sdk_is_versioned_with_the_snippets(self):
        sdk = read(SDK)
        self.assertIn('sdkWrapperVersion="javascript 5.1.0"', sdk)
        for path in HTML_SNIPPET_TEMPLATES + STANDALONE_TEMPLATES:
            self.assertIn("GameAnalytics v5.1.0", read(path), path)

    def test_sdk_reads_the_command_queue_before_it_overrides_it(self):
        # This is what makes the inline snippet able to configure the SDK while
        # it is still downloading.
        sdk = read(SDK)
        self.assertIn(".GameAnalytics.q", sdk)
        self.assertIn("gaCommand", sdk)


class JavaBridgeTest(unittest.TestCase):
    JAVA_HELPER = os.path.join(
        ROOT, "sources", "main", "java", "net", "lax1dude", "eaglercraft", "v1_8",
        "analytics", "GameAnalytics.java")
    TEAVM_BRIDGE = os.path.join(
        ROOT, "sources", "teavm", "java", "net", "lax1dude", "eaglercraft", "v1_8",
        "internal", "PlatformAnalytics.java")

    def test_no_google_analytics_class_is_referenced(self):
        for directory in ("sources", "perfbench"):
            for base, _dirs, files in os.walk(os.path.join(ROOT, directory)):
                for name in files:
                    if not name.endswith(".java"):
                        continue
                    self.assertNotIn("GoogleAnalytics", read(os.path.join(base, name)),
                                     os.path.join(base, name))

    def test_events_are_sent_as_design_events_with_custom_fields(self):
        helper = read(self.JAVA_HELPER)
        self.assertIn("PlatformAnalytics.logDesignEvent(", helper)
        self.assertIn("buildFieldsJson(", helper)
        bridge = read(self.TEAVM_BRIDGE)
        self.assertIn("window.GameAnalytics('addDesignEvent', eventId, fields)", bridge)

    def test_bridge_survives_a_page_without_the_sdk(self):
        bridge = read(self.TEAVM_BRIDGE)
        self.assertIn("typeof window.GameAnalytics !== 'function'", bridge)
        self.assertEqual(bridge.count("} catch (e) {}"), 2)

    def test_gameloop_events_are_still_logged(self):
        minecraft = read(os.path.join(
            ROOT, "sources", "main", "java", "net", "minecraft", "client", "Minecraft.java"))
        self.assertIn('GameAnalytics.logEvent("game_start"', minecraft)
        self.assertIn('GameAnalytics.logSettings(this.gameSettings)', minecraft)
        self.assertIn('GameAnalytics.logServerPlayers(this)', minecraft)

    def test_settings_and_server_players_helpers_exist(self):
        helper = read(self.JAVA_HELPER)
        for event_name in ("user_settings", "visual_settings", "mod_settings", "server_players"):
            self.assertIn(f'logEvent("{event_name}"', helper)


class WorkflowTest(unittest.TestCase):
    def setUp(self):
        self.workflow = read(WORKFLOW)

    def test_keys_come_from_repository_secrets(self):
        self.assertIn("GAME_KEY: ${{ secrets.GAMEANALYTICS_GAME_KEY }}", self.workflow)
        self.assertIn("SECRET_KEY: ${{ secrets.GAMEANALYTICS_SECRET_KEY }}", self.workflow)
        self.assertNotIn("secrets.GTAG", self.workflow)

    def test_step_configures_every_generated_page(self):
        start = self.workflow.index("- name: Configure GameAnalytics")
        step = self.workflow[start:self.workflow.index("- name: Verify build output", start)]
        self.assertIn('Path("dist").glob("*.html")', step)
        self.assertIn("GAMEANALYTICS_GAME_KEY", step)
        self.assertIn("GAMEANALYTICS_SECRET_KEY", step)
        self.assertIn("GAMEANALYTICS_BUILD", step)
        # the standalone HTML files open from disk, so the SDK is inlined
        self.assertIn("inlined", step)
        self.assertLess(self.workflow.index("- name: Compile client"), start)


if __name__ == "__main__":
    unittest.main()
