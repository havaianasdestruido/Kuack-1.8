package net.lax1dude.eaglercraft.v1_8;

import net.lax1dude.eaglercraft.v1_8.internal.PlatformInput;

/**
 * Copyright (c) 2022-2024 lax1dude, ayunami2000. All Rights Reserved.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT
 * NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,
 * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 */

/**
 * Gamepad (controller) input for the browser client.
 *
 * <p>
 * This class is intentionally platform agnostic and only deals in <em>logical
 * actions</em> and floating-point camera look deltas. The platform specific
 * {@link PlatformInput} implementation is responsible for reading the raw
 * controller state (browser Gamepad API on the web runtime), and this class
 * translates that raw state into a small set of logical actions using the
 * selected preset. The game (which owns the {@code KeyBinding} configuration)
 * is then responsible for mapping those logical actions onto the actual
 * key/mouse bindings, so rebinding keys in the controls screen keeps working
 * with a gamepad attached.
 *
 * <p>
 * Every control preset maps the right analog stick to camera rotation, reading
 * the configured stick deadzone radially and producing per-frame floating-point
 * look deltas for {@code EntityRenderer} without integer truncation.
 *
 * <p>
 * No threads or JVM-only APIs are used here, so this stays TeaVM compatible.
 */
public class Gamepad {

	/**
	 * Logical action identifiers. These are stable and are what the game maps to
	 * key bindings.
	 */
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

	/**
	 * Preset identifiers, inspired by the control schemes of the legacy Minecraft
	 * console edition and the various console families.
	 */
	public static final int PRESET_LEGACY_CONSOLE = 0;
	public static final int PRESET_XBOX = 1;
	public static final int PRESET_PLAYSTATION = 2;
	public static final int PRESET_NINTENDO_SWITCH = 3;

	public static final int PRESET_COUNT = 4;

	/*
	 * Standard gamepad button indices, as defined by the W3C Gamepad API. The same
	 * physical buttons are exposed by Xbox, PlayStation and Switch controllers, just
	 * with different names, which is why the presets below only differ in which
	 * logical action each button is mapped to.
	 */
	private static final int BTN_A = 0;
	private static final int BTN_B = 1;
	private static final int BTN_X = 2;
	private static final int BTN_Y = 3;
	private static final int BTN_LB = 4;
	private static final int BTN_RB = 5;
	private static final int BTN_LT = 6;
	private static final int BTN_RT = 7;
	private static final int BTN_BACK = 8;
	private static final int BTN_START = 9;
	private static final int BTN_L3 = 10;
	private static final int BTN_R3 = 11;
	private static final int BTN_DPAD_UP = 12;
	private static final int BTN_DPAD_DOWN = 13;
	private static final int BTN_DPAD_LEFT = 14;
	private static final int BTN_DPAD_RIGHT = 15;

	private static final int BUTTON_COUNT = 16;

	/**
	 * Browsers expose at most four gamepads through the standard Gamepad API.
	 */
	private static final int MAX_GAMEPADS = 4;

	/**
	 * Candidate HID stick axis slots inspected on non-standard controllers
	 * ({@code X=0, Y=1, Z=2, Rx=3, Ry=4, Rz=5}). Higher indices such as raw hat
	 * switches ({@code >= 6}) are never treated as right-stick axes.
	 */
	private static final int MAX_CANDIDATE_AXES = 6;

	/**
	 * Per preset button map: gamepad button index -> logical action, or {@code -1}
	 * when the button is unmapped.
	 */
	private static final int[][] PRESET_BUTTONS = new int[PRESET_COUNT][BUTTON_COUNT];

	/**
	 * Per preset right-stick camera look map. All four console presets drive the
	 * camera with the right analog stick.
	 */
	private static final boolean[] PRESET_CAMERA_LOOK = new boolean[PRESET_COUNT];

