package net.lax1dude.eaglercraft.v1_8.internal;

/**
 * Test stub for the browser platform input layer. Only the handful of entry
 * points net.lax1dude.eaglercraft.v1_8.Gamepad uses are implemented, backed by
 * plain arrays the harness can drive, so the real Gamepad class can be exercised
 * on a desktop JVM without a browser.
 */
public class PlatformInput {

	public static boolean supported = true;
	public static boolean connected = true;
	public static final boolean[] buttons = new boolean[16];
	public static final float[] axes = new float[4];

	public static int lookDX = 0;
	public static int lookDY = 0;
	/** Counts raw button reads, so tests can assert the ignored d-pad is not polled. */
	public static int buttonReads = 0;

	public static void reset() {
		supported = true;
		connected = true;
		for (int i = 0; i < buttons.length; i++) {
			buttons[i] = false;
		}
		for (int i = 0; i < axes.length; i++) {
			axes[i] = 0.0F;
		}
		lookDX = 0;
		lookDY = 0;
		buttonReads = 0;
	}

	public static boolean gamepadIsSupported() {
		return supported;
	}

	public static boolean gamepadIsConnected(int index) {
		return supported && connected && index == 0;
	}

	public static boolean gamepadGetButton(int index, int button) {
		++buttonReads;
		return buttons[button];
	}

	public static float gamepadGetAxis(int index, int axis) {
		return axes[axis];
	}

	public static void mouseAddVirtualDelta(int dx, int dy) {
		lookDX += dx;
		lookDY += dy;
	}
}
