package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.lax1dude.eaglercraft.v1_8.HString;
import net.lax1dude.eaglercraft.v1_8.log4j.LogManager;
import net.lax1dude.eaglercraft.v1_8.log4j.Logger;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiXaeroMinimap;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.IAnimals;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;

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
 * Entry points the native client calls to run the Xaero's Minimap port: the map
 * texture rebuild, the HUD pass, the waypoint store, the F3 lines and the debug
 * key bindings.
 *
 * <p>
 * Like the Distant Horizons port this runs entirely on the client and on a
 * single thread: a browser client has no worker pool to sample chunks in and no
 * server round trip that could hand it terrain. Every rebuild samples only
 * chunks the client already has loaded, so nothing here can change world state,
 * read anything the server did not send, or make the client behave differently
 * on a server that forbids the real mod. The minimap draws the local client's
 * own copy of the world, which is the same information the vanilla map item and
 * the F3 screen already expose.
 */
public class XaeroMinimapAPI {

	private static final Logger LOGGER = LogManager.getLogger();

	/** The minimap's own in-memory colour cache. */
	public static final XaeroMinimapMapData mapData = new XaeroMinimapMapData();
	/** Waypoints of every world, persisted through the local storage "xm" slot. */
	public static final XaeroMinimapWaypointList waypoints = new XaeroMinimapWaypointList();

	private static final String WAYPOINT_STORAGE = "xm";

	private static DynamicTexture mapTexture = null;
	private static net.minecraft.util.ResourceLocation mapTextureLocation = null;
	private static int[] texturePixels = null;

	/** Timing / statistics shown by the F3 screen and the debug options. */
	public static long lastSampleTimeMs = 0L;
	public static long lastUpdateAgeMs = 0L;
	public static int lastSampleCount = 0;
	public static int statRebuilds = 0;

	private static long lastRebuildAt = 0L;
	private static boolean waypointsLoaded = false;
	private static boolean worldAttached = false;
	private static String waypointWorldKey = null;
	private static boolean deathCaptured = false;

	/** Shared {@link Gui} used for the primitives that are not static. */
	private static final Gui GUI = new Gui() {
	};

	// ------------------------------------------------------------------
	// World lifecycle
	// ------------------------------------------------------------------

	/** Clears the sampled terrain (world unload / world change). */
	public static void resetWorld() {
		mapData.clear();
		lastRebuildAt = 0L;
		lastSampleTimeMs = 0L;
		lastUpdateAgeMs = 0L;
		lastSampleCount = 0;
		statRebuilds = 0;
		worldAttached = false;
		deathCaptured = false;
		waypointWorldKey = null;
		waypointsLoaded = false;
	}

	/** Marks the chunk containing {@code pos} for re-sampling after an edit. */
	public static void onBlockChanged(BlockPos pos) {
		if (!worldAttached || pos == null) {
			return;
		}
		// dropping the cached cells is enough: the next rebuild samples the chunk
		// again, exactly like the mod re-renders the chunk that was changed
		mapData.invalidateChunk(pos.getX() >> 4, pos.getZ() >> 4);
	}

	/** Calling this at the end of the death screen adds the death waypoint. */
	public static void onPlayerDeath(Minecraft mc) {
		if (mc == null || mc.theWorld == null || mc.thePlayer == null || mc.gameSettings == null) {
			return;
		}
		XaeroMinimapConfig cfg = mc.gameSettings.xaeroMinimapConfig;
		if (!cfg.deathWaypoint || deathCaptured) {
			return;
		}
		deathCaptured = true;
		loadWaypointsForCurrentWorld(mc);
		int x = MathHelper.floor_double(mc.thePlayer.posX);
		int y = MathHelper.floor_double(mc.thePlayer.posY);
		int z = MathHelper.floor_double(mc.thePlayer.posZ);
		String name = HString.format("Death %d", Integer.valueOf(waypoints.size() + 1));
		addWaypoint(mc, name, x, y, z, 2, mc.theWorld.provider.getDimensionId());
		chat(mc, "Waypoint added at your death location: " + name);
	}

