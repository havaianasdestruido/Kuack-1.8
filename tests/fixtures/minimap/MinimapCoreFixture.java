package tests.minimap;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.xaerominimap.FairPlayState;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapConfig;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapLayout;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapMath;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.Waypoint;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.WaypointShareCodec;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.WaypointStore;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.WorldIdentity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/**
 * Standalone Java 8 assertion driver for the built-in Xaero's Minimap engine.
 * Invoked by tests/test_minimap_java.py after ECJ compilation.
 */
public final class MinimapCoreFixture {

	private static void check(boolean cond, String message) {
		if (!cond) {
			throw new AssertionError(message);
		}
	}

	private static void eq(long expected, long actual, String message) {
		if (expected != actual) {
			throw new AssertionError(message + ": expected=" + expected + " actual=" + actual);
		}
	}

	public static void main(String[] args) throws Exception {
		testConfigRoundTrip();
		testRadarPresets();
		testMath();
		testLayoutPushbox();
		testFairPlay();
		testWorldIdentity();
		testShareCodec();
		testWaypointStore();
		System.out.println("MINIMAP_CORE_OK");
	}

	private static void testConfigRoundTrip() {
		MinimapConfig a = new MinimapConfig();
		check(a.minimapEnabled && a.radarEnabled && a.caveMaps, "defaults must enable map/radar/caves");
		a.minimapEnabled = false;
		a.lockNorth = true;
		a.opacity = 42;
		a.positionPreset = MinimapConfig.POS_BOTTOM_LEFT;
		a.frameColor = 15;
		a.zoom = 4;
		a.customX = 37;
		a.defaultTeleportCommand = "/tppos {x} {y} {z}";

		StringWriter sw = new StringWriter();
		PrintWriter pw = new PrintWriter(sw);
		a.writeOptions(pw);
		pw.flush();
		String[] lines = sw.toString().split("\n");
		check(lines.length > 80, "expected all options to be serialized to options.txt");

		MinimapConfig b = new MinimapConfig();
		for (String line : lines) {
			String[] kv = line.split(":", 2);
			if (kv.length == 2) {
				b.readOption(kv[0], kv[1]);
			}
		}
		check(!b.minimapEnabled && b.lockNorth, "boolean round-trip failed");
		eq(42, b.opacity, "int round-trip");
		eq(MinimapConfig.POS_BOTTOM_LEFT, b.positionPreset, "enum round-trip");
		eq(37, b.customX, "customX round-trip");
		eq(15, b.frameColor, "color enum max round-trip");
		eq(4, b.zoom, "zoom enum max round-trip");
		check("/tppos {x} {y} {z}".equals(b.defaultTeleportCommand), "command with spaces round-trip");
	}

