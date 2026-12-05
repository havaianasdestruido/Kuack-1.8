package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.HString;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderEnd;
import net.minecraft.world.WorldProviderHell;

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
 * Entry points the native engine calls to run the Xaero's Minimap port: the
 * per-frame map tick, the HUD pass, the in-world waypoint beams, the F3 debug
 * lines and the minimap key bindings. Everything is driven from the existing
 * render/tick loops - no threads, so this stays TeaVM compatible.
 *
 * <p>
 * The port is entirely client-side: it only reads the locally loaded chunks
 * and entities that the vanilla client already has, and it never sends a
 * packet of its own, so nothing about it reaches the server or other players.
 */
public class XaeroMinimapAPI {

	/** The map tile store (the port's region-texture store). */
	public static final XaeroMinimapMap map = new XaeroMinimapMap();
	/** The HUD renderer. */
	public static final XaeroMinimapRenderer renderer = new XaeroMinimapRenderer();

	/** Per-frame time budget for map tile sampling, in nanoseconds. */
	private static final long MAP_BUDGET_NANOS = 600000L;

	private static boolean worldAttached = false;

	/** Clears all map state (world unload / world change). */
	public static void resetWorld() {
		map.reset();
		worldAttached = false;
	}

	/** Marks the map tiles covering a changed block for resampling. */
	public static void onBlockChanged(int x, int z) {
		if (!worldAttached) {
			return;
		}
		map.markBlockDirty(x, z);
	}

	/**
	 * Per-frame work: keeps the resident tile ring around the player fresh,
	 * paced by {@link #MAP_BUDGET_NANOS}. Safe to call every frame.
	 */
	public static void tick(Minecraft mc) {
		if (mc == null || mc.theWorld == null || mc.gameSettings == null) {
			if (worldAttached) {
				resetWorld();
			}
			return;
		}
		XaeroMinimapConfig cfg = mc.gameSettings.xaeroMinimapConfig;
		if (!cfg.enableMinimap) {
			if (worldAttached) {
				resetWorld();
			}
			return;
		}
		worldAttached = true;
		map.update(mc, cfg, MAP_BUDGET_NANOS);
	}

	/** True when the minimap should draw this frame. */
	public static boolean shouldRender(Minecraft mc) {
		if (mc == null || mc.gameSettings == null || mc.theWorld == null || mc.thePlayer == null) {
			return false;
		}
		return mc.gameSettings.xaeroMinimapConfig.enableMinimap;
	}

	/** The HUD pass, called from {@code GuiIngame.renderGameOverlay}. */
	public static void renderMinimap(Minecraft mc, ScaledResolution sr) {
		if (!shouldRender(mc)) {
			return;
		}
		renderer.renderMinimap(mc, sr, mc.gameSettings.xaeroMinimapConfig, map);
	}

	/**
	 * The in-world waypoint beams, called from the world render pass with the
	 * camera already translated, so the coordinates are camera-relative.
	 */
	public static void renderWorld(Minecraft mc, double viewX, double viewY, double viewZ) {
		if (mc == null || mc.gameSettings == null || mc.theWorld == null) {
			return;
		}
		renderer.renderWaypointBeams(mc, mc.gameSettings.xaeroMinimapConfig, viewX, viewY, viewZ);
	}

	/**
	 * The "Xaero's Minimap" section on the F3 screen: the minimap's zoom, tile
	 * and radar state, so the port can be debugged like the mod's own F3 page.
	 */
	public static void appendF3Info(List<String> out, Minecraft mc) {
		if (mc == null || mc.gameSettings == null || mc.theWorld == null) {
			return;
		}
		XaeroMinimapConfig cfg = mc.gameSettings.xaeroMinimapConfig;
		if (!cfg.showF3Info) {
			return;
		}
		out.add("");
		out.add(EnumChatFormatting.GOLD + "Xaero's Minimap");
		out.add(HString.format("Minimap: %s, zoom %s blocks/px, %s",
				cfg.enableMinimap ? "visible" : "hidden",
				HString.format("%.1f", Float.valueOf(XaeroMinimapRenderer.getBlocksPerPixel(cfg))),
				cfg.minimapShape == XaeroMinimapConfig.SHAPE_SQUARE ? "square" : "circular"));
		out.add(HString.format("MapTiles: %d built, %d queued, %d us last tile",
				Integer.valueOf(map.statTilesBuilt), Integer.valueOf(map.statTilesQueued),
				Long.valueOf(map.statLastBuildNanos / 1000L)));
		out.add(HString.format("Radar: %s, waypoints: %d", cfg.entityRadar ? "on" : "off",
				Integer.valueOf(XaeroMinimapWaypoints.count())));
		if (cfg.debugProfiling) {
			out.add(HString.format("MapGen: %d tiles this session, revision %d",
					Integer.valueOf(map.statTilesBuilt), Integer.valueOf(map.getRevision())));
		}
	}

