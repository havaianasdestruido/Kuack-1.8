package net.lax1dude.eaglercraft.v1_8;

import net.lax1dude.eaglercraft.v1_8.internal.PlatformInput;

/**
 * Behavioural harness for right-stick camera rotation across all four gamepad
 * presets, deadzone configuration handling, vertical axis sign & inversion,
 * sub-pixel floating-point delta preservation, and non-standard controller axis
 * mapping.
 */
public class GamepadRightStickCheck {

	private static final float DT_60HZ = 1.0F / 60.0F;
	private static final float EPS = 1.0E-4F;

	private static void check(boolean cond, String message) {
		if (!cond) {
			throw new AssertionError(message);
		}
	}

	private static void checkNear(float actual, float expected, float tol, String message) {
		if (Float.isNaN(actual) || Math.abs(actual - expected) > tol) {
			throw new AssertionError(message + " (expected " + expected + ", got " + actual + ")");
		}
	}

	private static void resetPad() {
		PlatformInput.reset();
		PlatformInput.connected = false;
		Gamepad.pollCameraLook(Gamepad.PRESET_LEGACY_CONSOLE, false, true, false, 0.15F, false, DT_60HZ);
		PlatformInput.reset();
	}

	/**
	 * Every single preset (Legacy Console, Xbox, PlayStation, Nintendo Switch) must
	 * move the camera horizontally and vertically with the right analog stick.
	 */
	private static void checkAllPresetsDriveCamera() {
		int[] presets = new int[] {
				Gamepad.PRESET_LEGACY_CONSOLE,
				Gamepad.PRESET_XBOX,
				Gamepad.PRESET_PLAYSTATION,
				Gamepad.PRESET_NINTENDO_SWITCH
		};
		check(presets.length == Gamepad.PRESET_COUNT, "expected all presets covered");

		float baselineDX = 0.0F;
		float baselineDY = 0.0F;

		for (int i = 0; i < presets.length; i++) {
			int preset = presets[i];
			check(Gamepad.presetSupportsCameraLook(preset), "preset " + preset + " must support camera look");

			resetPad();
			// Right stick pushed right (+X) and up (-Y in W3C Gamepad API).
			PlatformInput.axes[2] = 0.8F;
			PlatformInput.axes[3] = -0.6F;
			Gamepad.pollCameraLook(preset, true, true, false, 0.15F, true, DT_60HZ);
			float dx = Gamepad.consumeCameraLookDX();
			float dy = Gamepad.consumeCameraLookDY();
			check(dx > 0.0F, "preset " + preset + ": pushing right stick right must produce positive yaw delta");
			check(dy > 0.0F, "preset " + preset + ": pushing right stick up must produce positive look-up delta");
			// Consuming clears the pending delta so it cannot be applied twice.
			check(Gamepad.getCameraLookDX() == 0.0F && Gamepad.getCameraLookDY() == 0.0F,
					"preset " + preset + ": consumeCameraLook must clear stored delta");

			if (i == 0) {
				baselineDX = dx;
				baselineDY = dy;
			} else {
				checkNear(dx, baselineDX, EPS, "preset " + preset + ": right-stick X speed should match across presets");
				checkNear(dy, baselineDY, EPS, "preset " + preset + ": right-stick Y speed should match across presets");
			}

			// Opposite directions: left (-X) and down (+Y in W3C Gamepad API).
			PlatformInput.axes[2] = -0.8F;
			PlatformInput.axes[3] = 0.6F;
			Gamepad.pollCameraLook(preset, true, true, false, 0.15F, true, DT_60HZ);
			checkNear(Gamepad.consumeCameraLookDX(), -baselineDX, EPS,
					"preset " + preset + ": pushing right stick left must negate yaw delta");
			checkNear(Gamepad.consumeCameraLookDY(), -baselineDY, EPS,
					"preset " + preset + ": pushing right stick down must negate pitch delta");
		}
	}