	private static void testRadarPresets() {
		MinimapConfig cfg = new MinimapConfig();
		// Shipped defaults (everything but Other) match no preset.
		eq(MinimapConfig.RADAR_PRESET_CUSTOM, cfg.getRadarPreset(), "defaults are Custom");
		eq(MinimapConfig.RADAR_PRESET_CUSTOM, cfg.radarPreset, "stored preset defaults to Custom");

		// Players Only: only the Players category stays enabled.
		cfg.radarEnabled = false;
		cfg.applyRadarPreset(MinimapConfig.RADAR_PRESET_PLAYERS);
		check(cfg.radar[MinimapConfig.CAT_PLAYERS].enabled, "players preset keeps players");
		check(!cfg.radar[MinimapConfig.CAT_FRIENDLY].enabled, "players preset drops friendly");
		check(!cfg.radar[MinimapConfig.CAT_HOSTILE].enabled, "players preset drops hostile");
		check(!cfg.radar[MinimapConfig.CAT_TAMED].enabled, "players preset drops tamed");
		check(!cfg.radar[MinimapConfig.CAT_ITEMS].enabled, "players preset drops items");
		check(!cfg.radar[MinimapConfig.CAT_OTHER].enabled, "players preset drops other");
		check(cfg.radarEnabled, "applying a preset turns the radar on");
		eq(MinimapConfig.RADAR_PRESET_PLAYERS, cfg.radarPreset, "stored preset after apply");
		eq(MinimapConfig.RADAR_PRESET_PLAYERS, cfg.getRadarPreset(), "derived preset after apply");

		// Players + Hostile Mobs: harmful mobs (IMob) join, nothing else does.
		cfg.applyRadarPreset(MinimapConfig.RADAR_PRESET_PLAYERS_HOSTILE);
		check(cfg.radar[MinimapConfig.CAT_PLAYERS].enabled, "hostile preset keeps players");
		check(cfg.radar[MinimapConfig.CAT_HOSTILE].enabled, "hostile preset keeps hostile");
		check(!cfg.radar[MinimapConfig.CAT_FRIENDLY].enabled, "hostile preset drops friendly");
		check(!cfg.radar[MinimapConfig.CAT_TAMED].enabled, "hostile preset drops tamed");
		check(!cfg.radar[MinimapConfig.CAT_ITEMS].enabled, "hostile preset drops items");
		check(!cfg.radar[MinimapConfig.CAT_OTHER].enabled, "hostile preset drops other");
		eq(MinimapConfig.RADAR_PRESET_PLAYERS_HOSTILE, cfg.getRadarPreset(), "derived hostile preset");

		// All Entities: every category on, item frames included.
		cfg.radarItemFrames = false;
		cfg.applyRadarPreset(MinimapConfig.RADAR_PRESET_ALL);
		for (int c = 0; c < MinimapConfig.CAT_COUNT; ++c) {
			check(cfg.radar[c].enabled, "all preset enables category " + c);
		}
		check(cfg.radarItemFrames, "all preset includes item frames");
		eq(MinimapConfig.RADAR_PRESET_ALL, cfg.getRadarPreset(), "derived all preset");

		// Presets never touch colors, icons or names.
		cfg.radar[MinimapConfig.CAT_PLAYERS].color = 3;
		cfg.radar[MinimapConfig.CAT_PLAYERS].icons = 2;
		cfg.radar[MinimapConfig.CAT_PLAYERS].names = 2;
		cfg.applyRadarPreset(MinimapConfig.RADAR_PRESET_PLAYERS);
		eq(3, cfg.radar[MinimapConfig.CAT_PLAYERS].color, "preset keeps player color");
		eq(2, cfg.radar[MinimapConfig.CAT_PLAYERS].icons, "preset keeps player icons");
		eq(2, cfg.radar[MinimapConfig.CAT_PLAYERS].names, "preset keeps player names");

		// Custom only records the selection; categories stay as they were.
		cfg.applyRadarPreset(MinimapConfig.RADAR_PRESET_CUSTOM);
		eq(MinimapConfig.RADAR_PRESET_CUSTOM, cfg.radarPreset, "custom records selection");
		check(cfg.radar[MinimapConfig.CAT_PLAYERS].enabled && !cfg.radar[MinimapConfig.CAT_HOSTILE].enabled,
				"custom keeps current categories");

		// Manual toggles re-derive the preset (syncRadarPreset).
		cfg.radar[MinimapConfig.CAT_HOSTILE].enabled = true;
		cfg.syncRadarPreset();
		eq(MinimapConfig.RADAR_PRESET_PLAYERS_HOSTILE, cfg.radarPreset,
				"manual toggle matching a preset is detected");
		cfg.radar[MinimapConfig.CAT_ITEMS].enabled = true;
		cfg.syncRadarPreset();
		eq(MinimapConfig.RADAR_PRESET_CUSTOM, cfg.radarPreset, "manual toggle off-preset becomes Custom");

		// Out-of-range presets are ignored.
		cfg.applyRadarPreset(99);
		eq(MinimapConfig.RADAR_PRESET_CUSTOM, cfg.radarPreset, "out-of-range preset ignored");

		// The preset persists like every other option.
		cfg.applyRadarPreset(MinimapConfig.RADAR_PRESET_ALL);
		StringWriter sw = new StringWriter();
		PrintWriter pw = new PrintWriter(sw);
		cfg.writeOptions(pw);
		pw.flush();
		check(sw.toString().contains("xmRadarPreset:" + MinimapConfig.RADAR_PRESET_ALL),
				"preset serialized to options.txt");
		MinimapConfig loaded = new MinimapConfig();
		for (String line : sw.toString().split("\n")) {
			String[] kv = line.split(":", 2);
			if (kv.length == 2) {
				loaded.readOption(kv[0], kv[1]);
			}
		}
		eq(MinimapConfig.RADAR_PRESET_ALL, loaded.radarPreset, "preset round-trip");
		eq(MinimapConfig.RADAR_PRESET_ALL, loaded.getRadarPreset(), "loaded categories match preset");
	}

