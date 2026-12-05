package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.HString;

/**
 * Copyright (c) 2022-2026 lax1dude, ayunami2000, Kuack contributors. All Rights Reserved.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT
 * NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,
 * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 */

/**
 * The port's waypoint store: the list of Xaero-style waypoints, their
 * serialization into the options file, the shared waypoint colour palette and
 * the named destination list the "Create Waypoint" screen offers.
 *
 * <p>
 * Upstream keeps waypoints in {@code XaeroWaypoints_*.txt} per world with a
 * mandatory world map; the browser runtime has no world-file storage that
 * follows a singleplayer world across sessions, so the port persists its
 * waypoints as one semicolon-separated {@code xmWaypointList} line inside the
 * existing options file, exactly like the other port settings. Name and
 * initial letters are stored as {@code #XXXX} UTF-16 escapes so the options
 * file never has to worry about separators or non-ASCII encodings.
 */
public class XaeroMinimapWaypoints {

	public static final int MAX_WAYPOINTS = 64;
	public static final int MAX_NAME_LEN = 16;

	/** The upstream waypoint colour palette (the minimap's predefined colours). */
	public static final int[] COLOR_PALETTE = new int[] { 0x00AA00, 0x00AAAA, 0x0000AA, 0xAA00AA, 0xAA0000, 0xFF55FF,
			0xFFFF55, 0x55FFFF, 0x55FF55, 0x2D2D2D, 0xAAAAAA, 0x005500, 0x550055, 0x552D00, 0xFFAA00, 0x00AAAA };
	/** Their names, in the same order (the "Select Color" screen labels). */
	public static final String[] COLOR_NAMES = new String[] { "Green", "Cyan", "Blue", "Purple", "Red", "Pink",
			"Yellow", "Light Blue", "Lime", "Black", "Gray", "Dark Green", "Dark Purple", "Brown", "Orange", "Teal" };

	/**
	 * Well-known destination names offered by the "Create Waypoint" screen, the
	 * equivalent of the structure list the upstream world-map waypoint manager
	 * shows.
	 */
	public static final String[] PRESET_NAMES = new String[] { "Home", "Base", "Village", "Mine", "Portal", "Spawn",
			"Nether Fortress", "Stronghold", "Ocean Monument", "Witch Hut", "Mesa", "Jungle Temple", "Desert Temple",
			"Igloo", "Mineshaft", "End Portal", "Piglin Stash", "Treasure" };

	public static class Waypoint {
		public String name;
		public int x;
		public int y;
		public int z;
		/** Index into {@link #COLOR_PALETTE}. */
		public int colorIndex;
		/** 'N' normal, 'D' deathpoint, 'O' old/deleted-looking, 'H' hidden/inactive. */
		public char type = 'N';

		public Waypoint(String name, int x, int y, int z, int colorIndex, char type) {
			this.name = name;
			this.x = x;
			this.y = y;
			this.z = z;
			this.colorIndex = colorIndex;
			this.type = type;
		}

		public int color() {
			return COLOR_PALETTE[clampColor(colorIndex)];
		}

		/** The 1-2 character tag drawn inside the waypoint marker. */
		public String initial() {
			if (name == null || name.length() == 0) {
				return "?";
			}
			String[] parts = name.trim().split(" ");
			if (parts.length >= 2 && parts[0].length() > 0 && parts[1].length() > 0) {
				return ("" + Character.toUpperCase(parts[0].charAt(0))
						+ Character.toUpperCase(parts[1].charAt(0)));
			}
			return ("" + Character.toUpperCase(name.trim().charAt(0)));
		}
	}

	private static final List<Waypoint> waypoints = new ArrayList<Waypoint>();

	private XaeroMinimapWaypoints() {
	}

	public static List<Waypoint> list() {
		return waypoints;
	}

	public static int count() {
		return waypoints.size();
	}

	public static Waypoint get(int index) {
		return index >= 0 && index < waypoints.size() ? waypoints.get(index) : null;
	}

