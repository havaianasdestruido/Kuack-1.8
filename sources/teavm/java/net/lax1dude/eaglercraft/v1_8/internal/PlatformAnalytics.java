package net.lax1dude.eaglercraft.v1_8.internal;

import org.teavm.jso.JSBody;

/**
 * Browser implementation of the Google Analytics bridge.
 */
public class PlatformAnalytics {

	private PlatformAnalytics() {
	}

	/**
	 * Sends a custom event to the Google Tag Manager container loaded by the
	 * client HTML (GTM-NQGGWVMZ). GTM consumes events pushed to dataLayer as
	 * {@code { event: eventName, ...params }}, so a GA4 event tag configured
	 * in the container can forward them to Google Analytics. If no dataLayer
	 * exists, a regular gtag.js instance is used as fallback. All errors are
	 * swallowed so analytics can never crash the game.
	 */
	@JSBody(params = { "eventName", "paramsJson" }, script = "try {"
			+ "var params = paramsJson ? JSON.parse(paramsJson) : {};"
			+ "if (window.dataLayer && typeof window.dataLayer.push === 'function') {"
			+ "var evt = { event: eventName };"
			+ "for (var k in params) {"
			+ "if (Object.prototype.hasOwnProperty.call(params, k)) { evt[k] = params[k]; }"
			+ "}"
			+ "window.dataLayer.push(evt);"
			+ "} else if (typeof window.gtag === 'function') {"
			+ "window.gtag('event', eventName, params);"
			+ "}"
			+ "} catch (e) {}")
	public static native void logEvent(String eventName, String paramsJson);
}