	/** The minimap only draws while the world is up and the option is on. */
	public static boolean shouldRender(Minecraft mc) {
		if (mc == null || mc.gameSettings == null || mc.theWorld == null || mc.thePlayer == null) {
			return false;
		}
		XaeroMinimapConfig cfg = mc.gameSettings.xaeroMinimapConfig;
		if (!cfg.enabled) {
			return false;
		}
		if (mc.gameSettings.hideGUI && mc.currentScreen == null) {
			return false;
		}
		if (mc.gameSettings.showDebugInfo && !cfg.showDuringDebug) {
			return false;
		}
		if (mc.currentScreen != null && !cfg.showInMenus) {
			// while a screen is open the HUD is not drawn, so the only screens that
			// keep the live minimap are the ones that ask for it explicitly
			return mc.currentScreen instanceof GuiScreenWithMinimap;
		}
		return true;
	}

	/**
	 * Screens that want the live minimap behind/next to them while they are open
	 * implement this. The minimap config screens draw a preview of their own and
	 * do not need it.
	 */
	public interface GuiScreenWithMinimap {
	}

	// ------------------------------------------------------------------
	// Map texture
	// ------------------------------------------------------------------

	private static boolean ensureTexture(Minecraft mc, XaeroMinimapConfig cfg) {
		if (mapTexture == null) {
			try {
				mapTexture = new DynamicTexture(XaeroMinimapConfig.TEXTURE_SIZE, XaeroMinimapConfig.TEXTURE_SIZE);
				texturePixels = mapTexture.getTextureData();
				mapTextureLocation = mc.getTextureManager().getDynamicTextureLocation("xaero_minimap", mapTexture);
			} catch (Throwable t) {
				LOGGER.error("Could not allocate the minimap texture");
				LOGGER.error(t);
				mapTexture = null;
				mapTextureLocation = null;
				texturePixels = null;
				return false;
			}
		}
		if (mapTextureLocation == null) {
			return false;
		}
		mapTexture.setSmoothFiltering(cfg.smoothTextures);
		return true;
	}

	/** Frees the GPU texture, called when the minimap is turned off. */
	public static void releaseTexture(Minecraft mc) {
		if (mapTextureLocation != null && mc != null) {
			mc.getTextureManager().deleteTexture(mapTextureLocation);
		}
		mapTextureLocation = null;
		mapTexture = null;
		texturePixels = null;
	}

	/**
	 * Samples the area the map covers and rewrites the texture when the update
	 * interval elapsed. Returns true when the texture changed.
	 */
	public static boolean update(Minecraft mc) {
		if (mc == null || mc.theWorld == null || mc.getRenderViewEntity() == null || mc.gameSettings == null) {
			return false;
		}
		XaeroMinimapConfig cfg = mc.gameSettings.xaeroMinimapConfig;
		if (!cfg.enabled) {
			return false;
		}
		if (!worldAttached) {
			worldAttached = true;
			loadWaypointsForCurrentWorld(mc);
		}
		long now = System.currentTimeMillis();
		lastUpdateAgeMs = lastRebuildAt == 0L ? 0L : now - lastRebuildAt;
		if (lastRebuildAt != 0L && lastUpdateAgeMs < cfg.getUpdateIntervalMs()) {
			return false;
		}
		if (!ensureTexture(mc, cfg)) {
			return false;
		}

		Entity view = mc.getRenderViewEntity();
		long t0 = System.currentTimeMillis();
		mapData.sampleRegion(mc.theWorld, MathHelper.floor_double(view.posX), MathHelper.floor_double(view.posZ),
				cfg.getMapRadiusBlocks() + 16.0F, cfg);
		lastSampleCount = mapData.statSampledCells;
		mapData.statSampledCells = 0;

		lastRebuildAt = now;
		lastSampleTimeMs = System.currentTimeMillis() - t0;
		lastUpdateAgeMs = 0L;
		++statRebuilds;

		rebuildTexture(cfg, view.posX, view.posZ);
		mapTexture.updateDynamicTexture();
		return true;
	}