	/**
	 * Right-stick camera movement must read and respect the configured deadzone
	 * across its full [0.0, 0.5] slider range, radially and without integer
	 * truncation of gentle deflections.
	 */
	private static void checkDeadzoneConfigRespected() {
		for (int preset = 0; preset < Gamepad.PRESET_COUNT; preset++) {
			resetPad();

			// 1. Drift inside configured deadzone produces exact zero movement.
			PlatformInput.axes[2] = 0.14F;
			PlatformInput.axes[3] = 0.0F;
			Gamepad.pollCameraLook(preset, true, true, false, 0.15F, true, DT_60HZ);
			check(Gamepad.consumeCameraLookDX() == 0.0F && Gamepad.consumeCameraLookDY() == 0.0F,
					"preset " + preset + ": stick inside 15% deadzone must not move camera");

			// 2. Lowering the deadzone configuration to 5% makes the exact same 0.14
			// deflection move the camera smoothly.
			Gamepad.pollCameraLook(preset, true, true, false, 0.05F, true, DT_60HZ);
			float lowDzDX = Gamepad.consumeCameraLookDX();
			check(lowDzDX > 0.0F, "preset " + preset + ": lowering deadzone config to 5% must allow 0.14 deflection");

			// 3. Raising the deadzone configuration to 40% suppresses a 0.35 deflection,
			// while 0.45 passes through smoothly.
			PlatformInput.axes[2] = 0.35F;
			PlatformInput.axes[3] = 0.0F;
			Gamepad.pollCameraLook(preset, true, true, false, 0.40F, true, DT_60HZ);
			check(Gamepad.consumeCameraLookDX() == 0.0F,
					"preset " + preset + ": 0.35 deflection must be suppressed by 40% deadzone");

			PlatformInput.axes[2] = 0.45F;
			Gamepad.pollCameraLook(preset, true, true, false, 0.40F, true, DT_60HZ);
			float highDzDX = Gamepad.consumeCameraLookDX();
			float expected = ((0.45F - 0.40F) / (1.0F - 0.40F)) * Gamepad.LOOK_SPEED * DT_60HZ;
			checkNear(highDzDX, expected, EPS, "preset " + preset + ": rescaled response outside 40% deadzone");

			// 4. Radial deadzone check: diagonal (0.12, 0.12) has magnitude ~0.1697 > 0.15,
			// so a radial deadzone lets it move smoothly at 45 degrees without snapping to
			// a single axis, while (0.10, 0.10) (~0.1414 < 0.15) stays still.
			PlatformInput.axes[2] = 0.10F;
			PlatformInput.axes[3] = -0.10F;
			Gamepad.pollCameraLook(preset, true, true, false, 0.15F, true, DT_60HZ);
			check(Gamepad.consumeCameraLookDX() == 0.0F && Gamepad.consumeCameraLookDY() == 0.0F,
					"preset " + preset + ": diagonal inside radial deadzone must stay zero");

			PlatformInput.axes[2] = 0.12F;
			PlatformInput.axes[3] = -0.12F;
			Gamepad.pollCameraLook(preset, true, true, false, 0.15F, true, DT_60HZ);
			float diagDX = Gamepad.consumeCameraLookDX();
			float diagDY = Gamepad.consumeCameraLookDY();
			check(diagDX > 0.0F && diagDY > 0.0F,
					"preset " + preset + ": gentle diagonal outside radial deadzone must produce non-zero float deltas");
			check(diagDX < 1.0F && diagDY < 1.0F,
					"preset " + preset + ": gentle deflection should preserve sub-pixel (< 1.0) precision");
			checkNear(diagDX, diagDY, EPS, "preset " + preset + ": 45-degree diagonal must preserve stick angle");
		}

		// Clamping edge cases: 0%, > 50%, negative, NaN.
		checkNear(Gamepad.clampDeadzone(0.0F), 0.0F, EPS, "0% deadzone preserved");
		checkNear(Gamepad.clampDeadzone(-0.2F), 0.0F, EPS, "negative deadzone clamped to 0");
		checkNear(Gamepad.clampDeadzone(Float.NaN), 0.0F, EPS, "NaN deadzone clamped to 0");
		checkNear(Gamepad.clampDeadzone(0.85F), 0.5F, EPS, "deadzone above max clamped to 0.5");
	}

	/**
	 * Vertical look inversion, GUI suppression, look toggle, and disabled-pad
	 * gating must all behave predictably.
	 */
	private static void checkInversionAndGating() {
		resetPad();
		PlatformInput.axes[2] = 0.75F;
		PlatformInput.axes[3] = -0.75F; // pushed up

		Gamepad.pollCameraLook(Gamepad.PRESET_PLAYSTATION, true, true, false, 0.15F, true, DT_60HZ);
		float normalDX = Gamepad.consumeCameraLookDX();
		float normalDY = Gamepad.consumeCameraLookDY();
		check(normalDX > 0.0F && normalDY > 0.0F, "normal right-up stick produces +dx, +dy");

		Gamepad.pollCameraLook(Gamepad.PRESET_PLAYSTATION, true, true, true, 0.15F, true, DT_60HZ);
		checkNear(Gamepad.consumeCameraLookDX(), normalDX, EPS, "invertLookY must not flip X");
		checkNear(Gamepad.consumeCameraLookDY(), -normalDY, EPS, "invertLookY must negate Y");

		// Disabled look toggle, open GUI, or disabled gamepad must all suppress camera look.
		Gamepad.pollCameraLook(Gamepad.PRESET_PLAYSTATION, true, false, false, 0.15F, true, DT_60HZ);
		check(Gamepad.consumeCameraLookDX() == 0.0F && Gamepad.consumeCameraLookDY() == 0.0F,
				"gamepadLookEnabled=false must suppress right stick");

		Gamepad.pollCameraLook(Gamepad.PRESET_PLAYSTATION, true, true, false, 0.15F, false, DT_60HZ);
		check(Gamepad.consumeCameraLookDX() == 0.0F && Gamepad.consumeCameraLookDY() == 0.0F,
				"open GUI (inGame=false) must suppress right stick");

		Gamepad.pollCameraLook(Gamepad.PRESET_PLAYSTATION, false, true, false, 0.15F, true, DT_60HZ);
		check(Gamepad.consumeCameraLookDX() == 0.0F && Gamepad.consumeCameraLookDY() == 0.0F,
				"gamepadEnabled=false must suppress right stick");
	}