	private static void testMath() {
		eq(0, MinimapMath.worldTimeToMinutes(18000L), "midnight");
		eq(360, MinimapMath.worldTimeToMinutes(0L), "06:00");
		eq(720, MinimapMath.worldTimeToMinutes(6000L), "noon");
		check("12:00 PM".equals(MinimapMath.formatClock(720, true)), "12-hour noon");
		check("12:00 AM".equals(MinimapMath.formatClock(0, true)), "12-hour midnight");
		check("06:05".equals(MinimapMath.formatClock(365, false)), "24-hour clock");
		check(MinimapMath.wrapAngle180(190.0F) == -170.0F, "wrapAngle180");
		check(MinimapMath.wrapDegrees(-90.0F) == 270.0F, "wrapDegrees");
		eq(0xFF0080FF, MinimapMath.argbToAbgr(0xFFFF8000), "ABGR swap");
		eq(MinimapMath.chunkKey(-12, 7), MinimapMath.chunkKey(-12, 7), "chunkKey determinism");
		check(MinimapMath.chunkKey(-12, 7) != MinimapMath.chunkKey(7, -12), "chunkKey order");

		int slimeCount = 0;
		for (int x = 0; x < 16; ++x) {
			for (int z = 0; z < 16; ++z) {
				boolean s1 = MinimapMath.isSlimeChunk(12345L, false, x, z);
				boolean s2 = MinimapMath.isSlimeChunk(12345L, false, x, z);
				check(s1 == s2, "slime chunk predicate must be deterministic");
				if (s1) {
					++slimeCount;
				}
			}
		}
		check(slimeCount > 5 && slimeCount < 90, "expected ~10% slime chunks, got " + slimeCount);
	}

	private static void testLayoutPushbox() {
		MinimapConfig cfg = new MinimapConfig();
		cfg.minimapSize = 64;
		cfg.positionPreset = MinimapConfig.POS_TOP_RIGHT;
		cfg.bossHealthPushBox = 1;
		MinimapLayout.Rect[] obstacles = new MinimapLayout.Rect[1];
		obstacles[0] = new MinimapLayout.Rect();
		obstacles[0].set(150, 0, 320, 40); // boss bar across the top-right
		MinimapLayout.Result out = new MinimapLayout.Result();
		MinimapLayout.solve(cfg, 320, 240, false, 0, obstacles, 1, out);
		eq(64, out.size, "explicit size");
		check(!MinimapLayout.intersects(out.x, out.y, out.x + out.size, out.y + out.size, obstacles[0]),
				"minimap must be pushed below boss bar");

		MinimapLayout.solve(cfg, 320, 240, false, 0, obstacles, 0, out);
		eq(320 - 64 - 4, out.x, "top-right default X");
		eq(4, out.y, "top-right default Y");

		cfg.centerEnlarged = true;
		MinimapLayout.solve(cfg, 320, 240, true, 0, obstacles, 1, out);
		check(out.x == (320 - out.size) / 2, "centered enlarged X");
		check(MinimapLayout.intersects(out.x, out.y, out.x + out.size, out.y + out.size, obstacles[0])
				|| out.y >= 2, "centered enlarged ignores boss bar");
	}

	private static void testFairPlay() {
		MinimapConfig cfg = new MinimapConfig();
		FairPlayState fp = new FairPlayState();

		String visible = fp.processFormattedChat("Hello" + FairPlayState.CODE_FAIR + " world");
		check("Hello world".equals(visible), "fair-play code must be stripped from chat");
		check(fp.serverNoRadar && fp.serverNoCaveMaps, "fair-play must disable radar & caves");
		check(!fp.isCaveMapsBlocked(cfg, -1), "Nether caves allowed unless mmnetherisfair");
		check(fp.isCaveMapsBlocked(cfg, 0), "Overworld caves blocked under fair-play");
		check(fp.isRadarBlocked(cfg), "radar blocked under fair-play");

		check(fp.processFormattedChat(FairPlayState.CODE_NETHER_FAIR) == null, "code-only message suppressed");
		check(fp.isCaveMapsBlocked(cfg, -1), "Nether caves blocked after mmnetherisfair");

		// Left-to-right ordering: FAIR then RESET clears; RESET then FAIR applies.
		fp.processFormattedChat(FairPlayState.CODE_RESET + FairPlayState.CODE_FAIR);
		check(fp.serverNoRadar, "reset-then-fair must apply fair-play");
		fp.processFormattedChat(FairPlayState.CODE_FAIR + FairPlayState.CODE_RESET);
		check(!fp.serverNoRadar && !fp.serverNoCaveMaps && !fp.serverNoNetherCaveMaps, "fair-then-reset clears");

		fp.processFormattedChat(FairPlayState.CODE_NO_MINIMAP);
		check(fp.isMinimapBlocked(), "no-minimap blocks HUD");
		fp.reset();

		cfg.safeMode = true;
		check(fp.isRadarBlocked(cfg) && fp.isCaveMapsBlocked(cfg, 0) && !fp.isCaveMapsBlocked(cfg, -1),
				"safe mode matches fair-play self-restriction");
	}

