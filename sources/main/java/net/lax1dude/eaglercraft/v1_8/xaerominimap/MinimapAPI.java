package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.internal.vfs2.VFile2;
import net.lax1dude.eaglercraft.v1_8.log4j.LogManager;
import net.lax1dude.eaglercraft.v1_8.log4j.Logger;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.gui.GuiMinimapEditWaypoint;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.gui.GuiMinimapPosition;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.gui.GuiMinimapScreen;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.gui.GuiMinimapSettings;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.gui.GuiMinimapWaypoints;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiOverlayDebug;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S02PacketChat;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.BiomeGenBase;

/**
 * Public hook facade for the built-in Xaero's Minimap (1.8.8) port, modeled on
 * {@link net.lax1dude.eaglercraft.v1_8.distanthorizons.DistantHorizonsAPI}.
 *
 * <p>
 * Everything is 100% client-side: terrain and light are sampled from the
 * client's loaded chunks, world identity uses singleplayer save metadata or the
 * multiplayer server address + spawn teleport sub-world detection, and server
 * fair-play restrictions are honored from chat system codes.
 *
 * <p>
 * This is a native reimplementation compatible with Xaero's option names,
 * controls and {@code xaero-waypoint:} chat format; it bundles no upstream mod
 * binaries or code and is not affiliated with Xaero.
 */
public final class MinimapAPI {

	private static final Logger logger = LogManager.getLogger("XaeroMinimap");

	public static MinimapConfig config;
	public static BlockColorTable colorTable;
	public static ChunkColumnSampler sampler;
	public static MinimapTileCache tileCache;
	public static EntityRadar radar;
	public static MinimapRenderer renderer;
	public static WaypointWorldRenderer worldRenderer;
	public static final FairPlayState fairPlay = new FairPlayState();
	public static final WorldIdentity identity = new WorldIdentity();
	public static WaypointStore waypoints = new WaypointStore("none");

	private static Minecraft client;
	private static boolean initialized = false;

	// Cave-mode debounce state
	private static boolean autoCaveActive = false;
	private static boolean autoCaveCandidate = false;
	private static long autoCaveCandidateSinceMs = 0L;
	private static boolean caveModeActive = false;
	private static long nextAutoCaveCheckMs = 0L;

	// Deathpoint tracking
	private static float prevHealth = 20.0F;
	private static boolean deathRecordedForCurrentLife = false;

