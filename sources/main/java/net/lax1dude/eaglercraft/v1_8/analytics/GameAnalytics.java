package net.lax1dude.eaglercraft.v1_8.analytics;

import net.lax1dude.eaglercraft.v1_8.internal.PlatformAnalytics;
import net.lax1dude.eaglercraft.v1_8.log4j.LogManager;
import net.lax1dude.eaglercraft.v1_8.log4j.Logger;

/**
 * Helper used to send custom gameplay events to GameAnalytics, through the
 * official GameAnalytics JavaScript SDK (v5) that the client HTML loads.
 *
 * The browser implementation forwards each event to the SDK as a design event,
 * which is the GameAnalytics event type for free-form gameplay tracking. On the
 * desktop runtime this class is a no-op.
 *
 * Event names are turned into design event ids and the key/value pairs become
 * the custom fields of the event. Everything is sanitized to the limits imposed
 * by GameAnalytics (64 characters per id part, at most 5 id parts, 64 character
 * custom field keys that only use {@code A-z 0-9 _}, 256 character values and at
 * most 50 custom fields per event), so that a malformed event can never make the
 * SDK drop a whole batch of valid events.
 */
public final class GameAnalytics {

	private static final Logger logger = LogManager.getLogger("GameAnalytics");

	private static final int MAX_EVENT_NAME_LENGTH = 64;
	private static final int MAX_EVENT_NAME_PARTS = 5;
	private static final int MAX_PARAM_NAME_LENGTH = 64;
	private static final int MAX_PARAM_VALUE_LENGTH = 256; // the SDK's custom field value limit
	private static final int MAX_PARAMS = 50;
	private static final char[] HEX_CHARS = "0123456789abcdef".toCharArray();

	private static boolean enabled = true;

	private GameAnalytics() {
	}

	public static void setEnabled(boolean enable) {
		enabled = enable;
	}

	public static boolean isEnabled() {
		return enabled;
	}

	/**
	 * Sends an event with no custom fields.
	 */
	public static void logEvent(String eventName) {
		logEvent(eventName, new Object[0]);
	}

	/**
	 * Sends an event. Custom fields are supplied as alternating key/value
	 * pairs, for example:
	 *
	 * <pre>
	 * GameAnalytics.logEvent("join_multiplayer", "server_address", address, "join_type", "direct");
	 * </pre>
	 *
	 * The event name is used as the design event id, so {@code "join_multiplayer"}
	 * shows up in GameAnalytics as {@code join_multiplayer}. Colons are kept as
	 * the id separator when a caller wants them, for example
	 * {@code "join:multiplayer"}.
	 */
	public static void logEvent(String eventName, Object... keyValuePairs) {
		if (!enabled || eventName == null || eventName.length() == 0) {
			return;
		}
		try {
			PlatformAnalytics.logDesignEvent(normalizeEventName(eventName), buildFieldsJson(keyValuePairs));
		} catch (Throwable t) {
			logger.error("Failed to send GameAnalytics event: " + eventName);
		}
	}

	/**
	 * Reports a non-fatal error to GameAnalytics. {@code severity} is one of
	 * {@code debug}, {@code info}, {@code warning}, {@code error} or
	 * {@code critical}; anything else is reported as a warning.
	 */
	public static void logError(String severity, String message) {
		if (!enabled || message == null || message.length() == 0) {
			return;
		}
		try {
			PlatformAnalytics.logErrorEvent(severityValue(severity), truncate(message, MAX_PARAM_VALUE_LENGTH));
		} catch (Throwable t) {
			logger.error("Failed to send GameAnalytics error event: " + message);
		}
	}

	/**
	 * Maps a severity name to the numeric value of the GameAnalytics
	 * {@code EGAErrorSeverity} enum.
	 */
	private static int severityValue(String severity) {
		if (severity != null) {
			if (severity.equalsIgnoreCase("debug")) {
				return 1;
			} else if (severity.equalsIgnoreCase("info")) {
				return 2;
			} else if (severity.equalsIgnoreCase("error")) {
				return 4;
			} else if (severity.equalsIgnoreCase("critical")) {
				return 5;
			}
		}
		return 3; // warning
	}

	private static String buildFieldsJson(Object[] keyValuePairs) {
		if (keyValuePairs == null || keyValuePairs.length < 2) {
			return "{}";
		}
		StringBuilder json = new StringBuilder(64);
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
		// Keep at most MAX_EVENT_NAME_PARTS ':' separated parts of at most
		// MAX_EVENT_NAME_LENGTH characters, and turn the first underscore of the
		// first part into the id separator so "open_options" becomes "open:options".
		String[] parts = new String[MAX_EVENT_NAME_PARTS];
		int partCount = 0;
		int start = 0;
		for (int i = 0; i <= name.length() && partCount < MAX_EVENT_NAME_PARTS; ++i) {
			if (i == name.length() || name.charAt(i) == ':') {
				String part = normalizeEventNamePart(name.substring(start, i));
				if (part.length() > 0) {
					parts[partCount++] = part;
				}
				start = i + 1;
			}
		}
		if (partCount == 0) {
			return "game:event";
		}
		StringBuilder ret = new StringBuilder();
		for (int i = 0; i < partCount; ++i) {
			if (i > 0) {
				ret.append(':');
			}
			ret.append(parts[i]);
		}
		return ret.toString();
	}

	private static String normalizeEventNamePart(String part) {
		String normalized = normalizeIdentifier(part, MAX_EVENT_NAME_LENGTH, true, true);
		if (normalized.length() == 0) {
			return "";
		}
		char first = normalized.charAt(0);
		if (!((first >= 'a' && first <= 'z') || (first >= 'A' && first <= 'Z'))) {
			normalized = "event_" + normalized;
		}
		return normalized;
	}

	private static String normalizeParamName(String name) {
		// Custom field keys are stricter than event ids: only A-z 0-9 _ are allowed.
		String normalized = normalizeIdentifier(name, MAX_PARAM_NAME_LENGTH, false, false);
		if (normalized.length() == 0) {
			return "";
		}
		char first = normalized.charAt(0);
		if (!((first >= 'a' && first <= 'z') || (first >= 'A' && first <= 'Z'))) {
			normalized = "field_" + normalized;
		}
		return normalized;
	}

	private static String normalizeIdentifier(String name, int maxLength, boolean allowSpace, boolean allowPunctuation) {
		int len = Math.min(name.length(), maxLength);
		StringBuilder ret = new StringBuilder(MAX_EVENT_NAME_LENGTH);
		for (int i = 0; i < len; ++i) {
			char c = name.charAt(i);
			if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_') {
				ret.append(c);
			} else if (allowSpace && c == ' ') {
				ret.append(c);
			} else if (allowPunctuation && (c == '-' || c == '.')) {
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
