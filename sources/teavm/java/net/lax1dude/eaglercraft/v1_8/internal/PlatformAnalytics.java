package net.lax1dude.eaglercraft.v1_8.internal;

import org.teavm.jso.JSBody;

/**
 * Browser implementation of the GameAnalytics bridge.
 *
 * The client HTML loads the official GameAnalytics JavaScript SDK (v5) and
 * initializes it with the game key and secret key that the build injects from
 * the GitHub Actions secrets, so this class only has to forward the calls. The
 * SDK is exposed as the {@code GameAnalytics} command queue, which means the
 * calls made here are queued while the SDK is still downloading and executed
 * once it is ready.
 *
 * All errors are swallowed so analytics can never crash the game, and every
 * call is a no-op when the page has no SDK (for example when the game key was
 * not configured for the build).
 */
public class PlatformAnalytics {

	private PlatformAnalytics() {
	}

	/**
	 * Sends a design event, the GameAnalytics event type used for custom
	 * gameplay tracking. {@code fieldsJson} is a JSON object with the custom
	 * fields of the event, or {@code null} for none.
	 */
	@JSBody(params = { "eventId", "fieldsJson" }, script = "try {"
			+ "if (typeof window.GameAnalytics !== 'function') { return; }"
			+ "var fields = {};"
			+ "if (fieldsJson) { fields = JSON.parse(fieldsJson); }"
			+ "window.GameAnalytics('addDesignEvent', eventId, fields);"
			+ "} catch (e) {}")
	public static native void logDesignEvent(String eventId, String fieldsJson);

	/**
	 * Sends an error event. {@code severity} is the numeric value of the
	 * GameAnalytics {@code EGAErrorSeverity} enum: 1 debug, 2 info, 3 warning,
	 * 4 error, 5 critical.
	 */
	@JSBody(params = { "severity", "message" }, script = "try {"
			+ "if (typeof window.GameAnalytics !== 'function') { return; }"
			+ "window.GameAnalytics('addErrorEvent', severity, message);"
			+ "} catch (e) {}")
	public static native void logErrorEvent(int severity, String message);
}
