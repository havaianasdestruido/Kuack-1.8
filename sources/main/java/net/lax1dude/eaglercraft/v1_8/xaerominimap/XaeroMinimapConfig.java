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
 * Option names, value labels and defaults follow the upstream Xaero's Minimap
 * 1.8.8 Forge config screens (the "Minimap Settings" list, its "Entity Radar
 * Settings" / "Waypoints" / "Chunk Grid" submenus, the "Minimap Presets"
 * submenu and the "Coordinates" / "Chunk Grid" / "Waypoints" tabs of the
 * main options screen). No upstream source files are bundled; this is the
 * port's own settings model mirroring the mod's option surface.
 *
 * <p>
 * Persistence uses the same options-file hook as
 * {@code EaglerDeferredConfig} and the Distant Horizons port: every field is
 * written as an {@code xm_*} line by {@link #writeOptions(PrintWriter)} and
 * restored by {@link #readOption(String, String)}.
 *
 * <p>
 * No threads or JVM-only APIs are used here, so this stays TeaVM compatible.
 */
public class XaeroMinimapConfig {

	// ------------------------------------------------------------------
	// Master switch and placement (the mod's "Minimap Settings" list)
	// ------------------------------------------------------------------

	/** The mod's "Enable Minimap" option. */
	public boolean enableMinimap = true;
	/** "Minimap At The Top Right" (the chart "Minimap Position" is its inverse). */
	public boolean minimapAtTopRight = true;
	/** "Minimap Size": 0 = Small, 1 = Medium, 2 = Large. */
	public int minimapSize = 1;
	/** "Minimap Opacity": 10 .. 100 percent. */
	public int minimapOpacity = 70;
	/** "Minimap Scale" (0 .. 100): shrink the bitmap before scaling it up again. */
	public int minimapScale = 100;
	/** "Background Opacity": 0 .. 100 percent. */
	public int backgroundOpacity = 100;
	/** "Minimap Shape": 0 = Circle, 1 = Square (the mod's circular default). */
	public int minimapShape = 0;
	/** "Show Minimap Border". */
	public boolean showMinimapBorder = true;
	/** "Rotate Minimap" - the mod's north-locked / rotating map. */
	public boolean rotateMinimap = false;
	/** "Keep North Up" (minimapCoordinates.keepNorthUp). */
	public boolean keepNorthUp = true;
	/** A small arrow above the minimap shows which way north is. */
	public boolean showNorthCompass = true;

	// ------------------------------------------------------------------
	// Coordinates submenu (upstream "Coordinates" settings tab)
	// ------------------------------------------------------------------

	/** "Coordinates Mode": 0 = Auto, 1 = Hidden, 2 = Always. */
	public int coordinatesMode = 0;
	/** "Show Overworld Coordinates In Nether". */
	public boolean showOverworldCoordsInNether = true;
	/** "Show Y Coordinate". */
	public boolean showYCoordinate = true;
	/** "Coordinates In Minimap Border". */
	public boolean coordinatesInMinimapBorder = false;

	// ------------------------------------------------------------------
	// The main "Minimap Settings" list
	// ------------------------------------------------------------------

	/** "Compile Custom Minimap Colors" (customColours). */
	public boolean customColors = false;
	/** "Enforce Weather". */
	public boolean enforceWeather = true;
	/** "Always Show Player Arrow". */
	public boolean alwaysShowPlayerArrow = true;
	/** "Hide Entities In Pushed Out Areas". */
	public boolean hideEntitiesInPushedOutAreas = true;

	// ------------------------------------------------------------------
	// Entity Radar Settings submenu
	// ------------------------------------------------------------------

	/** "Entity Radar Settings" master switch. */
	public boolean entityRadar = true;
	/** "Show Hostile Mobs Red Textures". */
	public boolean hostileMobsRedTextures = false;
	/** "Show Flames On Dangerous Mobs". */
	public boolean showFlamesOnDangerousMobs = true;
	/** "Entity Radar In Cave Mode". */
	public boolean entityRadarInCaveMode = true;
	/** "Show Flowers". */
	public boolean entityRadarShowFlowers = false;
	/** "Show Items". */
	public boolean entityRadarShowItems = true;

	// ------------------------------------------------------------------
	// Waypoints submenu
	// ------------------------------------------------------------------

	/** "Enable Waypoints" (an enabling master switch that fits the submenu). */
	public boolean enableWaypoints = true;
	/** "Show Waypoints On Minimap". */
	public boolean showWaypointsOnMinimap = true;
	/** "Show Waypoint Coordinates On Minimap". */
	public boolean showWaypointCoordsOnMinimap = false;
	/** "Show Waypoints In World". */
	public boolean showWaypointsInWorld = false;
	/** "Waypoint Scale": percent of the normal on-screen size. */
	public int waypointScale = 100;
	/** "Limit Waypoint Render Distance". */
	public boolean limitWaypointRenderDistance = false;
	/** "Waypoint Render Distance" in blocks, when the limit is on. */
	public int waypointRenderDistance = 256;
	/** "Debug Waypoints Mode" (the mod's waypoints.debug). */
	public boolean debugWaypointsMode = false;

	// ------------------------------------------------------------------
	// Chunk Grid submenu
	// ------------------------------------------------------------------

	/** "Chunk Grid" master switch (the mod's "Chunk Grid" settings tab). */
	public boolean chunkGrid = false;
	/** "Eyeline Mode": the grid fades in further out when looking at the horizon. */
	public boolean chunkGridEyeline = false;
	/** "Grid Color" index, see GRID_*. */
	public int chunkGridColor = 0;
	/** "Grid Opacity": 10 .. 100 percent. */
	public int chunkGridOpacity = 30;
	/** "Grid Scale": percent. */
	public int chunkGridScale = 100;

	// ------------------------------------------------------------------
	// Advanced Options submenu
	// ------------------------------------------------------------------

	/** "Cave Maps" (caveMaps) - the chunk slice the minimap samples from. */
	public int caveMaps = 0;
	/** "Cave Depth" (in blocks) for CAVE_MODE_DEPTH. */
	public int caveDepth = 20;
	/** Show the minimap info plate (dimension line, coordinates, waypoint labels). */
	public boolean showInfoPlate = true;
	/** "Show The Options Button" - whether the "XM" button is added next to FOV. */
	public boolean showOptionsButton = true;
	/** Debugging: draw timings on the minimap. */
	public boolean debugProfiling = false;
	/** Debugging: F3 screen section. */
	public boolean showF3Info = true;
	/** Debug: "Enable Debug Keybindings" (M toggles the map, N cycles cave modes). */
	public boolean enableDebugKeybindings = false;

	// ------------------------------------------------------------------
	// Enumerations (labels follow the upstream config screen)
	// ------------------------------------------------------------------

	/** Minimap Size */
	public static final int SIZE_SMALL = 0;
	public static final int SIZE_MEDIUM = 1;
	public static final int SIZE_LARGE = 2;

	/** Minimap Shape */
	public static final int SHAPE_CIRCLE = 0;
	public static final int SHAPE_SQUARE = 1;

	/** Coordinates Mode */
	public static final int COORDS_AUTO = 0;
	public static final int COORDS_HIDDEN = 1;
	public static final int COORDS_ALWAYS = 2;

	/** Cave Maps (which chunk slice the minimap samples) */
	public static final int CAVE_MODE_AUTO = 0;
	public static final int CAVE_MODE_DISABLED = 1;
	public static final int CAVE_MODE_CAVE_ONLY = 2;
	public static final int CAVE_MODE_DEPTH = 3;
	public static final int CAVE_MODE_SURFACE = 4;

	/** Grid Color */
	public static final int GRID_BLACK = 0;
	public static final int GRID_WHITE = 1;
	public static final int GRID_YELLOW = 2;
	public static final int GRID_RED = 3;
	public static final int GRID_BLUE = 4;
	public static final int GRID_GREEN = 5;

	/**
	 * Minimap size in pixels for the active size option. The upstream sizes are
	 * 120x120, 160x160 and 200x200 pixels in a 1080p GUI.
	 */
	public int getMinimapSizePx() {
		switch (minimapSize) {
		case SIZE_SMALL:
			return 120;
		case SIZE_LARGE:
			return 200;
		case SIZE_MEDIUM:
		default:
			return 160;
		}
	}

	/** Alpha byte (0 .. 255) for the "Minimap Opacity" percentage. */
	public int getMinimapAlpha() {
		int p = clampInt(minimapOpacity, 10, 100);
		return p * 255 / 100;
	}

	/** Alpha byte (0 .. 255) for the "Background Opacity" percentage. */
	public int getBackgroundAlpha() {
		return clampInt(backgroundOpacity, 0, 100) * 255 / 100;
	}

	/** Alpha byte (0 .. 255) for the "Grid Opacity" percentage. */
	public int getGridAlpha() {
		return clampInt(chunkGridOpacity, 10, 100) * 255 / 100;
	}

	/** Premultiplied RGB of the selected "Grid Color". */
	public int getGridColor() {
		switch (chunkGridColor) {
		case GRID_WHITE:
			return 0xFFFFFF;
		case GRID_YELLOW:
			return 0xFFFF55;
		case GRID_RED:
			return 0xFF5555;
		case GRID_BLUE:
			return 0x5555FF;
		case GRID_GREEN:
			return 0x55FF55;
		case GRID_BLACK:
		default:
			return 0x000000;
		}
	}

	/** True when the minimap renders as a rotating (north arrow) map. */
	public boolean isRotating() {
		return rotateMinimap && !keepNorthUp;
	}

	/**
	 * The Y level the minimap samples from for the current Cave Maps mode, or
	 * {@link Integer#MIN_VALUE} to let the resolver pick the surface.
	 */
	public int getFixedCaveSlice() {
		switch (caveMaps) {
		case CAVE_MODE_DEPTH:
			return clampInt(caveDepth, 0, 255);
		case CAVE_MODE_SURFACE:
			return 255;
		default:
			return Integer.MIN_VALUE;
		}
	}

	// ------------------------------------------------------------------
	// Persistence
	// ------------------------------------------------------------------

	public void readOption(String key, String value) {
		try {
			switch (key) {
			case "xmEnable":
				enableMinimap = value.equals("true");
				break;
			case "xmTopRight":
				minimapAtTopRight = value.equals("true");
				break;
			case "xmSize":
				minimapSize = clampInt(Integer.parseInt(value), 0, 2);
				break;
			case "xmOpacity":
				minimapOpacity = clampInt(Integer.parseInt(value), 10, 100);
				break;
			case "xmScale":
				minimapScale = clampInt(Integer.parseInt(value), 0, 100);
				break;
			case "xmBgOpacity":
				backgroundOpacity = clampInt(Integer.parseInt(value), 0, 100);
				break;
			case "xmShape":
				minimapShape = clampInt(Integer.parseInt(value), 0, 1);
				break;
			case "xmBorder":
				showMinimapBorder = value.equals("true");
				break;
			case "xmRotate":
				rotateMinimap = value.equals("true");
				break;
			case "xmKeepNorthUp":
				keepNorthUp = value.equals("true");
				break;
			case "xmNorthCompass":
				showNorthCompass = value.equals("true");
				break;
			case "xmCoordsMode":
				coordinatesMode = clampInt(Integer.parseInt(value), 0, 2);
				break;
			case "xmOverworldCoordsNether":
				showOverworldCoordsInNether = value.equals("true");
				break;
			case "xmShowY":
				showYCoordinate = value.equals("true");
				break;
			case "xmCoordsInBorder":
				coordinatesInMinimapBorder = value.equals("true");
				break;
			case "xmCustomColors":
				customColors = value.equals("true");
				break;
			case "xmEnforceWeather":
				enforceWeather = value.equals("true");
				break;
			case "xmAlwaysPlayerArrow":
				alwaysShowPlayerArrow = value.equals("true");
				break;
			case "xmHideEntitiesPushedOut":
				hideEntitiesInPushedOutAreas = value.equals("true");
				break;
			case "xmEntityRadar":
				entityRadar = value.equals("true");
				break;
			case "xmHostileRed":
				hostileMobsRedTextures = value.equals("true");
				break;
			case "xmDangerFlames":
				showFlamesOnDangerousMobs = value.equals("true");
				break;
			case "xmRadarInCave":
				entityRadarInCaveMode = value.equals("true");
				break;
			case "xmShowFlowers":
				entityRadarShowFlowers = value.equals("true");
				break;
			case "xmShowItems":
				entityRadarShowItems = value.equals("true");
				break;
			case "xmEnableWaypoints":
				enableWaypoints = value.equals("true");
				break;
			case "xmWaypointsOnMinimap":
				showWaypointsOnMinimap = value.equals("true");
				break;
			case "xmWaypointCoords":
				showWaypointCoordsOnMinimap = value.equals("true");
				break;
			case "xmWaypointsInWorld":
				showWaypointsInWorld = value.equals("true");
				break;
			case "xmWaypointScale":
				waypointScale = clampInt(Integer.parseInt(value), 25, 100);
				break;
			case "xmWaypointDistanceLimit":
				limitWaypointRenderDistance = value.equals("true");
				break;
			case "xmWaypointDistance":
				waypointRenderDistance = clampInt(Integer.parseInt(value), 16, 4096);
				break;
			case "xmDebugWaypoints":
				debugWaypointsMode = value.equals("true");
				break;
			case "xmChunkGrid":
				chunkGrid = value.equals("true");
				break;
			case "xmGridEyeline":
				chunkGridEyeline = value.equals("true");
				break;
			case "xmGridColor":
				chunkGridColor = clampInt(Integer.parseInt(value), 0, 5);
				break;
			case "xmGridOpacity":
				chunkGridOpacity = clampInt(Integer.parseInt(value), 10, 100);
				break;
			case "xmGridScale":
				chunkGridScale = clampInt(Integer.parseInt(value), 25, 100);
				break;
			case "xmCaveMaps":
				caveMaps = clampInt(Integer.parseInt(value), 0, 4);
				break;
			case "xmCaveDepth":
				caveDepth = clampInt(Integer.parseInt(value), 0, 255);
				break;
			case "xmInfoPlate":
				showInfoPlate = value.equals("true");
				break;
			case "xmOptionsButton":
				showOptionsButton = value.equals("true");
				break;
			case "xmDebugProfiling":
				debugProfiling = value.equals("true");
				break;
			case "xmF3Info":
				showF3Info = value.equals("true");
				break;
			case "xmDebugKeys":
				enableDebugKeybindings = value.equals("true");
				break;
			case "xmWaypointList":
				XaeroMinimapWaypoints.readOption(value);
				break;
			default:
				break;
			}
		} catch (NumberFormatException ignored) {
		}
	}

	public void writeOptions(PrintWriter output) {
		output.println("xmEnable:" + enableMinimap);
		output.println("xmTopRight:" + minimapAtTopRight);
		output.println("xmSize:" + minimapSize);
		output.println("xmOpacity:" + minimapOpacity);
		output.println("xmScale:" + minimapScale);
		output.println("xmBgOpacity:" + backgroundOpacity);
		output.println("xmShape:" + minimapShape);
		output.println("xmBorder:" + showMinimapBorder);
		output.println("xmRotate:" + rotateMinimap);
		output.println("xmKeepNorthUp:" + keepNorthUp);
		output.println("xmNorthCompass:" + showNorthCompass);
		output.println("xmCoordsMode:" + coordinatesMode);
		output.println("xmOverworldCoordsNether:" + showOverworldCoordsInNether);
		output.println("xmShowY:" + showYCoordinate);
		output.println("xmCoordsInBorder:" + coordinatesInMinimapBorder);
		output.println("xmCustomColors:" + customColors);
		output.println("xmEnforceWeather:" + enforceWeather);
		output.println("xmAlwaysPlayerArrow:" + alwaysShowPlayerArrow);
		output.println("xmHideEntitiesPushedOut:" + hideEntitiesInPushedOutAreas);
		output.println("xmEntityRadar:" + entityRadar);
		output.println("xmHostileRed:" + hostileMobsRedTextures);
		output.println("xmDangerFlames:" + showFlamesOnDangerousMobs);
		output.println("xmRadarInCave:" + entityRadarInCaveMode);
		output.println("xmShowFlowers:" + entityRadarShowFlowers);
		output.println("xmShowItems:" + entityRadarShowItems);
		output.println("xmEnableWaypoints:" + enableWaypoints);
		output.println("xmWaypointsOnMinimap:" + showWaypointsOnMinimap);
		output.println("xmWaypointCoords:" + showWaypointCoordsOnMinimap);
		output.println("xmWaypointsInWorld:" + showWaypointsInWorld);
		output.println("xmWaypointScale:" + waypointScale);
		output.println("xmWaypointDistanceLimit:" + limitWaypointRenderDistance);
		output.println("xmWaypointDistance:" + waypointRenderDistance);
		output.println("xmDebugWaypoints:" + debugWaypointsMode);
		output.println("xmChunkGrid:" + chunkGrid);
		output.println("xmGridEyeline:" + chunkGridEyeline);
		output.println("xmGridColor:" + chunkGridColor);
		output.println("xmGridOpacity:" + chunkGridOpacity);
		output.println("xmGridScale:" + chunkGridScale);
		output.println("xmCaveMaps:" + caveMaps);
		output.println("xmCaveDepth:" + caveDepth);
		output.println("xmInfoPlate:" + showInfoPlate);
		output.println("xmOptionsButton:" + showOptionsButton);
		output.println("xmDebugProfiling:" + debugProfiling);
		output.println("xmF3Info:" + showF3Info);
		output.println("xmDebugKeys:" + enableDebugKeybindings);
		output.println("xmWaypointList:" + XaeroMinimapWaypoints.writeOption());
	}

	/** Resets every field to the upstream config defaults. */
	public void resetToDefaults() {
		XaeroMinimapConfig def = new XaeroMinimapConfig();
		this.enableMinimap = def.enableMinimap;
		this.minimapAtTopRight = def.minimapAtTopRight;
		this.minimapSize = def.minimapSize;
		this.minimapOpacity = def.minimapOpacity;
		this.minimapScale = def.minimapScale;
		this.backgroundOpacity = def.backgroundOpacity;
		this.minimapShape = def.minimapShape;
		this.showMinimapBorder = def.showMinimapBorder;
		this.rotateMinimap = def.rotateMinimap;
		this.keepNorthUp = def.keepNorthUp;
		this.showNorthCompass = def.showNorthCompass;
		this.coordinatesMode = def.coordinatesMode;
		this.showOverworldCoordsInNether = def.showOverworldCoordsInNether;
		this.showYCoordinate = def.showYCoordinate;
		this.coordinatesInMinimapBorder = def.coordinatesInMinimapBorder;
		this.customColors = def.customColors;
		this.enforceWeather = def.enforceWeather;
		this.alwaysShowPlayerArrow = def.alwaysShowPlayerArrow;
		this.hideEntitiesInPushedOutAreas = def.hideEntitiesInPushedOutAreas;
		this.entityRadar = def.entityRadar;
		this.hostileMobsRedTextures = def.hostileMobsRedTextures;
		this.showFlamesOnDangerousMobs = def.showFlamesOnDangerousMobs;
		this.entityRadarInCaveMode = def.entityRadarInCaveMode;
		this.entityRadarShowFlowers = def.entityRadarShowFlowers;
		this.entityRadarShowItems = def.entityRadarShowItems;
		this.enableWaypoints = def.enableWaypoints;
		this.showWaypointsOnMinimap = def.showWaypointsOnMinimap;
		this.showWaypointCoordsOnMinimap = def.showWaypointCoordsOnMinimap;
		this.showWaypointsInWorld = def.showWaypointsInWorld;
		this.waypointScale = def.waypointScale;
		this.limitWaypointRenderDistance = def.limitWaypointRenderDistance;
		this.waypointRenderDistance = def.waypointRenderDistance;
		this.debugWaypointsMode = def.debugWaypointsMode;
		this.chunkGrid = def.chunkGrid;
		this.chunkGridEyeline = def.chunkGridEyeline;
		this.chunkGridColor = def.chunkGridColor;
		this.chunkGridOpacity = def.chunkGridOpacity;
		this.chunkGridScale = def.chunkGridScale;
		this.caveMaps = def.caveMaps;
		this.caveDepth = def.caveDepth;
		this.showInfoPlate = def.showInfoPlate;
		this.showOptionsButton = def.showOptionsButton;
		this.debugProfiling = def.debugProfiling;
		this.showF3Info = def.showF3Info;
		this.enableDebugKeybindings = def.enableDebugKeybindings;
	}

	static int clampInt(int v, int min, int max) {
		return v < min ? min : (v > max ? max : v);
	}
}
