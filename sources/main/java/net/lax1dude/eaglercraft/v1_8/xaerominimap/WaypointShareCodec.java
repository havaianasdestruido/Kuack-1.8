package net.lax1dude.eaglercraft.v1_8.xaerominimap;

/**
 * Encoder/decoder for Xaero's Minimap chat waypoint sharing:
 *
 * <pre>
 * xaero-waypoint:Name:I:x:y:z:color:disabled:type:Internal-&lt;dim&gt;-waypoints
 * </pre>
 *
 * <p>
 * Minecraft 1.8.8 chat packets are capped at 100 characters
 * ({@code C01PacketChatMessage}), so outgoing shares validate and, if
 * necessary, truncate the waypoint name rather than letting the client kick
 * itself for an over-long chat packet.
 */
public final class WaypointShareCodec {

	public static final String PREFIX = "xaero-waypoint:";
	public static final int MAX_CHAT_LENGTH = 100;
	public static final String CLIENT_CLICK_PREFIX = "#xaero-add:";

	private WaypointShareCodec() {
	}

	public static final class SharedWaypoint {
		public final Waypoint waypoint;
		public final int dimensionId;
		public final String rawDimensionToken;

		public SharedWaypoint(Waypoint waypoint, int dimensionId, String rawDimensionToken) {
			this.waypoint = waypoint;
			this.dimensionId = dimensionId;
			this.rawDimensionToken = rawDimensionToken;
		}
	}

