package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Waypoint sets, sub-worlds, global waypoints, deathpoints and persistence
 * serialization for one world/server.
 *
 * <p>
 * Layout mirrors Xaero's Minimap: local sets belong to a
 * (dimension, sub-world) pair, while global sets belong to the whole
 * world/server and are visible across dimensions with 1:8 Nether scaling.
 *
 * <p>
 * Pure Java (no Minecraft classes) so storage, sorting and serialization stay
 * deterministic and TeaVM-friendly. All collections are bounded.
 */
public final class WaypointStore {

	public static final String DEFAULT_SET_KEY = "gui.xaero_default";
	public static final String DEFAULT_SUBWORLD = "0";
	public static final int MAX_SETS_PER_SUBWORLD = 24;
	public static final int MAX_SUBWORLDS = 24;
	public static final int MAX_WAYPOINTS_TOTAL = 4096;

	public static final int SORT_UNSORTED = 0;
	public static final int SORT_NAME = 1;
	public static final int SORT_SYMBOL = 2;
	public static final int SORT_DISTANCE = 3;
	public static final int SORT_ANGLE = 4;
	public static final int SORT_COLOR = 5;

	public String worldKey;
	public boolean dirty = false;
	public long dirtySinceMs = 0L;

	public final Map<Integer, DimensionData> dimensions = new LinkedHashMap<>();
	public final Map<String, WaypointSet> globalSets = new LinkedHashMap<>();
	public String currentGlobalSetKey = DEFAULT_SET_KEY;

	public static final class WaypointSet {
		public final String key;
		public String name;
		public final List<Waypoint> waypoints = new ArrayList<>();

		public WaypointSet(String key, String name) {
			this.key = key;
			this.name = name;
		}
	}

	/** Waypoint sets belonging to one sub-world of one dimension. */
	public static final class SubWorldData {
		public final String id;
		public final Map<String, WaypointSet> sets = new LinkedHashMap<>();
		public String currentSetKey = DEFAULT_SET_KEY;

		public SubWorldData(String id) {
			this.id = id;
			sets.put(DEFAULT_SET_KEY, new WaypointSet(DEFAULT_SET_KEY, DEFAULT_SET_KEY));
		}
	}

	public static final class DimensionData {
		public final int dim;
		public final Map<String, SubWorldData> subWorlds = new LinkedHashMap<>();
		/** "" means automatic (follow WorldIdentity.autoSubWorldId). */
		public String selectedSubWorld = "";
		/** Optional user-assigned display names for sub-world ids. */
		public final Map<String, String> customSubWorldNames = new LinkedHashMap<>();
		public int sortMode = SORT_UNSORTED;
		public boolean sortReversed = false;

		public DimensionData(int dim) {
			this.dim = dim;
		}
	}

	/** A waypoint resolved into the viewer's current dimension coordinates. */
	public static final class WaypointEntry {
		public final Waypoint wp;
		public final int sourceDim;
		public final String subWorldId;
		public final String setKey;
		public final boolean global;
		public final double effX;
		public final double effY;
		public final double effZ;
		public final boolean crossDim;
		public final double distSq;
		public final float angleDiff;

		public WaypointEntry(Waypoint wp, int sourceDim, String subWorldId, String setKey, boolean global, double effX,
				double effY, double effZ, boolean crossDim, double px, double py, double pz, float viewYaw) {
			this.wp = wp;
			this.sourceDim = sourceDim;
			this.subWorldId = subWorldId;
			this.setKey = setKey;
			this.global = global;
			this.effX = effX;
			this.effY = effY;
			this.effZ = effZ;
			this.crossDim = crossDim;
			double dx = effX - px;
			double dy = effY - py;
			double dz = effZ - pz;
			this.distSq = dx * dx + dy * dy + dz * dz;
			// Minecraft yaw: 0 = +Z (south), 90 = -X (west), 180 = -Z (north), -90 = +X (east).
			float bearing = (float) (Math.atan2(-dx, dz) * 180.0D / Math.PI);
			this.angleDiff = Math.abs(MinimapMath.wrapAngle180(bearing - viewYaw));
		}
	}

	/** Identifies which (dimension, sub-world, global) scope a UI is browsing. */
	public static final class Scope {
		public final int dim;
		public final String subWorldId;
		public final boolean global;