	private static void testWorldIdentity() {
		for (int dim : new int[] { -1, 0, 1, 7 }) {
			String tok = WorldIdentity.toInternalWaypointDimension(dim);
			eq(dim, WorldIdentity.fromInternalWaypointDimension(tok), "dimension token round-trip " + tok);
		}
		eq(-1, WorldIdentity.fromInternalWaypointDimension("Internal-the_nether-waypoints"), "nether token");
		eq(0, WorldIdentity.fromInternalWaypointDimension("bogus"), "unknown token defaults to overworld");
		check(WorldIdentity.coordinateScale(0, -1) == 0.125D, "overworld -> nether 1:8");
		check(WorldIdentity.coordinateScale(-1, 0) == 8.0D, "nether -> overworld 8:1");
		check("a_b_c_ue9".equals(WorldIdentity.sanitizeKey("a b:c/é")), "sanitizeKey");

		WorldIdentity wi = new WorldIdentity();
		Minecraft mc = new Minecraft();
		mc.serverData = new ServerData("Test", "play.Example.com:25565");
		wi.onJoinWorld(mc, 0);
		check("mp_play.example.com_25565".equals(wi.worldKey), "multiplayer worldKey lowercased");
		check(wi.awaitingInitialSpawn, "initial join awaits spawn teleport");
		wi.onServerTeleport(100.9, 64.0, -200.1);
		String firstSub = wi.getEffectiveSubWorldId();
		wi.onServerTeleport(100.2, 64.0, -200.2);
		// Quantized to 16x32x16: same chunk column keeps the same sub-world.
		wi.awaitingInitialSpawn = true;
		wi.onServerTeleport(100.2, 64.0, -200.2);
		check(firstSub.equals(wi.getEffectiveSubWorldId()), "spawn jitter within same region must not split");
		wi.awaitingInitialSpawn = true;
		wi.onServerTeleport(9000.0, 64.0, 9000.0);
		check(!firstSub.equals(wi.getEffectiveSubWorldId()), "distant spawn must split sub-world");

		// Dimension change in the same world must NOT re-arm initial-spawn splitting.
		wi.onJoinWorld(mc, -1);
		check(!wi.awaitingInitialSpawn, "portal respawn must not split sub-world");
	}

	private static void testShareCodec() {
		Waypoint wp = new Waypoint("Base: North", "BN", 123, -1, -456, 5);
		String encoded = WaypointShareCodec.encode(wp, -1);
		check(encoded != null && encoded.startsWith("xaero-waypoint:"), "encode prefix");
		check(encoded.contains(":-456:") && encoded.contains(":~:"), "unknown Y must encode as ~");
		WaypointShareCodec.SharedWaypoint dec = WaypointShareCodec.decode(encoded);
		check(dec != null, "decode round-trip");
		eq(-1, dec.dimensionId, "shared dimension");
		eq(123, dec.waypoint.x, "shared x");
		eq(-1, dec.waypoint.y, "shared unknown y");
		eq(-456, dec.waypoint.z, "shared z");
		eq(5, dec.waypoint.color, "shared color");
		check("Base-_North".equals(dec.waypoint.name), "colon sanitized");

		StringBuilder longName = new StringBuilder();
		for (int i = 0; i < 120; ++i) {
			longName.append('x');
		}
		Waypoint longWp = new Waypoint(longName.toString(), "L", -29999999, 4096, 29999999, 15);
		String longEnc = WaypointShareCodec.encode(longWp, 0);
		check(longEnc != null && longEnc.length() <= 100, "1.8 chat cap must be <=100 chars");
		check(WaypointShareCodec.wouldTruncate(longWp, 0), "wouldTruncate must report truncation");

		check(WaypointShareCodec.decode("xaero-waypoint:Bad:B:99999999:64:0:0:false:0:Internal-overworld-waypoints") == null,
				"out-of-world coordinates rejected");
		check(WaypointShareCodec.decode("xaero-waypoint:Bad:B:0:64:0:99:false:0:Internal-overworld-waypoints") == null,
				"out-of-palette color rejected");
		WaypointShareCodec.SharedWaypoint fromChat = WaypointShareCodec.decodeFromChat("<Steve> look " + encoded + " here");
		check(fromChat != null && fromChat.waypoint.x == 123, "decodeFromChat");
		check("Steve".equals(WaypointShareCodec.extractSender("<Steve> look " + encoded, null)), "extractSender");
	}