	private static void rebuildTexture(XaeroMinimapConfig cfg, double camX, double camZ) {
		if (texturePixels == null) {
			return;
		}
		int n = XaeroMinimapConfig.TEXTURE_SIZE;
		float bpp = cfg.getBlocksPerPixel();
		for (int py = 0; py < n; ++py) {
			int wz = MathHelper.floor_double(camZ + (py - n / 2) * bpp);
			for (int px = 0; px < n; ++px) {
				int wx = MathHelper.floor_double(camX + (px - n / 2) * bpp);
				texturePixels[py * n + px] = mapData.getColor(wx, wz);
			}
		}
	}

	// ------------------------------------------------------------------
	// HUD
	// ------------------------------------------------------------------

	/** The minimap HUD pass, called once per frame from {@code GuiIngame}. */
	public static void render(Minecraft mc, ScaledResolution scaled) {
		if (!shouldRender(mc)) {
			return;
		}
		renderMap(mc, scaled);
	}

	/**
	 * "Show The Minimap In The Pause Menu Screens": draws the live map behind
	 * the pause menu widgets, called from {@code GuiIngameMenu} before its own
	 * buttons so they stay on top.
	 */
	public static void renderOnMenu(Minecraft mc) {
		if (mc == null || mc.gameSettings == null || mc.theWorld == null || mc.thePlayer == null
				|| mc.getRenderViewEntity() == null) {
			return;
		}
		XaeroMinimapConfig cfg = mc.gameSettings.xaeroMinimapConfig;
		if (!cfg.enabled || !cfg.showInMenus) {
			return;
		}
		renderMap(mc, new ScaledResolution(mc));
	}

	private static void renderMap(Minecraft mc, ScaledResolution scaled) {
		XaeroMinimapConfig cfg = mc.gameSettings.xaeroMinimapConfig;
		update(mc);
		if (mapTextureLocation == null) {
			return;
		}

		Entity view = mc.getRenderViewEntity();
		int[] pos = XaeroMinimapRenderer.computePosition(cfg, scaled);
		int size = cfg.getClampedSize();
		int x = pos[0];
		int y = pos[1];
		int backgroundColor = (cfg.backgroundOpacity * 255 / 100) << 24;

		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		GlStateManager.enableTexture2D();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

		if (cfg.showBorder) {
			Gui.drawRect(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF000000);
		}
		Gui.drawRect(x, y, x + size, y + size, backgroundColor);

		mc.getTextureManager().bindTexture(mapTextureLocation);
		Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, size, size,
				XaeroMinimapConfig.TEXTURE_SIZE, XaeroMinimapConfig.TEXTURE_SIZE);

		if (cfg.showChunkGrid) {
			drawChunkGrid(mc, cfg, x, y, size, view);
		}
		if (cfg.showSlimeChunks) {
			drawSlimeChunks(mc, cfg, x, y, size, view);
		}

		FontRenderer fr = mc.fontRendererObj;
		int labelY = y + size + 2;
		if (labelY + XaeroMinimapRenderer.LINE_HEIGHT > scaled.getScaledHeight()) {
			labelY = y - XaeroMinimapRenderer.LINE_HEIGHT - 2;
		}
		int lines = 0;
		if (cfg.showCoordinates) {
			drawLabel(fr, XaeroMinimapRenderer.coordsLabel(view.posX, view.posY, view.posZ), x, labelY, size);
			labelY += XaeroMinimapRenderer.LINE_HEIGHT + 1;
			++lines;
		}
		if (cfg.showBiome) {
			drawLabel(fr, mc.theWorld.getBiomeGenForCoords(new BlockPos(view)).biomeName, x,
					labelY + lines * (XaeroMinimapRenderer.LINE_HEIGHT + 1), size);
		}

		if (cfg.showCompass) {
			XaeroMinimapRenderer.drawCompass(GUI, fr, x, y, size);
		}