		public Scope(int dim, String subWorldId, boolean global) {
			this.dim = dim;
			this.subWorldId = subWorldId == null || subWorldId.isEmpty() ? DEFAULT_SUBWORLD : subWorldId;
			this.global = global;
		}

		public boolean equals(Object o) {
			if (!(o instanceof Scope)) {
				return false;
			}
			Scope s = (Scope) o;
			return dim == s.dim && global == s.global && subWorldId.equals(s.subWorldId);
		}

		public int hashCode() {
			return (dim * 31 + subWorldId.hashCode()) * 31 + (global ? 1 : 0);
		}
	}

	public WaypointStore(String worldKey) {
		this.worldKey = worldKey;
		globalSets.put(DEFAULT_SET_KEY, new WaypointSet(DEFAULT_SET_KEY, DEFAULT_SET_KEY));
	}

	public void markDirty() {
		if (!dirty) {
			dirtySinceMs = System.currentTimeMillis();
		}
		dirty = true;
	}

	public DimensionData getDimension(int dim) {
		return getDimension(dim, true);
	}

	public DimensionData getDimension(int dim, boolean create) {
		Integer key = Integer.valueOf(dim);
		DimensionData d = dimensions.get(key);
		if (d == null && create) {
			d = new DimensionData(dim);
			dimensions.put(key, d);
		}
		return d;
	}

	public String resolveSubWorld(DimensionData d, String autoSub) {
		if (d.selectedSubWorld != null && !d.selectedSubWorld.isEmpty()) {
			return d.selectedSubWorld;
		}
		return autoSub == null || autoSub.isEmpty() ? DEFAULT_SUBWORLD : autoSub;
	}

	public SubWorldData getSubWorld(int dim, String subWorldId, boolean create) {
		DimensionData d = getDimension(dim, create);
		if (d == null) {
			return null;
		}
		String id = subWorldId == null || subWorldId.isEmpty() ? DEFAULT_SUBWORLD : subWorldId;
		SubWorldData sw = d.subWorlds.get(id);
		if (sw == null && create) {
			if (d.subWorlds.size() >= MAX_SUBWORLDS && !d.subWorlds.isEmpty()) {
				return d.subWorlds.values().iterator().next();
			}
			sw = new SubWorldData(id);
			d.subWorlds.put(id, sw);
		}
		return sw;
	}

	public Map<String, WaypointSet> getSets(Scope scope, boolean create) {
		if (scope.global) {
			return globalSets;
		}
		SubWorldData sw = getSubWorld(scope.dim, scope.subWorldId, create);
		return sw == null ? null : sw.sets;
	}

	public WaypointSet getSet(Scope scope, String setKey, boolean create) {
		Map<String, WaypointSet> map = getSets(scope, create);
		if (map == null) {
			return null;
		}
		WaypointSet s = map.get(setKey);
		if (s == null && create) {
			if (map.size() >= MAX_SETS_PER_SUBWORLD) {
				return map.get(DEFAULT_SET_KEY);
			}
			s = new WaypointSet(setKey, setKey);
			map.put(setKey, s);
			markDirty();
		}
		return s;
	}

	public String getCurrentSetKey(Scope scope) {
		if (scope.global) {
			return currentGlobalSetKey;
		}
		SubWorldData sw = getSubWorld(scope.dim, scope.subWorldId, true);
		return sw.currentSetKey;
	}

	public WaypointSet getCurrentSet(Scope scope) {
		WaypointSet s = getSet(scope, getCurrentSetKey(scope), true);
		setCurrentSetKeyInternal(scope, s.key);
		return s;
	}

	private void setCurrentSetKeyInternal(Scope scope, String key) {
		if (scope.global) {
			currentGlobalSetKey = key;
		} else {
			getSubWorld(scope.dim, scope.subWorldId, true).currentSetKey = key;
		}
	}

	public void setCurrentSetKey(Scope scope, String key) {
		WaypointSet s = getSet(scope, key, true);
		setCurrentSetKeyInternal(scope, s.key);
		markDirty();
	}

	/** Cycles to the next/previous set in the scope; returns the new current set key. */
	public String cycleSet(Scope scope, int dir) {
		Map<String, WaypointSet> map = getSets(scope, true);
		List<String> keys = new ArrayList<>(map.keySet());
		String cur = getCurrentSetKey(scope);
		int idx = keys.indexOf(cur);
		if (idx < 0) {
			idx = 0;
		}
		int next = ((idx + dir) % keys.size() + keys.size()) % keys.size();
		String key = keys.get(next);
		setCurrentSetKey(scope, key);
		return key;
	}

