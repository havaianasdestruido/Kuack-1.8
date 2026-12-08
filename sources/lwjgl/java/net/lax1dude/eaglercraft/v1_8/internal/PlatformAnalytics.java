package net.lax1dude.eaglercraft.v1_8.internal;

/**
 * Desktop implementation of the analytics bridge.
 *
 * GameAnalytics is only available in the browser/TeaVM runtime, where the
 * client HTML loads the official JavaScript SDK, so the desktop runtime
 * intentionally does nothing.
 */
public class PlatformAnalytics {

	private PlatformAnalytics() {
	}

	public static void logDesignEvent(String eventId, String fieldsJson) {
		// no-op on desktop
	}

	public static void logErrorEvent(int severity, String message) {
		// no-op on desktop
	}
}
