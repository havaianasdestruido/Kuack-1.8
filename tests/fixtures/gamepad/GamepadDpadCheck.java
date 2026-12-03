import java.util.Random;

import net.lax1dude.eaglercraft.v1_8.Gamepad;
import net.lax1dude.eaglercraft.v1_8.OriginalGamepad;
import net.lax1dude.eaglercraft.v1_8.internal.PlatformInput;

/**
 * Behavioural check for the "Ignore D-Pad" gamepad toggle.
 *
 * <p>
 * Runs the real Gamepad class against the PlatformInput stub and asserts that:
 * <ul>
 * <li>with the toggle off the d-pad still maps to the hotbar actions, in every
 * preset;</li>
 * <li>with the toggle on no d-pad button produces any action, the d-pad is not
 * even polled, and every other button/stick keeps working;</li>
 * <li>flipping the toggle while a d-pad button is held emits the matching
 * release, so nothing stays stuck down;</li>
 * <li>with the toggle off the new implementation is bit-for-bit equivalent to
 * the pre-toggle snapshot (OriginalGamepad) over randomised controller states.
 * </ul>
 * Prints "OK" when every check passes; throws otherwise.
 */
public class GamepadDpadCheck {

	private static final int DPAD_UP = 12;
	private static final int DPAD_DOWN = 13;
	private static final int DPAD_LEFT = 14;
	private static final int DPAD_RIGHT = 15;

	private static final float DEADZONE = 0.15F;

	private static void check(boolean cond, String what) {
		if (!cond) {
			throw new AssertionError("FAILED: " + what);
		}
	}

	/** One tick with the toggle in the given state; returns nothing, state is read after. */
	private static void tick(int preset, boolean ignoreDpad, boolean look, boolean invertY, boolean inGame) {
		Gamepad.update(preset, true, look, invertY, ignoreDpad, DEADZONE, inGame);
	}

	private static void originalTick(int preset, boolean look, boolean invertY, boolean inGame) {
		OriginalGamepad.update(preset, true, look, invertY, DEADZONE, inGame);
	}

	private static boolean anyActionDown() {
		for (int i = 0; i < Gamepad.ACTION_COUNT; i++) {
			if (Gamepad.isActionDown(i)) {
				return true;
			}
		}
		return false;
	}

	/** Drains the one-shot press/release flags so the next tick starts clean. */
	private static void drain() {
		for (int i = 0; i < Gamepad.ACTION_COUNT; i++) {
			Gamepad.isActionPressed(i);
			Gamepad.isActionReleased(i);
		}
	}

	private static void resetController() {
		PlatformInput.reset();
		// Settle both implementations into a fully released state.
		tick(Gamepad.PRESET_LEGACY_CONSOLE, false, true, false, true);
		originalTick(Gamepad.PRESET_LEGACY_CONSOLE, true, false, true);
		drain();
	}

	/**
	 * With the toggle off, d-pad up/down are the hotbar next/previous actions in
	 * every preset, and left/right stay unmapped.
	 */
	private static void checkDpadStillMappedWhenToggleOff() {
		for (int preset = 0; preset < Gamepad.PRESET_COUNT; preset++) {
			resetController();
			PlatformInput.buttons[DPAD_UP] = true;
			tick(preset, false, true, false, true);
			check(Gamepad.isActionDown(Gamepad.ACT_HOTBAR_NEXT), "preset " + preset + ": d-pad up held");
			check(Gamepad.isActionPressed(Gamepad.ACT_HOTBAR_NEXT), "preset " + preset + ": d-pad up press");
			drain();
			PlatformInput.buttons[DPAD_UP] = false;
			PlatformInput.buttons[DPAD_DOWN] = true;
			tick(preset, false, true, false, true);
			check(Gamepad.isActionReleased(Gamepad.ACT_HOTBAR_NEXT), "preset " + preset + ": d-pad up release");
			check(Gamepad.isActionPressed(Gamepad.ACT_HOTBAR_PREV), "preset " + preset + ": d-pad down press");
			drain();
			PlatformInput.buttons[DPAD_DOWN] = false;
			PlatformInput.buttons[DPAD_LEFT] = true;
			PlatformInput.buttons[DPAD_RIGHT] = true;
			tick(preset, false, true, false, true);
			check(!anyActionDown(), "preset " + preset + ": d-pad left/right are unmapped");
			drain();
		}
	}

