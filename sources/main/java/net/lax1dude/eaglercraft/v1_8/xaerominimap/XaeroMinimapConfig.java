package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.io.PrintWriter;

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
 * Settings model for the Xaero's Minimap port.
 *
 * <p>
 * Option names and defaults follow the upstream mod's config screens
 * (Minimap Settings, Entity Radar Settings, Waypoints and the miscellaneous
 * "Settings" page of Xaero's Minimap for 1.8.9). No upstream source files are
 * bundled; this is the port's own settings model mirroring the mod's option
 * surface, exactly like {@code DistantHorizonsConfig} does for Distant
 * Horizons.
 *
 * <p>
 * Persistence uses the same options-file hook as the rest of the client: every
 * field is written as an {@code xm_*} line by {@link #writeOptions(PrintWriter)}
 * and restored by {@link #readOption(String, String)}.
 *
 * <p>
 * No threads or JVM-only APIs are used here, so this stays TeaVM compatible.
 */
public class XaeroMinimapConfig {

	// ------------------------------------------------------------------
	// Minimap Settings (the main config screen)
	// ------------------------------------------------------------------

	/** Minimap: ON/OFF */
	public boolean enabled = true;
	/** Position: see POS_* */
	public int position = POS_TOP_LEFT;
	/** Size, in GUI pixels (48 .. 240) */
	public int size = 120;
	/** Zoom: 0 = 0.5x, 1 = 1x, 2 = 2x (see ZOOM_*) */
	public int zoom = 1;
	/** Shape: 0 = Square, 1 = Circle */
	public int shape = SHAPE_SQUARE;
	/** Rotating Minimap (north-up when off) */
	public boolean rotating = false;
	/** Show Coordinates under the map */
	public boolean showCoordinates = true;
	/** Show Chunk Grid overlay */
	public boolean showChunkGrid = false;
	/** Show Slime Chunks overlay */
	public boolean showSlimeChunks = false;
	/** Cave Mode: slice the map at the player's Y instead of the surface */
	public boolean caveMode = false;

	// ------------------------------------------------------------------
	// Entity Radar Settings
	// ------------------------------------------------------------------

	/** Show Entities on the minimap */
	public boolean showEntities = true;
	/** Show Hostile Entities */
	public boolean showHostileEntities = true;
	/** Show Passive Entities */
	public boolean showPassiveEntities = false;
	/** Show Items */
	public boolean showItems = false;
	/** Show Other Players */
	public boolean showPlayers = true;
	/** Entity Radar Range, in blocks (16 .. 128) */
	public int entityRadarRange = 64;
	/** Show Entity Radar Icons (coloured dots) */
	public boolean entityIcons = true;

	// ------------------------------------------------------------------
	// Waypoints
	// ------------------------------------------------------------------

	/** Show Waypoints */
	public boolean showWaypoints = true;
	/** Show Waypoint Names */
	public boolean showWaypointNames = true;
	/** Show Waypoint Distances */
	public boolean showWaypointDistances = true;
	/** Create A Waypoint On Death */
	public boolean deathWaypoint = true;
	/** Waypoint Dot Size (1 .. 5) */
	public int waypointDotSize = 3;
	/** Show Waypoint Coordinates (in the waypoint list and on the map) */
	public boolean showWaypointCoordinates = true;

	// ------------------------------------------------------------------
	// Settings (miscellaneous page)
	// ------------------------------------------------------------------

	/** Show Compass (N/E/S/W around the map) */
	public boolean showCompass = true;
	/** Show Border */
	public boolean showBorder = true;
	/** Background Opacity (0 .. 100) */
	public int backgroundOpacity = 70;
	/** Map Update Interval, in milliseconds (50 .. 2000) */
	public int updateInterval = 250;
	/** Smooth Texture Filtering (bilinear instead of nearest) */
	public boolean smoothTextures = false;
	/** Show Biome Name under the map */
	public boolean showBiome = false;
	/** Show The Minimap In The Pause Menu Screens */
	public boolean showInMenus = false;
	/** Show The Minimap While The F3 Debug Screen Is Open */
	public boolean showDuringDebug = true;

	/** Show The Minimap Options Button next to the FOV slider in the options screen */
	public boolean showOptionsButtonInMinecraftUi = true;

	// ------------------------------------------------------------------
	// Debug
	// ------------------------------------------------------------------

	/** Debugging: show the minimap section on the F3 screen */
	public boolean showF3Info = true;
	/** Debugging: show the rebuild time of the last map update */
	public boolean showUpdateTime = true;
	/** Debugging: show the number of sampled columns per update */
	public boolean showSampleCount = false;
	/** Debugging: tint the map with the raw block map colours */
	public boolean debugMapColors = false;
	/** Debugging: enable the debug keybindings (see XaeroMinimapAPI) */
	public boolean enableDebugKeybindings = false;

	// ------------------------------------------------------------------
	// Enumerations
	// ------------------------------------------------------------------

	/** Position */
	public static final int POS_TOP_LEFT = 0;
	public static final int POS_TOP_RIGHT = 1;
	public static final int POS_BOTTOM_LEFT = 2;
	public static final int POS_BOTTOM_RIGHT = 3;
	public static final int POS_COUNT = 4;

	/** Zoom levels, as blocks covered by one map pixel. */
	public static final int ZOOM_HALF = 0;
	public static final int ZOOM_NORMAL = 1;
	public static final int ZOOM_DOUBLE = 2;

	/** Shape */
	public static final int SHAPE_SQUARE = 0;
	public static final int SHAPE_CIRCLE = 1;

	/** Side length, in pixels, of the map texture the minimap renders from. */
	public static final int TEXTURE_SIZE = 128;

	/** Milliseconds actually used between two map rebuilds. */
	public int getUpdateIntervalMs() {
		int i = updateInterval;
		if (i < 50) {
			i = 50;
		} else if (i > 2000) {
			i = 2000;
		}
		return i;
	}

	/** Clamped minimap size, in GUI pixels. */
	public int getClampedSize() {
		int s = size;
		if (s < 48) {
			s = 48;
		} else if (s > 240) {
			s = 240;
		}
		return s;
	}

	/**
	 * How many blocks one minimap pixel covers at the current zoom level:
	 * 0.5x shows half a block per pixel (closer in), 2x covers two blocks per
	 * pixel (further out), matching the mod's zoom presets.
	 */
	public float getBlocksPerPixel() {
		switch (zoom) {
		case ZOOM_HALF:
			return 0.5F;
		case ZOOM_DOUBLE:
			return 2.0F;
		default:
			return 1.0F;
		}
	}

	/** The radius covered by the map texture, in blocks. */
	public float getMapRadiusBlocks() {
		return (TEXTURE_SIZE * 0.5F) * getBlocksPerPixel();
	}

	public boolean isCircular() {
		return shape == SHAPE_CIRCLE;
	}

	// ------------------------------------------------------------------
	// Persistence
	// ------------------------------------------------------------------

	public void readOption(String key, String value) {
		try {
			switch (key) {
			case "xmEnabled":
				enabled = value.equals("true");
				break;
			case "xmPosition":
				position = clampInt(Integer.parseInt(value), 0, POS_COUNT - 1);
				break;
			case "xmSize":
				size = clampInt(Integer.parseInt(value), 48, 240);
				break;
			case "xmZoom":
				zoom = clampInt(Integer.parseInt(value), ZOOM_HALF, ZOOM_DOUBLE);
				break;
			case "xmShape":
				shape = clampInt(Integer.parseInt(value), 0, 1);
				break;
			case "xmRotating":
				rotating = value.equals("true");
				break;
			case "xmShowCoordinates":
				showCoordinates = value.equals("true");
				break;
			case "xmShowChunkGrid":
				showChunkGrid = value.equals("true");
				break;
			case "xmShowSlimeChunks":
				showSlimeChunks = value.equals("true");
				break;
			case "xmCaveMode":
				caveMode = value.equals("true");
				break;
			case "xmShowEntities":
				showEntities = value.equals("true");
				break;
			case "xmShowHostileEntities":
				showHostileEntities = value.equals("true");
				break;
			case "xmShowPassiveEntities":
				showPassiveEntities = value.equals("true");
				break;
			case "xmShowItems":
				showItems = value.equals("true");
				break;
			case "xmShowPlayers":
				showPlayers = value.equals("true");
				break;
			case "xmEntityRadarRange":
				entityRadarRange = clampInt(Integer.parseInt(value), 16, 128);
				break;
			case "xmEntityIcons":
				entityIcons = value.equals("true");
				break;
			case "xmShowWaypoints":
				showWaypoints = value.equals("true");
				break;
			case "xmShowWaypointNames":
				showWaypointNames = value.equals("true");
				break;
			case "xmShowWaypointDistances":
				showWaypointDistances = value.equals("true");
				break;
			case "xmDeathWaypoint":
				deathWaypoint = value.equals("true");
				break;
			case "xmWaypointDotSize":
				waypointDotSize = clampInt(Integer.parseInt(value), 1, 5);
				break;
			case "xmShowWaypointCoordinates":
				showWaypointCoordinates = value.equals("true");
				break;
			case "xmShowCompass":
				showCompass = value.equals("true");
				break;
			case "xmShowBorder":
				showBorder = value.equals("true");
				break;
			case "xmBackgroundOpacity":
				backgroundOpacity = clampInt(Integer.parseInt(value), 0, 100);
				break;
			case "xmUpdateInterval":
				updateInterval = clampInt(Integer.parseInt(value), 50, 2000);
				break;
			case "xmSmoothTextures":
				smoothTextures = value.equals("true");
				break;
			case "xmShowBiome":
				showBiome = value.equals("true");
				break;
			case "xmShowInMenus":
				showInMenus = value.equals("true");
				break;
			case "xmShowOptionsButton":
				showOptionsButtonInMinecraftUi = value.equals("true");
				break;
			case "xmShowDuringDebug":
				showDuringDebug = value.equals("true");
				break;
			case "xmShowF3Info":
				showF3Info = value.equals("true");
				break;
			case "xmShowUpdateTime":
				showUpdateTime = value.equals("true");
				break;
			case "xmShowSampleCount":
				showSampleCount = value.equals("true");
				break;
			case "xmDebugMapColors":
				debugMapColors = value.equals("true");
				break;
			case "xmDebugKeys":
				enableDebugKeybindings = value.equals("true");
				break;
			default:
				break;
			}
		} catch (NumberFormatException ex) {
			// a corrupted options file must never stop the game from starting
		}
	}

	public void writeOptions(PrintWriter output) {
		output.println("xmEnabled:" + enabled);
		output.println("xmPosition:" + position);
		output.println("xmSize:" + size);
		output.println("xmZoom:" + zoom);
		output.println("xmShape:" + shape);
		output.println("xmRotating:" + rotating);
		output.println("xmShowCoordinates:" + showCoordinates);
		output.println("xmShowChunkGrid:" + showChunkGrid);
		output.println("xmShowSlimeChunks:" + showSlimeChunks);
		output.println("xmCaveMode:" + caveMode);
		output.println("xmShowEntities:" + showEntities);
		output.println("xmShowHostileEntities:" + showHostileEntities);
		output.println("xmShowPassiveEntities:" + showPassiveEntities);
		output.println("xmShowItems:" + showItems);
		output.println("xmShowPlayers:" + showPlayers);
		output.println("xmEntityRadarRange:" + entityRadarRange);
		output.println("xmEntityIcons:" + entityIcons);
		output.println("xmShowWaypoints:" + showWaypoints);
		output.println("xmShowWaypointNames:" + showWaypointNames);
		output.println("xmShowWaypointDistances:" + showWaypointDistances);
		output.println("xmDeathWaypoint:" + deathWaypoint);
		output.println("xmWaypointDotSize:" + waypointDotSize);
		output.println("xmShowWaypointCoordinates:" + showWaypointCoordinates);
		output.println("xmShowCompass:" + showCompass);
		output.println("xmShowBorder:" + showBorder);
		output.println("xmBackgroundOpacity:" + backgroundOpacity);
		output.println("xmUpdateInterval:" + updateInterval);
		output.println("xmSmoothTextures:" + smoothTextures);
		output.println("xmShowBiome:" + showBiome);
		output.println("xmShowInMenus:" + showInMenus);
		output.println("xmShowOptionsButton:" + showOptionsButtonInMinecraftUi);
		output.println("xmShowDuringDebug:" + showDuringDebug);
		output.println("xmShowF3Info:" + showF3Info);
		output.println("xmShowUpdateTime:" + showUpdateTime);
		output.println("xmShowSampleCount:" + showSampleCount);
		output.println("xmDebugMapColors:" + debugMapColors);
		output.println("xmDebugKeys:" + enableDebugKeybindings);
	}

	/** Resets every field to the mod's default configuration. */
	public void resetToDefaults() {
		XaeroMinimapConfig def = new XaeroMinimapConfig();
		this.enabled = def.enabled;
		this.position = def.position;
		this.size = def.size;
		this.zoom = def.zoom;
		this.shape = def.shape;
		this.rotating = def.rotating;
		this.showCoordinates = def.showCoordinates;
		this.showChunkGrid = def.showChunkGrid;
		this.showSlimeChunks = def.showSlimeChunks;
		this.caveMode = def.caveMode;
		this.showEntities = def.showEntities;
		this.showHostileEntities = def.showHostileEntities;
		this.showPassiveEntities = def.showPassiveEntities;
		this.showItems = def.showItems;
		this.showPlayers = def.showPlayers;
		this.entityRadarRange = def.entityRadarRange;
		this.entityIcons = def.entityIcons;
		this.showWaypoints = def.showWaypoints;
		this.showWaypointNames = def.showWaypointNames;
		this.showWaypointDistances = def.showWaypointDistances;
		this.deathWaypoint = def.deathWaypoint;
		this.waypointDotSize = def.waypointDotSize;
		this.showWaypointCoordinates = def.showWaypointCoordinates;
		this.showCompass = def.showCompass;
		this.showBorder = def.showBorder;
		this.backgroundOpacity = def.backgroundOpacity;
		this.updateInterval = def.updateInterval;
		this.smoothTextures = def.smoothTextures;
		this.showBiome = def.showBiome;
		this.showInMenus = def.showInMenus;
		this.showOptionsButtonInMinecraftUi = def.showOptionsButtonInMinecraftUi;
		this.showDuringDebug = def.showDuringDebug;
		this.showF3Info = def.showF3Info;
		this.showUpdateTime = def.showUpdateTime;
		this.showSampleCount = def.showSampleCount;
		this.debugMapColors = def.debugMapColors;
		this.enableDebugKeybindings = def.enableDebugKeybindings;
	}

	private static int clampInt(int v, int min, int max) {
		return v < min ? min : (v > max ? max : v);
	}
}