	/**
	 * Key bindings. The "Toggle Minimap" and "Cycle Cave Mode" keys are always
	 * live (the mod's default M / N binds); the debug bindings only when
	 * "Enable Debug Keybindings" is on, matching the mod's debug tab.
	 */
	public static void handleKeys(Minecraft mc) {
		if (mc == null || mc.gameSettings == null) {
			return;
		}
		XaeroMinimapConfig cfg = mc.gameSettings.xaeroMinimapConfig;
		while (mc.gameSettings.keyBindXmToggle.isPressed()) {
			cfg.enableMinimap = !cfg.enableMinimap;
			chat(mc, "[Xaero's Minimap] Minimap: " + (cfg.enableMinimap ? "enabled" : "disabled"));
		}
		while (mc.gameSettings.keyBindXmMenu.isPressed()) {
			chat(mc, "[Xaero's Minimap] Settings are in Options > Xaero's Minimap");
		}
		if (!cfg.enableDebugKeybindings) {
			return;
		}
		while (mc.gameSettings.keyBindXmCaveMode.isPressed()) {
			cfg.caveMaps = (cfg.caveMaps + 1) % 5;
			map.invalidateAll();
			String[] names = { "AUTO", "DISABLED", "CAVE ONLY", "DEPTH", "SURFACE" };
			chat(mc, "[Xaero's Minimap] Cave Maps: " + names[cfg.caveMaps]);
		}
		while (mc.gameSettings.keyBindXmWaypoint.isPressed()) {
			// quick waypoint at the player's position, the mod's default Y key
			addWaypointHere(mc, cfg);
		}
	}

	/** Creates a waypoint at the player's feet (the mod's quick-waypoint key). */
	public static XaeroMinimapWaypoints.Waypoint addWaypointHere(Minecraft mc, XaeroMinimapConfig cfg) {
		if (mc.thePlayer == null) {
			return null;
		}
		int x = (int) Math.floor(mc.thePlayer.posX);
		int y = (int) Math.floor(mc.thePlayer.posY);
		int z = (int) Math.floor(mc.thePlayer.posZ);
		int color = XaeroMinimapWaypoints.count() % XaeroMinimapWaypoints.COLOR_PALETTE.length;
		XaeroMinimapWaypoints.Waypoint wp = new XaeroMinimapWaypoints.Waypoint("Waypoint " + (XaeroMinimapWaypoints.count() + 1),
				x, y, z, color, 'N');
		if (!XaeroMinimapWaypoints.add(wp)) {
			chat(mc, "[Xaero's Minimap] Waypoint list is full (" + XaeroMinimapWaypoints.MAX_WAYPOINTS + ")");
			return null;
		}
		chat(mc, "[Xaero's Minimap] Waypoint created at " + x + ", " + y + ", " + z);
		return wp;
	}

	/** A name for the current dimension, as the minimap's info plate shows it. */
	public static String getDimensionName(World world) {
		if (world.provider instanceof WorldProviderHell) {
			return "Nether";
		} else if (world.provider instanceof WorldProviderEnd) {
			return "The End";
		}
		return "Overworld";
	}

	public static boolean isNether(World world) {
		return world.provider instanceof WorldProviderHell;
	}

	private static void chat(Minecraft mc, String msg) {
		if (mc.ingameGUI != null) {
			mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(EnumChatFormatting.GOLD + msg));
		}
	}
}
