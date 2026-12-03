package net.lax1dude.eaglercraft.v1_8;

import net.lax1dude.eaglercraft.v1_8.internal.PlatformInput;

/**
 * Snapshot of {@code Gamepad} with {@code ignoreDpad} removed, kept as a
 * behavioural baseline so the differential check in {@code GamepadDpadCheck}
 * can verify that {@code Gamepad} with {@code ignoreDpad = false} produces
 * identical outputs for every button, stick, preset, deadzone and connection
 * combination.
 */
public class OriginalGamepad {

	public static final int ACT_FORWARD = 0;
	public static final int ACT_BACK = 1;
	public static final int ACT_LEFT = 2;
	public static final int ACT_RIGHT = 3;
	public static final int ACT_JUMP = 4;
	public static final int ACT_SNEAK = 5;
	public static final int ACT_SPRINT = 6;
	public static final int ACT_ATTACK = 7;
	public static final int ACT_USE = 8;
	public static final int ACT_PICK = 9;
	public static final int ACT_INVENTORY = 10;
	public static final int ACT_DROP = 11;
	public static final int ACT_CHAT = 12;
	public static final int ACT_PAUSE = 13;
	public static final int ACT_HOTBAR_NEXT = 14;
	public static final int ACT_HOTBAR_PREV = 15;

	public static final int ACTION_COUNT = 16;

	public static final int PRESET_LEGACY_CONSOLE = 0;
	public static final int PRESET_XBOX = 1;
	public static final int PRESET_PLAYSTATION = 2;
	public static final int PRESET_NINTENDO_SWITCH = 3;

	public static final int PRESET_COUNT = 4;

	private static final int BTN_LT = 6;
	private static final int BTN_RT = 7;
	private static final int BUTTON_COUNT = 16;
	private static final int MAX_GAMEPADS = 4;
	private static final int MAX_CANDIDATE_AXES = 6;

	private static final int[][] PRESET_BUTTONS = new int[PRESET_COUNT][BUTTON_COUNT];
	private static final boolean[] PRESET_CAMERA_LOOK = new boolean[PRESET_COUNT];

	static {
		PRESET_BUTTONS[PRESET_LEGACY_CONSOLE] = new int[] {
				ACT_JUMP, ACT_ATTACK, ACT_PICK, ACT_USE, ACT_SNEAK, ACT_SPRINT, -1, -1,
				ACT_INVENTORY, ACT_PAUSE, ACT_DROP, ACT_CHAT, ACT_HOTBAR_NEXT, ACT_HOTBAR_PREV, -1, -1 };

		PRESET_BUTTONS[PRESET_XBOX] = new int[] {
				ACT_JUMP, ACT_USE, ACT_ATTACK, ACT_PICK, ACT_SNEAK, ACT_SPRINT, -1, -1,
				ACT_INVENTORY, ACT_PAUSE, ACT_DROP, ACT_CHAT, ACT_HOTBAR_NEXT, ACT_HOTBAR_PREV, -1, -1 };

		PRESET_BUTTONS[PRESET_PLAYSTATION] = new int[] {
				ACT_JUMP, ACT_USE, ACT_ATTACK, ACT_PICK, ACT_SNEAK, ACT_SPRINT, ACT_DROP, ACT_CHAT,
				ACT_INVENTORY, ACT_PAUSE, -1, -1, ACT_HOTBAR_NEXT, ACT_HOTBAR_PREV, -1, -1 };

		PRESET_BUTTONS[PRESET_NINTENDO_SWITCH] = new int[] {
				ACT_JUMP, ACT_ATTACK, ACT_USE, ACT_PICK, ACT_SNEAK, ACT_SPRINT, -1, -1,
				ACT_INVENTORY, ACT_PAUSE, ACT_DROP, ACT_CHAT, ACT_HOTBAR_NEXT, ACT_HOTBAR_PREV, -1, -1 };

		PRESET_CAMERA_LOOK[PRESET_LEGACY_CONSOLE] = true;
		PRESET_CAMERA_LOOK[PRESET_XBOX] = true;
		PRESET_CAMERA_LOOK[PRESET_PLAYSTATION] = true;
		PRESET_CAMERA_LOOK[PRESET_NINTENDO_SWITCH] = true;
	}

