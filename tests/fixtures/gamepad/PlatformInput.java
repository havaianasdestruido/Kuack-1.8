package net.lax1dude.eaglercraft.v1_8.internal;

/**
 * Minimal deterministic test double of {@code PlatformInput} covering only the
 * entry points touched by {@code Gamepad}. Used by the standalone gamepad unit
 * checks so {@code Gamepad.java} can be compiled and exercised in isolation
 * without building the full browser or LWJGL runtime.
 */
public class PlatformInput {

	public static boolean supported = true;
	public static boolean connected = true;
	public static boolean standardMapping = true;
	public static int axisCount = 4;
	public static final boolean[] buttons = new boolean[32];
	public static final float[] axes = new float[10];

	public static boolean multiPadMode = false;
	public static final boolean[] padConnected = new boolean[4];
	public static final boolean[] padStandard = new boolean[4];
	public static final int[] padAxisCount = new int[4];
	public static final boolean[][] padButtons = new boolean[4][32];
	public static final float[][] padAxes = new float[4][10];

	public static boolean syntheticMouse = false;
	public static int lookDX = 0;
	public static int lookDY = 0;
	public static int buttonReads = 0;

	public static void reset() {
		supported = true;
		connected = true;
		standardMapping = true;
		axisCount = 4;
		for (int i = 0; i < buttons.length; i++) {
			buttons[i] = false;
		}
		for (int i = 0; i < axes.length; i++) {
			axes[i] = 0.0F;
		}
		multiPadMode = false;
		for (int p = 0; p < 4; p++) {
			padConnected[p] = false;
			padStandard[p] = true;
			padAxisCount[p] = 4;
			for (int b = 0; b < padButtons[p].length; b++) {
				padButtons[p][b] = false;
			}
			for (int a = 0; a < padAxes[p].length; a++) {
				padAxes[p][a] = 0.0F;
			}
		}
		syntheticMouse = false;
		lookDX = 0;
		lookDY = 0;
		buttonReads = 0;
	}

	public static boolean gamepadIsSupported() {
		return supported;
	}

	public static boolean gamepadIsConnected(int index) {
		if (!supported || index < 0 || index >= 4) {
			return false;
		}
		if (multiPadMode) {
			return padConnected[index];
		}
		return connected && index == 0;
	}

	public static boolean gamepadGetButton(int index, int button) {
		buttonReads++;
		if (!gamepadIsConnected(index) || button < 0) {
			return false;
		}
		if (multiPadMode) {
			return button < padButtons[index].length && padButtons[index][button];
		}
		return button < buttons.length && buttons[button];
	}

	public static float gamepadGetAxis(int index, int axis) {
		if (!gamepadIsConnected(index) || axis < 0) {
			return 0.0F;
		}
		int count = gamepadGetAxisCount(index);
		if (axis >= count) {
			return 0.0F;
		}
		if (multiPadMode) {
			return axis < padAxes[index].length ? padAxes[index][axis] : 0.0F;
		}
		return axis < axes.length ? axes[axis] : 0.0F;
	}

	public static int gamepadGetAxisCount(int index) {
		if (!gamepadIsConnected(index)) {
			return 0;
		}
		return multiPadMode ? padAxisCount[index] : axisCount;
	}

	public static boolean gamepadIsStandardMapping(int index) {
		if (!gamepadIsConnected(index)) {
			return false;
		}
		return multiPadMode ? padStandard[index] : standardMapping;
	}

	public static boolean mouseIsSyntheticEvent() {
		return syntheticMouse;
	}

	public static void mouseAddVirtualDelta(int dx, int dy) {
		lookDX += dx;
		lookDY += dy;
	}
}