	static {
		// Legacy Minecraft console edition style: A jumps, B attacks, X picks the
		// block and Y uses the item.
		PRESET_BUTTONS[PRESET_LEGACY_CONSOLE] = new int[] {
				ACT_JUMP, ACT_ATTACK, ACT_PICK, ACT_USE, ACT_SNEAK, ACT_SPRINT, -1, -1,
				ACT_INVENTORY, ACT_PAUSE, ACT_DROP, ACT_CHAT, ACT_HOTBAR_NEXT, ACT_HOTBAR_PREV, -1, -1 };

		// Xbox style: A jumps, X attacks, B uses, Y picks the block.
		PRESET_BUTTONS[PRESET_XBOX] = new int[] {
				ACT_JUMP, ACT_USE, ACT_ATTACK, ACT_PICK, ACT_SNEAK, ACT_SPRINT, -1, -1,
				ACT_INVENTORY, ACT_PAUSE, ACT_DROP, ACT_CHAT, ACT_HOTBAR_NEXT, ACT_HOTBAR_PREV, -1, -1 };

		// PlayStation style: Cross jumps, Square attacks, Circle uses, Triangle picks
		// the block. Drop and chat live on the L2/R2 triggers instead of the stick
		// clicks to match the PlayStation layout.
		PRESET_BUTTONS[PRESET_PLAYSTATION] = new int[] {
				ACT_JUMP, ACT_USE, ACT_ATTACK, ACT_PICK, ACT_SNEAK, ACT_SPRINT, ACT_DROP, ACT_CHAT,
				ACT_INVENTORY, ACT_PAUSE, -1, -1, ACT_HOTBAR_NEXT, ACT_HOTBAR_PREV, -1, -1 };

		// Nintendo Switch style: A jumps, B attacks, X uses, Y picks the block.
		PRESET_BUTTONS[PRESET_NINTENDO_SWITCH] = new int[] {
				ACT_JUMP, ACT_ATTACK, ACT_USE, ACT_PICK, ACT_SNEAK, ACT_SPRINT, -1, -1,
				ACT_INVENTORY, ACT_PAUSE, ACT_DROP, ACT_CHAT, ACT_HOTBAR_NEXT, ACT_HOTBAR_PREV, -1, -1 };

		PRESET_CAMERA_LOOK[PRESET_LEGACY_CONSOLE] = true;
		PRESET_CAMERA_LOOK[PRESET_XBOX] = true;
		PRESET_CAMERA_LOOK[PRESET_PLAYSTATION] = true;
		PRESET_CAMERA_LOOK[PRESET_NINTENDO_SWITCH] = true;
	}

	/**
	 * Full-deflection right-stick camera rotation speed in "mouse delta" units per
	 * second. At default 100% mouse sensitivity ({@code f1 = 1.0}, {@code 0.15}
	 * degrees per unit in {@code Entity.setAngles}), {@code 1000} units/s equals
	 * {@code 150} degrees/s, and mouse sensitivity / zoom scale on top of it.
	 */
	public static final float LOOK_SPEED = 1000.0F;

	private static final float DEFAULT_TICK_DT = 0.05F;
	private static final float MAX_LOOK_DT = 0.1F;
	private static final float DEFAULT_DEADZONE = 0.15F;
	private static final float MAX_DEADZONE = 0.5F;

	private static final boolean[] actionDown = new boolean[ACTION_COUNT];
	private static final boolean[] actionPressed = new boolean[ACTION_COUNT];
	private static final boolean[] actionReleased = new boolean[ACTION_COUNT];
	private static final boolean[] prevActionDown = new boolean[ACTION_COUNT];
	private static final boolean[] buttonRaw = new boolean[BUTTON_COUNT];

	private static final float[] rawAxisScratch = new float[MAX_CANDIDATE_AXES];
	private static final float[] axisInitial = new float[MAX_CANDIDATE_AXES];
	private static final boolean[] axisNonStick = new boolean[MAX_CANDIDATE_AXES];
	private static final float[] stickDeadzoneOut = new float[2];

	private static int activeGamepadIndex = -1;
	private static boolean axisBaselineCaptured = false;
	private static int activeStickAxesMask = 0;

	private static boolean enabled = false;
	private static int preset = PRESET_LEGACY_CONSOLE;
	private static boolean lookEnabled = true;
	private static boolean invertLookY = false;
	private static boolean ignoreDpad = false;
	private static float deadzone = DEFAULT_DEADZONE;

	private static float cameraLookDX = 0.0F;
	private static float cameraLookDY = 0.0F;