	// Pending shared waypoints from chat ([Add] click tokens), bounded LRU.
	private static final int MAX_PENDING_SHARES = 32;
	private static final LinkedHashMap<String, WaypointShareCodec.SharedWaypoint> pendingShares = new LinkedHashMap<String, WaypointShareCodec.SharedWaypoint>(
			16, 0.75F, true) {

		private static final long serialVersionUID = 1L;
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, WaypointShareCodec.SharedWaypoint> eldest) {
			return size() > MAX_PENDING_SHARES;
		}
	};
	private static int nextShareToken = 1;

	// Reusable obstacle rectangles for HUD pushbox placement
	private static final MinimapLayout.Rect[] obstacles = new MinimapLayout.Rect[MinimapLayout.MAX_OBSTACLES];
	private static final MinimapLayout.Result layoutResult = new MinimapLayout.Result();
	private static List<WaypointStore.WaypointEntry> visibleWaypointsCache = null;
	private static long visibleWaypointsCacheTick = -1L;
	private static long tickCounter = 0L;
	private static boolean playerListHeldCached = false;
	private static long lastInfoBuildMs = 0L;
	private static int cachedInfoLineCount = 0;

	static {
		for (int i = 0; i < obstacles.length; ++i) {
			obstacles[i] = new MinimapLayout.Rect();
		}
	}

	private MinimapAPI() {
	}

	/** Called during {@code Minecraft.startGame} after renderers are constructed. */
	public static void init(final Minecraft mc) {
		client = mc;
		config = mc.gameSettings.minimapConfig;
		colorTable = new BlockColorTable(config);
		sampler = new ChunkColumnSampler(colorTable, config);
		tileCache = new MinimapTileCache(sampler, config);
		radar = new EntityRadar();
		renderer = new MinimapRenderer(mc, config);
		worldRenderer = new WaypointWorldRenderer(mc, config);
		tileCache.setColorGeneration(colorTable.getGeneration());
		initialized = true;
	}

	public static boolean isInitialized() {
		return initialized;
	}

	/** Drops cached sprite colors after resource pack reload / F3+T. */
	public static void onResourcesReloaded() {
		if (!initialized) {
			return;
		}
		colorTable.invalidate();
		tileCache.setColorGeneration(colorTable.getGeneration());
	}

	public static void onLaunchIntegratedServer(String folderName, String worldName) {
		identity.onLaunchIntegratedServer(folderName, worldName);
	}

	/**
	 * Called from {@code Minecraft.loadWorld} on disconnect ({@code disconnecting =
	 * true}) or on join / dimension change ({@code false}).
	 */
	public static void resetWorld(boolean disconnecting) {
		if (!initialized) {
			return;
		}
		if (disconnecting && waypoints != null) {
			waypoints.clearTemporary();
		}
		saveWaypointsNow();
		tileCache.endSession(true);
		if (disconnecting) {
			identity.onDisconnect();
			fairPlay.reset();
			pendingShares.clear();
			waypoints = new WaypointStore("none");
			config.manualCaveActive = false;
			config.enlargedToggledOn = false;
			prevHealth = 20.0F;
		}
		autoCaveActive = false;
		autoCaveCandidate = false;
		caveModeActive = false;
		deathRecordedForCurrentLife = false;
		visibleWaypointsCache = null;
		visibleWaypointsCacheTick = -1L;
	}

	/** Called from {@code NetHandlerPlayClient.handleJoinGame} and dimension changes. */
	public static void onJoinWorld(Minecraft mc, int dimensionId) {
		if (!initialized) {
			return;
		}
		saveWaypointsNow();
		tileCache.endSession(true);
		identity.onJoinWorld(mc, dimensionId);
		loadWaypointsForIdentity();
		autoCaveActive = false;
		autoCaveCandidate = false;
		deathRecordedForCurrentLife = false;
		visibleWaypointsCacheTick = -1L;
	}

	public static void onServerTeleport(double x, double y, double z) {
		String before = identity.getEffectiveSubWorldId();
		identity.onServerTeleport(x, y, z);
		if (!before.equals(identity.getEffectiveSubWorldId())) {
			visibleWaypointsCacheTick = -1L;
		}
	}

	public static void onChunkUnloaded(int cx, int cz) {
		if (initialized) {
			tileCache.onChunkUnloaded(cx, cz);
		}
	}

	public static void onBlockChanged(int bx, int bz) {
		if (initialized) {
			tileCache.onBlockChanged(bx, bz);
		}
	}

	public static void onBlockRangeChanged(int x1, int z1, int x2, int z2) {
		if (initialized) {
			tileCache.onBlockRangeChanged(x1, z1, x2, z2);
		}
	}

	/** Effective sub-world scope for the active dimension right now. */
	public static WaypointStore.Scope currentScope(boolean global) {
		WaypointStore.DimensionData d = waypoints.getDimension(identity.dimensionId, true);
		identity.selectedSubWorldId = d.selectedSubWorld;
		String sub = waypoints.resolveSubWorld(d, identity.autoSubWorldId);
		return new WaypointStore.Scope(identity.dimensionId, sub, global);
	}

	private static void loadWaypointsForIdentity() {
		waypoints = new WaypointStore(identity.worldKey);
		if ("none".equals(identity.worldKey)) {
			return;
		}
		try {
			VFile2 file = waypointFile(identity.worldKey);
			if (file.exists()) {
				String data = file.getAllChars();
				if (data != null) {
					waypoints.deserialize(data);
				}
			}
		} catch (RuntimeException ex) {
			logger.warn("Failed to load minimap waypoints for " + identity.worldKey);
		}
		WaypointStore.DimensionData d = waypoints.getDimension(identity.dimensionId, true);
		identity.selectedSubWorldId = d.selectedSubWorld;
		syncSubWorldNamesToIdentity();
	}

	private static void syncSubWorldNamesToIdentity() {
		identity.customSubWorlds.clear();
		WaypointStore.DimensionData d = waypoints.getDimension(identity.dimensionId, false);
		if (d != null) {
			identity.customSubWorlds.putAll(d.customSubWorldNames);
		}
	}

	private static VFile2 waypointFile(String worldKey) {
		return new VFile2("minimap", "waypoints", WorldIdentity.sanitizeKey(worldKey) + ".txt");
	}

	public static void markWaypointsDirty() {
		if (waypoints != null) {
			WaypointStore.DimensionData d = waypoints.getDimension(identity.dimensionId, true);
			d.selectedSubWorld = identity.selectedSubWorldId;
			d.customSubWorldNames.clear();
			d.customSubWorldNames.putAll(identity.customSubWorlds);
			waypoints.markDirty();
			visibleWaypointsCacheTick = -1L;
		}
	}

	public static void saveWaypointsNow() {
		if (waypoints == null || !waypoints.dirty || "none".equals(waypoints.worldKey)) {
			return;
		}
		try {
			waypointFile(waypoints.worldKey).setAllChars(waypoints.serialize());
			waypoints.dirty = false;
		} catch (RuntimeException ex) {
			logger.warn("Failed to save minimap waypoints");
		}
	}

	public static void deleteWaypointDataForWorld(String worldKey) {
		if (worldKey != null && !"none".equals(worldKey)) {
			waypointFile(worldKey).delete();
			if (worldKey.equals(identity.worldKey)) {
				waypoints = new WaypointStore(worldKey);
				identity.selectedSubWorldId = "";
				identity.customSubWorlds.clear();
				visibleWaypointsCacheTick = -1L;
			}
		}
	}

	public static void deleteWaypointDataForSubWorld(WaypointStore.Scope scope) {
		if (scope.global) {
			waypoints.globalSets.clear();
			waypoints.globalSets.put(WaypointStore.DEFAULT_SET_KEY,
					new WaypointStore.WaypointSet(WaypointStore.DEFAULT_SET_KEY, WaypointStore.DEFAULT_SET_KEY));
		} else {
			WaypointStore.DimensionData d = waypoints.getDimension(scope.dim, false);
			if (d != null) {
				d.subWorlds.remove(scope.subWorldId);
				d.customSubWorldNames.remove(scope.subWorldId);
				identity.customSubWorlds.remove(scope.subWorldId);
				if (scope.subWorldId.equals(d.selectedSubWorld)) {
					d.selectedSubWorld = "";
					identity.selectedSubWorldId = "";
				}
			}
		}
		markWaypointsDirty();
		saveWaypointsNow();
	}

	/** Clears both in-memory tiles and persisted map region files for the current world. */
	public static void clearMapCache(Minecraft mc) {
		if (tileCache != null) {
			tileCache.endSession(false);
			tileCache.deletePersistedRegionsForCurrentWorld();
			tileCache.clearMemory();
		}
		printAction(mc, I18n.format("minimap.gui.mapCacheCleared"));
	}

	// ------------------------------------------------------------------
	// Client tick & keybinds
	// ------------------------------------------------------------------

	public static void tick(Minecraft mc) {
		if (!initialized || mc.theWorld == null || mc.thePlayer == null) {
			drainMinimapKeys(mc);
			return;
		}
		++tickCounter;
		EntityPlayerSP player = mc.thePlayer;

		// Sync dimension if a server changed it without a full reload.
		if (player.dimension != identity.dimensionId) {
			onJoinWorld(mc, player.dimension);
		}

		// Health-based death detection (backstops the GuiGameOver hook).
		float hp = player.getHealth();
		if (hp <= 0.0F && prevHealth > 0.0F) {
			recordDeathpoint(mc);
		} else if (hp > 0.0F) {
			deathRecordedForCurrentLife = false;
		}
		prevHealth = hp;

		// Cave-mode state machine with debounce.
		updateCaveMode(mc);

		boolean enlargedPreview = isEnlarged(mc);
		int radius = renderer.requiredChunkRadius(enlargedPreview, caveModeActive);
		long budget = config.getUpdateBudgetNanos();
		if (mc.currentScreen != null) {
			// Keep menus responsive while still updating live previews.
			budget >>= 1;
		}
		if (config.minimapEnabled && !fairPlay.isMinimapBlocked()) {
			tileCache.tick(mc.theWorld, identity, player.posX, getCaveReferenceY(player), player.posZ,
					caveModeActive, radius, budget);
		}

		if ((tickCounter & 7L) == 0L) {
			boolean removed = false;
			if (config.deleteReachedDeathpoints) {
				removed = waypoints.removeReachedDeathpoints(currentScope(false), player.posX, player.posY,
						player.posZ) > 0;
			}
			// Destination waypoints disappear once reached (same 4-block / 5s grace rule).
			long nowMs = System.currentTimeMillis();
			List<WaypointStore.WaypointEntry> near = getVisibleWaypoints(mc, player.posX, player.posY, player.posZ,
					player.rotationYaw);
			for (int i = 0; i < near.size(); ++i) {
				WaypointStore.WaypointEntry e = near.get(i);
				if (e.wp.destination && e.wp.isActive() && !e.crossDim && e.distSq <= 16.0D
						&& nowMs - e.wp.createdMs > 5000L) {
					removed |= waypoints.removeAnywhere(e.wp);
				}
			}
			if (removed) {
				visibleWaypointsCacheTick = -1L;
			}
		}

		if ((tickCounter & 3L) == 0L) {
			List<WaypointStore.WaypointEntry> wps = getVisibleWaypoints(mc, player.posX, player.posY, player.posZ,
					player.rotationYaw);
			worldRenderer.updateLookTarget(wps, player.posX, player.posY, player.posZ, player.rotationYaw,
					player.rotationPitch);
		}

		playerListHeldCached = mc.gameSettings.keyBindPlayerList.isKeyDown();

		if (waypoints.dirty && System.currentTimeMillis() - waypoints.dirtySinceMs > 2000L) {
			saveWaypointsNow();
		}

		if (mc.currentScreen == null) {
			handleKeys(mc);
		} else {
			drainMinimapKeys(mc);
		}
	}

	public static boolean isCaveModeActive() {
		return caveModeActive;
	}

	/** Y level from which manual cave mode starts mapping (or player Y when automatic). */
	public static double getCaveReferenceY(EntityPlayerSP player) {
		if (caveModeActive && config.manualCaveActive && config.manualCaveStartY > 0) {
			return config.manualCaveStartY;
		}
		return player.posY;
	}

	private static void updateCaveMode(Minecraft mc) {
		boolean allowed = config.caveMaps && !fairPlay.isCaveMapsBlocked(config, identity.dimensionId);
		if (!allowed) {
			autoCaveActive = false;
			autoCaveCandidate = false;
			caveModeActive = false;
			return;
		}
		if (config.manualCaveActive) {
			autoCaveActive = false;
			autoCaveCandidate = false;
			caveModeActive = true;
			return;
		}
		long now = System.currentTimeMillis();
		if (now >= nextAutoCaveCheckMs) {
			nextAutoCaveCheckMs = now + 150L;
			boolean cand = ChunkColumnSampler.shouldUseAutoCaveMode(mc.theWorld, config, mc.thePlayer.posX,
					mc.thePlayer.posY, mc.thePlayer.posZ);
			if (cand != autoCaveCandidate) {
				autoCaveCandidate = cand;
				autoCaveCandidateSinceMs = now;
			} else if (cand != autoCaveActive && now - autoCaveCandidateSinceMs >= config.caveToggleTimerMs) {
				autoCaveActive = cand;
			}
		}
		caveModeActive = autoCaveActive;
	}

	public static boolean isEnlarged(Minecraft mc) {
		if (mc.currentScreen != null && !(mc.currentScreen instanceof GuiMinimapPosition)) {
			return false;
		}
		if (config.enlargedToggle) {
			return config.enlargedToggledOn;
		}
		return mc.currentScreen == null && mc.gameSettings.keyBindXmEnlarge.isKeyDown();
	}

	private static void drainMinimapKeys(Minecraft mc) {
		GameSettings gs = mc.gameSettings;
		if (gs == null) {
			return;
		}
		KeyBinding[] keys = minimapKeys(gs);
		for (int i = 0; i < keys.length; ++i) {
			while (keys[i].isPressed()) {
				// discard presses typed into GUI screens
			}
		}
	}

	private static KeyBinding[] keyCache = null;

	private static KeyBinding[] minimapKeys(GameSettings gs) {
		if (keyCache == null || keyCache[0] != gs.keyBindXmSettings) {
			keyCache = new KeyBinding[] { gs.keyBindXmSettings, gs.keyBindXmEnlarge, gs.keyBindXmNewWaypoint,
					gs.keyBindXmWaypoints, gs.keyBindXmZoomIn, gs.keyBindXmZoomOut, gs.keyBindXmQuickWaypoint,
					gs.keyBindXmToggleMap, gs.keyBindXmToggleRadar, gs.keyBindXmToggleWorldWaypoints,
					gs.keyBindXmToggleMapWaypoints, gs.keyBindXmToggleSlime, gs.keyBindXmToggleGrid,
					gs.keyBindXmToggleLightOverlay, gs.keyBindXmSwitchSet, gs.keyBindXmToggleManualCave,
					gs.keyBindXmEditMode, gs.keyBindXmSubWorld };
		}
		return keyCache;
	}

	private static void handleKeys(Minecraft mc) {
		GameSettings gs = mc.gameSettings;
		while (gs.keyBindXmSettings.isPressed()) {
			mc.displayGuiScreen(new GuiMinimapSettings(null, MinimapConfig.GROUP_MAIN));
		}
		while (gs.keyBindXmEnlarge.isPressed()) {
			if (config.enlargedToggle) {
				config.enlargedToggledOn = !config.enlargedToggledOn;
			}
		}
		while (gs.keyBindXmWaypoints.isPressed()) {
			mc.displayGuiScreen(new GuiMinimapWaypoints(null));
		}
		while (gs.keyBindXmNewWaypoint.isPressed()) {
			mc.displayGuiScreen(new GuiMinimapEditWaypoint(null, null, false));
		}
		while (gs.keyBindXmQuickWaypoint.isPressed()) {
			addQuickWaypoint(mc, true);
		}
		while (gs.keyBindXmZoomIn.isPressed()) {
			config.zoom = Math.min(4, config.zoom + 1);
			gs.saveOptions();
			printAction(mc, I18n.format("gui.xaero_zoom") + ": " + config.getZoomMultiplier() + "x");
		}
		while (gs.keyBindXmZoomOut.isPressed()) {
			config.zoom = Math.max(0, config.zoom - 1);
			gs.saveOptions();
			printAction(mc, I18n.format("gui.xaero_zoom") + ": " + config.getZoomMultiplier() + "x");
		}
		while (gs.keyBindXmToggleMap.isPressed()) {
			config.minimapEnabled = !config.minimapEnabled;
			gs.saveOptions();
			notifyToggle(mc, "gui.xaero_minimap", config.minimapEnabled);
		}
		while (gs.keyBindXmToggleRadar.isPressed()) {
			config.radarEnabled = !config.radarEnabled;
			gs.saveOptions();
			notifyToggle(mc, "gui.xaero_entity_radar", config.radarEnabled && !fairPlay.isRadarBlocked(config));
		}
		while (gs.keyBindXmToggleWorldWaypoints.isPressed()) {
			config.ingameWaypoints = !config.ingameWaypoints;
			gs.saveOptions();
			notifyToggle(mc, "gui.xaero_ingame_waypoints", config.ingameWaypoints);
		}
		while (gs.keyBindXmToggleMapWaypoints.isPressed()) {
			config.displayWaypoints = !config.displayWaypoints;
			gs.saveOptions();
			notifyToggle(mc, "gui.xaero_display_waypoints", config.displayWaypoints);
		}
		while (gs.keyBindXmToggleSlime.isPressed()) {
			config.slimeChunks = !config.slimeChunks;
			gs.saveOptions();
			notifyToggle(mc, "gui.xaero_slime_chunks", config.slimeChunks);
		}
		while (gs.keyBindXmToggleGrid.isPressed()) {
			config.chunkGrid = !config.chunkGrid;
			gs.saveOptions();
			notifyToggle(mc, "gui.xaero_chunkgrid", config.chunkGrid);
		}
		while (gs.keyBindXmToggleLightOverlay.isPressed()) {
			config.lightOverlay = !config.lightOverlay;
			gs.saveOptions();
			notifyToggle(mc, "gui.xaero_light_overlay", config.lightOverlay);
		}
		while (gs.keyBindXmSwitchSet.isPressed()) {
			WaypointStore.Scope scope = currentScope(false);
			String key = waypoints.cycleSet(scope, GuiScreen.isShiftKeyDown() ? -1 : 1);
			WaypointStore.WaypointSet s = waypoints.getSet(scope, key, false);
			printAction(mc, I18n.format("gui.xaero_dropdown_waypoint_set") + ": " + setDisplayName(s));
			visibleWaypointsCacheTick = -1L;
		}
		while (gs.keyBindXmToggleManualCave.isPressed()) {
			config.manualCaveActive = !config.manualCaveActive;
			printAction(mc, I18n.format(config.manualCaveActive ? "minimap.gui.manualCaveOn" : "minimap.gui.manualCaveOff"));
		}
		while (gs.keyBindXmEditMode.isPressed()) {
			mc.displayGuiScreen(new GuiMinimapPosition(null));
		}
		while (gs.keyBindXmSubWorld.isPressed()) {
			cycleSubWorld(mc, GuiScreen.isShiftKeyDown() ? -1 : 1);
		}
	}

	public static String setDisplayName(WaypointStore.WaypointSet s) {
		if (s == null) {
			return "";
		}
		return WaypointStore.DEFAULT_SET_KEY.equals(s.key) ? I18n.format("gui.xaero_default") : s.name;
	}

	public static void cycleSubWorld(Minecraft mc, int dir) {
		WaypointStore.DimensionData d = waypoints.getDimension(identity.dimensionId, true);
		// Build ordered list: [auto] + known sub-worlds.
		java.util.ArrayList<String> options = new java.util.ArrayList<>();
		options.add("");
		for (String id : d.subWorlds.keySet()) {
			if (!options.contains(id)) {
				options.add(id);
			}
		}
		if (!options.contains(identity.autoSubWorldId)) {
			options.add(identity.autoSubWorldId);
		}
		for (String id : identity.customSubWorlds.keySet()) {
			if (!options.contains(id)) {
				options.add(id);
			}
		}
		int idx = options.indexOf(identity.selectedSubWorldId == null ? "" : identity.selectedSubWorldId);
		if (idx < 0) {
			idx = 0;
		}
		int next = ((idx + dir) % options.size() + options.size()) % options.size();
		identity.selectedSubWorldId = options.get(next);
		markWaypointsDirty();
		String disp = identity.selectedSubWorldId.isEmpty() ? "auto" : identity.getEffectiveSubWorldDisplay();
		printAction(mc, I18n.format("gui.xaero_subworld_dimension") + ": " + disp);
	}

	public static void addQuickWaypoint(Minecraft mc, boolean temporaryIfSneak) {
		if (mc.thePlayer == null) {
			return;
		}
		EntityPlayerSP p = mc.thePlayer;
		int x = MathHelper.floor_double(p.posX);
		int y = MathHelper.floor_double(p.posY);
		int z = MathHelper.floor_double(p.posZ);
		WaypointStore.Scope scope = currentScope(false);
		Waypoint wp = new Waypoint(I18n.format("gui.xaero_new_waypoint") + " " + (waypoints.countWaypoints() + 1), "W",
				x, y, z, nextAutoColor(scope));
		if (temporaryIfSneak && p.isSneaking()) {
			wp.temporary = true;
		}
		if (waypoints.addWaypoint(scope, waypoints.getCurrentSetKey(scope), wp, true)) {
			visibleWaypointsCacheTick = -1L;
			printAction(mc, I18n.format("minimap.gui.waypointAdded") + ": " + wp.name + " (" + x + ", " + y + ", " + z + ")");
		}
	}

	public static int nextAutoColor(WaypointStore.Scope scope) {
		WaypointStore.WaypointSet s = waypoints.getCurrentSet(scope);
		// Spread default colors across a pleasant readable palette.
		int[] palette = new int[] { 11, 14, 10, 12, 6, 15, 9, 5 };
		return palette[s.waypoints.size() % palette.length];
	}

	public static void recordDeathpoint(Minecraft mc) {
		if (!initialized || deathRecordedForCurrentLife || mc.thePlayer == null || !config.deathpoints) {
			return;
		}
		deathRecordedForCurrentLife = true;
		EntityPlayerSP p = mc.thePlayer;
		if (config.switchToAutoOnDeath) {
			identity.selectedSubWorldId = "";
			markWaypointsDirty();
		}
		WaypointStore.Scope scope = currentScope(false);
		waypoints.addDeathpoint(scope, I18n.format("gui.xaero_deathpoint"), I18n.format("gui.xaero_deathpoint_old"),
				MathHelper.floor_double(p.posX), Math.max(1, MathHelper.floor_double(p.posY)),
				MathHelper.floor_double(p.posZ), config.keepOldDeathpoints, false);
		visibleWaypointsCacheTick = -1L;
		saveWaypointsNow();
	}

	public static void notifyToggle(Minecraft mc, String labelKey, boolean state) {
		printAction(mc, I18n.format(labelKey) + ": "
				+ I18n.format(state ? "gui.xaero_toggle_enabled" : "gui.xaero_toggle_disabled"));
	}

	public static void printAction(Minecraft mc, String msg) {
		if (mc.ingameGUI != null) {
			mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(
					EnumChatFormatting.GRAY + "[Minimap] " + EnumChatFormatting.RESET + msg));
		}
	}

	// ------------------------------------------------------------------
	// Waypoint view & teleport
	// ------------------------------------------------------------------

	public static List<WaypointStore.WaypointEntry> getVisibleWaypoints(Minecraft mc, double px, double py, double pz,
			float yaw) {
		if (visibleWaypointsCache != null && visibleWaypointsCacheTick == tickCounter) {
			return visibleWaypointsCache;
		}
		visibleWaypointsCache = waypoints.resolveForView(currentScope(false), config, px, py, pz, yaw);
		visibleWaypointsCacheTick = tickCounter;
		return visibleWaypointsCache;
	}

	public static void invalidateWaypointView() {
		visibleWaypointsCacheTick = -1L;
	}

	/** Last solved HUD placement (screen-scaled pixels), used by Edit Mode and hover hints. */
	public static MinimapLayout.Result getLayoutResult() {
		return layoutResult;
	}

	/**
	 * Builds the outgoing teleport chat command for a waypoint, honoring partial
	 * Y teleportation and cross-dimensional settings. Returns {@code null} if the
	 * teleport is not allowed.
	 */
	public static String buildTeleportCommand(Minecraft mc, WaypointStore.WaypointEntry e) {
		if (mc.thePlayer == null) {
			return null;
		}
		if (e.crossDim && !config.crossDimensionalTp) {
			return null;
		}
		int tx = e.wp.x;
		int ty = e.wp.y;
		int tz = e.wp.z;
		if (e.crossDim && config.crossDimensionalTp) {
			// Convert displayed coordinates back to the waypoint's own dimension.
			double inv = WorldIdentity.coordinateScale(identity.dimensionId, e.sourceDim);
			tx = (int) Math.floor(e.effX * inv);
			tz = (int) Math.floor(e.effZ * inv);
		}
		String tmpl = config.defaultTeleportCommand;
		if (tmpl == null || tmpl.trim().isEmpty()) {
			tmpl = "/tp {x} {y} {z}";
		}
		tmpl = tmpl.trim();
		// Upstream partial-Y teleportation offsets Y by +0.5 so the player does not
		// fall through carpet-like blocks into the void.
		// Locale-independent Y (avoids comma decimal separators on desktop JVMs).
		String yStr = e.wp.y < 0 ? "~" : (config.partialYTeleportation ? ty + ".5" : String.valueOf(ty));
		String out = replaceAllLiteral(tmpl, "{x}", String.valueOf(tx));
		out = replaceAllLiteral(out, "{y}", yStr);
		out = replaceAllLiteral(out, "{z}", String.valueOf(tz));
		out = replaceAllLiteral(out, "{player}", mc.thePlayer.getName());
		out = replaceAllLiteral(out, "{username}", mc.thePlayer.getName());
		out = replaceAllLiteral(out, "{name}", mc.thePlayer.getName());
		out = replaceAllLiteral(out, "{wpname}", e.wp.name);
		out = replaceAllLiteral(out, "{initial}", e.wp.initial);
		if (!out.startsWith("/")) {
			out = "/" + out;
		}
		return out.length() > 100 ? out.substring(0, 100) : out;
	}

	private static String replaceAllLiteral(String s, String needle, String repl) {
		int idx = s.indexOf(needle);
		if (idx < 0) {
			return s;
		}
		StringBuilder sb = new StringBuilder(s.length() + 8);
		int pos = 0;
		while (idx >= 0) {
			sb.append(s, pos, idx).append(repl);
			pos = idx + needle.length();
			idx = s.indexOf(needle, pos);
		}
		sb.append(s, pos, s.length());
		return sb.toString();
	}

	public static void teleportTo(Minecraft mc, WaypointStore.WaypointEntry e) {
		if (e.crossDim && !config.crossDimensionalTp) {
			printAction(mc, I18n.format("minimap.gui.crossDimDisabled"));
			return;
		}
		if (config.hideWpCoords) {
			printAction(mc, I18n.format("gui.xaero_teleport_coordinates_hidden"));
			return;
		}
		String cmd = buildTeleportCommand(mc, e);
		if (cmd != null) {
			mc.displayGuiScreen(null);
			mc.thePlayer.sendChatMessage(cmd);
		}
	}

	// ------------------------------------------------------------------
	// Chat: fair-play codes & shared waypoints
	// ------------------------------------------------------------------

	/**
	 * Processes an incoming chat packet before display. Returns the component to
	 * print, or {@code null} to suppress a system-code-only message.
	 */
	public static IChatComponent processChatPacket(S02PacketChat packet) {
		IChatComponent comp = packet.getChatComponent();
		if (comp == null) {
			return null;
		}
		if (!initialized) {
			return comp;
		}
		String formatted = comp.getFormattedText();
		String cleaned = fairPlay.processFormattedChat(formatted);
		String unformatted = comp.getUnformattedText();
		WaypointShareCodec.SharedWaypoint shared = packet.getType() != 2
				? WaypointShareCodec.decodeFromChat(unformatted) : null;

		if (shared != null) {
			String token = "s" + (nextShareToken++);
			pendingShares.put(token, shared);
			String sender = WaypointShareCodec.extractSender(unformatted, WaypointShareCodec.PREFIX);
			return buildSharedComponent(sender, shared, token);
		}

		if (cleaned == null) {
			return null;
		}
		if (!cleaned.equals(formatted)) {
			return new ChatComponentText(cleaned);
		}
		return comp;
	}

	private static IChatComponent buildSharedComponent(String sender, WaypointShareCodec.SharedWaypoint shared,
			String token) {
		Waypoint wp = shared.waypoint;
		String body;
		if (client != null && shared.dimensionId != identity.dimensionId) {
			String dimName = I18n.format(WorldIdentity.dimensionTranslationKey(shared.dimensionId));
			body = I18n.format("gui.xaero_waypoint_shared_dimension2", sender, wp.name, dimName);
		} else {
			body = I18n.format("gui.xaero_waypoint_shared2", sender, wp.name);
		}
		ChatComponentText root = new ChatComponentText(body);
		ChatComponentText add = new ChatComponentText(I18n.format("gui.xaero_waypoint_shared_add"));
		String coords = wp.x + ", " + wp.y + ", " + wp.z + " ("
				+ I18n.format(WorldIdentity.dimensionTranslationKey(shared.dimensionId)) + ")";
		ChatStyle style = new ChatStyle().setColor(EnumChatFormatting.DARK_GREEN).setUnderlined(Boolean.TRUE)
				.setChatClickEvent(
						new ClickEvent(ClickEvent.Action.RUN_COMMAND, WaypointShareCodec.CLIENT_CLICK_PREFIX + token))
				.setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ChatComponentText(coords)))
				.setInsertion(wp.name + " " + wp.x + " " + wp.y + " " + wp.z);
		add.setChatStyle(style);
		root.appendSibling(add);
		return root;
	}

	/** Intercepts client-side {@code #xaero-add:<token>} click events in GuiScreen. */
	public static boolean handleClickEvent(ClickEvent event) {
		if (event == null || event.getAction() != ClickEvent.Action.RUN_COMMAND) {
			return false;
		}
		String val = event.getValue();
		if (val == null || !val.startsWith(WaypointShareCodec.CLIENT_CLICK_PREFIX)) {
			return false;
		}
		String token = val.substring(WaypointShareCodec.CLIENT_CLICK_PREFIX.length());
		WaypointShareCodec.SharedWaypoint shared = pendingShares.remove(token);
		if (shared != null && client != null && client.theWorld != null) {
			Waypoint copy = shared.waypoint.copy();
			copy.dimensionId = shared.dimensionId;
			if (shared.dimensionId != identity.dimensionId) {
				WaypointStore.Scope dimScope = new WaypointStore.Scope(shared.dimensionId,
						waypoints.resolveSubWorld(waypoints.getDimension(shared.dimensionId, true),
								identity.autoSubWorldId),
						false);
				waypoints.addWaypoint(dimScope, waypoints.getCurrentSetKey(dimScope), copy, true);
			} else {
				WaypointStore.Scope scope = currentScope(false);
				waypoints.addWaypoint(scope, waypoints.getCurrentSetKey(scope), copy, true);
			}
			invalidateWaypointView();
			saveWaypointsNow();
			printAction(client, I18n.format("minimap.chat.sharedAdded") + ": " + copy.name);
		}
		return true;
	}

	// ------------------------------------------------------------------
	// HUD rendering (every frame after EntityRenderer FBO blit)
	// ------------------------------------------------------------------

	public static boolean shouldRenderMinimap(Minecraft mc) {
		if (!initialized || mc.theWorld == null || mc.thePlayer == null) {
			return false;
		}
		if (fairPlay.isMinimapBlocked()) {
			return false;
		}
		if (!isMinimapEnabledByItemOrToggle(mc)) {
			return false;
		}
		if (mc.gameSettings.hideGUI) {
			return false;
		}
		if (mc.gameSettings.showDebugInfo && config.hideUnderF3) {
			return false;
		}
		GuiScreen scr = mc.currentScreen;
		if (scr != null && !(scr instanceof GuiChat) && !(scr instanceof GuiMinimapScreen)
				&& config.hideUnderScreen) {
			return false;
		}
		return true;
	}

	/**
	 * Xaero's Minimap Item option: when set to an item id, minimap and waypoints
	 * require that item to be present in the player's hotbar (or held).
	 */
	private static boolean isMinimapEnabledByItemOrToggle(Minecraft mc) {
		if (!config.minimapEnabled) {
			return false;
		}
		String req = config.minimapItem;
		if (req == null || req.isEmpty() || req.equals("-")) {
			return true;
		}
		req = req.trim();
		ItemStack[] inv = mc.thePlayer.inventory.mainInventory;
		int slots = Math.min(9, inv.length);
		for (int i = 0; i < slots; ++i) {
			ItemStack st = inv[i];
			if (st != null && st.getItem() != null && matchesItemId(st.getItem(), req)) {
				return true;
			}
		}
		ItemStack held = mc.thePlayer.getHeldItem();
		return held != null && held.getItem() != null && matchesItemId(held.getItem(), req);
	}

	private static boolean matchesItemId(Item item, String req) {
		ResourceLocation rl = Item.itemRegistry.getNameForObject(item);
		String id = rl != null ? rl.toString() : "";
		String shortId = rl != null ? rl.getResourcePath() : "";
		return req.equals(id) || req.equals(shortId) || req.equals(String.valueOf(Item.getIdFromItem(item)))
				|| ("minecraft:" + req).equals(id);
	}

	// ------------------------------------------------------------------
	// HUD rendering (every frame after EntityRenderer FBO blit)
	// ------------------------------------------------------------------

	public static void renderMinimapOverlay(Minecraft mc, int screenW, int screenH, int scaleFactor, int mouseX,
			int mouseY, float partialTicks) {
		if (!shouldRenderMinimap(mc)) {
			return;
		}
		Entity view = mc.getRenderViewEntity();
		if (view == null) {
			view = mc.thePlayer;
		}
		double camX = view.lastTickPosX + (view.posX - view.lastTickPosX) * partialTicks;
		double camY = view.lastTickPosY + (view.posY - view.lastTickPosY) * partialTicks;
		double camZ = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * partialTicks;
		float yaw = view.prevRotationYaw
				+ MinimapMath.wrapAngle180(view.rotationYaw - view.prevRotationYaw) * partialTicks;

		boolean enlarged = isEnlarged(mc);
		long nowMs = System.currentTimeMillis();
		if (nowMs - lastInfoBuildMs >= 200L) {
			lastInfoBuildMs = nowMs;
			cachedInfoLineCount = renderer.buildInfoLines(mc.theWorld, identity, fairPlay, camX, camY, camZ, yaw,
					caveModeActive, config.manualCaveActive && caveModeActive, nowMs);
			renderer.setCachedInfoCount(cachedInfoLineCount);
		}

		int previewSize = MinimapLayout.computeEffectiveSize(config, screenW, screenH, enlarged);
		int infoH = cachedInfoLineCount > 0 ? Math.round(renderer.getInfoLineHeightPx(previewSize) * cachedInfoLineCount) + 2
				: 0;
		boolean editMode = mc.currentScreen instanceof GuiMinimapPosition;
		int obstacleCount = (enlarged && config.centerEnlarged) || editMode ? 0 : collectObstacles(mc, screenW, screenH);
		MinimapLayout.solve(config, screenW, screenH, enlarged, infoH, obstacles, obstacleCount, layoutResult);

		List<WaypointStore.WaypointEntry> wps = (config.displayWaypoints || config.ingameWaypoints)
				? getVisibleWaypoints(mc, camX, camY, camZ, yaw) : null;
		if (config.radarEnabled && !fairPlay.isRadarBlocked(config)) {
			radar.scan(mc, config, partialTicks, playerListHeldCached || mc.gameSettings.keyBindPlayerList.isKeyDown());
		}

		double mapCamY = caveModeActive && mc.thePlayer != null ? getCaveReferenceY(mc.thePlayer) : camY;
		renderer.render(tileCache, mc.theWorld, identity, layoutResult, camX, mapCamY, camZ, yaw, enlarged,
				caveModeActive, config.displayWaypoints ? wps : null, radar, worldRenderer.lookTarget, fairPlay,
				mouseX, mouseY, playerListHeldCached, nowMs);
	}

	private static int collectObstacles(Minecraft mc, int w, int h) {
		int n = 0;
		GuiOverlayDebug dbg = mc.ingameGUI != null ? mc.ingameGUI.overlayDebug : null;
		GameSettings gs = mc.gameSettings;
		if (gs.showDebugInfo && dbg != null) {
			if (dbg.lastLeftWidth > 0 && n < obstacles.length) {
				obstacles[n++].set(0, 0, dbg.lastLeftWidth, dbg.lastLeftHeight);
			}
			if (dbg.lastRightWidth > 0 && n < obstacles.length) {
				obstacles[n++].set(w - dbg.lastRightWidth, 0, w, dbg.lastRightHeight);
			}
		} else {
			int topLeftH = (gs.hudFps ? 11 : 0) + (gs.hudCoords ? 11 : 0);
			if (topLeftH > 0 && n < obstacles.length) {
				obstacles[n++].set(0, 0, 160, topLeftH + 2);
			}
		}
		if (config.avoidHudPlayer && gs.hudPlayer && n < obstacles.length) {
			int py = dbg != null ? dbg.playerOffset : 0;
			obstacles[n++].set(w - 46, 0, w, 78 + py);
		}
		if (BossStatus.bossName != null && BossStatus.statusBarTime > 0 && n < obstacles.length) {
			if (config.bossHealthPushBox == MinimapConfig.PUSH_SCREEN_HEIGHT) {
				obstacles[n++].set(0, 0, w, 26);
			} else {
				obstacles[n++].set(w / 2 - 96, 0, w / 2 + 96, 26);
			}
		}
		// Scoreboard (right-middle).
		if (mc.theWorld != null) {
			Scoreboard sb = mc.theWorld.getScoreboard();
			ScoreObjective obj = sb != null ? sb.getObjectiveInDisplaySlot(1) : null;
			if (obj != null && n < obstacles.length) {
				int rows = Math.min(15, sb.getSortedScores(obj).size());
				int boxH = rows * 9 + 14;
				int y2 = h / 2 + 20 + boxH / 2;
				obstacles[n++].set(w - 120, y2 - boxH, w, y2);
			}
		}
		boolean chatScreen = mc.currentScreen instanceof GuiChat;
		if (!chatScreen) {
			// Bottom-center hotbar + vitals.
			if (n < obstacles.length && !mc.thePlayer.isSpectator()) {
				obstacles[n++].set(w / 2 - 102, h - 40, w / 2 + 102, h);
			} else if (n < obstacles.length) {
				obstacles[n++].set(w / 2 - 102, h - 22, w / 2 + 102, h);
			}
			// Bottom-left chat + hudWorld.
			int chatTop = h - 48 - (gs.hudWorld ? 22 : 0);
			if (n < obstacles.length) {
				obstacles[n++].set(0, chatTop, 170, h);
			}
			// Bottom-right hudStats + active potions.
			if (gs.hudStats && n < obstacles.length) {
				int potions = mc.thePlayer.getActivePotionEffects().size();
				int rows = 4 + potions;
				obstacles[n++].set(w - 165, h - 2 - rows * 11, w, h);
			}
		} else {
			// Open chat input occupies bottom-left up to ~90px.
			if (n < obstacles.length) {
				obstacles[n++].set(0, h - 110, 180, h);
			}
		}
		return n;
	}

	/** Called from EntityRenderer right before first-person hand rendering. */
	public static void renderWorldWaypoints(Minecraft mc, float partialTicks) {
		if (!initialized || mc.theWorld == null || mc.thePlayer == null || !config.ingameWaypoints) {
			return;
		}
		if (fairPlay.isMinimapBlocked()) {
			return;
		}
		Entity view = mc.getRenderViewEntity();
		if (view == null) {
			return;
		}
		double px = view.lastTickPosX + (view.posX - view.lastTickPosX) * partialTicks;
		double py = view.lastTickPosY + (view.posY - view.lastTickPosY) * partialTicks;
		double pz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * partialTicks;
		List<WaypointStore.WaypointEntry> wps = getVisibleWaypoints(mc, px, py, pz, view.rotationYaw);
		worldRenderer.render(wps, view, partialTicks);
	}

	// ------------------------------------------------------------------
	// Info helpers & F3
	// ------------------------------------------------------------------

	public static String getBiomeDisplayName(WorldClient world, int bx, int bz) {
		if (world == null) {
			return I18n.format("gui.xaero_unknown_biome");
		}
		BiomeGenBase b = world.getBiomeGenForCoords(new BlockPos(bx, 0, bz));
		return b != null && b.biomeName != null ? b.biomeName : I18n.format("gui.xaero_unknown_biome");
	}

	public static int getInfoLightLevel(WorldClient world, int bx, int by, int bz, int type) {
		if (world == null || by < 0 || by >= 256) {
			return 0;
		}
		BlockPos pos = new BlockPos(bx, by, bz);
		int blk = world.getLightFor(EnumSkyBlock.BLOCK, pos);
		int sky = world.getLightFor(EnumSkyBlock.SKY, pos);
		if (!world.provider.getHasNoSky()) {
			sky = Math.max(0, sky - world.getSkylightSubtracted());
		}
		switch (type) {
		case MinimapConfig.LIGHT_BLOCK:
			return blk;
		case MinimapConfig.LIGHT_SKY:
			return sky;
		case MinimapConfig.LIGHT_BOTH:
		case MinimapConfig.LIGHT_ALL:
		default:
			return Math.max(blk, sky);
		}
	}

	/** Formats the minimap info light line using upstream BL / SL / BL+SL / L strings. */
	public static String getInfoLightLine(WorldClient world, int bx, int by, int bz, int type) {
		if (type == MinimapConfig.LIGHT_BOTH) {
			int blk = getInfoLightLevel(world, bx, by, bz, MinimapConfig.LIGHT_BLOCK);
			int sky = getInfoLightLevel(world, bx, by, bz, MinimapConfig.LIGHT_SKY);
			return I18n.format("gui.xaero_both_light_value", Integer.valueOf(blk), Integer.valueOf(sky));
		}
		int v = getInfoLightLevel(world, bx, by, bz, type);
		String key = type == MinimapConfig.LIGHT_BLOCK ? "gui.xaero_block_light_value"
				: (type == MinimapConfig.LIGHT_SKY ? "gui.xaero_sky_light_value" : "gui.xaero_all_light_value");
		return I18n.format(key, Integer.valueOf(v));
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static void appendF3Info(List list, Minecraft mc) {
		if (!initialized || mc.thePlayer == null) {
			return;
		}
		list.add("");
		StringBuilder sb = new StringBuilder("Minimap: ");
		if (fairPlay.isMinimapBlocked()) {
			sb.append("disabled by server");
		} else if (!config.minimapEnabled) {
			sb.append("off");
		} else {
			sb.append(caveModeActive ? "cave" : "surface").append(", ")
					.append(config.blockColors == MinimapConfig.COLOR_ACCURATE ? "accurate" : "vanilla").append(", ")
					.append(config.getZoomMultiplier()).append("x, sampled ").append(tileCache.sampledThisTick)
					.append("/tick (").append(tileCache.totalSampled).append(" total)");
		}
		list.add(sb.toString());
		list.add("Minimap world: " + WorldIdentity.maskDisplayName(identity.displayName, config.hideIPsWorldNames)
				+ " | " + WorldIdentity.dimensionNameToken(identity.dimensionId) + " | sub: "
				+ identity.getEffectiveSubWorldDisplay() + " | waypoints: " + waypoints.countWaypoints());
		if (fairPlay.serverNoMinimap || fairPlay.serverNoRadar || fairPlay.serverNoCaveMaps) {
			list.add("Minimap fair-play: "
					+ (fairPlay.serverNoMinimap ? "no-map " : "") + (fairPlay.serverNoRadar ? "no-radar " : "")
					+ (fairPlay.serverNoCaveMaps ? "no-caves " : "")
					+ (fairPlay.serverNoNetherCaveMaps ? "no-nether-caves" : ""));
		}
		if (config.slimeChunks && !identity.seedKnown) {
			list.add("Minimap slime chunks: seed unknown on this server");
		}
	}
}
