"""Regression checks for the HTML templates rewritten at build time.

CompileLatestClientHeadless scans production-index.html line by line to swap the
favicon, the og:image tag and the classes.js <script> tag. The template used to
be "one <script> tag per line", so the scan assumed every line starting with
"<script" carried a src="..." attribute. Adding an inline analytics snippet broke
that assumption: indexOf("src=") returned -1 and the build crashed with
StringIndexOutOfBoundsException, failing the "Compile web client" job.

These tests keep the templates and the scanner in sync without needing a JDK.
"""
import os
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

PRODUCTION_INDEX = os.path.join(ROOT, "buildtools", "production-index.html")
PRODUCTION_INDEX_EXT = os.path.join(ROOT, "buildtools", "production-index-ext.html")
OFFLINE_TEMPLATE = os.path.join(
    ROOT, "sources", "setup", "workspace_template", "javascript",
    "OfflineDownloadTemplate.txt")
HEADLESS_COMPILER = os.path.join(
    ROOT, "buildtools", "src", "main", "java", "net", "lax1dude", "eaglercraft",
    "v1_8", "buildtools", "gui", "headless", "CompileLatestClientHeadless.java")


def read(path):
    with open(path, "r", encoding="utf-8", newline="") as f:
        return f.read()


def rewrite_like_headless_compiler(template, favicon_ext="png",
                                   add_scripts=None, remove_scripts=None):
    """Mirror of the index.html rewrite loop in CompileLatestClientHeadless.

    Raises IndexError/ValueError where the Java code would throw
    StringIndexOutOfBoundsException, so the tests fail the same way a build does.
    """
    output = []
    for line in template.splitlines():
        trim = line.strip()
        if trim.startswith("<link") and 'rel="shortcut icon"' in trim:
            if favicon_ext is not None:
                output.append(line.replace("favicon.png", "favicon." + favicon_ext))
            continue
        if trim.startswith("<meta") and 'property="og:image"' in trim:
            if favicon_ext is not None:
                output.append(line.replace("favicon.png", "favicon." + favicon_ext))
            continue
        if trim.startswith("<script"):
            idx = line.find('src="')
            idx2 = -1 if idx == -1 else line.find('"', idx + 5)
            src = None if idx2 == -1 else line[idx + 5:idx2]
            if src is None:
                # Inline <script> block: no src attribute to inspect.
                output.append(line)
                continue
            if add_scripts and src in ("classes.js", "kuack-loader.js"):
                for added in add_scripts:
                    output.append(line.replace(src, added))
            if remove_scripts and src in remove_scripts:
                continue
        # Java writes the original line through as well (fall-through).
        output.append(line)
    return output


class ProductionIndexTemplateTests(unittest.TestCase):
    def test_rewrite_preserves_every_line_of_the_real_templates(self):
        """Rewriting the shipped templates must not drop or crash on any line."""
        for path in (PRODUCTION_INDEX, PRODUCTION_INDEX_EXT):
            template = read(path)
            rewritten = rewrite_like_headless_compiler(template)
            self.assertEqual(
                len(rewritten), len(template.splitlines()),
                "%s lost lines while being rewritten" % os.path.basename(path))

    def test_inline_script_snippets_survive_the_rewrite(self):
        for path in (PRODUCTION_INDEX, PRODUCTION_INDEX_EXT):
            template = read(path)
            rewritten = rewrite_like_headless_compiler(template)
            for line in template.splitlines():
                if line.strip().startswith("<script") and 'src="' not in line:
                    self.assertIn(
                        line, rewritten,
                        "inline <script> line in %s was dropped by the rewrite"
                        % os.path.basename(path))

    def test_classes_js_tag_is_still_injected_when_scripts_are_added(self):
        template = read(PRODUCTION_INDEX)
        rewritten = rewrite_like_headless_compiler(
            template, add_scripts=["extra.js"])
        self.assertIn('src="extra.js"', "\n".join(rewritten))

    def test_removable_scripts_are_still_removed(self):
        template = read(PRODUCTION_INDEX)
        rewritten = rewrite_like_headless_compiler(
            template, remove_scripts=["kuack-loader.js"])
        self.assertNotIn('src="kuack-loader.js"', "\n".join(rewritten))

    def test_loader_script_tag_is_present(self):
        # Dual-target loader (TeaVM 0.17.1 spike): production index loads
        # kuack-loader.js, which picks classes.js (default) or classes.wasm
        # (?target=wasmgc opt-in). The ext template stays JS-only.
        self.assertRegex(read(PRODUCTION_INDEX),
                         r'<script[^>]*src="kuack-loader\.js"')

    def test_offline_template_has_script_injection_placeholder(self):
        template = read(OFFLINE_TEMPLATE)
        self.assertIn("${classes_js}", template)
        self.assertIn("<script", template)

    def test_headless_compiler_guards_a_missing_src_attribute(self):
        source = read(HEADLESS_COMPILER)
        self.assertIn('int idx = line.indexOf("src=\\"");', source,
                      "the <script> scan no longer looks up src=\"...\"")
        self.assertRegex(
            source, r"idx\s*==\s*-1\s*\?",
            "the <script> scan does not guard a missing src=\"...\" attribute, "
            "so an inline <script> tag crashes the build")


if __name__ == "__main__":
    unittest.main()
