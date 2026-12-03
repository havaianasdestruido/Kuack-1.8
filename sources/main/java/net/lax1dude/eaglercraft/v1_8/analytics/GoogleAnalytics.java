package net.lax1dude.eaglercraft.v1_8.analytics;

import net.lax1dude.eaglercraft.v1_8.internal.PlatformAnalytics;
import net.lax1dude.eaglercraft.v1_8.log4j.LogManager;
import net.lax1dude.eaglercraft.v1_8.log4j.Logger;

/**
 * Helper used to send custom game events to Google Analytics (GA4).
 *
 * The browser implementation forwards the event to the Google Tag Manager
 * container that is loaded by the client HTML. On the desktop runtime this
 * class is a no-op.
 *
 * Event names and parameter names/values are sanitized to the limits imposed
 * by GA4 (40 characters for names, 100 characters for parameter values).
 */
public final class GoogleAnalytics {

	private static final Logger logger = LogManager.getLogger("GoogleAnalytics");

	private static final int MAX_EVENT_NAME_LENGTH = 40;
	private static final int MAX_PARAM_NAME_LENGTH = 40;
	private static final int MAX_PARAM_VALUE_LENGTH = 100;
	private static final int MAX_PARAMS = 25;
	private static final char[] HEX_CHARS = "0123456789abcdef".toCharArray();

	private static boolean enabled = true;

	private GoogleAnalytics() {
	}

	public static void setEnabled(boolean enable) {
		enabled = enable;
	}

	public static boolean isEnabled() {
		return enabled;
	}

	/**
	 * Sends a custom event with no parameters.
	 */
	public static void logEvent(String eventName) {
		logEvent(eventName, new Object[0]);
	}

	/**
	 * Sends a custom event. Parameters are supplied as alternating
	 * key/value pairs, for example:
	 *
	 * <pre>
	 * GoogleAnalytics.logEvent("join_multiplayer", "server_address", address, "join_type", "direct");
	 * </pre>
	 */
	public static void logEvent(String eventName, Object... keyValuePairs) {
		if (!enabled || eventName == null || eventName.length() == 0) {
			return;
		}
		try {
			PlatformAnalytics.logEvent(normalizeEventName(eventName), buildParamsJson(keyValuePairs));
		} catch (Throwable t) {
			logger.error("Failed to send Google Analytics event: " + eventName);
		}
	}

	private static String buildParamsJson(Object[] keyValuePairs) {
		if (keyValuePairs == null || keyValuePairs.length < 2) {
			return "{}";
		}
		StringBuilder json = new StringBuilder();
		json.append('{');
		int written = 0;
		for (int i = 0; i + 1 < keyValuePairs.length && written < MAX_PARAMS; i += 2) {
			Object key = keyValuePairs[i];
			Object value = keyValuePairs[i + 1];
			if (key == null || value == null) {
				continue;
			}
			String paramName = normalizeParamName(String.valueOf(key));
			if (paramName.length() == 0) {
				continue;
			}
			if (written > 0) {
				json.append(',');
			}
			++written;
			json.append('"').append(escapeJson(paramName)).append("\":\"");
			json.append(escapeJson(truncate(String.valueOf(value), MAX_PARAM_VALUE_LENGTH))).append('"');
		}
		json.append('}');
		return json.toString();
	}

	private static String normalizeEventName(String name) {
		String normalized = normalizeIdentifier(name, MAX_EVENT_NAME_LENGTH);
		if (normalized.length() == 0) {
			return "game_event";
		}
		char first = normalized.charAt(0);
		if (!((first >= 'a' && first <= 'z') || (first >= 'A' && first <= 'Z'))) {
			normalized = "event_" + normalized;
			if (normalized.length() > MAX_EVENT_NAME_LENGTH) {
				normalized = normalized.substring(0, MAX_EVENT_NAME_LENGTH);
			}
		}
		return normalized;
	}

	private static String normalizeParamName(String name) {
		String normalized = normalizeIdentifier(name, MAX_PARAM_NAME_LENGTH);
		if (normalized.length() == 0) {
			return "";
		}
		char first = normalized.charAt(0);
		if (!((first >= 'a' && first <= 'z') || (first >= 'A' && first <= 'Z'))) {
			normalized = "param_" + normalized;
			if (normalized.length() > MAX_PARAM_NAME_LENGTH) {
				normalized = normalized.substring(0, MAX_PARAM_NAME_LENGTH);
			}
		}
		return normalized;
	}

	private static String normalizeIdentifier(String name, int maxLength) {
		int len = Math.min(name.length(), maxLength);
		StringBuilder ret = new StringBuilder();
		for (int i = 0; i < len; ++i) {
			char c = name.charAt(i);
			if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_') {
				ret.append(c);
			} else {
				ret.append('_');
			}
		}
		return ret.toString();
	}

	private static String truncate(String value, int maxLength) {
		return value.length() <= maxLength ? value : value.substring(0, maxLength);
	}

	private static String escapeJson(String value) {
		StringBuilder ret = new StringBuilder();
		for (int i = 0; i < value.length(); ++i) {
			char c = value.charAt(i);
			switch (c) {
			case '"':
				ret.append("\\\"");
				break;
			case '\\':
				ret.append("\\\\");
				break;
			case '\n':
				ret.append("\\n");
				break;
			case '\r':
				ret.append("\\r");
				break;
			case '\t':
				ret.append("\\t");
				break;
			case '\b':
				ret.append("\\b");
				break;
			case '\f':
				ret.append("\\f");
				break;
			default:
				if (c < 0x20) {
					ret.append("\\u00");
					ret.append(HEX_CHARS[(c >> 4) & 0xF]);
					ret.append(HEX_CHARS[c & 0xF]);
				} else {
					ret.append(c);
				}
			}
		}
		return ret.toString();
	}
}