	private static void testWaypointStore() {
		MinimapConfig cfg = new MinimapConfig();
		WaypointStore store = new WaypointStore("mp_test");
		WaypointStore.Scope nether = new WaypointStore.Scope(-1, "0", false);

		Waypoint home = new Waypoint("Home\tPortal", "H", 10, 70, 20, 3);
		home.dimensionId = -1;
		check(store.addWaypoint(nether, WaypointStore.DEFAULT_SET_KEY, home, true), "addWaypoint");
		check(!store.addWaypoint(nether, WaypointStore.DEFAULT_SET_KEY, home.copy(), true), "dedupe must reject duplicate");

		Waypoint temp = new Waypoint("Temp", "T", 1, 64, 1, 0);
		temp.temporary = true;
		temp.dimensionId = -1;
		check(store.addWaypoint(nether, WaypointStore.DEFAULT_SET_KEY, temp, false), "add temporary");

		Waypoint firstDeath = store.addDeathpoint(nether, "Death", "Old Death", 5, 60, 5, true, false);
		check(firstDeath != null && firstDeath.type == Waypoint.TYPE_DEATH, "first deathpoint");
		store.addDeathpoint(nether, "Death", "Old Death", 6, 60, 6, true, false);
		check(firstDeath.type == Waypoint.TYPE_OLD_DEATH, "keepOldDeathpoints must retire previous deathpoint");

		// Cross-dimensional 1:8 scaling viewed from the Overworld.
		WaypointStore.Scope overworld = new WaypointStore.Scope(0, "0", false);
		List<WaypointStore.WaypointEntry> view = store.resolveForView(overworld, cfg, 80.0D, 70.0D, 160.0D, 0.0F);
		boolean sawScaled = false;
		for (WaypointStore.WaypointEntry e : view) {
			if ("Home\tPortal".equals(e.wp.name)) {
				check(e.crossDim, "nether waypoint in overworld must be crossDim");
				check(Math.abs(e.effX - 84.5D) < 0.01D && Math.abs(e.effZ - 164.5D) < 0.01D, "1:8 coordinate scaling");
				sawScaled = true;
			}
		}
		check(sawScaled, "cross-dimensional waypoint must appear in Overworld view");

		String tsv = store.serialize();
		check(tsv.startsWith("@xaerominimap-waypoints-v2\n"), "TSV header");
		check(!tsv.contains("\tTemp\t"), "temporary waypoints must not be persisted");

		WaypointStore loaded = new WaypointStore("mp_test");
		loaded.deserialize(tsv);
		eq(3, loaded.countWaypoints(), "persisted waypoint count (home + 2 deaths)");
		check("Home\tPortal".equals(
				loaded.getCurrentSet(nether).waypoints.get(0).name), "tab field encoding round-trip");

		// Set cap per sub-world.
		for (int i = 0; i < WaypointStore.MAX_SETS_PER_SUBWORLD + 4; ++i) {
			store.createSet(overworld, "Set" + i);
		}
		check(store.getSets(overworld, false).size() <= WaypointStore.MAX_SETS_PER_SUBWORLD,
				"sets per sub-world capped at " + WaypointStore.MAX_SETS_PER_SUBWORLD);

		store.clearTemporary();
		check(!store.serialize().contains("Temp"), "clearTemporary removes temporaries");
	}
}