	public String createSet(Scope scope, String name) {
		Map<String, WaypointSet> map = getSets(scope, true);
		if (map.size() >= MAX_SETS_PER_SUBWORLD) {
			return null;
		}
		String clean = name == null ? "" : name.trim();
		if (clean.isEmpty()) {
			return null;
		}
		String base = WorldIdentity.sanitizeKey(clean);
		String key = base;
		int n = 2;
		while (map.containsKey(key) && n < 1000) {
			key = base + "_" + n++;
		}
		map.put(key, new WaypointSet(key, clean));
		setCurrentSetKeyInternal(scope, key);
		markDirty();
		return key;
	}

	public boolean renameSet(Scope scope, String key, String newName) {
		if (DEFAULT_SET_KEY.equals(key) || newName == null || newName.trim().isEmpty()) {
			return false;
		}
		WaypointSet s = getSet(scope, key, false);
		if (s == null) {
			return false;
		}
		s.name = newName.trim();
		markDirty();
		return true;
	}

	public boolean deleteSet(Scope scope, String key) {
		if (DEFAULT_SET_KEY.equals(key)) {
			return false;
		}
		Map<String, WaypointSet> map = getSets(scope, false);
		if (map == null || map.remove(key) == null) {
			return false;
		}
		if (getCurrentSetKey(scope).equals(key)) {
			setCurrentSetKeyInternal(scope, DEFAULT_SET_KEY);
		}
		markDirty();
		return true;
	}

	public int countWaypoints() {
		int n = 0;
		for (DimensionData d : dimensions.values()) {
			for (SubWorldData sw : d.subWorlds.values()) {
				for (WaypointSet s : sw.sets.values()) {
					n += s.waypoints.size();
				}
			}
		}
		for (WaypointSet s : globalSets.values()) {
			n += s.waypoints.size();
		}
		return n;
	}

	/** Adds a waypoint if under the global cap; optional dedupe on name+pos in the target set. */
	public boolean addWaypoint(Scope scope, String setKey, Waypoint wp, boolean dedupe) {
		WaypointSet set = getSet(scope, setKey, true);
		if (set == null) {
			return false;
		}
		if (dedupe) {
			for (int i = 0; i < set.waypoints.size(); ++i) {
				if (set.waypoints.get(i).sameLocationAndName(wp)) {
					return false;
				}
			}
		}
		if (countWaypoints() >= MAX_WAYPOINTS_TOTAL) {
			return false;
		}
		wp.global = scope.global;
		wp.dimensionId = scope.dim;
		set.waypoints.add(wp);
		markDirty();
		return true;
	}

	public boolean removeWaypoint(Scope scope, Waypoint wp) {
		Map<String, WaypointSet> map = getSets(scope, false);
		if (map != null) {
			for (WaypointSet s : map.values()) {
				if (s.waypoints.remove(wp)) {
					markDirty();
					return true;
				}
			}
		}
		return false;
	}

	public boolean transferWaypoint(Scope fromScope, Scope toScope, String toSetKey, Waypoint wp) {
		if (fromScope.equals(toScope) && getCurrentSetKey(toScope).equals(toSetKey)) {
			WaypointSet cur = getSet(fromScope, toSetKey, false);
			if (cur != null && cur.waypoints.contains(wp)) {
				return false;
			}
		}
		Waypoint copy = wp.copy();
		copy.global = toScope.global;
		copy.dimensionId = toScope.dim;
		if (!addWaypoint(toScope, toSetKey, copy, false)) {
			return false;
		}
		removeAnywhere(wp);
		markDirty();
		return true;
	}

	public boolean removeAnywhere(Waypoint wp) {
		for (DimensionData d : dimensions.values()) {
			for (SubWorldData sw : d.subWorlds.values()) {
				for (WaypointSet s : sw.sets.values()) {
					if (s.waypoints.remove(wp)) {
						markDirty();
						return true;
					}
				}
			}
		}
		for (WaypointSet s : globalSets.values()) {
			if (s.waypoints.remove(wp)) {
				markDirty();
				return true;
			}
		}
		return false;
	}