	public static final float LOOK_SPEED = 1000.0F;
	private static final float DEFAULT_TICK_DT = 0.05F;
	private static final float MAX_LOOK_DT = 0.1F;
	private static final float MAX_DEADZONE = 0.5F;

	private static final boolean[] actionDown = new boolean[ACTION_COUNT];
	private static final boolean[] actionPressed = new boolean[ACTION_COUNT];
	private static final boolean[] actionReleased = new boolean[ACTION_COUNT];
	private static final boolean[] prevActionDown = new boolean[ACTION_COUNT];
	private static final boolean[] buttonRaw = new boolean[BUTTON_COUNT];
	private static final float[] stickDeadzoneOut = new float[2];

	private static boolean enabled = false;
	private static int preset = PRESET_LEGACY_CONSOLE;
	private static boolean lookEnabled = true;
	private static boolean invertLookY = false;
	private static float deadzone = 0.15F;

	private static float cameraLookDX = 0.0F;
	private static float cameraLookDY = 0.0F;

	public static void update(int presetIn, boolean enabledIn, boolean lookEnabledIn, boolean invertLookYIn,
			float deadzoneIn, boolean inGame) {
		preset = (presetIn < 0 || presetIn >= PRESET_COUNT) ? PRESET_LEGACY_CONSOLE : presetIn;
		enabled = enabledIn;
		lookEnabled = lookEnabledIn;
		invertLookY = invertLookYIn;
		deadzone = clampDeadzone(deadzoneIn);

		int gamepad = enabled ? findActiveGamepad() : -1;

		for (int i = 0; i < ACTION_COUNT; i++) {
			actionDown[i] = false;
			actionPressed[i] = false;
			actionReleased[i] = false;
		}

		if (gamepad < 0) {
			cameraLookDX = 0.0F;
			cameraLookDY = 0.0F;
			for (int i = 0; i < ACTION_COUNT; i++) {
				if (prevActionDown[i]) {
					actionReleased[i] = true;
				}
				prevActionDown[i] = false;
			}
			return;
		}

		for (int b = 0; b < BUTTON_COUNT; b++) {
			buttonRaw[b] = PlatformInput.gamepadGetButton(gamepad, b);
		}

		int[] map = PRESET_BUTTONS[preset];
		for (int b = 0; b < BUTTON_COUNT; b++) {
			int action = map[b];
			if (action >= 0 && buttonRaw[b]) {
				actionDown[action] = true;
			}
		}

		float lx = sanitizeAxis(PlatformInput.gamepadGetAxis(gamepad, 0));
		float ly = sanitizeAxis(PlatformInput.gamepadGetAxis(gamepad, 1));
		if (ly < -deadzone) {
			actionDown[ACT_FORWARD] = true;
		}
		if (ly > deadzone) {
			actionDown[ACT_BACK] = true;
		}
		if (lx < -deadzone) {
			actionDown[ACT_LEFT] = true;
		}
		if (lx > deadzone) {
			actionDown[ACT_RIGHT] = true;
		}

		for (int i = 0; i < ACTION_COUNT; i++) {
			if (actionDown[i] && !prevActionDown[i]) {
				actionPressed[i] = true;
			} else if (!actionDown[i] && prevActionDown[i]) {
				actionReleased[i] = true;
			}
			prevActionDown[i] = actionDown[i];
		}

		if (lookEnabled && inGame && PRESET_CAMERA_LOOK[preset] && DEFAULT_TICK_DT <= MAX_LOOK_DT) {
			int axisCount = PlatformInput.gamepadGetAxisCount(gamepad);
			if (axisCount > 2) {
				float rawRX = sanitizeAxis(PlatformInput.gamepadGetAxis(gamepad, 2));
				float rawRY = axisCount > 3 ? sanitizeAxis(PlatformInput.gamepadGetAxis(gamepad, 3)) : 0.0F;
				applyRadialDeadzone(rawRX, rawRY, deadzone, stickDeadzoneOut);
				float rx = stickDeadzoneOut[0];
				float ry = stickDeadzoneOut[1];
				if (rx == 0.0F && ry == 0.0F) {
					cameraLookDX = 0.0F;
					cameraLookDY = 0.0F;
				} else {
					float step = LOOK_SPEED * DEFAULT_TICK_DT;
					float dx = rx == 0.0F ? 0.0F : rx * step;
					float dy = ry == 0.0F ? 0.0F : -ry * step;
					if (invertLookY && dy != 0.0F) {
						dy = -dy;
					}
					cameraLookDX = dx;
					cameraLookDY = dy;
				}
			} else {
				cameraLookDX = 0.0F;
				cameraLookDY = 0.0F;
			}
		} else {
			cameraLookDX = 0.0F;
			cameraLookDY = 0.0F;
		}
	}

