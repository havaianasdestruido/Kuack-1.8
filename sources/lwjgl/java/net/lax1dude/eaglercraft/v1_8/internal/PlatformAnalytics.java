package net.lax1dude.eaglercraft.v1_8.internal;

/**
 * Desktop implementation of the analytics bridge.
 *
 * Google Analytics is only available in the browser/TeaVM runtime, so the
 * desktop runtime intentionally does nothing.
 */
public class PlatformAnalytics {

	private PlatformAnalytics() {
	}

	public static void logEvent(String eventName, String paramsJson) {
		// no-op on desktop
	}
}