	/** Removes all temporary waypoints (called on world exit; they are never persisted). */
	public void clearTemporary() {
		boolean removed = false;
		for (DimensionData d : dimensions.values()) {
			for (SubWorldData sw : d.subWorlds.values()) {
				for (WaypointSet s : sw.sets.values()) {
					Iterator<Waypoint> it = s.waypoints.iterator();
					while (it.hasNext()) {
						if (it.next().temporary) {
							it.remove();
							removed = true;
						}
					}
				}
			}
		}
		for (WaypointSet s : globalSets.values()) {
			Iterator<Waypoint> it = s.waypoints.iterator();
			while (it.hasNext()) {
				if (it.next().temporary) {
					it.remove();
					removed = true;
				}
			}
		}
		if (removed) {
			markDirty();
		}
	}

	/**
	 * Creates a deathpoint in the active set of the sub-world, retiring the
	 * previous latest deathpoint according to {@code keepOld}.
	 */
	public Waypoint addDeathpoint(Scope scope, String deathName, String oldDeathName, int x, int y, int z,
			boolean keepOld, boolean switchToAuto) {
		if (scope.global) {
			scope = new Scope(scope.dim, DEFAULT_SUBWORLD, false);
		}
		DimensionData d = getDimension(scope.dim, true);
		SubWorldData sw = getSubWorld(scope.dim, scope.subWorldId, true);
		for (WaypointSet s : sw.sets.values()) {
			Iterator<Waypoint> it = s.waypoints.iterator();
			while (it.hasNext()) {
				Waypoint w = it.next();
				if (w.type == Waypoint.TYPE_DEATH) {
					if (keepOld) {
						w.type = Waypoint.TYPE_OLD_DEATH;
						w.name = oldDeathName;
					} else {
						it.remove();
					}
				}
			}
		}
		if (switchToAuto) {
			d.selectedSubWorld = "";
		}
		if (countWaypoints() >= MAX_WAYPOINTS_TOTAL) {
			markDirty();
			return null;
		}
		WaypointSet target = getSet(scope, sw.currentSetKey, true);
		Waypoint wp = new Waypoint(deathName, "D", x, y, z, 12);
		wp.type = Waypoint.TYPE_DEATH;
		wp.dimensionId = scope.dim;
		target.waypoints.add(wp);
		markDirty();
		return wp;
	}

	/** Deletes reached deathpoints within 2.5 blocks of the player. Returns count removed. */
	public int removeReachedDeathpoints(Scope scope, double px, double py, double pz) {
		SubWorldData sw = getSubWorld(scope.dim, scope.subWorldId, false);
		if (sw == null) {
			return 0;
		}
		int removed = 0;
		for (WaypointSet s : sw.sets.values()) {
			Iterator<Waypoint> it = s.waypoints.iterator();
			while (it.hasNext()) {
				Waypoint w = it.next();
				if (w.isDeathpoint()) {
					double dx = w.x - px, dy = w.y - py, dz = w.z - pz;
					if (dx * dx + dy * dy + dz * dz <= 6.25D) {
						it.remove();
						++removed;
					}
				}
			}
		}
		if (removed > 0) {
			markDirty();
		}
		return removed;
	}

	/** Multiplies (factor=8) or divides (factor=-8) all local waypoints in the sub-world. */
	public int scaleSubWorldCoordinates(Scope scope, int factor) {
		SubWorldData sw = getSubWorld(scope.dim, scope.subWorldId, false);
		if (sw == null || (factor != 8 && factor != -8)) {
			return 0;
		}
		int changed = 0;
		for (WaypointSet s : sw.sets.values()) {
			for (Waypoint w : s.waypoints) {
				// Arithmetic right shift by 3 is exact floor-division by 8 for negatives too.
				w.x = factor == 8 ? w.x * 8 : (w.x >> 3);
				w.z = factor == 8 ? w.z * 8 : (w.z >> 3);
				++changed;
			}
		}
		if (changed > 0) {
			markDirty();
		}
		return changed;
	}