		renderWaypoints(mc, cfg, x, y, size, view);
		renderEntities(mc, cfg, x, y, size, view);
		renderPlayerArrow(cfg, x, y, size, view);

		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.disableBlend();
	}

	private static void drawLabel(FontRenderer fr, String text, int x, int y, int maxWidth) {
		int w = Math.min(maxWidth, fr.getStringWidth(text) + 2);
		Gui.drawRect(x - 1, y - 1, x + w + 1, y + XaeroMinimapRenderer.LINE_HEIGHT, 0x80000000);
		fr.drawStringWithShadow(text, x, y, 0xFFE0E0E0);
	}

	/** World block coordinates -> screen pixel inside the map, null when outside. */
	private static int[] project(XaeroMinimapConfig cfg, int x, int y, int size, double dx, double dz) {
		double scale = (double) size / (double) XaeroMinimapConfig.TEXTURE_SIZE;
		double px = x + (XaeroMinimapConfig.TEXTURE_SIZE * 0.5D + dx / (double) cfg.getBlocksPerPixel()) * scale;
		double pz = y + (XaeroMinimapConfig.TEXTURE_SIZE * 0.5D + dz / (double) cfg.getBlocksPerPixel()) * scale;
		if (px < x || pz < y || px >= x + size || pz >= y + size) {
			return null;
		}
		return new int[] { (int) px, (int) pz };
	}

	private static void renderPlayerArrow(XaeroMinimapConfig cfg, int x, int y, int size, Entity view) {
		int cx = x + size / 2;
		int cy = y + size / 2;
		double angle = Math.toRadians(-view.rotationYaw);
		if (cfg.rotating) {
			angle = 0.0D; // the map rotates with the player instead of the arrow
		}
		// a small arrow with a white outline reads better on light terrain
		XaeroMinimapRenderer.drawArrow(GUI, cx, cy, angle, 5, 0xFF000000);
		XaeroMinimapRenderer.drawArrow(GUI, cx, cy, angle, 4, 0xFFFFFFFF);
	}

	private static void renderEntities(Minecraft mc, XaeroMinimapConfig cfg, int x, int y, int size, Entity view) {
		if (!cfg.showEntities) {
			return;
		}
		double range = cfg.entityRadarRange;
		List<Entity> entities = mc.theWorld.loadedEntityList;
		int cx = x + size / 2;
		int cy = y + size / 2;
		int half = size / 2;
		int halfSq = half * half;
		for (int i = 0, l = entities.size(); i < l; ++i) {
			Entity e = entities.get(i);
			if (e == view) {
				continue; // the player arrow is drawn on top
			}
			double dx = e.posX - view.posX;
			double dz = e.posZ - view.posZ;
			if (dx * dx + dz * dz > range * range) {
				continue;
			}
			int color = entityColor(cfg, e);
			if (color == 0) {
				continue;
			}
			int[] p = project(cfg, x, y, size, dx, dz);
			if (p == null) {
				continue;
			}
			if (cfg.isCircular()) {
				int ddx = p[0] - cx;
				int ddz = p[1] - cy;
				if (ddx * ddx + ddz * ddz > halfSq) {
					continue;
				}
			}
			if (cfg.entityIcons) {
				XaeroMinimapRenderer.drawDot(GUI, p[0], p[1], e instanceof EntityPlayer ? 4 : 3, color);
			} else {
				Gui.drawRect(p[0], p[1], p[0] + 2, p[1] + 2, color);
			}
		}
	}

	/** Radar colour of an entity, 0 when the radar should not show it at all. */
	private static int entityColor(XaeroMinimapConfig cfg, Entity e) {
		if (e instanceof EntityPlayer) {
			return cfg.showPlayers ? 0xFFFFFFFF : 0;
		}
		if (e instanceof IMob) {
			return cfg.showHostileEntities ? 0xFFFF4040 : 0;
		}
		if (e instanceof EntityItem) {
			return cfg.showItems ? 0xFFFFFF55 : 0;
		}
		if (e instanceof IAnimals || e instanceof EntityLivingBase) {
			return cfg.showPassiveEntities ? 0xFF55FF55 : 0;
		}
		return 0;
	}

	private static void renderWaypoints(Minecraft mc, XaeroMinimapConfig cfg, int x, int y, int size, Entity view) {
		if (!cfg.showWaypoints) {
			return;
		}
		int dim = mc.theWorld.provider.getDimensionId();
		List<XaeroMinimapWaypointList.Waypoint> list = waypoints.forDimension(dim);
		int cx = x + size / 2;
		int cy = y + size / 2;
		int half = size / 2;
		FontRenderer fr = mc.fontRendererObj;
		for (int i = 0, l = list.size(); i < l; ++i) {
			XaeroMinimapWaypointList.Waypoint w = list.get(i);
			double dx = w.x - view.posX;
			double dz = w.z - view.posZ;
			int[] p = project(cfg, x, y, size, dx, dz);
			if (p == null) {
				// off-map waypoints still point somewhere, like the mod's edge hint
				double len = Math.sqrt(dx * dx + dz * dz);
				if (len < 1.0D) {
					continue;
				}
				p = new int[] { cx + (int) (dx / len * (half - 3)), cy + (int) (dz / len * (half - 3)) };
			}
			int color = 0xFF000000 | w.getColorRGB();
			XaeroMinimapRenderer.drawDot(GUI, p[0], p[1], cfg.waypointDotSize + 2, color);
			if (cfg.showWaypointNames && w.name != null && w.name.length() > 0) {
				String label = w.name;
				if (cfg.showWaypointDistances) {
					label = label + " " + XaeroMinimapRenderer
							.distanceLabel(Math.sqrt(dx * dx + dz * dz));
				}
				drawLabel(fr, label, p[0] + 4, p[1] - 4, 120);
			}
		}
	}

	private static void drawChunkGrid(Minecraft mc, XaeroMinimapConfig cfg, int x, int y, int size, Entity view) {
		double blocksPerPixel = cfg.getBlocksPerPixel();
		double pixelsPerChunk = 16.0D / blocksPerPixel;
		if (pixelsPerChunk < 4.0D) {
			return; // too dense to read
		}
		double offsetX = (view.posX - Math.floor(view.posX / 16.0D) * 16.0D) / blocksPerPixel;
		double offsetZ = (view.posZ - Math.floor(view.posZ / 16.0D) * 16.0D) / blocksPerPixel;
		int color = 0x40FFFFFF;
		for (double gx = size * 0.5D - offsetX - pixelsPerChunk; gx < size; gx += pixelsPerChunk) {
			if (gx >= 0.0D) {
				Gui.drawRect(x + (int) gx, y, x + (int) gx + 1, y + size, color);
			}
		}
		for (double gz = size * 0.5D - offsetZ - pixelsPerChunk; gz < size; gz += pixelsPerChunk) {
			if (gz >= 0.0D) {
				Gui.drawRect(x, y + (int) gz, x + size, y + (int) gz + 1, color);
			}
		}
	}

	private static void drawSlimeChunks(Minecraft mc, XaeroMinimapConfig cfg, int x, int y, int size, Entity view) {
		double bpp = cfg.getBlocksPerPixel();
		double pixelsPerChunk = 16.0D / bpp;
		int centerChunkX = MathHelper.floor_double(view.posX) >> 4;
		int centerChunkZ = MathHelper.floor_double(view.posZ) >> 4;
		int chunksAcross = (int) Math.ceil(size / pixelsPerChunk) + 1;
		double centerPx = size * 0.5D;
		int color = 0x4055FF55;
		for (int cz = -chunksAcross; cz <= chunksAcross; ++cz) {
			for (int cx = -chunksAcross; cx <= chunksAcross; ++cx) {
				int chunkX = centerChunkX + cx;
				int chunkZ = centerChunkZ + cz;
				if (!XaeroMinimapMapData.isSlimeChunk(mc.theWorld, chunkX, chunkZ)) {
					continue;
				}
				double px = centerPx + (chunkX * 16 + 8 - view.posX) / bpp;
				double pz = centerPx + (chunkZ * 16 + 8 - view.posZ) / bpp;
				if (px < -pixelsPerChunk || pz < -pixelsPerChunk || px > size || pz > size) {
					continue;
				}
				Gui.drawRect(x + (int) px, y + (int) pz, x + (int) (px + pixelsPerChunk),
						y + (int) (pz + pixelsPerChunk), color);
			}
		}
	}

	// ------------------------------------------------------------------
	// Waypoints
	// ------------------------------------------------------------------

	/** Loads the waypoint file of the world currently joined. */
	public static void loadWaypointsForCurrentWorld(Minecraft mc) {
		String key = currentWorldKey(mc);
		if (key.equals(waypointWorldKey) && waypointsLoaded) {
			return;
		}
		waypointWorldKey = key;
		waypointsLoaded = true;
		waypoints.clear();
		byte[] data = EagRuntime.getStorage(WAYPOINT_STORAGE + "_" + key);
		if (data != null) {
			try {
				waypoints.fromBytes(data);
			} catch (Throwable t) {
				LOGGER.warn("Could not read the minimap waypoints of \"" + key + "\"");
				waypoints.clear();
			}
		}
	}

	/** Persists the waypoint list of the world currently joined. */
	public static void saveWaypoints(Minecraft mc) {
		EagRuntime.setStorage(WAYPOINT_STORAGE + "_" + currentWorldKey(mc), waypoints.toBytes());
	}

	/**
	 * A stable per-world key: the server address in multiplayer, the world name
	 * in singleplayer, so two worlds never share their waypoints.
	 */
	public static String currentWorldKey(Minecraft mc) {
		if (mc == null) {
			return "unknown";
		}
		if (mc.getCurrentServerData() != null) {
			String ip = mc.getCurrentServerData().serverIP;
			if (ip != null && ip.length() > 0) {
				return "server_" + sanitize(ip);
			}
		}
		if (mc.theWorld != null && mc.theWorld.getWorldInfo() != null) {
			String name = mc.theWorld.getWorldInfo().getWorldName();
			if (name != null && name.length() > 0) {
				return "world_" + sanitize(name);
			}
		}
		return "unknown";
	}

	private static String sanitize(String s) {
		StringBuilder sb = new StringBuilder(s.length());
		for (int i = 0, l = s.length(); i < l; ++i) {
			char c = s.charAt(i);
			sb.append(Character.isLetterOrDigit(c) ? c : '_');
		}
		return sb.toString();
	}

	public static XaeroMinimapWaypointList.Waypoint addWaypoint(Minecraft mc, String name, int x, int y, int z,
			int color, int dimension) {
		XaeroMinimapWaypointList.Waypoint w = new XaeroMinimapWaypointList.Waypoint(name, x, y, z, color, dimension);
		waypoints.add(w);
		saveWaypoints(mc);
		return w;
	}

	// ------------------------------------------------------------------
	// Key bindings
	// ------------------------------------------------------------------

	/** Debug key bindings (Debug tab: "Enable Debug Keybindings"). */
	public static void handleDebugKeys(Minecraft mc) {
		if (mc == null || mc.gameSettings == null) {
			return;
		}
		XaeroMinimapConfig cfg = mc.gameSettings.xaeroMinimapConfig;
		if (!cfg.enableDebugKeybindings) {
			return;
		}
		while (mc.gameSettings.keyBindXmToggle.isPressed()) {
			cfg.enabled = !cfg.enabled;
			if (!cfg.enabled) {
				releaseTexture(mc);
			}
			chat(mc, "Minimap: " + (cfg.enabled ? "ON" : "OFF"));
		}
		while (mc.gameSettings.keyBindXmZoom.isPressed()) {
			cfg.zoom = (cfg.zoom + 1) % 3;
			chat(mc, "Minimap zoom: " + XaeroMinimapRenderer.zoomLabel(cfg.zoom));
		}
		while (mc.gameSettings.keyBindXmWaypoint.isPressed()) {
			Entity view = mc.getRenderViewEntity();
			if (view != null && mc.theWorld != null) {
				loadWaypointsForCurrentWorld(mc);
				String name = HString.format("Waypoint %d", Integer.valueOf(waypoints.size() + 1));
				addWaypoint(mc, name, MathHelper.floor_double(view.posX), MathHelper.floor_double(view.posY),
						MathHelper.floor_double(view.posZ), 3, mc.theWorld.provider.getDimensionId());
				chat(mc, "Waypoint added: " + name);
			}
		}
	}

	private static void chat(Minecraft mc, String message) {
		if (mc.ingameGUI != null) {
			mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(
					EnumChatFormatting.AQUA + "[Xaero's Minimap] " + EnumChatFormatting.RESET + message));
		}
	}

	/** Opens the main config screen from a button or a key binding. */
	public static void openConfigScreen(Minecraft mc, GuiScreen parent) {
		mc.displayGuiScreen(new GuiXaeroMinimap(parent));
	}
}