	/**
	 * Called once per tick by the game. Polls the raw controller state from the
	 * platform layer and (when enabled and a controller is connected) refreshes the
	 * logical action state and updates the right-stick camera look state.
	 *
	 * @param presetIn      the selected preset id
	 * @param enabledIn     whether gamepad input is enabled in the settings
	 * @param lookEnabledIn whether the right stick drives the camera
	 * @param invertLookYIn whether to invert the vertical look axis
	 * @param ignoreDpadIn  whether the four d-pad buttons are ignored entirely,
	 *                      so they never trigger their mapped actions
	 * @param deadzoneIn    the analog stick deadzone, clamped to [0, 0.5]
	 * @param inGame        whether the player is currently in-game (no GUI open). Look
	 *                      delta is only produced while in-game.
	 */
	public static void update(int presetIn, boolean enabledIn, boolean lookEnabledIn, boolean invertLookYIn,
			boolean ignoreDpadIn, float deadzoneIn, boolean inGame) {
		preset = normalizePreset(presetIn);
		enabled = enabledIn;
		lookEnabled = lookEnabledIn;
		invertLookY = invertLookYIn;
		ignoreDpad = ignoreDpadIn;
		deadzone = clampDeadzone(deadzoneIn);

		int gamepad = enabled ? findActiveGamepad() : -1;
		syncGamepadCalibrationSlot(gamepad);

		// Action state is recomputed from scratch every tick so released buttons
		// and centered sticks do not leave actions stuck "down".
		for (int i = 0; i < ACTION_COUNT; i++) {
			actionDown[i] = false;
			actionPressed[i] = false;
			actionReleased[i] = false;
		}

		if (gamepad < 0) {
			cameraLookDX = 0.0F;
			cameraLookDY = 0.0F;
			// The controller went away (or was disabled); report a release for
			// everything that was held on the previous tick so the game sees the
			// matching key-up events and does not stay stuck.
			for (int i = 0; i < ACTION_COUNT; i++) {
				if (prevActionDown[i]) {
					actionReleased[i] = true;
				}
				prevActionDown[i] = false;
			}
			return;
		}

		for (int b = 0; b < BUTTON_COUNT; b++) {
			// An ignored d-pad button is read as released rather than mapped and
			// then discarded, so the transition logic below still emits the
			// release for a button that was held when the toggle was switched on
			// (and skips the platform read entirely).
			buttonRaw[b] = (ignoreDpad && isDpadButton(b)) ? false : PlatformInput.gamepadGetButton(gamepad, b);
		}

		int[] map = PRESET_BUTTONS[preset];
		for (int b = 0; b < BUTTON_COUNT; b++) {
			int action = map[b];
			if (action >= 0 && buttonRaw[b]) {
				actionDown[action] = true;
			}
		}

		// Left stick drives movement. The Gamepad API reports the left stick's
		// vertical axis as positive when pushed down, so forward is the negative
		// direction.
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

		// Derive one-shot press/release transitions from the held state. The game
		// only updates its key binding state from input events, so the caller uses
		// these to queue synthetic key/mouse press and release events.
		for (int i = 0; i < ACTION_COUNT; i++) {
			if (actionDown[i] && !prevActionDown[i]) {
				actionPressed[i] = true;
			} else if (!actionDown[i] && prevActionDown[i]) {
				actionReleased[i] = true;
			}
			prevActionDown[i] = actionDown[i];
		}

		computeCameraLook(gamepad, preset, lookEnabled, invertLookY, deadzone, inGame, DEFAULT_TICK_DT,
				buttonRaw[BTN_LT] || buttonRaw[BTN_RT]);
	}

	/**
	 * Polls the right analog stick once per render frame and computes frame-rate
	 * independent floating-point camera deltas using the configured deadzone.
	 */
	public static void pollCameraLook(int presetIn, boolean enabledIn, boolean lookEnabledIn, boolean invertLookYIn,
			float deadzoneIn, boolean inGame, float dtSeconds) {
		int normalizedPreset = normalizePreset(presetIn);
		float clampedDeadzone = clampDeadzone(deadzoneIn);
		preset = normalizedPreset;
		enabled = enabledIn;
		lookEnabled = lookEnabledIn;
		invertLookY = invertLookYIn;
		deadzone = clampedDeadzone;

		int gamepad = enabledIn ? findActiveGamepad() : -1;
		syncGamepadCalibrationSlot(gamepad);
		if (gamepad < 0) {
			cameraLookDX = 0.0F;
			cameraLookDY = 0.0F;
			return;
		}
		boolean triggerHeld = PlatformInput.gamepadGetButton(gamepad, BTN_LT)
				|| PlatformInput.gamepadGetButton(gamepad, BTN_RT);
		computeCameraLook(gamepad, normalizedPreset, lookEnabledIn, invertLookYIn, clampedDeadzone, inGame, dtSeconds,
				triggerHeld);
	}