	/**
	 * Resolves visible waypoints for the viewer's dimension/sub-world, including
	 * global sets and Nether/Overworld 1:8 cross-dimensional waypoints.
	 */
	public List<WaypointEntry> resolveForView(Scope viewScope, MinimapConfig cfg, double px, double py, double pz,
			float viewYaw) {
		List<WaypointEntry> out = new ArrayList<>();
		double maxDist = cfg.waypointsMaxDistance;
		if (maxDist > 0 && cfg.dimensionScaledMaxDistance) {
			maxDist *= WorldIdentity.coordinateScale(WorldIdentity.DIM_OVERWORLD, viewScope.dim);
		}
		double maxDistSq = maxDist > 0 ? maxDist * maxDist : Double.MAX_VALUE;
		if (!viewScope.global) {
			collectLocal(out, viewScope.dim, viewScope, cfg, maxDistSq, px, py, pz, viewYaw);
			if (viewScope.dim == WorldIdentity.DIM_NETHER) {
				collectLocal(out, WorldIdentity.DIM_OVERWORLD, viewScope, cfg, maxDistSq, px, py, pz, viewYaw);
			} else if (viewScope.dim == WorldIdentity.DIM_OVERWORLD) {
				collectLocal(out, WorldIdentity.DIM_NETHER, viewScope, cfg, maxDistSq, px, py, pz, viewYaw);
			}
		}
		Scope gScope = new Scope(viewScope.dim, viewScope.subWorldId, true);
		if (cfg.renderAllWpSets || viewScope.global) {
			for (WaypointSet s : globalSets.values()) {
				collectGlobal(out, gScope, s, viewScope.dim, px, py, pz, viewYaw);
			}
		} else {
			WaypointSet s = globalSets.get(currentGlobalSetKey);
			if (s != null) {
				collectGlobal(out, gScope, s, viewScope.dim, px, py, pz, viewYaw);
			}
		}
		return out;
	}

	private void collectLocal(List<WaypointEntry> out, int srcDim, Scope viewScope, MinimapConfig cfg, double maxDistSq,
			double px, double py, double pz, float viewYaw) {
		SubWorldData sw = getSubWorld(srcDim, viewScope.subWorldId, false);
		if (sw == null) {
			return;
		}
		boolean allSets = cfg.renderAllWpSets;
		double scale = WorldIdentity.coordinateScale(srcDim, viewScope.dim);
		boolean cross = srcDim != viewScope.dim;
		boolean tempGlobal = cfg.tempWaypointsGlobal;
		if (allSets) {
			for (WaypointSet s : sw.sets.values()) {
				addEntries(out, new Scope(srcDim, viewScope.subWorldId, false), s, scale, cross, maxDistSq, tempGlobal,
						px, py, pz, viewYaw);
			}
		} else {
			WaypointSet s = sw.sets.get(sw.currentSetKey);
			if (s != null) {
				addEntries(out, new Scope(srcDim, viewScope.subWorldId, false), s, scale, cross, maxDistSq, tempGlobal,
						px, py, pz, viewYaw);
			}
		}
		if (tempGlobal && !cross) {
			collectGlobalTemporaries(out, srcDim, viewScope, cfg, maxDistSq, px, py, pz, viewYaw);
		}
	}

	private void collectGlobalTemporaries(List<WaypointEntry> out, int srcDim, Scope viewScope, MinimapConfig cfg,
			double maxDistSq, double px, double py, double pz, float viewYaw) {
		DimensionData d = dimensions.get(Integer.valueOf(srcDim));
		if (d == null) {
			return;
		}
		for (Map.Entry<String, SubWorldData> e : d.subWorlds.entrySet()) {
			String subKey = e.getKey();
			if (subKey.equals(viewScope.subWorldId)) {
				continue;
			}
			SubWorldData sw = e.getValue();
			if (cfg.renderAllWpSets) {
				for (WaypointSet s : sw.sets.values()) {
					addEntries(out, new Scope(srcDim, subKey, false), s, 1.0D, false, maxDistSq, true, px, py, pz,
							viewYaw);
				}
			} else {
				WaypointSet s = sw.sets.get(sw.currentSetKey);
				if (s != null) {
					addEntries(out, new Scope(srcDim, subKey, false), s, 1.0D, false, maxDistSq, true, px, py, pz,
							viewYaw);
				}
			}
		}
	}

