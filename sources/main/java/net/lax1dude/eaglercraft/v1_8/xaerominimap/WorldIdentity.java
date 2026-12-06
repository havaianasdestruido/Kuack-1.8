package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.LinkedHashMap;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.sp.SingleplayerServerController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.storage.WorldInfo;

/**
 * Identifies the current world/dimension/sub-world for waypoint sets and map
 * persistence without relying on the dummy client-side {@code WorldInfo} used
 * in multiplayer.
 *
 * <p>
 * Singleplayer/LAN hosts use the real save folder and seed from
 * {@link SingleplayerServerController#saveListMap}. Multiplayer uses the server
 * address plus Xaero-style spawn-point sub-world detection (first absolute
 * server teleport after join / dimension change) and optional manual sub-worlds.
 */
public final class WorldIdentity {

	public static final int DIM_OVERWORLD = 0;
	public static final int DIM_NETHER = -1;
	public static final int DIM_END = 1;

	private String singleplayerFolder = null;
	private String singleplayerDisplayName = null;

	public String worldKey = "none";
	public String displayName = "none";
	public boolean singleplayer = false;
	public long seed = 0L;
	public boolean seedKnown = false;
	public boolean oldRandom = false;
	public int dimensionId = 0;
	public boolean awaitingInitialSpawn = false;

	/** Automatically detected spawn sub-world id ("0" when none yet). */
	public String autoSubWorldId = "0";
	/** User-selected sub-world: empty string means follow auto detection. */
	public String selectedSubWorldId = "";
	/** Custom named sub-worlds for the current world+dimension (id -> name). */
	public final Map<String, String> customSubWorlds = new LinkedHashMap<>();

	public void onLaunchIntegratedServer(String folderName, String worldName) {
		this.singleplayerFolder = folderName;
		this.singleplayerDisplayName = worldName;
	}

	public void onDisconnect() {
		worldKey = "none";
		displayName = "none";
		singleplayer = false;
		seedKnown = false;
		awaitingInitialSpawn = false;
		autoSubWorldId = "0";
		selectedSubWorldId = "";
		customSubWorlds.clear();
	}

	/** Called on join game or dimension change. */
	public void onJoinWorld(Minecraft mc, int newDimensionId) {
		ServerData sd = mc.getCurrentServerData();
		boolean isSpHost = SingleplayerServerController.isClientInEaglerSingleplayerOrLAN()
				&& singleplayerFolder != null;
		String newWorldKey;
		String newDisplay;
		boolean newSeedKnown = false;
		long newSeed = 0L;
		boolean newOldRandom = false;

		if (isSpHost) {
			newWorldKey = "sp_" + sanitizeKey(singleplayerFolder);
			newDisplay = singleplayerDisplayName != null ? singleplayerDisplayName : singleplayerFolder;
			WorldInfo wi = SingleplayerServerController.saveListMap.get(singleplayerFolder);
			if (wi != null) {
				newDisplay = wi.getWorldName();
				newSeed = wi.getSeed();
				newSeedKnown = true;
				newOldRandom = wi.isOldEaglercraftRandom();
			}
		} else if (sd != null && sd.serverIP != null && !sd.serverIP.isEmpty()) {
			newWorldKey = "mp_" + sanitizeKey(sd.serverIP.toLowerCase());
			newDisplay = sd.serverName != null && !sd.serverName.isEmpty() && !sd.serverName.equals("Minecraft Server")
					? sd.serverName : sd.serverIP;
		} else {
			newWorldKey = "mp_unknown";
			newDisplay = "Multiplayer";
		}

		boolean sameWorld = newWorldKey.equals(worldKey);
		this.worldKey = newWorldKey;
		this.displayName = newDisplay;
		this.singleplayer = isSpHost;
		if (!sameWorld || newSeedKnown) {
			this.seed = newSeed;
			this.seedKnown = newSeedKnown;
			this.oldRandom = newOldRandom;
		}
		if (!sameWorld) {
			this.selectedSubWorldId = "";
			this.customSubWorlds.clear();
			this.autoSubWorldId = "0";
		}
		this.dimensionId = newDimensionId;
		// Only the initial join to a server/world establishes the spawn sub-world;
		// ordinary Nether/End portal respawns within the same world must not split it.
		this.awaitingInitialSpawn = !sameWorld;
	}

	/**
	 * Feeds the first absolute server teleport after join / dimension change into
	 * spawn-based sub-world detection (same concept as upstream Xaero 1.8.8).
	 */
	public void onServerTeleport(double x, double y, double z) {
		if (!awaitingInitialSpawn) {
			return;
		}
		awaitingInitialSpawn = false;
		autoSubWorldId = singleplayer ? "0"
					: computeAutoSubWorldId(dimensionId, Math.floor(x), Math.floor(y), Math.floor(z));
	}

	public static String computeAutoSubWorldId(int dim, double bx, double by, double bz) {
		// Quantize to 16x32x16 regions so small spawn jitter does not split a world.
		int cx = (int) Math.floor(bx / 16.0D);
		int cy = (int) Math.floor(by / 32.0D);
		int cz = (int) Math.floor(bz / 16.0D);
		long h = 1125899906842597L;
		h = 31L * h + dim;
		h = 31L * h + cx;
		h = 31L * h + cy;
		h = 31L * h + cz;
		return Integer.toHexString((int) (h ^ (h >>> 32)));
	}