	public static boolean add(Waypoint wp) {
		if (waypoints.size() >= MAX_WAYPOINTS) {
			return false;
		}
		waypoints.add(wp);
		return true;
	}

	public static void remove(int index) {
		if (index >= 0 && index < waypoints.size()) {
			waypoints.remove(index);
		}
	}

	public static void clear() {
		waypoints.clear();
	}

	/** The closest waypoint to a position, or null. */
	public static Waypoint closest(double x, double z) {
		Waypoint best = null;
		double bestDist = Double.MAX_VALUE;
		for (int i = 0; i < waypoints.size(); ++i) {
			Waypoint wp = waypoints.get(i);
			double dx = wp.x - x;
			double dz = wp.z - z;
			double d = dx * dx + dz * dz;
			if (d < bestDist) {
				bestDist = d;
				best = wp;
			}
		}
		return best;
	}

	/** Clamps a palette index into range. */
	public static int clampColor(int idx) {
		if (idx < 0) {
			return 0;
		}
		if (idx >= COLOR_PALETTE.length) {
			return COLOR_PALETTE.length - 1;
		}
		return idx;
	}

	/** Truncates a waypoint name to the readable limit. */
	public static String sanitizeName(String name) {
		if (name == null) {
			return "Waypoint";
		}
		String s = name.trim();
		if (s.length() == 0) {
			return "Waypoint";
		}
		return s.length() > MAX_NAME_LEN ? s.substring(0, MAX_NAME_LEN) : s;
	}

	// ------------------------------------------------------------------
	// Serialization
	//
	// "name#x#y#z#color#type|name#x#y#z#color#type|..." where name uses
	// #XXXX escapes for '#', '|' and ';' and for anything outside 0x20-0x7E.
	// An empty value means "no waypoints" and is what a fresh profile writes.
	// ------------------------------------------------------------------

	public static String writeOption() {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < waypoints.size(); ++i) {
			if (i > 0) {
				sb.append('|');
			}
			Waypoint wp = waypoints.get(i);
			appendEscaped(sb, wp.name);
			sb.append('#').append(wp.x).append('#').append(wp.y).append('#').append(wp.z).append('#')
					.append(clampColor(wp.colorIndex)).append('#').append(wp.type);
		}
		return sb.toString();
	}

	public static void readOption(String value) {
		waypoints.clear();
		if (value == null || value.length() == 0) {
			return;
		}
		String[] entries = value.split("\\|");
		for (int i = 0; i < entries.length && waypoints.size() < MAX_WAYPOINTS; ++i) {
			String[] parts = entries[i].split("#", -1);
			if (parts.length < 6) {
				continue;
			}
			try {
				String name = unescape(parts[0]);
				int x = Integer.parseInt(parts[1]);
				int y = Integer.parseInt(parts[2]);
				int z = Integer.parseInt(parts[3]);
				int color = Integer.parseInt(parts[4]);
				char type = parts[5].length() > 0 ? parts[5].charAt(0) : 'N';
				waypoints.add(new Waypoint(sanitizeName(name), x, y, z, clampColor(color), type));
			} catch (NumberFormatException ignored) {
			}
		}
	}

	private static void appendEscaped(StringBuilder sb, String name) {
		if (name == null) {
			return;
		}
		for (int i = 0; i < name.length(); ++i) {
			char c = name.charAt(i);
			if (c >= 0x20 && c <= 0x7E && c != '#' && c != '|' && c != ';' && c != ':') {
				sb.append(c);
			} else {
				sb.append('#');
				String hex = HString.format("%04X", Integer.valueOf(c & 0xFFFF));
				sb.append(hex);
			}
		}
	}

	private static String unescape(String s) {
		if (s == null) {
			return null;
		}
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < s.length(); ++i) {
			char c = s.charAt(i);
			if (c == '#' && i + 4 < s.length()) {
				try {
					sb.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
					i += 4;
					continue;
				} catch (NumberFormatException ignored) {
				}
			}
			sb.append(c);
		}
		return sb.toString();
	}
}