	/** With the toggle on, no d-pad direction produces an action in any preset. */
	private static void checkDpadIgnoredWhenToggleOn() {
		for (int preset = 0; preset < Gamepad.PRESET_COUNT; preset++) {
			resetController();
			for (int b = DPAD_UP; b <= DPAD_RIGHT; b++) {
				PlatformInput.buttons[b] = true;
			}
			PlatformInput.buttonReads = 0;
			tick(preset, true, true, false, true);
			check(!anyActionDown(), "preset " + preset + ": ignored d-pad produced an action");
			for (int i = 0; i < Gamepad.ACTION_COUNT; i++) {
				check(!Gamepad.isActionPressed(i), "preset " + preset + ": ignored d-pad press on action " + i);
				check(!Gamepad.isActionReleased(i), "preset " + preset + ": ignored d-pad release on action " + i);
			}
			// 16 standard buttons minus the 4 ignored d-pad directions.
			check(PlatformInput.buttonReads == 12,
					"preset " + preset + ": expected 12 button reads, got " + PlatformInput.buttonReads);
			drain();
		}
	}

	/** Everything that is not the d-pad keeps working while the d-pad is ignored. */
	private static void checkOtherInputUnaffected() {
		resetController();
		for (int b = DPAD_UP; b <= DPAD_RIGHT; b++) {
			PlatformInput.buttons[b] = true;
		}
		PlatformInput.buttons[0] = true; // A / cross: jump in every preset
		PlatformInput.axes[1] = -1.0F; // left stick pushed forward
		PlatformInput.axes[2] = 1.0F; // right stick pushed right
		PlatformInput.axes[3] = 1.0F; // right stick pushed down
		tick(Gamepad.PRESET_XBOX, true, true, false, true);
		check(Gamepad.isActionDown(Gamepad.ACT_JUMP), "face button still jumps with d-pad ignored");
		check(Gamepad.isActionDown(Gamepad.ACT_FORWARD), "left stick still moves with d-pad ignored");
		check(!Gamepad.isActionDown(Gamepad.ACT_HOTBAR_NEXT), "d-pad up still ignored");
		check(!Gamepad.isActionDown(Gamepad.ACT_HOTBAR_PREV), "d-pad down still ignored");
		check(PlatformInput.lookDX > 0 && PlatformInput.lookDY > 0, "right stick still drives the camera");
		int dx = PlatformInput.lookDX;
		int dy = PlatformInput.lookDY;
		drain();

		// Inverted look flips only the vertical axis, exactly as before.
		PlatformInput.lookDX = 0;
		PlatformInput.lookDY = 0;
		tick(Gamepad.PRESET_XBOX, true, true, true, true);
		check(PlatformInput.lookDX == dx && PlatformInput.lookDY == -dy, "invert look unchanged");
		drain();

		// Look is still suppressed while a GUI is open.
		PlatformInput.lookDX = 0;
		PlatformInput.lookDY = 0;
		tick(Gamepad.PRESET_XBOX, true, true, false, false);
		check(PlatformInput.lookDX == 0 && PlatformInput.lookDY == 0, "no look delta while a GUI is open");
		drain();
	}

	/** Flipping the toggle mid-press must not leave a held action behind. */
	private static void checkToggleWhileHeld() {
		resetController();
		PlatformInput.buttons[DPAD_UP] = true;
		tick(Gamepad.PRESET_LEGACY_CONSOLE, false, true, false, true);
		check(Gamepad.isActionPressed(Gamepad.ACT_HOTBAR_NEXT), "hotbar press before the toggle");
		drain();

		// Toggle on while the button is still physically held.
		tick(Gamepad.PRESET_LEGACY_CONSOLE, true, true, false, true);
		check(!Gamepad.isActionDown(Gamepad.ACT_HOTBAR_NEXT), "hotbar not held after ignoring the d-pad");
		check(Gamepad.isActionReleased(Gamepad.ACT_HOTBAR_NEXT), "release emitted when the d-pad gets ignored");
		drain();

		// Still held, still ignored: no repeats.
		tick(Gamepad.PRESET_LEGACY_CONSOLE, true, true, false, true);
		check(!Gamepad.isActionPressed(Gamepad.ACT_HOTBAR_NEXT), "no repeat while ignored");
		check(!Gamepad.isActionReleased(Gamepad.ACT_HOTBAR_NEXT), "no second release while ignored");
		drain();

		// Toggle back off with the button never released: presses again.
		tick(Gamepad.PRESET_LEGACY_CONSOLE, false, true, false, true);
		check(Gamepad.isActionPressed(Gamepad.ACT_HOTBAR_NEXT), "press again when the d-pad is re-enabled");
		drain();
	}

