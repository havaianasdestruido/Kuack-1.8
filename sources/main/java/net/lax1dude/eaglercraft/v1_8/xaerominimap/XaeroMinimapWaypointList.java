package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.ArrayList;
import java.util.List;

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
 * The waypoint list of the Xaero's Minimap port, persisted through the same
 * local storage backend the rest of the client uses ({@code xm} slot).
 *
 * <p>
 * The on-disk format is deliberately boring - one waypoint per line, fields
 * separated by tabs, the name percent-escaped - so a broken entry can be
 * skipped instead of losing the whole file, and so a profile export never
 * carries Java serialization or NBT structure that another tool cannot read.
 *
 * <p>
 * Colours are the mod's waypoint palette: 0x00 (black) .. 0x0F index into
 * {@link #COLORS}, the same 16 colours the upstream waypoint editor offers.
 */
public class XaeroMinimapWaypointList {

	/** The 16 waypoint colours offered by the upstream waypoint editor. */
	public static final int[] COLORS = new int[] {
			// white, black, red, green, blue, yellow, cyan, magenta,
			// orange, purple, pink, lime, teal, brown, gray, dark gray
			0xFFFFFF, 0x1B1B1B, 0xFF5555, 0x55FF55, 0x5599FF, 0xFFFF55, 0x55FFFF, 0xFF55FF,
			0xFFAA00, 0xAA55FF, 0xFF88BB, 0xA0FF40, 0x40C0C0, 0x8B5A2B, 0xAAAAAA, 0x555555 };

	public static final int COLOR_COUNT = COLORS.length;

	public static class Waypoint {
		public String name;
		public int x;
		public int y;
		public int z;
		/** index into {@link XaeroMinimapWaypointList#COLORS} */
		public int color;
		/** dimension id the waypoint belongs to, -999 = every dimension */
		public int dimension;
		public boolean enabled = true;

		public Waypoint(String name, int x, int y, int z, int color, int dimension) {
			this.name = name;
			this.x = x;
			this.y = y;
			this.z = z;
			this.color = color < 0 || color >= COLOR_COUNT ? 2 : color;
			this.dimension = dimension;
		}

		public int getColorRGB() {
			return COLORS[color < 0 || color >= COLOR_COUNT ? 0 : color];
		}

		public Waypoint copy() {
			Waypoint w = new Waypoint(name, x, y, z, color, dimension);
			w.enabled = enabled;
			return w;
		}
	}

	/** Waypoints of every dimension, oldest first. */
	private final List<Waypoint> waypoints = new ArrayList<>();

	public List<Waypoint> getWaypoints() {
		return waypoints;
	}

	public int size() {
		return waypoints.size();
	}

	public Waypoint get(int index) {
		return waypoints.get(index);
	}

	public void add(Waypoint waypoint) {
		if (waypoint != null) {
			waypoints.add(waypoint);
		}
	}

	public void remove(int index) {
		if (index >= 0 && index < waypoints.size()) {
			waypoints.remove(index);
		}
	}

	public void clear() {
		waypoints.clear();
	}

	/** Waypoints that should be drawn in the given dimension. */
	public List<Waypoint> forDimension(int dimension) {
		List<Waypoint> out = new ArrayList<>(waypoints.size());
		for (int i = 0, l = waypoints.size(); i < l; ++i) {
			Waypoint w = waypoints.get(i);
			if (w.enabled && (w.dimension == dimension || w.dimension == -999)) {
				out.add(w);
			}
		}
		return out;
	}

	public Waypoint findNearest(int x, int z, int dimension) {
		Waypoint best = null;
		long bestDist = Long.MAX_VALUE;
		for (int i = 0, l = waypoints.size(); i < l; ++i) {
			Waypoint w = waypoints.get(i);
			if (!w.enabled || w.dimension != dimension) {
				continue;
			}
			long dx = w.x - x;
			long dz = w.z - z;
			long d = dx * dx + dz * dz;
			if (d < bestDist) {
				bestDist = d;
				best = w;
			}
		}
		return best;
	}

	// ------------------------------------------------------------------
	// Serialisation
	// ------------------------------------------------------------------

	/**
	 * One line per waypoint: {@code name x y z color dimension enabled}.
	 * Returns UTF-8 bytes, ready for {@code EagRuntime.setStorage}.
	 */
	public byte[] toBytes() {
		StringBuilder sb = new StringBuilder();
		sb.append("#XaeroMinimapWaypoints:1\n");
		for (int i = 0, l = waypoints.size(); i < l; ++i) {
			Waypoint w = waypoints.get(i);
			sb.append(escape(w.name)).append('\t').append(w.x).append('\t').append(w.y).append('\t').append(w.z)
					.append('\t').append(w.color).append('\t').append(w.dimension).append('\t')
					.append(w.enabled ? '1' : '0').append('\n');
		}
		return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
	}

	/** Replaces the list with the waypoints stored in {@code data}. */
	public void fromBytes(byte[] data) {
		waypoints.clear();
		if (data == null) {
			return;
		}
		String text = new String(data, java.nio.charset.StandardCharsets.UTF_8);
		int pos = 0;
		while (pos < text.length()) {
			int end = text.indexOf('\n', pos);
			if (end < 0) {
				end = text.length();
			}
			String line = text.substring(pos, end);
			pos = end + 1;
			if (line.length() == 0 || line.charAt(0) == '#') {
				continue;
			}
			String[] parts = line.split("\t");
			if (parts.length < 7) {
				continue;
			}
			try {
				Waypoint w = new Waypoint(unescape(parts[0]), Integer.parseInt(parts[1]),
						Integer.parseInt(parts[2]), Integer.parseInt(parts[3]), Integer.parseInt(parts[4]),
						Integer.parseInt(parts[5]));
				w.enabled = !parts[6].equals("0");
				waypoints.add(w);
			} catch (NumberFormatException ex) {
				// skip a damaged line rather than dropping every waypoint
			}
		}
	}

	private static String escape(String name) {
		if (name == null) {
			return "";
		}
		StringBuilder sb = new StringBuilder(name.length());
		for (int i = 0, l = name.length(); i < l; ++i) {
			char c = name.charAt(i);
			if (c == '\t' || c == '\n' || c == '\r' || c == '%') {
				sb.append('%').append(Character.forDigit((c >> 4) & 15, 16))
						.append(Character.forDigit(c & 15, 16));
			} else {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	private static String unescape(String value) {
		StringBuilder sb = new StringBuilder(value.length());
		for (int i = 0, l = value.length(); i < l; ++i) {
			char c = value.charAt(i);
			if (c == '%' && i + 2 < l) {
				int hi = Character.digit(value.charAt(i + 1), 16);
				int lo = Character.digit(value.charAt(i + 2), 16);
				if (hi >= 0 && lo >= 0) {
					sb.append((char) ((hi << 4) | lo));
					i += 2;
					continue;
				}
			}
			sb.append(c);
		}
		return sb.toString();
	}
}