	/**
	 * Sanitizes a name/initial field so it cannot inject ':' delimiters or
	 * whitespace (shared waypoints must remain a single unbreakable chat token).
	 */
	public static String sanitizeField(String s) {
		if (s == null) {
			return "";
		}
		StringBuilder sb = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); ++i) {
			char c = s.charAt(i);
			if (c == ':' || c == '\n' || c == '\r' || c == '\u00a7') {
				sb.append('-');
			} else if (c == ' ' || c == '\t') {
				sb.append('_');
			} else {
				sb.append(c);
			}
		}
		return sb.toString().trim();
	}

	/**
	 * Encodes a waypoint for chat, truncating the display name if needed so the
	 * resulting message fits within {@link #MAX_CHAT_LENGTH}. Returns
	 * {@code null} if even a 1-character name cannot fit.
	 */
	public static String encode(Waypoint wp, int dimensionId) {
		String dim = WorldIdentity.toInternalWaypointDimension(dimensionId);
		String initial = sanitizeField(wp.initial);
		if (initial.isEmpty()) {
			initial = "W";
		}
		if (initial.length() > 3) {
			initial = initial.substring(0, 3);
		}
		String name = sanitizeField(wp.name);
		if (name.isEmpty()) {
			name = "W";
		}
		while (name.length() > 0) {
			String msg = build(name, initial, wp, dim);
			if (msg.length() <= MAX_CHAT_LENGTH) {
				return msg;
			}
			name = name.substring(0, name.length() - 1).trim();
			if (name.isEmpty()) {
				name = "W";
				String once = build(name, initial, wp, dim);
				return once.length() <= MAX_CHAT_LENGTH ? once : null;
			}
		}
		return null;
	}

	/** True when encoding had to shorten the waypoint name to fit 1.8 chat. */
	public static boolean wouldTruncate(Waypoint wp, int dimensionId) {
		String enc = encode(wp, dimensionId);
		if (enc == null) {
			return true;
		}
		SharedWaypoint dec = decode(enc);
		return dec == null || !dec.waypoint.name.equals(sanitizeField(wp.name));
	}

	private static String build(String name, String initial, Waypoint wp, String dimToken) {
		return PREFIX + name + ":" + initial + ":" + wp.x + ":" + (wp.y < 0 ? "~" : String.valueOf(wp.y))
				+ ":" + wp.z + ":" + (wp.color & 15) + ":"
				+ wp.disabled + ":" + wp.type + ":" + dimToken;
	}

	/**
	 * Parses the first {@code xaero-waypoint:} token in an unformatted chat line.
	 * Returns {@code null} when absent or malformed (out-of-range coordinates,
	 * invalid numbers, missing fields).
	 */
	public static SharedWaypoint decodeFromChat(String unformattedChat) {
		if (unformattedChat == null) {
			return null;
		}
		int idx = unformattedChat.indexOf(PREFIX);
		if (idx < 0) {
			return null;
		}
		int end = idx + PREFIX.length();
		while (end < unformattedChat.length()) {
			char c = unformattedChat.charAt(end);
			if (c == ' ' || c == '\t' || c == '\r' || c == '\n' || c == '\u00a7') {
				break;
			}
			++end;
		}
		return decode(unformattedChat.substring(idx, end));
	}

	/** Parses an exact {@code xaero-waypoint:...} string. */
	public static SharedWaypoint decode(String token) {
		if (token == null || !token.startsWith(PREFIX) || token.length() > 256) {
			return null;
		}
		String[] parts = token.split(":");
		// xaero-waypoint | name | initial | x | y | z | color | disabled | type | Internal-...-waypoints
		if (parts.length != 10) {
			return null;
		}
		String name = parts[1].trim();
		if (name.isEmpty() || name.length() > 64) {
			return null;
		}
		try {
			int x = Integer.parseInt(parts[3]);
			int y = ("~".equals(parts[4]) || parts[4].isEmpty()) ? -1 : Integer.parseInt(parts[4]);
			int z = Integer.parseInt(parts[5]);
			int color = Integer.parseInt(parts[6]);
			if (x < -30000000 || x > 30000000 || z < -30000000 || z > 30000000 || y < -1024 || y > 4096
					|| color < 0 || color > 15) {
				return null;
			}
			boolean disabled = Boolean.parseBoolean(parts[7]);
			int type = Integer.parseInt(parts[8]);
			if (type < 0 || type > 3) {
				type = Waypoint.TYPE_NORMAL;
			}
			if (!parts[9].startsWith("Internal-") || !parts[9].endsWith("-waypoints")) {
				return null;
			}
			String initial = parts[2].isEmpty() ? Waypoint.deriveInitial(name) : parts[2];
			if (initial.length() > 4) {
				initial = initial.substring(0, 4);
			}
			Waypoint wp = new Waypoint(name, initial, x, y, z, color);
			wp.disabled = disabled;
			wp.type = type;
			int dim = WorldIdentity.fromInternalWaypointDimension(parts[9]);
			wp.dimensionId = dim;
			return new SharedWaypoint(wp, dim, parts[9]);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	/**
	 * Best-effort extraction of the sender's name from vanilla 1.8 chat
	 * ({@code <Name> message}) and common server formats
	 * ({@code [Rank] Name: message}, {@code Name » message}).
	 */
	public static String extractSender(String unformattedChat, String prefixStart) {
		if (unformattedChat == null) {
			return "?";
		}
		int idx = unformattedChat.indexOf(PREFIX);
		String head = (idx < 0 ? unformattedChat : unformattedChat.substring(0, idx)).trim();
		int lt = head.lastIndexOf('<');
		if (lt >= 0) {
			int gt = head.indexOf('>', lt);
			if (gt > lt + 1) {
				return head.substring(lt + 1, gt).trim();
			}
		}
		// Strip trailing separators.
		while (head.endsWith(":") || head.endsWith(">") || head.endsWith("»") || head.endsWith("]")) {
			head = head.substring(0, head.length() - 1).trim();
		}
		int lastSpace = head.lastIndexOf(' ');
		String candidate = lastSpace >= 0 ? head.substring(lastSpace + 1) : head;
		if (candidate.length() >= 2 && candidate.length() <= 24) {
			return candidate;
		}
		return head.isEmpty() ? "?" : (head.length() > 24 ? head.substring(0, 24) : head);
	}
}