	private static int findActiveGamepad() {
		if (!PlatformInput.gamepadIsSupported()) {
			return -1;
		}
		int fallback = -1;
		for (int i = 0; i < MAX_GAMEPADS; i++) {
			if (PlatformInput.gamepadIsConnected(i)) {
				if (PlatformInput.gamepadIsStandardMapping(i) || PlatformInput.gamepadGetAxisCount(i) >= MAX_CANDIDATE_AXES - 2) {
					return i;
				}
				if (fallback < 0) {
					fallback = i;
				}
			}
		}
		return fallback;
	}

	private static float clampDeadzone(float deadzoneIn) {
		if (Float.isNaN(deadzoneIn) || deadzoneIn < 0.0F) {
			return 0.0F;
		}
		return deadzoneIn > MAX_DEADZONE ? MAX_DEADZONE : deadzoneIn;
	}

	private static float sanitizeAxis(float value) {
		if (Float.isNaN(value) || Float.isInfinite(value)) {
			return 0.0F;
		}
		if (value < -1.0F) {
			return -1.0F;
		}
		if (value > 1.0F) {
			return 1.0F;
		}
		return value;
	}

	private static void applyRadialDeadzone(float rawX, float rawY, float dz, float[] outXY) {
		float clampedDz = clampDeadzone(dz);
		float x = sanitizeAxis(rawX);
		float y = sanitizeAxis(rawY);
		float magSq = x * x + y * y;
		if (magSq <= clampedDz * clampedDz || magSq == 0.0F) {
			outXY[0] = 0.0F;
			outXY[1] = 0.0F;
			return;
		}
		float mag = (float) Math.sqrt((double) magSq);
		float clampedMag = mag > 1.0F ? 1.0F : mag;
		float rescaled = (clampedMag - clampedDz) / (1.0F - clampedDz);
		float scale = rescaled / mag;
		outXY[0] = x == 0.0F ? 0.0F : x * scale;
		outXY[1] = y == 0.0F ? 0.0F : y * scale;
	}

	public static float getCameraLookDX() {
		return cameraLookDX;
	}

	public static float getCameraLookDY() {
		return cameraLookDY;
	}

	public static boolean isSupported() {
		return PlatformInput.gamepadIsSupported();
	}

	public static boolean isConnected() {
		if (!isSupported()) {
			return false;
		}
		for (int i = 0; i < MAX_GAMEPADS; i++) {
			if (PlatformInput.gamepadIsConnected(i)) {
				return true;
			}
		}
		return false;
	}

	public static boolean isActionDown(int action) {
		if (action < 0 || action >= ACTION_COUNT) {
			return false;
		}
		return actionDown[action];
	}

	public static boolean isActionPressed(int action) {
		if (action < 0 || action >= ACTION_COUNT) {
			return false;
		}
		boolean pressed = actionPressed[action];
		actionPressed[action] = false;
		return pressed;
	}

	public static boolean isActionReleased(int action) {
		if (action < 0 || action >= ACTION_COUNT) {
			return false;
		}
		boolean released = actionReleased[action];
		actionReleased[action] = false;
		return released;
	}
}