	private static void computeCameraLook(int gamepad, int presetId, boolean lookOn, boolean invertY, float dz,
			boolean inGame, float dtSeconds, boolean triggerHeld) {
		if (gamepad < 0 || !lookOn || !inGame || !presetSupportsCameraLook(presetId)) {
			cameraLookDX = 0.0F;
			cameraLookDY = 0.0F;
			return;
		}
		if (Float.isNaN(dtSeconds) || dtSeconds <= 0.0F) {
			cameraLookDX = 0.0F;
			cameraLookDY = 0.0F;
			return;
		}
		float clampedDt = dtSeconds > MAX_LOOK_DT ? MAX_LOOK_DT : dtSeconds;

		int packedAxes = resolveRightStickAxes(gamepad, presetId, dz, triggerHeld);
		if (packedAxes < 0) {
			cameraLookDX = 0.0F;
			cameraLookDY = 0.0F;
			return;
		}
		int rxAxis = (packedAxes >> 8) & 0xFF;
		int ryAxis = packedAxes & 0xFF;
		float rawRX = rxAxis < MAX_CANDIDATE_AXES ? sanitizeAxis(PlatformInput.gamepadGetAxis(gamepad, rxAxis)) : 0.0F;
		float rawRY = ryAxis < MAX_CANDIDATE_AXES ? sanitizeAxis(PlatformInput.gamepadGetAxis(gamepad, ryAxis)) : 0.0F;

		applyRadialDeadzone(rawRX, rawRY, dz, stickDeadzoneOut);
		float rx = stickDeadzoneOut[0];
		float ry = stickDeadzoneOut[1];
		if (rx == 0.0F && ry == 0.0F) {
			cameraLookDX = 0.0F;
			cameraLookDY = 0.0F;
			return;
		}

		float step = LOOK_SPEED * clampedDt;
		float dx = rx == 0.0F ? 0.0F : rx * step;
		// W3C Gamepad axes report up as negative (-1) and down as positive (+1),
		// whereas Entity.setAngles subtracts pitch (positive deltaY looks up, matching
		// PlatformInput's -movementY for real mouse motion).
		float dy = ry == 0.0F ? 0.0F : -ry * step;
		if (invertY && dy != 0.0F) {
			dy = -dy;
		}
		cameraLookDX = dx;
		cameraLookDY = dy;
	}