	/** Disconnecting while ignored still reports a clean, empty state. */
	private static void checkDisconnect() {
		resetController();
		PlatformInput.buttons[DPAD_UP] = true;
		PlatformInput.buttons[0] = true;
		tick(Gamepad.PRESET_LEGACY_CONSOLE, false, true, false, true);
		drain();
		PlatformInput.connected = false;
		tick(Gamepad.PRESET_LEGACY_CONSOLE, true, true, false, true);
		check(!anyActionDown(), "nothing held after disconnect");
		check(Gamepad.isActionReleased(Gamepad.ACT_JUMP), "jump released on disconnect");
		check(Gamepad.isActionReleased(Gamepad.ACT_HOTBAR_NEXT), "hotbar released on disconnect");
		drain();
	}

	/**
	 * Differential check: with the toggle off, the new implementation must match
	 * the pre-toggle snapshot for every action flag and the injected look delta.
	 */
	private static void checkEquivalenceWithOriginal() {
		Random rnd = new Random(0x18D4ADL);
		for (int iter = 0; iter < 20000; iter++) {
			int preset = rnd.nextInt(Gamepad.PRESET_COUNT);
			boolean look = rnd.nextBoolean();
			boolean invertY = rnd.nextBoolean();
			boolean inGame = rnd.nextBoolean();
			boolean enabled = rnd.nextInt(8) != 0;
			boolean connected = rnd.nextInt(8) != 0;
			PlatformInput.supported = rnd.nextInt(16) != 0;
			PlatformInput.connected = connected;
			for (int b = 0; b < 16; b++) {
				PlatformInput.buttons[b] = rnd.nextInt(4) == 0;
			}
			for (int a = 0; a < 4; a++) {
				PlatformInput.axes[a] = (rnd.nextFloat() * 2.0F) - 1.0F;
			}
			float deadzone = rnd.nextFloat() * 0.6F;
			PlatformInput.lookDX = 0;
			PlatformInput.lookDY = 0;
			Gamepad.update(preset, enabled, look, invertY, false, deadzone, inGame);
			int newDX = PlatformInput.lookDX;
			int newDY = PlatformInput.lookDY;
			boolean[] down = new boolean[Gamepad.ACTION_COUNT];
			boolean[] pressed = new boolean[Gamepad.ACTION_COUNT];
			boolean[] released = new boolean[Gamepad.ACTION_COUNT];
			for (int i = 0; i < Gamepad.ACTION_COUNT; i++) {
				down[i] = Gamepad.isActionDown(i);
				pressed[i] = Gamepad.isActionPressed(i);
				released[i] = Gamepad.isActionReleased(i);
			}

			PlatformInput.lookDX = 0;
			PlatformInput.lookDY = 0;
			OriginalGamepad.update(preset, enabled, look, invertY, deadzone, inGame);
			String where = "iteration " + iter + " (preset " + preset + ")";
			check(PlatformInput.lookDX == newDX && PlatformInput.lookDY == newDY, "look delta differs at " + where);
			check(Gamepad.isSupported() == OriginalGamepad.isSupported(), "isSupported differs at " + where);
			check(Gamepad.isConnected() == OriginalGamepad.isConnected(), "isConnected differs at " + where);
			for (int i = 0; i < Gamepad.ACTION_COUNT; i++) {
				check(down[i] == OriginalGamepad.isActionDown(i), "action " + i + " held state differs at " + where);
				check(pressed[i] == OriginalGamepad.isActionPressed(i), "action " + i + " press differs at " + where);
				check(released[i] == OriginalGamepad.isActionReleased(i),
						"action " + i + " release differs at " + where);
			}
		}
	}

	public static void main(String[] args) {
		checkDpadStillMappedWhenToggleOff();
		checkDpadIgnoredWhenToggleOn();
		checkOtherInputUnaffected();
		checkToggleWhileHeld();
		checkDisconnect();
		checkEquivalenceWithOriginal();
		System.out.println("OK");
	}
}