	private void collectGlobal(List<WaypointEntry> out, Scope gScope, WaypointSet s, int viewDim,
			double px, double py, double pz, float viewYaw) {
		for (int i = 0; i < s.waypoints.size(); ++i) {
			Waypoint w = s.waypoints.get(i);
			double scale = WorldIdentity.coordinateScale(w.dimensionId, viewDim);
			double ex = scale == 1.0D ? w.x + 0.5D : Math.floor((w.x + 0.5D) * scale) + 0.5D;
			double ez = scale == 1.0D ? w.z + 0.5D : Math.floor((w.z + 0.5D) * scale) + 0.5D;
			// Global waypoints ignore maximum waypoint render distance.
			out.add(new WaypointEntry(w, w.dimensionId, gScope.subWorldId, s.key, true, ex, w.y + 0.5D, ez,
					w.dimensionId != viewDim, px, py, pz, viewYaw));
		}
	}

	private static void addEntries(List<WaypointEntry> out, Scope srcScope, WaypointSet s, double scale, boolean cross,
			double maxDistSq, boolean tempGlobal, double px, double py, double pz, float viewYaw) {
		for (int i = 0; i < s.waypoints.size(); ++i) {
			Waypoint w = s.waypoints.get(i);
			double ex = scale == 1.0D ? w.x + 0.5D : Math.floor((w.x + 0.5D) * scale) + 0.5D;
			double ez = scale == 1.0D ? w.z + 0.5D : Math.floor((w.z + 0.5D) * scale) + 0.5D;
			double dx = ex - px, dy = w.y - py, dz = ez - pz;
			if ((tempGlobal && w.temporary) || dx * dx + dy * dy + dz * dz <= maxDistSq) {
				out.add(new WaypointEntry(w, srcScope.dim, srcScope.subWorldId, s.key, false, ex, w.y + 0.5D, ez, cross,
						px, py, pz, viewYaw));
			}
		}
	}

	/** Case-insensitive substring filter on name, initials or coordinates. */
	public static void filterEntries(List<WaypointEntry> entries, String query) {
		if (query == null || query.trim().isEmpty()) {
			return;
		}
		String q = query.trim().toLowerCase();
		Iterator<WaypointEntry> it = entries.iterator();
		while (it.hasNext()) {
			WaypointEntry e = it.next();
			Waypoint w = e.wp;
			String coords = w.x + " " + w.y + " " + w.z;
			if (w.name.toLowerCase().indexOf(q) < 0 && w.initial.toLowerCase().indexOf(q) < 0
					&& coords.indexOf(q) < 0 && e.setKey.toLowerCase().indexOf(q) < 0) {
				it.remove();
			}
		}
	}

	/** Stable sort in-place according to Xaero's sort modes. */
	public static void sortEntries(List<WaypointEntry> entries, int sortMode, final boolean reversed) {
		if (sortMode == SORT_UNSORTED && !reversed) {
			return;
		}
		if (sortMode == SORT_UNSORTED) {
			Collections.reverse(entries);
			return;
		}
		final int mode = sortMode;
		Collections.sort(entries, new Comparator<WaypointEntry>() {
			@Override
			public int compare(WaypointEntry a, WaypointEntry b) {
				int c = 0;
				switch (mode) {
				case SORT_NAME:
					c = a.wp.name.compareToIgnoreCase(b.wp.name);
					break;
				case SORT_SYMBOL:
					c = a.wp.initial.compareToIgnoreCase(b.wp.initial);
					break;
				case SORT_DISTANCE:
					c = a.distSq < b.distSq ? -1 : (a.distSq > b.distSq ? 1 : 0);
					break;
				case SORT_ANGLE:
					c = a.angleDiff < b.angleDiff ? -1 : (a.angleDiff > b.angleDiff ? 1 : 0);
					break;
				case SORT_COLOR:
					c = a.wp.color - b.wp.color;
					break;
				default:
					break;
				}
				if (c == 0 && mode != SORT_NAME) {
					c = a.wp.name.compareToIgnoreCase(b.wp.name);
				}
				return reversed ? -c : c;
			}
		});
	}

	// ------------------------------------------------------------------
	// Versioned text serialization (UTF-8 safe, percent-escaped fields)
	// ------------------------------------------------------------------

	private static int hexVal(char c) {
		if (c >= '0' && c <= '9') {
			return c - '0';
		}
		if (c >= 'a' && c <= 'f') {
			return c - 'a' + 10;
		}
		if (c >= 'A' && c <= 'F') {
			return c - 'A' + 10;
		}
		return -1;
	}

