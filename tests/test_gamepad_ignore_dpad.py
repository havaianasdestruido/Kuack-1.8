"""Tests for the "Ignore D-Pad" gamepad toggle.

Two layers:

* Source-level checks (no JDK required, always run in CI) that the option is
  declared, toggled, persisted, exposed on the controls screen and handed to the
  gamepad poll, and that the d-pad buttons are the ones being gated.
* A behavioural check that compiles the real
  net.lax1dude.eaglercraft.v1_8.Gamepad against a small PlatformInput stub with
  the repository's bundled ECJ and runs tests/fixtures/gamepad/GamepadDpadCheck.
  It also differentiates the new implementation against a snapshot of the
  pre-toggle class, so "toggle off" is provably unchanged behaviour. Java is
  optional; that test is skipped when no runtime is present.
"""
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
FIXTURES = ROOT / 'tests/fixtures/gamepad'
GAMEPAD = ROOT / 'sources/main/java/net/lax1dude/eaglercraft/v1_8/Gamepad.java'
GAME_SETTINGS = ROOT / 'sources/main/java/net/minecraft/client/settings/GameSettings.java'
GUI_CONTROLS = ROOT / 'sources/main/java/net/minecraft/client/gui/GuiControls.java'
MINECRAFT = ROOT / 'sources/main/java/net/minecraft/client/Minecraft.java'
EN_US = ROOT / 'sources/resources/assets/minecraft/lang/en_US.lang'
ECJ = ROOT / 'buildtools/deps/eclipse-formatter.jar'

OPTION_KEY = 'options.gamepad.ignoreDpad'


def read(path):
    return Path(path).read_text(encoding='utf-8')


def compile_harness(directory):
    subprocess.run(['java', '-cp', str(ECJ),
                    'org.eclipse.jdt.internal.compiler.batch.Main', '-proc:none',
                    '-source', '1.8', '-target', '1.8', '-nowarn', '-encoding', 'UTF-8',
                    '-d', directory,
                    str(FIXTURES / 'PlatformInput.java'),
                    str(FIXTURES / 'OriginalGamepad.java'),
                    str(GAMEPAD),
                    str(FIXTURES / 'GamepadDpadCheck.java')],
                   check=True, capture_output=True, text=True)


class IgnoreDpadWiringTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.gamepad = read(GAMEPAD)
        cls.settings = read(GAME_SETTINGS)
        cls.controls = read(GUI_CONTROLS)
        cls.minecraft = read(MINECRAFT)

    def test_option_is_a_boolean_toggle_labelled_by_a_lang_key(self):
        self.assertIn('GAMEPAD_IGNORE_DPAD("%s", false, true)' % OPTION_KEY,
                      self.settings)

    def test_defaults_to_off_so_existing_players_keep_the_dpad(self):
        self.assertRegex(self.settings,
                         r'public boolean gamepadIgnoreDpad\s*=\s*false;')

    def test_clicking_the_option_flips_the_field(self):
        self.assertRegex(
            self.settings,
            r'if \(parOptions == GameSettings\.Options\.GAMEPAD_IGNORE_DPAD\) \{\s*'
            r'this\.gamepadIgnoreDpad = !this\.gamepadIgnoreDpad;\s*\}')

    def test_button_label_reads_the_field(self):
        self.assertRegex(
            self.settings,
            r'case GAMEPAD_IGNORE_DPAD:\s*return this\.gamepadIgnoreDpad;')

    def test_option_round_trips_through_saved_options(self):
        self.assertIn('printwriter.println("gamepadIgnoreDpad:" + this.gamepadIgnoreDpad);',
                      self.settings)
        self.assertRegex(
            self.settings,
            r'if \(astring\[0\]\.equals\("gamepadIgnoreDpad"\)\) \{\s*'
            r'this\.gamepadIgnoreDpad = astring\[1\]\.equals\("true"\);\s*\}')

    def test_option_is_on_the_controls_screen(self):
        arr = re.search(r'private static final GameSettings\.Options\[\] optionsArr\s*=\s*'
                        r'new GameSettings\.Options\[\]\s*\{(.*?)\};',
                        self.controls, re.DOTALL)
        self.assertIsNotNone(arr, 'GuiControls.optionsArr not found')
        entries = re.findall(r'GameSettings\.Options\.([A-Z_0-9]+)', arr.group(1))
        self.assertIn('GAMEPAD_IGNORE_DPAD', entries)
        self.assertEqual(len(entries), len(set(entries)),
                         'the same option is listed twice on the controls screen')
        # The toggle fills the empty slot next to the deadzone slider instead of
        # pushing the key binding list further down the screen.
        self.assertEqual((len(entries) + 1) // 2, 6,
                         'controls screen grew a row; check the layout still fits')
        # Option ordinals double as GUI button ids, which must stay below 100.
        enum_body = re.search(r'public static enum Options \{(.*?)\n\n',
                              self.settings, re.DOTALL).group(1)
        self.assertLess(len(re.findall(r'([A-Z0-9_]+)\("', enum_body)), 100)

    def test_english_label_exists(self):
        entries = dict(line.split('=', 1) for line in read(EN_US).splitlines()
                       if '=' in line and not line.startswith('#'))
        self.assertIn(OPTION_KEY, entries)
        self.assertTrue(entries[OPTION_KEY].strip())

    def test_minecraft_passes_the_setting_to_the_poll(self):
        call = re.search(r'Gamepad\.update\((.*?)\);', self.minecraft, re.DOTALL)
        self.assertIsNotNone(call, 'Gamepad.update call not found in Minecraft')
        args = [a.strip() for a in call.group(1).split(',')]
        self.assertEqual(args, ['this.gameSettings.gamepadPreset',
                                'this.gameSettings.gamepadEnabled',
                                'this.gameSettings.gamepadLookEnabled',
                                'this.gameSettings.gamepadLookInvert',
                                'this.gameSettings.gamepadIgnoreDpad',
                                'this.gameSettings.gamepadDeadzone',
                                'this.currentScreen == null'])

    def test_poll_signature_takes_the_toggle(self):
        self.assertRegex(
            self.gamepad,
            r'public static void update\(int presetIn, boolean enabledIn, '
            r'boolean lookEnabledIn, boolean invertLookYIn,\s*'
            r'boolean ignoreDpadIn, float deadzoneIn, boolean inGame\)')
        self.assertIn('ignoreDpad = ignoreDpadIn;', self.gamepad)

    def test_only_the_four_dpad_buttons_are_gated(self):
        self.assertRegex(
            self.gamepad,
            r'buttonRaw\[b\] = \(ignoreDpad && isDpadButton\(b\)\) \? false : '
            r'PlatformInput\.gamepadGetButton\(gamepad, b\);')
        self.assertRegex(
            self.gamepad,
            r'private static boolean isDpadButton\(int button\) \{\s*'
            r'return button >= BTN_DPAD_UP && button <= BTN_DPAD_RIGHT;\s*\}')
        # Standard layout: the gated range is exactly the four d-pad directions.
        indices = dict(re.findall(r'private static final int (BTN_DPAD_[A-Z]+) = (\d+);',
                                  self.gamepad))
        self.assertEqual(indices, {'BTN_DPAD_UP': '12', 'BTN_DPAD_DOWN': '13',
                                   'BTN_DPAD_LEFT': '14', 'BTN_DPAD_RIGHT': '15'})

    def test_dpad_button_maps_are_untouched(self):
        # The toggle must gate input, not silently remap the presets.
        maps = re.findall(r'PRESET_BUTTONS\[PRESET_[A-Z_]+\] = new int\[\] \{(.*?)\};',
                          self.gamepad, re.DOTALL)
        self.assertEqual(len(maps), 4)
        for body in maps:
            entries = [e.strip() for e in body.replace('\n', ' ').split(',') if e.strip()]
            self.assertEqual(len(entries), 16)
            self.assertEqual(entries[12:16],
                             ['ACT_HOTBAR_NEXT', 'ACT_HOTBAR_PREV', '-1', '-1'])


@unittest.skipUnless(shutil.which('java'), 'requires Java')
class IgnoreDpadBehaviourTest(unittest.TestCase):
    def test_dpad_toggle_behaviour_and_equivalence(self):
        with tempfile.TemporaryDirectory() as directory:
            compile_harness(directory)
            result = subprocess.run(['java', '-cp', directory, 'GamepadDpadCheck'],
                                    check=True, capture_output=True, text=True, timeout=120)
            self.assertIn('OK', result.stdout)


if __name__ == '__main__':
    unittest.main()