	/**
	 * Resolves the right-stick horizontal and vertical axis indices. Standard W3C
	 * gamepads and 4-axis controllers always use {@code (2, 3)}. Non-standard HID /
	 * DirectInput controllers expose the right stick on {@code (2, 3)},
	 * {@code (2, 5)} ({@code Z/Rz}, e.g. DualShock / DualSense / generic USB),
	 * {@code (3, 4)} ({@code Rx/Ry}, e.g. DirectInput / Linux {@code xpad}) or
	 * {@code (4, 5)} while leaving unused slots at {@code 0} or analog triggers at
	 * {@code -1}.
	 */
	private static int resolveRightStickAxes(int gamepad, int presetId, float dz, boolean triggerHeld) {
		int axisCount = PlatformInput.gamepadGetAxisCount(gamepad);
		boolean standard = PlatformInput.gamepadIsStandardMapping(gamepad);
		if (standard || axisCount <= 4) {
			if (axisCount <= 2) {
				return -1;
			}
			int ryAxis = axisCount > 3 ? 3 : MAX_CANDIDATE_AXES;
			return (2 << 8) | ryAxis;
		}

		int limit = axisCount < MAX_CANDIDATE_AXES ? axisCount : MAX_CANDIDATE_AXES;
		for (int a = 2; a < limit; a++) {
			float v = PlatformInput.gamepadGetAxis(gamepad, a);
			rawAxisScratch[a] = (Float.isNaN(v) || Float.isInfinite(v)) ? 0.0F : v;
		}

		if (!axisBaselineCaptured) {
			axisBaselineCaptured = true;
			for (int a = 2; a < limit; a++) {
				axisInitial[a] = rawAxisScratch[a];
				if (Math.abs(rawAxisScratch[a]) > 0.75F) {
					axisNonStick[a] = true;
				}
			}
		}

		for (int a = 2; a < limit; a++) {
			float v = rawAxisScratch[a];
			if (Math.abs(v) > 1.05F) {
				axisNonStick[a] = true;
			} else if (!axisNonStick[a] && !triggerHeld && Math.abs(v - axisInitial[a]) > 0.15F) {
				activeStickAxesMask |= (1 << a);
			}
		}

		if (isCandidatePair(2, 3, limit) && bothMoved(2, 3)) {
			return (2 << 8) | 3;
		}
		if (isCandidatePair(2, 5, limit) && bothMoved(2, 5)) {
			return (2 << 8) | 5;
		}
		if (isCandidatePair(3, 4, limit) && bothMoved(3, 4)) {
			return (3 << 8) | 4;
		}
		if (isCandidatePair(4, 5, limit) && bothMoved(4, 5)) {
			return (4 << 8) | 5;
		}

		int validCount = 0;
		int lastValid = -1;
		if (isCandidatePair(2, 3, limit)) {
			++validCount;
			lastValid = (2 << 8) | 3;
		}
		if (isCandidatePair(2, 5, limit)) {
			++validCount;
			lastValid = (2 << 8) | 5;
		}
		if (isCandidatePair(3, 4, limit)) {
			++validCount;
			lastValid = (3 << 8) | 4;
		}
		if (isCandidatePair(4, 5, limit)) {
			++validCount;
			lastValid = (4 << 8) | 5;
		}
		if (validCount == 1) {
			return lastValid;
		}

		float threshold = dz > 0.05F ? dz : 0.05F;
		boolean m2 = axisActive(2, limit, threshold);
		boolean m3 = axisActive(3, limit, threshold);
		boolean m4 = axisActive(4, limit, threshold);
		boolean m5 = axisActive(5, limit, threshold);

		if (m5) {
			if (m4 && isCandidatePair(4, 5, limit)) {
				return (4 << 8) | 5;
			}
			if (isCandidatePair(2, 5, limit)) {
				return (2 << 8) | 5;
			}
		}
		if (m4) {
			if (isCandidatePair(3, 4, limit)) {
				return (3 << 8) | 4;
			}
			if (isCandidatePair(4, 5, limit)) {
				return (4 << 8) | 5;
			}
		}
		if (limit == 5 && !m2 && isCandidatePair(3, 4, limit)) {
			return (3 << 8) | 4;
		}
		if (presetId == PRESET_PLAYSTATION && limit > 5 && !m3 && isCandidatePair(2, 5, limit)) {
			return (2 << 8) | 5;
		}
		if (isCandidatePair(2, 3, limit)) {
			return (2 << 8) | 3;
		}
		if (isCandidatePair(2, 5, limit)) {
			return (2 << 8) | 5;
		}
		if (isCandidatePair(3, 4, limit)) {
			return (3 << 8) | 4;
		}
		if (isCandidatePair(4, 5, limit)) {
			return (4 << 8) | 5;
		}
		return (2 << 8) | 3;
	}

	private static boolean isCandidatePair(int x, int y, int limit) {
		return x < limit && y < limit && !axisNonStick[x] && !axisNonStick[y];
	}

	private static boolean bothMoved(int x, int y) {
		int mask = (1 << x) | (1 << y);
		return (activeStickAxesMask & mask) == mask;
	}

	private static boolean axisActive(int axis, int limit, float threshold) {
		if (axis >= limit || axisNonStick[axis]) {
			return false;
		}
		return (activeStickAxesMask & (1 << axis)) != 0 || Math.abs(rawAxisScratch[axis]) > threshold;
	}