	/**
	 * Literal tab splitter that keeps trailing empty fields without regex (fast
	 * and avoids TeaVM regex-limit edge cases).
	 */
	static String[] splitTsv(String line, int maxFields) {
		int count = 1;
		for (int i = 0, l = line.length(); i < l; ++i) {
			if (line.charAt(i) == '\t') {
				++count;
			}
		}
		if (count > maxFields) {
			count = maxFields;
		}
		String[] out = new String[count];
		int start = 0;
		int idx = 0;
		for (int i = 0, l = line.length(); i < l && idx < count; ++i) {
			if (line.charAt(i) == '\t') {
				out[idx++] = line.substring(start, i);
				start = i + 1;
			}
		}
		if (idx < count) {
			out[idx] = line.substring(start);
		}
		return out;
	}

	public static String encodeField(String s) {
		if (s == null) {
			return "";
		}
		StringBuilder sb = new StringBuilder(s.length() + 8);
		for (int i = 0; i < s.length(); ++i) {
			char c = s.charAt(i);
			if (c == '%') {
				sb.append("%25");
			} else if (c == '\t') {
				sb.append("%09");
			} else if (c == '\n') {
				sb.append("%0A");
			} else if (c == '\r') {
				sb.append("%0D");
			} else {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	public static String decodeField(String s) {
		if (s.indexOf('%') < 0) {
			return s;
		}
		StringBuilder sb = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); ++i) {
			char c = s.charAt(i);
			if (c == '%' && i + 2 < s.length()) {
				int hi = hexVal(s.charAt(i + 1));
				int lo = hexVal(s.charAt(i + 2));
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

	public String serialize() {
		StringBuilder sb = new StringBuilder(2048);
		sb.append("@xaerominimap-waypoints-v2\n");
		sb.append("global\t").append(encodeField(currentGlobalSetKey)).append('\n');
		for (DimensionData d : dimensions.values()) {
			sb.append("dim\t").append(d.dim).append('\t').append(encodeField(d.selectedSubWorld)).append('\t')
					.append(d.sortMode).append('\t').append(d.sortReversed ? 1 : 0).append('\n');
			for (Map.Entry<String, String> e : d.customSubWorldNames.entrySet()) {
				sb.append("subname\t").append(d.dim).append('\t').append(encodeField(e.getKey())).append('\t')
						.append(encodeField(e.getValue())).append('\n');
			}
			for (SubWorldData sw : d.subWorlds.values()) {
				sb.append("sub\t").append(d.dim).append('\t').append(encodeField(sw.id)).append('\t')
						.append(encodeField(sw.currentSetKey)).append('\n');
				for (WaypointSet s : sw.sets.values()) {
					writeSet(sb, "l", d.dim, sw.id, s);
				}
			}
		}
		for (WaypointSet s : globalSets.values()) {
			writeSet(sb, "g", 0, DEFAULT_SUBWORLD, s);
		}
		return sb.toString();
	}

	private static void writeSet(StringBuilder sb, String scope, int dim, String subId, WaypointSet s) {
		sb.append("set\t").append(scope).append('\t').append(dim).append('\t').append(encodeField(subId)).append('\t')
				.append(encodeField(s.key)).append('\t').append(encodeField(s.name)).append('\n');
		for (Waypoint w : s.waypoints) {
			if (w.temporary) {
				continue;
			}
			sb.append("wp\t").append(scope).append('\t').append(dim).append('\t').append(encodeField(subId)).append('\t')
					.append(encodeField(s.key)).append('\t').append(encodeField(w.name)).append('\t')
					.append(encodeField(w.initial)).append('\t').append(w.x).append('\t').append(w.y).append('\t')
					.append(w.z).append('\t').append(w.color).append('\t').append(w.disabled ? 1 : 0).append('\t')
					.append(w.type).append('\t').append(w.dimensionId).append('\t').append(w.temporary ? 1 : 0)
					.append('\t').append(w.destination ? 1 : 0).append('\t').append(w.createdMs).append('\n');
		}
	}

	/** Deserializes into {@code this}, ignoring malformed lines and enforcing caps. */
	public void deserialize(String text) {
		dimensions.clear();
		globalSets.clear();
		globalSets.put(DEFAULT_SET_KEY, new WaypointSet(DEFAULT_SET_KEY, DEFAULT_SET_KEY));
		currentGlobalSetKey = DEFAULT_SET_KEY;
		if (text == null || !text.startsWith("@xaerominimap-waypoints-v2")) {
			return;
		}
		String[] lines = text.split("\n");
		for (int i = 1; i < lines.length; ++i) {
			String line = lines[i];
			if (line.endsWith("\r")) {
				line = line.substring(0, line.length() - 1);
			}
			if (line.isEmpty()) {
				continue;
			}
			String[] p = splitTsv(line, 17);
			try {
				if (p[0].equals("global") && p.length >= 2) {
					currentGlobalSetKey = decodeField(p[1]);
				} else if (p[0].equals("dim") && p.length >= 5) {
					DimensionData d = getDimension(Integer.parseInt(p[1]), true);
					d.selectedSubWorld = decodeField(p[2]);
					d.sortMode = MinimapMath.clamp(Integer.parseInt(p[3]), SORT_UNSORTED, SORT_COLOR);
					d.sortReversed = Integer.parseInt(p[4]) != 0;
				} else if (p[0].equals("subname") && p.length >= 4) {
					DimensionData d = getDimension(Integer.parseInt(p[1]), true);
					if (d.customSubWorldNames.size() < MAX_SUBWORLDS) {
						d.customSubWorldNames.put(decodeField(p[2]), decodeField(p[3]));
					}
				} else if (p[0].equals("sub") && p.length >= 4) {
					int dim = Integer.parseInt(p[1]);
					String subId = decodeField(p[2]);
					DimensionData d = getDimension(dim, true);
					if (d.subWorlds.size() < MAX_SUBWORLDS || d.subWorlds.containsKey(subId)) {
						getSubWorld(dim, subId, true).currentSetKey = decodeField(p[3]);
					}
				} else if (p[0].equals("set") && p.length >= 6) {
					boolean g = p[1].equals("g");
					int dim = Integer.parseInt(p[2]);
					String subId = decodeField(p[3]);
					String key = decodeField(p[4]);
					String name = decodeField(p[5]);
					Map<String, WaypointSet> map = getSets(new Scope(dim, subId, g), true);
					if (map.size() < MAX_SETS_PER_SUBWORLD || map.containsKey(key)) {
						if (DEFAULT_SET_KEY.equals(key)) {
							map.get(DEFAULT_SET_KEY).name = DEFAULT_SET_KEY;
						} else if (!key.isEmpty()) {
							map.put(key, new WaypointSet(key, name.isEmpty() ? key : name));
						}
					}
				} else if (p[0].equals("wp") && p.length >= 17) {
					boolean g = p[1].equals("g");
					int dim = Integer.parseInt(p[2]);
					String subId = decodeField(p[3]);
					String setKey = decodeField(p[4]);
					if (countWaypoints() >= MAX_WAYPOINTS_TOTAL) {
						continue;
					}
					Map<String, WaypointSet> map = getSets(new Scope(dim, subId, g), true);
					WaypointSet set = map.get(setKey);
					if (set == null) {
						if (map.size() >= MAX_SETS_PER_SUBWORLD) {
							continue;
						}
						set = new WaypointSet(setKey, setKey);
						map.put(setKey, set);
					}
					int x = Integer.parseInt(p[7]);
					int y = Integer.parseInt(p[8]);
					int z = Integer.parseInt(p[9]);
					int color = Integer.parseInt(p[10]);
					Waypoint w = new Waypoint(decodeField(p[5]), decodeField(p[6]), x, y, z, color);
					w.disabled = Integer.parseInt(p[11]) != 0;
					w.type = MinimapMath.clamp(Integer.parseInt(p[12]), 0, 2);
					w.dimensionId = Integer.parseInt(p[13]);
					w.temporary = Integer.parseInt(p[14]) != 0;
					w.destination = Integer.parseInt(p[15]) != 0;
					w.createdMs = Long.parseLong(p[16]);
					w.global = g;
					set.waypoints.add(w);
				}
			} catch (RuntimeException ignored) {
				// Skip malformed line without failing the whole file.
			}
		}
		if (!globalSets.containsKey(currentGlobalSetKey)) {
			currentGlobalSetKey = DEFAULT_SET_KEY;
		}
		for (DimensionData d : dimensions.values()) {
			for (SubWorldData sw : d.subWorlds.values()) {
				if (!sw.sets.containsKey(sw.currentSetKey)) {
					sw.currentSetKey = DEFAULT_SET_KEY;
				}
			}
		}
		dirty = false;
	}
}