	/**
	 * Non-standard controllers (g.mapping == "") often place the right stick on
	 * (2, 5), (3, 4), or (4, 5) while leaving analog triggers at -1.0 or unused
	 * slots at 0.0, and may sit behind a 0-axis virtual HID device in slot 0.
	 */
	private static void checkNonStandardControllersAndSlotSelection() {
		// Case A: DualShock / DualSense raw HID layout (axes 2=RX, 3=L2=-1, 4=R2=-1, 5=RY, 6/7=hat).
		resetPad();
		PlatformInput.standardMapping = false;
		PlatformInput.axisCount = 8;
		PlatformInput.axes[2] = 0.0F;
		PlatformInput.axes[3] = -1.0F;
		PlatformInput.axes[4] = -1.0F;
		PlatformInput.axes[5] = 0.0F;
		PlatformInput.axes[6] = 1.2857F; // neutral HID hat switch on axis >= 6 must be ignored
		Gamepad.pollCameraLook(Gamepad.PRESET_PLAYSTATION, true, true, false, 0.15F, true, DT_60HZ);
		check(Gamepad.consumeCameraLookDX() == 0.0F && Gamepad.consumeCameraLookDY() == 0.0F,
				"resting -1 triggers and hat switch must not spin the camera");

		PlatformInput.axes[2] = 0.9F;
		PlatformInput.axes[5] = -0.8F;
		Gamepad.pollCameraLook(Gamepad.PRESET_PLAYSTATION, true, true, false, 0.15F, true, DT_60HZ);
		check(Gamepad.consumeCameraLookDX() > 0.0F && Gamepad.consumeCameraLookDY() > 0.0F,
				"DualShock non-standard (2, 5) right stick must move camera");

		// Case B: Linux xpad / DirectInput 6-axis layout (2=LT=-1, 3=RX, 4=RY, 5=RT=-1).
		resetPad();
		PlatformInput.standardMapping = false;
		PlatformInput.axisCount = 6;
		PlatformInput.axes[2] = -1.0F;
		PlatformInput.axes[3] = 0.0F;
		PlatformInput.axes[4] = 0.0F;
		PlatformInput.axes[5] = -1.0F;
		Gamepad.pollCameraLook(Gamepad.PRESET_XBOX, true, true, false, 0.15F, true, DT_60HZ);
		check(Gamepad.consumeCameraLookDX() == 0.0F && Gamepad.consumeCameraLookDY() == 0.0F,
				"resting xpad triggers must not spin the camera");

		PlatformInput.axes[3] = -0.85F;
		PlatformInput.axes[4] = 0.75F;
		Gamepad.pollCameraLook(Gamepad.PRESET_XBOX, true, true, false, 0.15F, true, DT_60HZ);
		check(Gamepad.consumeCameraLookDX() < 0.0F && Gamepad.consumeCameraLookDY() < 0.0F,
				"xpad non-standard (3, 4) right stick must move camera");

		// Case C: Generic USB DragonRise 6-axis layout with all resting zeros and right stick on (2, 5).
		resetPad();
		PlatformInput.standardMapping = false;
		PlatformInput.axisCount = 6;
		Gamepad.pollCameraLook(Gamepad.PRESET_LEGACY_CONSOLE, true, true, false, 0.15F, true, DT_60HZ);
		PlatformInput.axes[2] = 0.7F;
		PlatformInput.axes[5] = -0.7F;
		Gamepad.pollCameraLook(Gamepad.PRESET_LEGACY_CONSOLE, true, true, false, 0.15F, true, DT_60HZ);
		check(Gamepad.consumeCameraLookDX() > 0.0F && Gamepad.consumeCameraLookDY() > 0.0F,
				"generic USB (2, 5) right stick with zeroed axes 3/4 must move camera");

		// Case D: Virtual 0-axis device in slot 0 must be skipped in favour of real 4-axis controller in slot 1.
		resetPad();
		PlatformInput.multiPadMode = true;
		PlatformInput.padConnected[0] = true;
		PlatformInput.padStandard[0] = false;
		PlatformInput.padAxisCount[0] = 0;
		PlatformInput.padConnected[1] = true;
		PlatformInput.padStandard[1] = true;
		PlatformInput.padAxisCount[1] = 4;
		PlatformInput.padAxes[1][2] = 0.8F;
		PlatformInput.padAxes[1][3] = -0.5F;
		Gamepad.pollCameraLook(Gamepad.PRESET_NINTENDO_SWITCH, true, true, false, 0.15F, true, DT_60HZ);
		check(Gamepad.consumeCameraLookDX() > 0.0F && Gamepad.consumeCameraLookDY() > 0.0F,
				"real controller in slot 1 must drive camera when slot 0 has no stick axes");
	}

	public static void main(String[] args) {
		checkAllPresetsDriveCamera();
		checkDeadzoneConfigRespected();
		checkInversionAndGating();
		checkNonStandardControllersAndSlotSelection();
		System.out.println("OK");
	}
}
