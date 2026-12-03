"""Regression checks for Brazilian Portuguese translation coverage.

Kuack's en_US.lang is the source of truth for user-facing strings. If a new
string is added there without a matching pt_BR.lang entry, the client shows
the raw key (for example "options.performancePreset.bacteria") whenever the
English fallback is unavailable. These tests keep pt_BR.lang in sync.
"""
import os
import unittest

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

EN_US = os.path.join(ROOT, "sources", "resources", "assets", "minecraft",
                     "lang", "en_US.lang")
PT_BR = os.path.join(ROOT, "sources", "setup", "workspace_template",
                     "javascript", "lang", "pt_BR.lang")


def parse_lang(path):
    keys = {}
    duplicates = []
    with open(path, "r", encoding="utf-8", newline="") as f:
        for raw in f:
            line = raw.rstrip("\n")
            if not line or line.startswith("#") or "=" not in line:
                continue
            key, _, value = line.partition("=")
            if key in keys:
                duplicates.append(key)
            keys[key] = value
    return keys, duplicates


class PtBrTranslationTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.en_us, _ = parse_lang(EN_US)
        cls.pt_br, cls.pt_duplicates = parse_lang(PT_BR)

    def test_no_duplicate_keys(self):
        self.assertEqual(self.pt_duplicates, [],
                         "pt_BR.lang has duplicate keys: %s" % self.pt_duplicates)

    def test_every_english_key_has_a_portuguese_translation(self):
        missing = sorted(set(self.en_us) - set(self.pt_br))
        self.assertEqual(
            missing, [],
            "pt_BR.lang is missing %d key(s) that exist in en_US.lang; "
            "add translations so the client does not show raw keys: %s"
            % (len(missing), missing[:20]))

    def test_translations_are_not_blank_when_english_is_not(self):
        blank = sorted(
            key for key, value in self.en_us.items()
            if value.strip() and key in self.pt_br and not self.pt_br[key].strip()
        )
        self.assertEqual(
            blank, [],
            "pt_BR.lang has blank values for non-blank English strings: %s" % blank)


if __name__ == "__main__":
    unittest.main()