	private static void syncGamepadCalibrationSlot(int gamepad) {
		if (gamepad != activeGamepadIndex) {
			activeGamepadIndex = gamepad;
			axisBaselineCaptured = false;
			activeStickAxesMask = 0;
			for (int a = 0; a < MAX_CANDIDATE_AXES; a++) {
				axisInitial[a] = 0.0F;
				axisNonStick[a] = false;
				rawAxisScratch[a] = 0.0F;
			}
		}
	}

	private static int findActiveGamepad() {
		if (!PlatformInput.gamepadIsSupported()) {
			return -1;
		}
		int fallback = -1;
		for (int i = 0; i < MAX_GAMEPADS; i++) {
			if (PlatformInput.gamepadIsConnected(i)) {
				if (PlatformInput.gamepadIsStandardMapping(i) || PlatformInput.gamepadGetAxisCount(i) >= 4) {
					return i;
				}
				if (fallback < 0) {
					fallback = i;
				}
			}
		}
		return fallback;
	}

	private static int normalizePreset(int presetIn) {
		return presetIn < 0 || presetIn >= PRESET_COUNT ? PRESET_LEGACY_CONSOLE : presetIn;
	}

	/**
	 * Clamps a stick deadzone setting to the valid {@code [0, 0.5]} range.
	 */
	public static float clampDeadzone(float deadzoneIn) {
		if (Float.isNaN(deadzoneIn) || deadzoneIn < 0.0F) {
			return 0.0F;
		}
		return deadzoneIn > MAX_DEADZONE ? MAX_DEADZONE : deadzoneIn;
	}

	/**
	 * Whether the given preset enables right-stick camera movement.
	 */
	public static boolean presetSupportsCameraLook(int presetId) {
		int normalized = normalizePreset(presetId);
		return PRESET_CAMERA_LOOK[normalized];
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

	/**
	 * Applies a circular (radial) deadzone to a 2D analog stick vector and rescales
	 * the active range {@code [dz, 1]} smoothly onto {@code [0, 1]} while
	 * preserving stick direction.
	 */
	public static void applyRadialDeadzone(float rawX, float rawY, float dz, float[] outXY) {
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

	/**
	 * Whether the standard gamepad button index is one of the four d-pad
	 * directions. They are contiguous in the W3C standard layout.
	 */
	private static boolean isDpadButton(int button) {
		return button >= BTN_DPAD_UP && button <= BTN_DPAD_RIGHT;
	}

	/**
	 * Current horizontal camera look delta computed for the latest poll.
	 */
	public static float getCameraLookDX() {
		return cameraLookDX;
	}

	/**
	 * Current vertical camera look delta computed for the latest poll.
	 */
	public static float getCameraLookDY() {
		return cameraLookDY;
	}

	/**
	 * Consumes and clears the horizontal camera look delta.
	 */
	public static float consumeCameraLookDX() {
		float dx = cameraLookDX;
		cameraLookDX = 0.0F;
		return dx;
	}

	/**
	 * Consumes and clears the vertical camera look delta.
	 */
	public static float consumeCameraLookDY() {
		float dy = cameraLookDY;
		cameraLookDY = 0.0F;
		return dy;
	}

	/**
	 * Whether the current platform can read gamepads at all.
	 */
	public static boolean isSupported() {
		return PlatformInput.gamepadIsSupported();
	}

	/**
	 * Whether a gamepad is currently connected.
	 */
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

	/**
	 * Whether the logical action is currently held down.
	 */
	public static boolean isActionDown(int action) {
		if (action < 0 || action >= ACTION_COUNT) {
			return false;
		}
		return actionDown[action];
	}

	/**
	 * Consumes a logical action press. Returns {@code true} exactly once per
	 * press, on the tick the button transitioned from up to down.
	 */
	public static boolean isActionPressed(int action) {
		if (action < 0 || action >= ACTION_COUNT) {
			return false;
		}
		boolean pressed = actionPressed[action];
		actionPressed[action] = false;
		return pressed;
	}

	/**
	 * Consumes a logical action release. Returns {@code true} exactly once per
	 * release, on the tick the button transitioned from down to up (or the tick
	 * the controller is disconnected).
	 */
	public static boolean isActionReleased(int action) {
		if (action < 0 || action >= ACTION_COUNT) {
			return false;
		}
		boolean released = actionReleased[action];
		actionReleased[action] = false;
		return released;
	}
}