	/** Effective sub-world directory component for the current dimension. */
	public String getEffectiveSubWorldId() {
		if (selectedSubWorldId != null && !selectedSubWorldId.isEmpty()) {
			return sanitizeKey(selectedSubWorldId);
		}
		return autoSubWorldId == null || autoSubWorldId.isEmpty() ? "0" : sanitizeKey(autoSubWorldId);
	}

	public String getEffectiveSubWorldDisplay() {
		String id = getEffectiveSubWorldId();
		String named = customSubWorlds.get(id);
		if (named != null && !named.isEmpty()) {
			return named;
		}
		if ((selectedSubWorldId == null || selectedSubWorldId.isEmpty()) && "0".equals(id)) {
			return "auto";
		}
		return id;
	}

	/** Xaero chat-share dimension token, e.g. {@code Internal-the_nether-waypoints}. */
	public static String toInternalWaypointDimension(int dimensionId) {
		return "Internal-" + dimensionNameToken(dimensionId) + "-waypoints";
	}

	public static String dimensionNameToken(int dimensionId) {
		switch (dimensionId) {
		case DIM_OVERWORLD:
			return "overworld";
		case DIM_NETHER:
			return "the_nether";
		case DIM_END:
			return "the_end";
		default:
			return "dim" + dimensionId;
		}
	}

	/** Parses Xaero's {@code Internal-<dim>-waypoints} token; returns 0 if unknown. */
	public static int fromInternalWaypointDimension(String token) {
		if (token == null) {
			return DIM_OVERWORLD;
		}
		String t = token;
		if (t.startsWith("Internal-")) {
			t = t.substring(9);
		}
		if (t.endsWith("-waypoints")) {
			t = t.substring(0, t.length() - 10);
		}
		if (t.startsWith("dim%")) {
			int ns = t.indexOf('$');
			if (ns > 4) {
				String idPart = t.substring(4, ns);
				if (idPart.startsWith("0$")) {
					try {
						return Integer.parseInt(idPart.substring(2));
					} catch (NumberFormatException ignored) {
					}
				}
			}
		}
		if (t.startsWith("dim")) {
			try {
				return Integer.parseInt(t.substring(3));
			} catch (NumberFormatException ignored) {
			}
		}
		if (t.equals("the_nether") || t.equals("the-nether") || t.equals("nether") || t.equals("-1")) {
			return DIM_NETHER;
		}
		if (t.equals("the_end") || t.equals("the-end") || t.equals("end") || t.equals("1")) {
			return DIM_END;
		}
		return DIM_OVERWORLD;
	}

	public static String dimensionTranslationKey(int dimensionId) {
		switch (dimensionId) {
		case DIM_OVERWORLD:
			return "minimap.gui.dimension.overworld";
		case DIM_NETHER:
			return "minimap.gui.dimension.nether";
		case DIM_END:
			return "minimap.gui.dimension.end";
		default:
			return "minimap.gui.dimension.unknown";
		}
	}

	/**
	 * Coordinate scale factor to convert coordinates in {@code fromDim} into the
	 * equivalent horizontal coordinates in {@code toDim} (Nether is 1:8).
	 */
	public static double coordinateScale(int fromDim, int toDim) {
		if (fromDim == toDim) {
			return 1.0D;
		}
		if (fromDim == DIM_NETHER && toDim == DIM_OVERWORLD) {
			return 8.0D;
		}
		if (fromDim == DIM_OVERWORLD && toDim == DIM_NETHER) {
			return 0.125D;
		}
		return 1.0D;
	}

	/** Safe filename component: ASCII alphanumerics, '.', '_', '-'. */
	public static String sanitizeKey(String s) {
		StringBuilder sb = new StringBuilder(s.length());
		for (int i = 0; i < s.length() && sb.length() < 96; ++i) {
			char c = s.charAt(i);
			if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '.' || c == '_'
					|| c == '-') {
				sb.append(c);
			} else if (c == ' ' || c == ':' || c == '/' || c == '\\') {
				sb.append('_');
			} else {
				sb.append('u').append(Integer.toHexString(c));
			}
		}
		return sb.length() == 0 ? "default" : sb.toString();
	}

	/** Masks an IP / world name according to the "Hide IPs / World Names" setting. */
	public static String maskDisplayName(String name, int hideMode) {
		if (hideMode == MinimapConfig.HIDE_OFF || name == null) {
			return name;
		}
		if (hideMode == MinimapConfig.HIDE_FULL) {
			return "***";
		}
		// Partial: mask the middle octets / middle characters.
		int dot = name.indexOf('.');
		if (dot > 0) {
			int lastDot = name.lastIndexOf('.');
			int colon = name.indexOf(':');
			if (lastDot > dot) {
				String tail = name.substring(lastDot);
				if (colon > lastDot) {
					tail = name.substring(colon);
				}
				return name.substring(0, dot + 1) + "***" + tail;
			}
		}
		if (name.length() <= 3) {
			return "***";
		}
		return name.substring(0, 2) + "***" + name.substring(name.length() - 1);
	}
}
