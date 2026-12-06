package net.lax1dude.eaglercraft.v1_8.xaerominimap;

/**
 * One waypoint in a waypoint set. Field semantics mirror Xaero's Minimap 1.8.8
 * waypoints ({@code xaero-waypoint:} chat strings and waypoint files).
 */
public final class Waypoint {

	/** Xaero wire type: regular waypoint. */
	public static final int TYPE_NORMAL = 0;
	/** Xaero wire type: latest deathpoint. */
	public static final int TYPE_DEATH = 1;
	/** Xaero wire type: old deathpoint (kept when Keep Old Deathpoints is on). */
	public static final int TYPE_OLD_DEATH = 2;

	public String name;
	public String initial;
	public int x;
	public int y;
	public int z;
	/** Palette index 0..15 into {@link MinimapConfig#WAYPOINT_COLOR_RGB}. */
	public int color;
	public boolean disabled;
	/** One of {@link #TYPE_NORMAL}, {@link #TYPE_DEATH}, {@link #TYPE_OLD_DEATH}. */
	public int type;
	/** Dimension the waypoint was created in (used for cross-dimensional scaling). */
	public int dimensionId;
	/** Visible across all sub-worlds of the same server/save. */
	public boolean global;
	/** Temporary waypoints are removed on disconnect unless kept as global. */
	public boolean temporary;
	/** Destination flag (highlighted as the active navigation target). */
	public boolean destination;
	public long createdMs;

	/** Transient render distance from the camera, updated each frame. */
	public transient double lastDistanceSq;
	/** Transient angular offset from camera yaw in degrees. */
	public transient float lastAngleDiff;

	public Waypoint(String name, String initial, int x, int y, int z, int color) {
		this.name = name == null ? "Waypoint" : name;
		this.initial = initial == null ? deriveInitial(this.name) : initial;
		this.x = x;
		this.y = y;
		this.z = z;
		this.color = color < 0 ? 0 : (color > 15 ? 15 : color);
		this.createdMs = System.currentTimeMillis();
	}

	public Waypoint copy() {
		Waypoint w = new Waypoint(name, initial, x, y, z, color);
		w.disabled = this.disabled;
		w.type = this.type;
		w.dimensionId = this.dimensionId;
		w.global = this.global;
		w.temporary = this.temporary;
		w.destination = this.destination;
		w.createdMs = this.createdMs;
		return w;
	}

	public boolean isActive() {
		return !disabled;
	}

	public boolean isDeathpoint() {
		return type == TYPE_DEATH || type == TYPE_OLD_DEATH;
	}

	public int getRGB() {
		return MinimapConfig.WAYPOINT_COLOR_RGB[color & 15];
	}

	public static String deriveInitial(String name) {
		if (name == null) {
			return "W";
		}
		String t = name.trim();
		if (t.isEmpty()) {
			return "W";
		}
		int space = t.indexOf(' ');
		if (space > 0 && space + 1 < t.length()) {
			StringBuilder sb = new StringBuilder(3);
			sb.append(asciiUpper(t.charAt(0)));
			for (int i = space + 1; i < t.length() && sb.length() < 2; ++i) {
				char c = t.charAt(i);
				if (c != ' ') {
					sb.append(asciiUpper(c));
					break;
				}
			}
			return sb.toString();
		}
		return String.valueOf(asciiUpper(t.charAt(0)));
	}

	private static char asciiUpper(char c) {
		return c >= 'a' && c <= 'z' ? (char) (c - 32) : c;
	}

	/** Same identity check used when adding shared waypoints (deduplication). */
	public boolean sameLocationAndName(Waypoint o) {
		return o != null && this.x == o.x && this.y == o.y && this.z == o.z && this.name.equalsIgnoreCase(o.name);
	}
}
