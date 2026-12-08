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
 * GENERATED FILE - do not edit by hand. Edit scripts/minimap/config_spec.py and run
 * scripts/minimap/gen_minimap_config.py instead.
 *
 * <p>
 * Settings model for the built-in Xaero's Minimap (1.8.8) port. Option names,
 * value labels, defaults and tooltips follow the upstream mod's settings
 * screens. No upstream code or binaries are bundled.
 *
 * <p>
 * Persistence uses the same options-file hook as {@code DistantHorizonsConfig}:
 * every field is written as an {@code xm*} line by {@link #writeOptions(PrintWriter)}
 * and restored by {@link #readOption(String, String)}. No threads or JVM-only
 * APIs are used, so the model stays TeaVM compatible.
 */
public class MinimapConfig {

	// Option groups (submenus)
	public static final int GROUP_MAIN = 0;
	public static final int GROUP_VIEW = 1;
	public static final int GROUP_BLOCK_MAP = 2;
	public static final int GROUP_CAVE = 3;
	public static final int GROUP_RADAR = 4;
	public static final int GROUP_OVERLAYS = 5;
	public static final int GROUP_WAYPOINTS = 6;
	public static final int GROUP_INFO = 7;
	public static final int GROUP_MISC = 8;

	public static final int TYPE_BOOL = 0, TYPE_ENUM = 1, TYPE_INT = 2, TYPE_FLOAT = 3,
			TYPE_STRING = 4, TYPE_ACTION = 5;
	public static final int FMT_RAW = 0;
	public static final int FMT_PERCENT = 1;
	public static final int FMT_AUTO = 2;
	public static final int FMT_UNLIMITED = 3;
	public static final int FMT_NEVER = 4;
	public static final int FMT_MS = 5;
	public static final int FMT_BLOCKS = 6;
	public static final int FMT_CHUNKS = 7;
	public static final int FMT_MULT = 8;
	public static final int FMT_OFF = 9;
	public static final int FMT_NONE_ITEM = 10;

	public static final int SHAPE_SQUARE = 0, SHAPE_CIRCLE = 1;
	public static final int COLOR_ACCURATE = 0, COLOR_VANILLA = 1;
	public static final int SLOPES_3D = 0, SLOPES_2D = 1, SLOPES_LEGACY = 2, SLOPES_OFF = 3;
	public static final int FRAME_DEFAULT = 0, FRAME_COLORED = 1, FRAME_THIN = 2, FRAME_OFF = 3;
	public static final int MAIN_ARROW = 0, MAIN_DOT = 1, MAIN_CROSSHAIR = 2;
	public static final int OVER_NEVER = 0, OVER_LIST = 1, OVER_ALWAYS = 2;
	public static final int COMPASS_OFF = 0, COMPASS_FRAME = 1, COMPASS_MAP = 2;
	public static final int POS_TOP_LEFT = 0, POS_TOP_RIGHT = 1, POS_BOTTOM_RIGHT = 2,
			POS_BOTTOM_LEFT = 3, POS_CUSTOM = 4;
	public static final int DIST_OFF = 0, DIST_LOOKING = 1, DIST_ALL = 2;
	public static final int MULTI_OFF = 0, MULTI_SNEAK = 1, MULTI_ALWAYS = 2;
	public static final int PUSH_NORMAL = 0, PUSH_SCREEN_HEIGHT = 1, PUSH_OFF = 2;
	public static final int LIGHT_BLOCK = 0, LIGHT_SKY = 1, LIGHT_BOTH = 2, LIGHT_ALL = 3;
	public static final int ALIGN_LEFT = 0, ALIGN_CENTER = 1, ALIGN_RIGHT = 2;
	public static final int HIDE_OFF = 0, HIDE_PARTIAL = 1, HIDE_FULL = 2;
	public static final int CAT_PLAYERS = 0, CAT_FRIENDLY = 1, CAT_HOSTILE = 2, CAT_TAMED = 3,
			CAT_ITEMS = 4, CAT_OTHER = 5, CAT_COUNT = 6;
	public static final int RADAR_PRESET_CUSTOM = 0, RADAR_PRESET_PLAYERS = 1,
			RADAR_PRESET_PLAYERS_HOSTILE = 2, RADAR_PRESET_ALL = 3, RADAR_PRESET_COUNT = 4;

	/** Vanilla chat colors, indexed 0..15. */
	public static final int[] CHAT_COLOR_RGB = new int[] { 0x000000, 0x0000AA, 0x00AA00, 0x00AAAA,
			0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA, 0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,
			0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF };

	/** Waypoint / radar palette: darker chat colors brightened so they read on a dark map. */
	public static final int[] WAYPOINT_COLOR_RGB = new int[] { 0x1A1A1A, 0x3333FF, 0x00AA00, 0x00AAAA,
			0xCC2222, 0xBB33CC, 0xFFAA00, 0xAAAAAA, 0x666666, 0x5555FF, 0x55FF55, 0x55FFFF,
			0xFF4444, 0xFF55FF, 0xFFFF55, 0xFFFFFF };

	private static final float[] ZOOM_FACTORS = new float[] { 0.5F, 1.0F, 1.5F, 2.0F, 3.0F };
	private static final float[] CAVE_ZOOM_FACTORS = new float[] { 1.0F, 1.25F, 1.5F, 2.0F, 3.0F };
	private static final float[] ENLARGED_ZOOM_FACTORS = new float[] { 0.5F, 0.25F, 0.5F, 1.0F, 1.5F };
	private static final long[] UPDATE_BUDGET_NANOS = new long[] { 400000L, 900000L, 1800000L, 3500000L };

	// Option IDs
	public static final int OPT_MINIMAP_ENABLED = 1000;
	public static final int OPT_SAFE_MODE = 1001;
	public static final int OPT_RADAR_ENABLED = 1002;
	public static final int OPT_CAVE_MAPS = 1003;
	public static final int OPT_DISPLAY_WAYPOINTS = 1004;
	public static final int OPT_INGAME_WAYPOINTS = 1005;
	public static final int OPT_MINIMAP_SIZE = 1006;
	public static final int OPT_LOCK_NORTH = 1007;
	public static final int OPT_MINIMAP_SHAPE = 1008;
	public static final int OPT_ZOOM = 1009;
	public static final int OPT_OPACITY = 1010;
	public static final int OPT_LIGHTING = 1011;
	public static final int OPT_CAVE_ZOOM = 1012;
	public static final int OPT_UI_SCALE = 1013;
	public static final int OPT_FRAME_STYLE = 1014;
	public static final int OPT_FRAME_COLOR = 1015;
	public static final int OPT_CENTER_ENLARGED = 1016;
	public static final int OPT_ZOOM_OUT_ENLARGED = 1017;
	public static final int OPT_ZOOM_ENLARGED = 1018;
	public static final int OPT_KEEP_ROTATION_ENLARGED = 1019;
	public static final int OPT_ENLARGED_TOGGLE = 1020;
	public static final int OPT_HIDE_UNDER_F3 = 1021;
	public static final int OPT_HIDE_UNDER_SCREEN = 1022;
	public static final int OPT_BOSS_HEALTH_PUSH_BOX = 1023;
	public static final int OPT_AVOID_HUD_PLAYER = 1024;
	public static final int OPT_BLOCK_COLORS = 1025;
	public static final int OPT_BIOMES_VANILLA = 1026;
	public static final int OPT_TERRAIN_DEPTH = 1027;
	public static final int OPT_TERRAIN_SLOPES = 1028;
	public static final int OPT_BLOCK_TRANSPARENCY = 1029;
	public static final int OPT_SHOW_FLOWERS = 1030;
	public static final int OPT_DISPLAY_REDSTONE = 1031;
	public static final int OPT_DISPLAY_STAINED_GLASS = 1032;
	public static final int OPT_ADJUST_HEIGHT_SHORT_BLOCKS = 1033;
	public static final int OPT_ANTI_ALIASING = 1034;
	public static final int OPT_BIOME_BLENDING = 1035;
	public static final int OPT_UNDISCOVERED_OPACITY = 1036;
	public static final int OPT_LIGHT_OVERLAY = 1037;
	public static final int OPT_LIGHT_OVERLAY_TYPE = 1038;
	public static final int OPT_LIGHT_OVERLAY_MIN_LIGHT = 1039;
	public static final int OPT_LIGHT_OVERLAY_MAX_LIGHT = 1040;
	public static final int OPT_LIGHT_OVERLAY_COLOR = 1041;
	public static final int OPT_AUTO_CAVE_MODE = 1042;
	public static final int OPT_CAVE_ROOF_SIZE = 1043;
	public static final int OPT_CAVE_DEPTH = 1044;
	public static final int OPT_CAVE_TOGGLE_TIMER_MS = 1045;
	public static final int OPT_LEGIBLE_CAVE_MAPS = 1046;
	public static final int OPT_MANUAL_CAVE_START_Y = 1047;
	public static final int OPT_RADAR_PRESET = 1048;
	public static final int OPT_ENTITY_AMOUNT = 1049;
	public static final int OPT_ENTITY_HEIGHT_LIMIT = 1050;
	public static final int OPT_ENTITY_DEPTH = 1051;
	public static final int OPT_START_FADING_AT = 1052;
	public static final int OPT_DOTS_SIZE = 1053;
	public static final int OPT_DOTS_STYLE = 1054;
	public static final int OPT_SMOOTH_DOTS = 1055;
	public static final int OPT_MAIN_ENTITY_AS = 1056;
	public static final int OPT_MAIN_ENTITY_DOT_SIZE = 1057;
	public static final int OPT_ARROW_SCALE = 1058;
	public static final int OPT_ARROW_COLOR = 1059;
	public static final int OPT_ARROW_OPACITY = 1060;
	public static final int OPT_ALWAYS_ENTITY_NAMETAGS = 1061;
	public static final int OPT_RENDER_OVER_FRAME = 1062;
	public static final int OPT_RADAR_ITEM_FRAMES = 1063;
	public static final int OPT_HIDE_INVISIBLE_ENTITIES = 1064;
	public static final int OPT_CHUNK_GRID = 1065;
	public static final int OPT_SLIME_CHUNKS = 1066;
	public static final int OPT_CHUNK_GRID_LINE_WIDTH = 1067;
	public static final int OPT_COMPASS_LOCATION = 1068;
	public static final int OPT_COMPASS_OVER_WAYPOINTS = 1069;
	public static final int OPT_COMPASS_OVER_EVERYTHING = 1070;
	public static final int OPT_COMPASS_SCALE = 1071;
	public static final int OPT_COMPASS_COLOR = 1072;
	public static final int OPT_NORTH_COMPASS_COLOR = 1073;
	public static final int OPT_DEATHPOINTS = 1074;
	public static final int OPT_KEEP_OLD_DEATHPOINTS = 1075;
	public static final int OPT_DELETE_REACHED_DEATHPOINTS = 1076;
	public static final int OPT_SWITCH_TO_AUTO_ON_DEATH = 1077;
	public static final int OPT_RENDER_ALL_WP_SETS = 1078;
	public static final int OPT_WAYPOINTS_BOTTOM = 1079;
	public static final int OPT_HIDE_WP_COORDS = 1080;
	public static final int OPT_SHOW_DISTANCE = 1081;
	public static final int OPT_MULTIPLE_WAYPOINT_INFO = 1082;
	public static final int OPT_ALWAYS_SHOW_DISTANCE = 1083;
	public static final int OPT_WAYPOINT_NAME_ABOVE_DISTANCE = 1084;
	public static final int OPT_WAYPOINTS_SCALE = 1085;
	public static final int OPT_WAYPOINTS_CLOSE_SCALE = 1086;
	public static final int OPT_WAYPOINTS_CLAMP_DEPTH = 1087;
	public static final int OPT_WAYPOINTS_NAME_SCALE = 1088;
	public static final int OPT_WAYPOINTS_DISTANCE_SCALE = 1089;
	public static final int OPT_ON_MAP_WP_SCALE = 1090;
	public static final int OPT_WAYPOINT_OPACITY_INGAME = 1091;
	public static final int OPT_WAYPOINT_OPACITY_MAP = 1092;
	public static final int OPT_WAYPOINTS_MAX_DISTANCE = 1093;
	public static final int OPT_WAYPOINTS_MIN_DISTANCE = 1094;
	public static final int OPT_DIMENSION_SCALED_MAX_DISTANCE = 1095;
	public static final int OPT_DISTANCE_ANGLE_H = 1096;
	public static final int OPT_DISTANCE_ANGLE_V = 1097;
	public static final int OPT_AUTO_CONVERT_KM = 1098;
	public static final int OPT_WAYPOINT_DISTANCE_PRECISION = 1099;
	public static final int OPT_CROSS_DIMENSIONAL_TP = 1100;
	public static final int OPT_TEMP_WAYPOINTS_GLOBAL = 1101;
	public static final int OPT_PARTIAL_Y_TELEPORTATION = 1102;
	public static final int OPT_DEFAULT_TELEPORT_COMMAND = 1103;
	public static final int OPT_DISPLAY_COORDS = 1104;
	public static final int OPT_DISPLAY_BIOME = 1105;
	public static final int OPT_DISPLAY_LIGHT_LEVEL = 1106;
	public static final int OPT_LIGHT_LEVEL_TYPE = 1107;
	public static final int OPT_SHOW_TIME = 1108;
	public static final int OPT_SHOW_REAL_TIME = 1109;
	public static final int OPT_SHOW_ANGLES = 1110;
	public static final int OPT_SHOW_DIMENSION = 1111;
	public static final int OPT_SHOW_WEATHER = 1112;
	public static final int OPT_SHOW_CHUNK_COORDS = 1113;
	public static final int OPT_SHOW_OVERWORLD_COORDS = 1114;
	public static final int OPT_SHOW_CUSTOM_SUB_WORLD = 1115;
	public static final int OPT_SHOW_LIGHT_OVERLAY_INDICATOR = 1116;
	public static final int OPT_SHOW_MANUAL_CAVE_INDICATOR = 1117;
	public static final int OPT_INFO_TEXT_ALIGN = 1118;
	public static final int OPT_INFO_BACKGROUND = 1119;
	public static final int OPT_INFO_BACKGROUND_OPACITY = 1120;
	public static final int OPT_INFO_TEXT_COLOR = 1121;
	public static final int OPT_SHOW_OPTIONS_BUTTON = 1122;
	public static final int OPT_FAIR_PLAY = 1123;
	public static final int OPT_HIDE_I_PS_WORLD_NAMES = 1124;
	public static final int OPT_PERSIST_MAP_DATA = 1125;
	public static final int OPT_UPDATE_BUDGET_LEVEL = 1126;
	public static final int OPT_MINIMAP_ITEM = 1127;
	public static final int OPT_CLEAR_MAP_CACHE_ACTION = 1128;
	public static final int OPT_POSITION_PRESET = 1129;
	public static final int OPT_CUSTOM_X = 1130;
	public static final int OPT_CUSTOM_Y = 1131;

	// Persisted fields
	/** gui.xaero_minimap */
	public boolean minimapEnabled = true;
	/** gui.xaero_safe_mode */
	public boolean safeMode = false;
	/** gui.xaero_entity_radar */
	public boolean radarEnabled = true;
	/** gui.xaero_cave_maps */
	public boolean caveMaps = true;
	/** gui.xaero_display_waypoints */
	public boolean displayWaypoints = true;
	/** gui.xaero_ingame_waypoints */
	public boolean ingameWaypoints = true;
	/** gui.xaero_minimap_size */
	public int minimapSize = 0;
	/** gui.xaero_lock_north */
	public boolean lockNorth = false;
	/** gui.xaero_minimap_shape */
	public int minimapShape = 0;
	/** gui.xaero_zoom */
	public int zoom = 1;
	/** gui.xaero_opacity */
	public int opacity = 100;
	/** gui.xaero_lighting */
	public boolean lighting = true;
	/** gui.xaero_cave_zoom */
	public int caveZoom = 0;
	/** gui.xaero_ui_scale */
	public int uiScale = 0;
	/** gui.xaero_minimap_frame */
	public int frameStyle = 0;
	/** gui.xaero_minimap_frame_color */
	public int frameColor = 0;
	/** gui.xaero_centered_enlarged */
	public boolean centerEnlarged = false;
	/** gui.xaero_zoomed_out_enlarged */
	public boolean zoomOutEnlarged = false;
	/** gui.xaero_zoom_on_enlarge */
	public int zoomEnlarged = 0;
	/** gui.xaero_keep_enlarged_minimap_unlocked */
	public boolean keepRotationEnlarged = false;
	/** gui.xaero_enlarged_minimap_a_toggle */
	public boolean enlargedToggle = false;
	/** gui.xaero_hide_minimap_under_f3 */
	public boolean hideUnderF3 = false;
	/** gui.xaero_hide_minimap_under_screen */
	public boolean hideUnderScreen = false;
	/** gui.xaero_pushbox_boss_health */
	public int bossHealthPushBox = 1;
	/** minimap.option.avoidHudPlayer */
	public boolean avoidHudPlayer = true;
	/** gui.xaero_block_colours */
	public int blockColors = 0;
	/** gui.xaero_biomes_vanilla */
	public boolean biomesVanilla = true;
	/** gui.xaero_terrain_depth */
	public boolean terrainDepth = true;
	/** gui.xaero_terrain_slopes */
	public int terrainSlopes = 0;
	/** gui.xaero_block_transparency */
	public boolean blockTransparency = true;
	/** gui.xaero_show_flowers */
	public boolean showFlowers = true;
	/** gui.xaero_display_redstone */
	public boolean displayRedstone = false;
	/** gui.xaero_display_stained_glass */
	public boolean displayStainedGlass = true;
	/** gui.xaero_adjust_height_for_carpetlike_blocks */
	public boolean adjustHeightShortBlocks = true;
	/** gui.xaero_antialiasing */
	public boolean antiAliasing = false;
	/** gui.xaero_biome_blending */
	public boolean biomeBlending = true;
	/** gui.xaero_minimap_undiscovered_opacity */
	public int undiscoveredOpacity = 85;
	/** gui.xaero_light_overlay */
	public boolean lightOverlay = false;
	/** gui.xaero_light_overlay_type */
	public int lightOverlayType = 0;
	/** gui.xaero_light_overlay_min_light */
	public int lightOverlayMinLight = 0;
	/** gui.xaero_light_overlay_max_light */
	public int lightOverlayMaxLight = 7;
	/** gui.xaero_light_overlay_color */
	public int lightOverlayColor = 12;
	/** gui.xaero_mm_auto_cave_mode */
	public boolean autoCaveMode = true;
	/** gui.xaero_roof */
	public int caveRoofSize = 3;
	/** gui.xaero_cave_maps_depth */
	public int caveDepth = 10;
	/** gui.xaero_cave_mode_toggle_timer */
	public int caveToggleTimerMs = 1000;
	/** gui.xaero_legible_cave_maps */
	public boolean legibleCaveMaps = true;
	/** gui.xaero_manual_cave_mode_start */
	public int manualCaveStartY = 0;
	/** minimap.option.radarPreset */
	public int radarPreset = 0;
	/** gui.xaero_entity_amount */
	public int entityAmount = 100;
	/** gui.xaero_height_limit */
	public int entityHeightLimit = 30;
	/** gui.xaero_entity_depth */
	public boolean entityDepth = true;
	/** gui.xaero_start_fading_at */
	public int startFadingAt = 0;
	/** gui.xaero_dots_size */
	public int dotsSize = 2;
	/** gui.xaero_dots_style */
	public int dotsStyle = 0;
	/** gui.xaero_smooth_dots */
	public boolean smoothDots = true;
	/** gui.xaero_main_entity_as */
	public int mainEntityAs = 0;
	/** gui.xaero_main_entity_dot_size */
	public int mainEntityDotSize = 2;
	/** gui.xaero_arrow_scale */
	public int arrowScale = 100;
	/** gui.xaero_arrow_colour */
	public int arrowColor = 12;
	/** gui.xaero_player_arrow_opacity */
	public int arrowOpacity = 100;
	/** gui.xaero_always_entity_nametags */
	public boolean alwaysEntityNametags = false;
	/** gui.xaero_radar_render_over_minimap */
	public int renderOverFrame = 0;
	/** gui.xaero_radar_item_frames */
	public boolean radarItemFrames = true;
	/** gui.xaero_hide_invisible_entities */
	public boolean hideInvisibleEntities = false;
	/** gui.xaero_chunkgrid */
	public boolean chunkGrid = false;
	/** gui.xaero_slime_chunks */
	public boolean slimeChunks = false;
	/** gui.xaero_chunk_grid_line_width */
	public int chunkGridLineWidth = 1;
	/** gui.xaero_compass */
	public int compassLocation = 1;
	/** gui.xaero_compass_over_wp */
	public boolean compassOverWaypoints = false;
	/** gui.xaero_compass_over_everything */
	public boolean compassOverEverything = false;
	/** gui.xaero_compass_scale2 */
	public int compassScale = 100;
	/** gui.xaero_compass_color */
	public int compassColor = 0;
	/** gui.xaero_north_compass_color */
	public int northCompassColor = 12;
	/** gui.xaero_deathpoints */
	public boolean deathpoints = true;
	/** gui.xaero_old_deathpoints */
	public boolean keepOldDeathpoints = true;
	/** gui.xaero_delete_reached_deathpoints */
	public boolean deleteReachedDeathpoints = false;
	/** gui.xaero_switch_to_auto_on_death */
	public boolean switchToAutoOnDeath = true;
	/** gui.xaero_render_all_wp_sets */
	public boolean renderAllWpSets = false;
	/** gui.xaero_waypoints_bottom */
	public boolean waypointsBottom = false;
	/** gui.xaero_hide_wp_coords */
	public boolean hideWpCoords = false;
	/** gui.xaero_show_distance */
	public int showDistance = 1;
	/** gui.xaero_multiple_waypoint_info */
	public int multipleWaypointInfo = 0;
	/** gui.xaero_always_show_distance */
	public boolean alwaysShowDistance = false;
	/** gui.xaero_waypoint_names */
	public boolean waypointNameAboveDistance = true;
	/** gui.xaero_waypoints_scale */
	public int waypointsScale = 250;
	/** gui.xaero_ingame_waypoint_close_scale */
	public int waypointsCloseScale = 100;
	/** gui.xaero_waypoints_clamp_depth */
	public int waypointsClampDepth = 0;
	/** gui.xaero_waypoints_name_scale */
	public int waypointsNameScale = 50;
	/** gui.xaero_waypoints_distance_scale */
	public int waypointsDistanceScale = 80;
	/** gui.xaero_waypoint_onmap_scale */
	public int onMapWpScale = 0;
	/** gui.xaero_waypoint_opacity_ingame */
	public int waypointOpacityIngame = 80;
	/** gui.xaero_waypoint_opacity_map */
	public int waypointOpacityMap = 100;
	/** gui.xaero_waypoints_distance */
	public int waypointsMaxDistance = 0;
	/** gui.xaero_waypoints_distance_min */
	public int waypointsMinDistance = 0;
	/** gui.xaero_dimension_scaled_max_waypoint_distance */
	public boolean dimensionScaledMaxDistance = true;
	/** gui.xaero_waypoint_distance_visibility_angle */
	public int distanceAngleH = 60;
	/** gui.xaero_waypoint_distance_vertical_visibility_angle */
	public int distanceAngleV = 60;
	/** gui.xaero_auto_convert_wp_distance_km */
	public int autoConvertKm = 1000;
	/** gui.xaero_waypoint_distance_precision */
	public int waypointDistancePrecision = 1;
	/** gui.xaero_cross_tp */
	public boolean crossDimensionalTp = false;
	/** gui.xaero_temp_waypoints_global */
	public boolean tempWaypointsGlobal = true;
	/** gui.xaero_partial_y_teleportation */
	public boolean partialYTeleportation = false;
	/** gui.xaero_teleport_default_command */
	public String defaultTeleportCommand = "/tp {x} {y} {z}";
	/** gui.xaero_display_coords */
	public boolean displayCoords = true;
	/** gui.xaero_current_biome */
	public boolean displayBiome = false;
	/** gui.xaero_show_light_level */
	public boolean displayLightLevel = false;
	/** gui.xaero_light_overlay_type */
	public int lightLevelType = 0;
	/** gui.xaero_show_time */
	public int showTime = 0;
	/** gui.xaero_infodisplay_real_time */
	public int showRealTime = 0;
	/** gui.xaero_show_angles */
	public boolean showAngles = false;
	/** gui.xaero_show_dimension_name */
	public boolean showDimension = false;
	/** gui.xaero_weather_display */
	public boolean showWeather = false;
	/** gui.xaero_infodisplay_chunk_coords */
	public boolean showChunkCoords = false;
	/** gui.xaero_infodisplay_overworld_coords */
	public boolean showOverworldCoords = false;
	/** gui.xaero_infodisplay_custom_sub_world */
	public boolean showCustomSubWorld = true;
	/** gui.xaero_infodisplay_light_overlay_indicator */
	public boolean showLightOverlayIndicator = true;
	/** gui.xaero_infodisplay_manual_cave_mode_indicator */
	public boolean showManualCaveIndicator = true;
	/** gui.xaero_minimap_text_align */
	public int infoTextAlign = 1;
	/** gui.xaero_dropdown_info_display_background_color */
	public boolean infoBackground = true;
	/** gui.xaero_info_display_background_opacity */
	public int infoBackgroundOpacity = 40;
	/** gui.xaero_dropdown_info_display_text_color */
	public int infoTextColor = 15;
	/** minimap.option.showOptionsButton */
	public boolean showOptionsButton = true;
	/** minimap.option.fairPlay */
	public boolean fairPlay = false;
	/** gui.xaero_hide_world_names */
	public int hideIPsWorldNames = 1;
	/** minimap.option.persistMapData */
	public boolean persistMapData = true;
	/** minimap.option.updateBudget */
	public int updateBudgetLevel = 2;
	/** gui.xaero_minimap_item */
	public String minimapItem = "-";
	/** minimap.option.position */
	public int positionPreset = 1;
	/** minimap.option.customX */
	public int customX = -1;
	/** minimap.option.customY */
	public int customY = -1;

	/** Per-category entity radar configuration. */
	public static class RadarCategory {
		public final String nameKey;
		public final boolean hasUntamedColor;
		public boolean enabled;
		public int color;
		public int untamedColor;
		public int icons;
		public int names;
		public int iconScale;
		public int nameScale;

		public RadarCategory(String nameKey, boolean hasUntamedColor, boolean enabled, int color,
				int icons, int names) {
			this.nameKey = nameKey;
			this.hasUntamedColor = hasUntamedColor;
			this.enabled = enabled;
			this.color = color;
			this.untamedColor = 14;
			this.icons = icons;
			this.names = names;
			this.iconScale = 100;
			this.nameScale = 100;
		}

		public void copyFrom(RadarCategory o) {
			this.enabled = o.enabled;
			this.color = o.color;
			this.untamedColor = o.untamedColor;
			this.icons = o.icons;
			this.names = o.names;
			this.iconScale = o.iconScale;
			this.nameScale = o.nameScale;
		}
	}

	public final RadarCategory[] radar = new RadarCategory[] {
			new RadarCategory("gui.xaero_players", false, true, 15, 1, 1),
			new RadarCategory("gui.xaero_mobs", false, true, 14, 0, 0),
			new RadarCategory("gui.xaero_hostile", false, true, 4, 0, 0),
			new RadarCategory("gui.xaero_tamed", true, true, 11, 0, 0),
			new RadarCategory("gui.xaero_items", false, true, 12, 0, 0),
			new RadarCategory("gui.xaero_other", false, false, 13, 0, 0),
	};

	// Transient per-session state (not persisted in options.txt)
	public transient boolean manualCaveActive = false;
	public transient boolean enlargedToggledOn = false;
	public transient int editCategory = CAT_PLAYERS;

	/** Static metadata describing one configurable row on a settings screen. */
	public static final class OptionDef {
		public final int id;
		public final int group;
		public final int type;
		public final String labelKey;
		public final String tooltipKey;
		public final float min;
		public final float max;
		public final float def;
		public final int steps;
		public final int format;
		public final String[] enumValueKeys;
		public final boolean needsRescan;
		public final String action;

		OptionDef(int id, int group, int type, String labelKey, String tooltipKey, float min, float max,
				float def, int steps, int format, String[] enumValueKeys, boolean needsRescan, String action) {
			this.id = id;
			this.group = group;
			this.type = type;
			this.labelKey = labelKey;
			this.tooltipKey = tooltipKey;
			this.min = min;
			this.max = max;
			this.def = def;
			this.steps = steps;
			this.format = format;
			this.enumValueKeys = enumValueKeys;
			this.needsRescan = needsRescan;
			this.action = action;
		}
	}

	private static final String[] ENUM_0 = new String[] { "gui.xaero_minimap_shape_square", "gui.xaero_minimap_shape_circle" };
	private static final String[] ENUM_1 = new String[] { "minimap.value.zoom.05", "minimap.value.zoom.10", "minimap.value.zoom.15", "minimap.value.zoom.20", "minimap.value.zoom.30" };
	private static final String[] ENUM_2 = new String[] { "options.off", "minimap.value.caveZoom.125", "minimap.value.caveZoom.15", "minimap.value.caveZoom.20", "minimap.value.caveZoom.30" };
	private static final String[] ENUM_3 = new String[] { "gui.xaero_minimap_frame_default", "gui.xaero_minimap_frame_colored_thick", "gui.xaero_minimap_frame_colored_thin", "options.off" };
	private static final String[] ENUM_4 = new String[] { "gui.xaero_black", "gui.xaero_dark_blue", "gui.xaero_dark_green", "gui.xaero_dark_aqua", "gui.xaero_dark_red", "gui.xaero_dark_purple", "gui.xaero_gold", "gui.xaero_gray", "gui.xaero_dark_gray", "gui.xaero_blue", "gui.xaero_green", "gui.xaero_aqua", "gui.xaero_red", "gui.xaero_purple", "gui.xaero_yellow", "gui.xaero_white" };
	private static final String[] ENUM_5 = new String[] { "gui.xaero_zoom_on_enlarge_auto", "minimap.value.zoom.025", "minimap.value.zoom.05", "minimap.value.zoom.10", "minimap.value.zoom.15" };
	private static final String[] ENUM_6 = new String[] { "gui.xaero_pushbox_normal", "gui.xaero_pushbox_screen_height", "options.off" };
	private static final String[] ENUM_7 = new String[] { "gui.xaero_accurate", "gui.xaero_vanilla" };
	private static final String[] ENUM_8 = new String[] { "gui.xaero_slopes_default_3d", "gui.xaero_slopes_default_2d", "gui.xaero_slopes_legacy", "options.off" };
	private static final String[] ENUM_9 = new String[] { "gui.xaero_light_block", "gui.xaero_light_sky", "gui.xaero_light_both2" };
	private static final String[] ENUM_10 = new String[] { "minimap.value.radarPreset.custom", "minimap.value.radarPreset.players", "minimap.value.radarPreset.playersHostile", "minimap.value.radarPreset.all" };
	private static final String[] ENUM_11 = new String[] { "gui.xaero_dots_style_default", "gui.xaero_dots_style_legacy" };
	private static final String[] ENUM_12 = new String[] { "gui.xaero_arrow", "gui.xaero_dot", "gui.xaero_crosshair" };
	private static final String[] ENUM_13 = new String[] { "gui.xaero_radar_over_map_never", "gui.xaero_radar_over_map_list", "gui.xaero_radar_over_map_always" };
	private static final String[] ENUM_14 = new String[] { "options.off", "gui.xaero_minimap_compass_on_frame", "gui.xaero_minimap_compass_inside_frame" };
	private static final String[] ENUM_15 = new String[] { "options.off", "gui.xaero_looking_at", "gui.xaero_all" };
	private static final String[] ENUM_16 = new String[] { "options.off", "gui.xaero_while_sneaking", "gui.xaero_multiple_waypoints_always" };
	private static final String[] ENUM_17 = new String[] { "gui.xaero_light_block", "gui.xaero_light_sky", "gui.xaero_light_both2", "gui.xaero_light_all" };
	private static final String[] ENUM_18 = new String[] { "options.off", "gui.xaero_24h", "gui.xaero_12h" };
	private static final String[] ENUM_19 = new String[] { "gui.xaero_left", "gui.xaero_center", "gui.xaero_right" };
	private static final String[] ENUM_20 = new String[] { "options.off", "gui.xaero_partial", "gui.xaero_full" };
	private static final String[] ENUM_21 = new String[] { "minimap.value.budget.minimal", "minimap.value.budget.low", "minimap.value.budget.balanced", "minimap.value.budget.high" };
	private static final String[] ENUM_22 = new String[] { "gui.xaero_preset_topleft", "gui.xaero_preset_topright", "gui.xaero_preset_bottom_right", "gui.xaero_preset_bottom_left", "minimap.value.position.custom" };
	public static final String[] CHAT_COLOR_KEYS = new String[] { "gui.xaero_black", "gui.xaero_dark_blue", "gui.xaero_dark_green", "gui.xaero_dark_aqua", "gui.xaero_dark_red", "gui.xaero_dark_purple", "gui.xaero_gold", "gui.xaero_gray", "gui.xaero_dark_gray", "gui.xaero_blue", "gui.xaero_green", "gui.xaero_aqua", "gui.xaero_red", "gui.xaero_purple", "gui.xaero_yellow", "gui.xaero_white" };
	public static final String[] LIST_ALWAYS_KEYS = new String[] { "gui.xaero_names_off", "gui.xaero_names_list", "gui.xaero_names_always" };

	public static final OptionDef[] OPTIONS = new OptionDef[] {
			new OptionDef(1000, 0, TYPE_BOOL, "gui.xaero_minimap", "minimap.tooltip.minimapEnabled", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1001, 0, TYPE_BOOL, "gui.xaero_safe_mode", "gui.xaero_safe_mode_box", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1002, 0, TYPE_BOOL, "gui.xaero_entity_radar", "minimap.tooltip.radarEnabled", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1003, 0, TYPE_BOOL, "gui.xaero_cave_maps", "gui.xaero_box_cave_maps2", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1004, 0, TYPE_BOOL, "gui.xaero_display_waypoints", "minimap.tooltip.displayWaypoints", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1005, 0, TYPE_BOOL, "gui.xaero_ingame_waypoints", "minimap.tooltip.ingameWaypoints", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1006, 1, TYPE_INT, "gui.xaero_minimap_size", "gui.xaero_box_minimap_size", 0.0F, 300.0F, 0.0F, 30, FMT_AUTO, null, false, null),
			new OptionDef(1007, 1, TYPE_BOOL, "gui.xaero_lock_north", "minimap.tooltip.lockNorth", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1008, 1, TYPE_ENUM, "gui.xaero_minimap_shape", "minimap.tooltip.shape", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, ENUM_0, false, null),
			new OptionDef(1009, 1, TYPE_ENUM, "gui.xaero_zoom", "minimap.tooltip.zoom", 0.0F, 4.0F, 1.0F, 1, FMT_RAW, ENUM_1, false, null),
			new OptionDef(1010, 1, TYPE_INT, "gui.xaero_opacity", "minimap.tooltip.opacity", 10.0F, 100.0F, 100.0F, 90, FMT_PERCENT, null, false, null),
			new OptionDef(1011, 1, TYPE_BOOL, "gui.xaero_lighting", "minimap.tooltip.lighting", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, true, null),
			new OptionDef(1012, 1, TYPE_ENUM, "gui.xaero_cave_zoom", "gui.xaero_box_cave_zoom", 0.0F, 4.0F, 0.0F, 1, FMT_RAW, ENUM_2, false, null),
			new OptionDef(1013, 1, TYPE_INT, "gui.xaero_ui_scale", "gui.xaero_box_ui_scale", 0.0F, 4.0F, 0.0F, 4, FMT_AUTO, null, false, null),
			new OptionDef(1014, 1, TYPE_ENUM, "gui.xaero_minimap_frame", "minimap.tooltip.frameStyle", 0.0F, 3.0F, 0.0F, 1, FMT_RAW, ENUM_3, false, null),
			new OptionDef(1015, 1, TYPE_ENUM, "gui.xaero_minimap_frame_color", "gui.xaero_box_minimap_frame_color", 0.0F, 15.0F, 0.0F, 1, FMT_RAW, ENUM_4, false, null),
			new OptionDef(1016, 1, TYPE_BOOL, "gui.xaero_centered_enlarged", "minimap.tooltip.centerEnlarged", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1017, 1, TYPE_BOOL, "gui.xaero_zoomed_out_enlarged", "minimap.tooltip.zoomOutEnlarged", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1018, 1, TYPE_ENUM, "gui.xaero_zoom_on_enlarge", "minimap.tooltip.zoomEnlarged", 0.0F, 4.0F, 0.0F, 1, FMT_RAW, ENUM_5, false, null),
			new OptionDef(1019, 1, TYPE_BOOL, "gui.xaero_keep_enlarged_minimap_unlocked", "gui.xaero_box_keep_enlarged_minimap_unlocked", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1020, 1, TYPE_BOOL, "gui.xaero_enlarged_minimap_a_toggle", "gui.xaero_box_enlarged_minimap_a_toggle", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1021, 1, TYPE_BOOL, "gui.xaero_hide_minimap_under_f3", "gui.xaero_box_hide_minimap_under_f3", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1022, 1, TYPE_BOOL, "gui.xaero_hide_minimap_under_screen", "gui.xaero_box_hide_minimap_under_screen", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1023, 1, TYPE_ENUM, "gui.xaero_pushbox_boss_health", "gui.xaero_box_pushbox_boss_health", 0.0F, 2.0F, 1.0F, 1, FMT_RAW, ENUM_6, false, null),
			new OptionDef(1024, 1, TYPE_BOOL, "minimap.option.avoidHudPlayer", "minimap.tooltip.avoidHudPlayer", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1025, 2, TYPE_ENUM, "gui.xaero_block_colours", "minimap.tooltip.blockColors", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, ENUM_7, true, null),
			new OptionDef(1026, 2, TYPE_BOOL, "gui.xaero_biomes_vanilla", "minimap.tooltip.biomesVanilla", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, true, null),
			new OptionDef(1027, 2, TYPE_BOOL, "gui.xaero_terrain_depth", "minimap.tooltip.terrainDepth", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1028, 2, TYPE_ENUM, "gui.xaero_terrain_slopes", "minimap.tooltip.terrainSlopes", 0.0F, 3.0F, 0.0F, 1, FMT_RAW, ENUM_8, false, null),
			new OptionDef(1029, 2, TYPE_BOOL, "gui.xaero_block_transparency", "minimap.tooltip.blockTransparency", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, true, null),
			new OptionDef(1030, 2, TYPE_BOOL, "gui.xaero_show_flowers", "minimap.tooltip.showFlowers", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, true, null),
			new OptionDef(1031, 2, TYPE_BOOL, "gui.xaero_display_redstone", "minimap.tooltip.displayRedstone", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, true, null),
			new OptionDef(1032, 2, TYPE_BOOL, "gui.xaero_display_stained_glass", "minimap.tooltip.displayStainedGlass", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, true, null),
			new OptionDef(1033, 2, TYPE_BOOL, "gui.xaero_adjust_height_for_carpetlike_blocks", "gui.xaero_box_adjust_height_for_carpetlike_blocks", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, true, null),
			new OptionDef(1034, 2, TYPE_BOOL, "gui.xaero_antialiasing", "minimap.tooltip.antiAliasing", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1035, 2, TYPE_BOOL, "gui.xaero_biome_blending", "gui.xaero_box_biome_blending", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, true, null),
			new OptionDef(1036, 2, TYPE_INT, "gui.xaero_minimap_undiscovered_opacity", "gui.xaero_box_minimap_undiscovered_opacity", 0.0F, 100.0F, 85.0F, 100, FMT_PERCENT, null, false, null),
			new OptionDef(1037, 2, TYPE_BOOL, "gui.xaero_light_overlay", "gui.xaero_box_light_overlay_type", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1038, 2, TYPE_ENUM, "gui.xaero_light_overlay_type", "gui.xaero_box_light_overlay_type", 0.0F, 2.0F, 0.0F, 1, FMT_RAW, ENUM_9, false, null),
			new OptionDef(1039, 2, TYPE_INT, "gui.xaero_light_overlay_min_light", "minimap.tooltip.lightOverlayMin", 0.0F, 15.0F, 0.0F, 15, FMT_RAW, null, false, null),
			new OptionDef(1040, 2, TYPE_INT, "gui.xaero_light_overlay_max_light", "minimap.tooltip.lightOverlayMax", 0.0F, 15.0F, 7.0F, 15, FMT_RAW, null, false, null),
			new OptionDef(1041, 2, TYPE_ENUM, "gui.xaero_light_overlay_color", "minimap.tooltip.lightOverlayColor", 0.0F, 15.0F, 12.0F, 1, FMT_RAW, ENUM_4, false, null),
			new OptionDef(1042, 3, TYPE_BOOL, "gui.xaero_mm_auto_cave_mode", "gui.xaero_mm_box_auto_cave_mode", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1043, 3, TYPE_INT, "gui.xaero_roof", "gui.xaero_box_cave_maps2", 1.0F, 11.0F, 3.0F, 5, FMT_CHUNKS, null, false, null),
			new OptionDef(1044, 3, TYPE_INT, "gui.xaero_cave_maps_depth", "minimap.tooltip.caveDepth", 1.0F, 32.0F, 10.0F, 31, FMT_BLOCKS, null, false, null),
			new OptionDef(1045, 3, TYPE_INT, "gui.xaero_cave_mode_toggle_timer", "gui.xaero_box_cave_mode_toggle_timer", 0.0F, 5000.0F, 1000.0F, 20, FMT_MS, null, false, null),
			new OptionDef(1046, 3, TYPE_BOOL, "gui.xaero_legible_cave_maps", "gui.xaero_box_legible_cave_maps", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1047, 3, TYPE_INT, "gui.xaero_manual_cave_mode_start", "gui.xaero_box_manual_cave_mode_start", 0.0F, 255.0F, 0.0F, 255, FMT_AUTO, null, false, null),
			new OptionDef(1048, 4, TYPE_ENUM, "minimap.option.radarPreset", "minimap.tooltip.radarPreset", 0.0F, 3.0F, 0.0F, 1, FMT_RAW, ENUM_10, false, null),
			new OptionDef(1049, 4, TYPE_INT, "gui.xaero_entity_amount", "gui.xaero_box_entity_amount", 10.0F, 1000.0F, 100.0F, 99, FMT_RAW, null, false, null),
			new OptionDef(1050, 4, TYPE_INT, "gui.xaero_height_limit", "gui.xaero_box_height_limit", 0.0F, 255.0F, 30.0F, 51, FMT_UNLIMITED, null, false, null),
			new OptionDef(1051, 4, TYPE_BOOL, "gui.xaero_entity_depth", "gui.xaero_box_entity_depth", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1052, 4, TYPE_INT, "gui.xaero_start_fading_at", "gui.xaero_box_start_fading_at", 0.0F, 64.0F, 0.0F, 64, FMT_AUTO, null, false, null),
			new OptionDef(1053, 4, TYPE_INT, "gui.xaero_dots_size", "minimap.tooltip.dotsSize", 1.0F, 6.0F, 2.0F, 5, FMT_RAW, null, false, null),
			new OptionDef(1054, 4, TYPE_ENUM, "gui.xaero_dots_style", "minimap.tooltip.dotsStyle", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, ENUM_11, false, null),
			new OptionDef(1055, 4, TYPE_BOOL, "gui.xaero_smooth_dots", "minimap.tooltip.smoothDots", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1056, 4, TYPE_ENUM, "gui.xaero_main_entity_as", "minimap.tooltip.mainEntityAs", 0.0F, 2.0F, 0.0F, 1, FMT_RAW, ENUM_12, false, null),
			new OptionDef(1057, 4, TYPE_INT, "gui.xaero_main_entity_dot_size", "minimap.tooltip.mainEntityDotSize", 1.0F, 6.0F, 2.0F, 5, FMT_RAW, null, false, null),
			new OptionDef(1058, 4, TYPE_INT, "gui.xaero_arrow_scale", "gui.xaero_box_arrow_scale", 50.0F, 300.0F, 100.0F, 25, FMT_PERCENT, null, false, null),
			new OptionDef(1059, 4, TYPE_ENUM, "gui.xaero_arrow_colour", "gui.xaero_box_arrow_color", 0.0F, 15.0F, 12.0F, 1, FMT_RAW, ENUM_4, false, null),
			new OptionDef(1060, 4, TYPE_INT, "gui.xaero_player_arrow_opacity", "minimap.tooltip.arrowOpacity", 10.0F, 100.0F, 100.0F, 90, FMT_PERCENT, null, false, null),
			new OptionDef(1061, 4, TYPE_BOOL, "gui.xaero_always_entity_nametags", "gui.xaero_box_always_entity_nametags2", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1062, 4, TYPE_ENUM, "gui.xaero_radar_render_over_minimap", "gui.xaero_box_radar_render_over_minimap", 0.0F, 2.0F, 0.0F, 1, FMT_RAW, ENUM_13, false, null),
			new OptionDef(1063, 4, TYPE_BOOL, "gui.xaero_radar_item_frames", "minimap.tooltip.radarItemFrames", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1064, 4, TYPE_BOOL, "gui.xaero_hide_invisible_entities", "minimap.tooltip.hideInvisible", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1065, 5, TYPE_BOOL, "gui.xaero_chunkgrid", "minimap.tooltip.chunkGrid", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1066, 5, TYPE_BOOL, "gui.xaero_slime_chunks", "minimap.tooltip.slimeChunks", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1067, 5, TYPE_INT, "gui.xaero_chunk_grid_line_width", "minimap.tooltip.chunkGridWidth", 1.0F, 4.0F, 1.0F, 3, FMT_RAW, null, false, null),
			new OptionDef(1068, 5, TYPE_ENUM, "gui.xaero_compass", "gui.xaero_box_compass", 0.0F, 2.0F, 1.0F, 1, FMT_RAW, ENUM_14, false, null),
			new OptionDef(1069, 5, TYPE_BOOL, "gui.xaero_compass_over_wp", "gui.xaero_box_compass_over_wp2", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1070, 5, TYPE_BOOL, "gui.xaero_compass_over_everything", "gui.xaero_box_compass_over_everything", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1071, 5, TYPE_INT, "gui.xaero_compass_scale2", "gui.xaero_box_compass_scale2", 0.0F, 200.0F, 100.0F, 20, FMT_AUTO, null, false, null),
			new OptionDef(1072, 5, TYPE_ENUM, "gui.xaero_compass_color", "gui.xaero_box_compass_color", 0.0F, 15.0F, 0.0F, 1, FMT_RAW, ENUM_4, false, null),
			new OptionDef(1073, 5, TYPE_ENUM, "gui.xaero_north_compass_color", "gui.xaero_box_north_compass_color", 0.0F, 15.0F, 12.0F, 1, FMT_RAW, ENUM_4, false, null),
			new OptionDef(1074, 6, TYPE_BOOL, "gui.xaero_deathpoints", "minimap.tooltip.deathpoints", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1075, 6, TYPE_BOOL, "gui.xaero_old_deathpoints", "minimap.tooltip.keepOldDeathpoints", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1076, 6, TYPE_BOOL, "gui.xaero_delete_reached_deathpoints", "gui.xaero_box_delete_reached_deathpoints", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1077, 6, TYPE_BOOL, "gui.xaero_switch_to_auto_on_death", "gui.xaero_box_switch_to_auto_on_death", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1078, 6, TYPE_BOOL, "gui.xaero_render_all_wp_sets", "minimap.tooltip.renderAllWpSets", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1079, 6, TYPE_BOOL, "gui.xaero_waypoints_bottom", "gui.xaero_box_waypoints_bottom", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1080, 6, TYPE_BOOL, "gui.xaero_hide_wp_coords", "minimap.tooltip.hideWpCoords", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1081, 6, TYPE_ENUM, "gui.xaero_show_distance", "gui.xaero_box_distance2", 0.0F, 2.0F, 1.0F, 1, FMT_RAW, ENUM_15, false, null),
			new OptionDef(1082, 6, TYPE_ENUM, "gui.xaero_multiple_waypoint_info", "gui.xaero_box_multiple_waypoint_info", 0.0F, 2.0F, 0.0F, 1, FMT_RAW, ENUM_16, false, null),
			new OptionDef(1083, 6, TYPE_BOOL, "gui.xaero_always_show_distance", "gui.xaero_box_always_distance", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1084, 6, TYPE_BOOL, "gui.xaero_waypoint_names", "minimap.tooltip.wpNameAbove", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1085, 6, TYPE_INT, "gui.xaero_waypoints_scale", "gui.xaero_box_waypoints_scale", 50.0F, 600.0F, 250.0F, 55, FMT_PERCENT, null, false, null),
			new OptionDef(1086, 6, TYPE_INT, "gui.xaero_ingame_waypoint_close_scale", "gui.xaero_box_ingame_waypoint_close_scale", 25.0F, 400.0F, 100.0F, 15, FMT_PERCENT, null, false, null),
			new OptionDef(1087, 6, TYPE_INT, "gui.xaero_waypoints_clamp_depth", "gui.xaero_box_waypoints_clamp_depth", 0.0F, 100.0F, 0.0F, 100, FMT_AUTO, null, false, null),
			new OptionDef(1088, 6, TYPE_INT, "gui.xaero_waypoints_name_scale", "gui.xaero_box_waypoints_name_scale", 25.0F, 300.0F, 50.0F, 22, FMT_PERCENT, null, false, null),
			new OptionDef(1089, 6, TYPE_INT, "gui.xaero_waypoints_distance_scale", "gui.xaero_box_waypoints_distance_scale", 25.0F, 300.0F, 80.0F, 22, FMT_PERCENT, null, false, null),
			new OptionDef(1090, 6, TYPE_INT, "gui.xaero_waypoint_onmap_scale", "minimap.tooltip.onMapWpScale", 0.0F, 300.0F, 0.0F, 30, FMT_AUTO, null, false, null),
			new OptionDef(1091, 6, TYPE_INT, "gui.xaero_waypoint_opacity_ingame", "minimap.tooltip.wpOpacityWorld", 10.0F, 100.0F, 80.0F, 90, FMT_PERCENT, null, false, null),
			new OptionDef(1092, 6, TYPE_INT, "gui.xaero_waypoint_opacity_map", "minimap.tooltip.wpOpacityMap", 10.0F, 100.0F, 100.0F, 90, FMT_PERCENT, null, false, null),
			new OptionDef(1093, 6, TYPE_INT, "gui.xaero_waypoints_distance", "gui.xaero_box_waypoints_distance2", 0.0F, 10000.0F, 0.0F, 100, FMT_UNLIMITED, null, false, null),
			new OptionDef(1094, 6, TYPE_INT, "gui.xaero_waypoints_distance_min", "minimap.tooltip.wpMinDist", 0.0F, 500.0F, 0.0F, 50, FMT_OFF, null, false, null),
			new OptionDef(1095, 6, TYPE_BOOL, "gui.xaero_dimension_scaled_max_waypoint_distance", "gui.xaero_box_dimension_scaled_max_waypoint_distance", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1096, 6, TYPE_INT, "gui.xaero_waypoint_distance_visibility_angle", "minimap.tooltip.distAngleH", 0.0F, 180.0F, 60.0F, 36, FMT_RAW, null, false, null),
			new OptionDef(1097, 6, TYPE_INT, "gui.xaero_waypoint_distance_vertical_visibility_angle", "minimap.tooltip.distAngleV", 0.0F, 180.0F, 60.0F, 36, FMT_RAW, null, false, null),
			new OptionDef(1098, 6, TYPE_INT, "gui.xaero_auto_convert_wp_distance_km", "minimap.tooltip.autoConvertKm", 0.0F, 10000.0F, 1000.0F, 100, FMT_NEVER, null, false, null),
			new OptionDef(1099, 6, TYPE_INT, "gui.xaero_waypoint_distance_precision", "minimap.tooltip.wpDistPrecision", 0.0F, 2.0F, 1.0F, 2, FMT_RAW, null, false, null),
			new OptionDef(1100, 6, TYPE_BOOL, "gui.xaero_cross_tp", "minimap.tooltip.crossDimTp", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1101, 6, TYPE_BOOL, "gui.xaero_temp_waypoints_global", "gui.xaero_box_temp_waypoints_global", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1102, 6, TYPE_BOOL, "gui.xaero_partial_y_teleportation", "gui.xaero_box_partial_y_teleportation", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1103, 6, TYPE_STRING, "gui.xaero_teleport_default_command", "gui.xaero_box_teleport_default_command", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1104, 7, TYPE_BOOL, "gui.xaero_display_coords", "minimap.tooltip.displayCoords", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1105, 7, TYPE_BOOL, "gui.xaero_current_biome", "minimap.tooltip.displayBiome", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1106, 7, TYPE_BOOL, "gui.xaero_show_light_level", "minimap.tooltip.displayLightLevel", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1107, 7, TYPE_ENUM, "gui.xaero_light_overlay_type", "gui.xaero_box_light_overlay_type", 0.0F, 3.0F, 0.0F, 1, FMT_RAW, ENUM_17, false, null),
			new OptionDef(1108, 7, TYPE_ENUM, "gui.xaero_show_time", "minimap.tooltip.showTime", 0.0F, 2.0F, 0.0F, 1, FMT_RAW, ENUM_18, false, null),
			new OptionDef(1109, 7, TYPE_ENUM, "gui.xaero_infodisplay_real_time", "minimap.tooltip.showRealTime", 0.0F, 2.0F, 0.0F, 1, FMT_RAW, ENUM_18, false, null),
			new OptionDef(1110, 7, TYPE_BOOL, "gui.xaero_show_angles", "minimap.tooltip.showAngles", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1111, 7, TYPE_BOOL, "gui.xaero_show_dimension_name", "minimap.tooltip.showDimension", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1112, 7, TYPE_BOOL, "gui.xaero_weather_display", "minimap.tooltip.showWeather", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1113, 7, TYPE_BOOL, "gui.xaero_infodisplay_chunk_coords", "minimap.tooltip.showChunkCoords", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1114, 7, TYPE_BOOL, "gui.xaero_infodisplay_overworld_coords", "minimap.tooltip.showOverworldCoords", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1115, 7, TYPE_BOOL, "gui.xaero_infodisplay_custom_sub_world", "minimap.tooltip.showCustomSubWorld", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1116, 7, TYPE_BOOL, "gui.xaero_infodisplay_light_overlay_indicator", "minimap.tooltip.showLightOverlayIndicator", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1117, 7, TYPE_BOOL, "gui.xaero_infodisplay_manual_cave_mode_indicator", "minimap.tooltip.showManualCaveIndicator", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1118, 7, TYPE_ENUM, "gui.xaero_minimap_text_align", "minimap.tooltip.infoTextAlign", 0.0F, 2.0F, 1.0F, 1, FMT_RAW, ENUM_19, false, null),
			new OptionDef(1119, 7, TYPE_BOOL, "gui.xaero_dropdown_info_display_background_color", "minimap.tooltip.infoBackground", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1120, 7, TYPE_INT, "gui.xaero_info_display_background_opacity", "gui.xaero_box_info_display_background_opacity", 0.0F, 100.0F, 40.0F, 100, FMT_PERCENT, null, false, null),
			new OptionDef(1121, 7, TYPE_ENUM, "gui.xaero_dropdown_info_display_text_color", "minimap.tooltip.infoTextColor", 0.0F, 15.0F, 15.0F, 1, FMT_RAW, ENUM_4, false, null),
			new OptionDef(1122, 8, TYPE_BOOL, "minimap.option.showOptionsButton", "minimap.tooltip.showOptionsButton", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1123, 8, TYPE_BOOL, "minimap.option.fairPlay", "minimap.tooltip.fairPlay", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1124, 8, TYPE_ENUM, "gui.xaero_hide_world_names", "minimap.tooltip.hideIPs", 0.0F, 2.0F, 1.0F, 1, FMT_RAW, ENUM_20, false, null),
			new OptionDef(1125, 8, TYPE_BOOL, "minimap.option.persistMapData", "minimap.tooltip.persistMapData", 0.0F, 1.0F, 1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1126, 8, TYPE_ENUM, "minimap.option.updateBudget", "minimap.tooltip.updateBudget", 0.0F, 3.0F, 2.0F, 1, FMT_RAW, ENUM_21, false, null),
			new OptionDef(1127, 8, TYPE_STRING, "gui.xaero_minimap_item", "gui.xaero_box_minimap_item", 0.0F, 1.0F, 0.0F, 1, FMT_NONE_ITEM, null, false, null),
			new OptionDef(1128, 8, TYPE_ACTION, "minimap.option.clearMapCache", "minimap.tooltip.clearMapCache", 0.0F, 1.0F, 0.0F, 1, FMT_RAW, null, false, "clearMapCache"),
			new OptionDef(1129, -1, TYPE_ENUM, "minimap.option.position", null, 0.0F, 4.0F, 1.0F, 1, FMT_RAW, ENUM_22, false, null),
			new OptionDef(1130, -1, TYPE_INT, "minimap.option.customX", null, -1.0F, 10000.0F, -1.0F, 1, FMT_RAW, null, false, null),
			new OptionDef(1131, -1, TYPE_INT, "minimap.option.customY", null, -1.0F, 10000.0F, -1.0F, 1, FMT_RAW, null, false, null),
	};

	/** Rows belonging to a submenu, in display order. */
	public static OptionDef[] groupOptions(int group) {
		int count = 0;
		for (int i = 0; i < OPTIONS.length; ++i) {
			if (OPTIONS[i].group == group) {
				++count;
			}
		}
		OptionDef[] out = new OptionDef[count];
		int j = 0;
		for (int i = 0; i < OPTIONS.length; ++i) {
			if (OPTIONS[i].group == group) {
				out[j++] = OPTIONS[i];
			}
		}
		return out;
	}

	public static OptionDef findOption(int id) {
		if (id >= 1000 && id - 1000 < OPTIONS.length && OPTIONS[id - 1000].id == id) {
			return OPTIONS[id - 1000];
		}
		for (int i = 0; i < OPTIONS.length; ++i) {
			if (OPTIONS[i].id == id) {
				return OPTIONS[i];
			}
		}
		return null;
	}

	public float getNumeric(int id) {
		switch (id) {
		case 1006:
			return minimapSize;
		case 1008:
			return minimapShape;
		case 1009:
			return zoom;
		case 1010:
			return opacity;
		case 1012:
			return caveZoom;
		case 1013:
			return uiScale;
		case 1014:
			return frameStyle;
		case 1015:
			return frameColor;
		case 1018:
			return zoomEnlarged;
		case 1023:
			return bossHealthPushBox;
		case 1025:
			return blockColors;
		case 1028:
			return terrainSlopes;
		case 1036:
			return undiscoveredOpacity;
		case 1038:
			return lightOverlayType;
		case 1039:
			return lightOverlayMinLight;
		case 1040:
			return lightOverlayMaxLight;
		case 1041:
			return lightOverlayColor;
		case 1043:
			return caveRoofSize;
		case 1044:
			return caveDepth;
		case 1045:
			return caveToggleTimerMs;
		case 1047:
			return manualCaveStartY;
		case 1048:
			return radarPreset;
		case 1049:
			return entityAmount;
		case 1050:
			return entityHeightLimit;
		case 1052:
			return startFadingAt;
		case 1053:
			return dotsSize;
		case 1054:
			return dotsStyle;
		case 1056:
			return mainEntityAs;
		case 1057:
			return mainEntityDotSize;
		case 1058:
			return arrowScale;
		case 1059:
			return arrowColor;
		case 1060:
			return arrowOpacity;
		case 1062:
			return renderOverFrame;
		case 1067:
			return chunkGridLineWidth;
		case 1068:
			return compassLocation;
		case 1071:
			return compassScale;
		case 1072:
			return compassColor;
		case 1073:
			return northCompassColor;
		case 1081:
			return showDistance;
		case 1082:
			return multipleWaypointInfo;
		case 1085:
			return waypointsScale;
		case 1086:
			return waypointsCloseScale;
		case 1087:
			return waypointsClampDepth;
		case 1088:
			return waypointsNameScale;
		case 1089:
			return waypointsDistanceScale;
		case 1090:
			return onMapWpScale;
		case 1091:
			return waypointOpacityIngame;
		case 1092:
			return waypointOpacityMap;
		case 1093:
			return waypointsMaxDistance;
		case 1094:
			return waypointsMinDistance;
		case 1096:
			return distanceAngleH;
		case 1097:
			return distanceAngleV;
		case 1098:
			return autoConvertKm;
		case 1099:
			return waypointDistancePrecision;
		case 1107:
			return lightLevelType;
		case 1108:
			return showTime;
		case 1109:
			return showRealTime;
		case 1118:
			return infoTextAlign;
		case 1120:
			return infoBackgroundOpacity;
		case 1121:
			return infoTextColor;
		case 1124:
			return hideIPsWorldNames;
		case 1126:
			return updateBudgetLevel;
		case 1129:
			return positionPreset;
		case 1130:
			return customX;
		case 1131:
			return customY;
		default:
			return 0.0F;
		}
	}

	public void setNumeric(int id, float value) {
		OptionDef def = findOption(id);
		if (def != null) {
			if (value < def.min) {
				value = def.min;
			} else if (value > def.max) {
				value = def.max;
			}
		}
		switch (id) {
		case 1006:
			this.minimapSize = Math.round(value);
			break;
		case 1008:
			this.minimapShape = Math.round(value);
			break;
		case 1009:
			this.zoom = Math.round(value);
			break;
		case 1010:
			this.opacity = Math.round(value);
			break;
		case 1012:
			this.caveZoom = Math.round(value);
			break;
		case 1013:
			this.uiScale = Math.round(value);
			break;
		case 1014:
			this.frameStyle = Math.round(value);
			break;
		case 1015:
			this.frameColor = Math.round(value);
			break;
		case 1018:
			this.zoomEnlarged = Math.round(value);
			break;
		case 1023:
			this.bossHealthPushBox = Math.round(value);
			break;
		case 1025:
			this.blockColors = Math.round(value);
			break;
		case 1028:
			this.terrainSlopes = Math.round(value);
			break;
		case 1036:
			this.undiscoveredOpacity = Math.round(value);
			break;
		case 1038:
			this.lightOverlayType = Math.round(value);
			break;
		case 1039:
			this.lightOverlayMinLight = Math.round(value);
			break;
		case 1040:
			this.lightOverlayMaxLight = Math.round(value);
			break;
		case 1041:
			this.lightOverlayColor = Math.round(value);
			break;
		case 1043:
			this.caveRoofSize = Math.round(value);
			break;
		case 1044:
			this.caveDepth = Math.round(value);
			break;
		case 1045:
			this.caveToggleTimerMs = Math.round(value);
			break;
		case 1047:
			this.manualCaveStartY = Math.round(value);
			break;
		case 1048:
			this.radarPreset = Math.round(value);
			break;
		case 1049:
			this.entityAmount = Math.round(value);
			break;
		case 1050:
			this.entityHeightLimit = Math.round(value);
			break;
		case 1052:
			this.startFadingAt = Math.round(value);
			break;
		case 1053:
			this.dotsSize = Math.round(value);
			break;
		case 1054:
			this.dotsStyle = Math.round(value);
			break;
		case 1056:
			this.mainEntityAs = Math.round(value);
			break;
		case 1057:
			this.mainEntityDotSize = Math.round(value);
			break;
		case 1058:
			this.arrowScale = Math.round(value);
			break;
		case 1059:
			this.arrowColor = Math.round(value);
			break;
		case 1060:
			this.arrowOpacity = Math.round(value);
			break;
		case 1062:
			this.renderOverFrame = Math.round(value);
			break;
		case 1067:
			this.chunkGridLineWidth = Math.round(value);
			break;
		case 1068:
			this.compassLocation = Math.round(value);
			break;
		case 1071:
			this.compassScale = Math.round(value);
			break;
		case 1072:
			this.compassColor = Math.round(value);
			break;
		case 1073:
			this.northCompassColor = Math.round(value);
			break;
		case 1081:
			this.showDistance = Math.round(value);
			break;
		case 1082:
			this.multipleWaypointInfo = Math.round(value);
			break;
		case 1085:
			this.waypointsScale = Math.round(value);
			break;
		case 1086:
			this.waypointsCloseScale = Math.round(value);
			break;
		case 1087:
			this.waypointsClampDepth = Math.round(value);
			break;
		case 1088:
			this.waypointsNameScale = Math.round(value);
			break;
		case 1089:
			this.waypointsDistanceScale = Math.round(value);
			break;
		case 1090:
			this.onMapWpScale = Math.round(value);
			break;
		case 1091:
			this.waypointOpacityIngame = Math.round(value);
			break;
		case 1092:
			this.waypointOpacityMap = Math.round(value);
			break;
		case 1093:
			this.waypointsMaxDistance = Math.round(value);
			break;
		case 1094:
			this.waypointsMinDistance = Math.round(value);
			break;
		case 1096:
			this.distanceAngleH = Math.round(value);
			break;
		case 1097:
			this.distanceAngleV = Math.round(value);
			break;
		case 1098:
			this.autoConvertKm = Math.round(value);
			break;
		case 1099:
			this.waypointDistancePrecision = Math.round(value);
			break;
		case 1107:
			this.lightLevelType = Math.round(value);
			break;
		case 1108:
			this.showTime = Math.round(value);
			break;
		case 1109:
			this.showRealTime = Math.round(value);
			break;
		case 1118:
			this.infoTextAlign = Math.round(value);
			break;
		case 1120:
			this.infoBackgroundOpacity = Math.round(value);
			break;
		case 1121:
			this.infoTextColor = Math.round(value);
			break;
		case 1124:
			this.hideIPsWorldNames = Math.round(value);
			break;
		case 1126:
			this.updateBudgetLevel = Math.round(value);
			break;
		case 1129:
			this.positionPreset = Math.round(value);
			break;
		case 1130:
			this.customX = Math.round(value);
			break;
		case 1131:
			this.customY = Math.round(value);
			break;
		default:
			break;
		}
	}

	public void cycleEnum(int id, int dir) {
		OptionDef def = findOption(id);
		if (def == null || def.enumValueKeys == null || def.enumValueKeys.length == 0) {
			return;
		}
		int n = def.enumValueKeys.length;
		int v = ((int) getNumeric(id) + dir) % n;
		if (v < 0) {
			v += n;
		}
		setNumeric(id, v);
	}

	public boolean getBool(int id) {
		switch (id) {
		case 1000:
			return this.minimapEnabled;
		case 1001:
			return this.safeMode;
		case 1002:
			return this.radarEnabled;
		case 1003:
			return this.caveMaps;
		case 1004:
			return this.displayWaypoints;
		case 1005:
			return this.ingameWaypoints;
		case 1007:
			return this.lockNorth;
		case 1011:
			return this.lighting;
		case 1016:
			return this.centerEnlarged;
		case 1017:
			return this.zoomOutEnlarged;
		case 1019:
			return this.keepRotationEnlarged;
		case 1020:
			return this.enlargedToggle;
		case 1021:
			return this.hideUnderF3;
		case 1022:
			return this.hideUnderScreen;
		case 1024:
			return this.avoidHudPlayer;
		case 1026:
			return this.biomesVanilla;
		case 1027:
			return this.terrainDepth;
		case 1029:
			return this.blockTransparency;
		case 1030:
			return this.showFlowers;
		case 1031:
			return this.displayRedstone;
		case 1032:
			return this.displayStainedGlass;
		case 1033:
			return this.adjustHeightShortBlocks;
		case 1034:
			return this.antiAliasing;
		case 1035:
			return this.biomeBlending;
		case 1037:
			return this.lightOverlay;
		case 1042:
			return this.autoCaveMode;
		case 1046:
			return this.legibleCaveMaps;
		case 1051:
			return this.entityDepth;
		case 1055:
			return this.smoothDots;
		case 1061:
			return this.alwaysEntityNametags;
		case 1063:
			return this.radarItemFrames;
		case 1064:
			return this.hideInvisibleEntities;
		case 1065:
			return this.chunkGrid;
		case 1066:
			return this.slimeChunks;
		case 1069:
			return this.compassOverWaypoints;
		case 1070:
			return this.compassOverEverything;
		case 1074:
			return this.deathpoints;
		case 1075:
			return this.keepOldDeathpoints;
		case 1076:
			return this.deleteReachedDeathpoints;
		case 1077:
			return this.switchToAutoOnDeath;
		case 1078:
			return this.renderAllWpSets;
		case 1079:
			return this.waypointsBottom;
		case 1080:
			return this.hideWpCoords;
		case 1083:
			return this.alwaysShowDistance;
		case 1084:
			return this.waypointNameAboveDistance;
		case 1095:
			return this.dimensionScaledMaxDistance;
		case 1100:
			return this.crossDimensionalTp;
		case 1101:
			return this.tempWaypointsGlobal;
		case 1102:
			return this.partialYTeleportation;
		case 1104:
			return this.displayCoords;
		case 1105:
			return this.displayBiome;
		case 1106:
			return this.displayLightLevel;
		case 1110:
			return this.showAngles;
		case 1111:
			return this.showDimension;
		case 1112:
			return this.showWeather;
		case 1113:
			return this.showChunkCoords;
		case 1114:
			return this.showOverworldCoords;
		case 1115:
			return this.showCustomSubWorld;
		case 1116:
			return this.showLightOverlayIndicator;
		case 1117:
			return this.showManualCaveIndicator;
		case 1119:
			return this.infoBackground;
		case 1122:
			return this.showOptionsButton;
		case 1123:
			return this.fairPlay;
		case 1125:
			return this.persistMapData;
		default:
			return false;
		}
	}

	public void setBool(int id, boolean value) {
		switch (id) {
		case 1000:
			this.minimapEnabled = value;
			break;
		case 1001:
			this.safeMode = value;
			break;
		case 1002:
			this.radarEnabled = value;
			break;
		case 1003:
			this.caveMaps = value;
			break;
		case 1004:
			this.displayWaypoints = value;
			break;
		case 1005:
			this.ingameWaypoints = value;
			break;
		case 1007:
			this.lockNorth = value;
			break;
		case 1011:
			this.lighting = value;
			break;
		case 1016:
			this.centerEnlarged = value;
			break;
		case 1017:
			this.zoomOutEnlarged = value;
			break;
		case 1019:
			this.keepRotationEnlarged = value;
			break;
		case 1020:
			this.enlargedToggle = value;
			break;
		case 1021:
			this.hideUnderF3 = value;
			break;
		case 1022:
			this.hideUnderScreen = value;
			break;
		case 1024:
			this.avoidHudPlayer = value;
			break;
		case 1026:
			this.biomesVanilla = value;
			break;
		case 1027:
			this.terrainDepth = value;
			break;
		case 1029:
			this.blockTransparency = value;
			break;
		case 1030:
			this.showFlowers = value;
			break;
		case 1031:
			this.displayRedstone = value;
			break;
		case 1032:
			this.displayStainedGlass = value;
			break;
		case 1033:
			this.adjustHeightShortBlocks = value;
			break;
		case 1034:
			this.antiAliasing = value;
			break;
		case 1035:
			this.biomeBlending = value;
			break;
		case 1037:
			this.lightOverlay = value;
			break;
		case 1042:
			this.autoCaveMode = value;
			break;
		case 1046:
			this.legibleCaveMaps = value;
			break;
		case 1051:
			this.entityDepth = value;
			break;
		case 1055:
			this.smoothDots = value;
			break;
		case 1061:
			this.alwaysEntityNametags = value;
			break;
		case 1063:
			this.radarItemFrames = value;
			break;
		case 1064:
			this.hideInvisibleEntities = value;
			break;
		case 1065:
			this.chunkGrid = value;
			break;
		case 1066:
			this.slimeChunks = value;
			break;
		case 1069:
			this.compassOverWaypoints = value;
			break;
		case 1070:
			this.compassOverEverything = value;
			break;
		case 1074:
			this.deathpoints = value;
			break;
		case 1075:
			this.keepOldDeathpoints = value;
			break;
		case 1076:
			this.deleteReachedDeathpoints = value;
			break;
		case 1077:
			this.switchToAutoOnDeath = value;
			break;
		case 1078:
			this.renderAllWpSets = value;
			break;
		case 1079:
			this.waypointsBottom = value;
			break;
		case 1080:
			this.hideWpCoords = value;
			break;
		case 1083:
			this.alwaysShowDistance = value;
			break;
		case 1084:
			this.waypointNameAboveDistance = value;
			break;
		case 1095:
			this.dimensionScaledMaxDistance = value;
			break;
		case 1100:
			this.crossDimensionalTp = value;
			break;
		case 1101:
			this.tempWaypointsGlobal = value;
			break;
		case 1102:
			this.partialYTeleportation = value;
			break;
		case 1104:
			this.displayCoords = value;
			break;
		case 1105:
			this.displayBiome = value;
			break;
		case 1106:
			this.displayLightLevel = value;
			break;
		case 1110:
			this.showAngles = value;
			break;
		case 1111:
			this.showDimension = value;
			break;
		case 1112:
			this.showWeather = value;
			break;
		case 1113:
			this.showChunkCoords = value;
			break;
		case 1114:
			this.showOverworldCoords = value;
			break;
		case 1115:
			this.showCustomSubWorld = value;
			break;
		case 1116:
			this.showLightOverlayIndicator = value;
			break;
		case 1117:
			this.showManualCaveIndicator = value;
			break;
		case 1119:
			this.infoBackground = value;
			break;
		case 1122:
			this.showOptionsButton = value;
			break;
		case 1123:
			this.fairPlay = value;
			break;
		case 1125:
			this.persistMapData = value;
			break;
		default:
			break;
		}
	}

	public String getString(int id) {
		switch (id) {
		case 1103:
			return this.defaultTeleportCommand;
		case 1127:
			return this.minimapItem;
		default:
			return "";
		}
	}

	public void setString(int id, String value) {
		if (value == null) {
			return;
		}
		if (value.length() > 96) {
			value = value.substring(0, 96);
		}
		switch (id) {
		case 1103:
			this.defaultTeleportCommand = value;
			break;
		case 1127:
			this.minimapItem = value;
			break;
		default:
			break;
		}
	}

	/** Whether a row is currently applicable (dependent rows grey out like the upstream UI). */
	public boolean isRowEnabled(OptionDef def) {
		if (def == null) {
			return false;
		}
		switch (def.id) {
		case OPT_BIOMES_VANILLA:
			return this.blockColors == COLOR_VANILLA;
		case OPT_FRAME_COLOR:
			return this.frameStyle == FRAME_COLORED || this.frameStyle == FRAME_THIN;
		case OPT_LIGHT_OVERLAY_TYPE:
		case OPT_LIGHT_OVERLAY_MIN_LIGHT:
		case OPT_LIGHT_OVERLAY_MAX_LIGHT:
		case OPT_LIGHT_OVERLAY_COLOR:
			return this.lightOverlay;
		case OPT_AUTO_CAVE_MODE:
		case OPT_CAVE_DEPTH:
		case OPT_CAVE_TOGGLE_TIMER_MS:
		case OPT_LEGIBLE_CAVE_MAPS:
		case OPT_MANUAL_CAVE_START_Y:
			return this.caveMaps;
		case OPT_CAVE_ROOF_SIZE:
			return this.caveMaps && this.autoCaveMode;
		case OPT_CHUNK_GRID_LINE_WIDTH:
			return this.chunkGrid || this.slimeChunks;
		case OPT_COMPASS_OVER_WAYPOINTS:
			return this.compassLocation == COMPASS_FRAME;
		case OPT_COMPASS_OVER_EVERYTHING:
		case OPT_COMPASS_SCALE:
		case OPT_COMPASS_COLOR:
		case OPT_NORTH_COMPASS_COLOR:
			return this.compassLocation != COMPASS_OFF;
		case OPT_KEEP_ROTATION_ENLARGED:
			return this.minimapShape == SHAPE_CIRCLE;
		case OPT_INFO_BACKGROUND_OPACITY:
			return this.infoBackground;
		case OPT_LIGHT_LEVEL_TYPE:
			return this.displayLightLevel;
		case OPT_DIMENSION_SCALED_MAX_DISTANCE:
		case OPT_WAYPOINTS_MIN_DISTANCE:
			return this.waypointsMaxDistance > 0 || def.id == OPT_WAYPOINTS_MIN_DISTANCE;
		default:
			return true;
		}
	}

	public float getZoomMultiplier() {
		return ZOOM_FACTORS[this.zoom < 0 ? 1 : (this.zoom >= ZOOM_FACTORS.length ? 1 : this.zoom)];
	}

	public float getCaveZoomMultiplier() {
		return CAVE_ZOOM_FACTORS[this.caveZoom < 0 ? 0
				: (this.caveZoom >= CAVE_ZOOM_FACTORS.length ? 0 : this.caveZoom)];
	}

	public float getEnlargedZoomMultiplier() {
		if (this.zoomOutEnlarged) {
			return 0.25F;
		}
		int z = this.zoomEnlarged;
		return ENLARGED_ZOOM_FACTORS[z < 0 ? 0 : (z >= ENLARGED_ZOOM_FACTORS.length ? 0 : z)];
	}

	/** Per-tick chunk sampling budget in nanoseconds (single-threaded TeaVM runtime). */
	public long getUpdateBudgetNanos() {
		int b = this.updateBudgetLevel;
		return UPDATE_BUDGET_NANOS[b < 0 ? 2 : (b >= UPDATE_BUDGET_NANOS.length ? 2 : b)];
	}

	/** Effective UI scale multiplier for minimap text and markers. */
	public float getEffectiveUiScale(int guiScaleFactor) {
		if (this.uiScale > 0) {
			return (float) this.uiScale;
		}
		return guiScaleFactor >= 3 ? 1.5F : 1.0F;
	}

	/** Signature of every setting that changes how raw block columns are sampled. */
	public int getRescanSignature() {
		int h = 17;
		h = h * 31 + (this.lighting ? 1 : 0);
		h = h * 31 + this.blockColors;
		h = h * 31 + (this.biomesVanilla ? 1 : 0);
		h = h * 31 + (this.blockTransparency ? 1 : 0);
		h = h * 31 + (this.showFlowers ? 1 : 0);
		h = h * 31 + (this.displayRedstone ? 1 : 0);
		h = h * 31 + (this.displayStainedGlass ? 1 : 0);
		h = h * 31 + (this.adjustHeightShortBlocks ? 1 : 0);
		h = h * 31 + (this.biomeBlending ? 1 : 0);
		return h;
	}

	public void readOption(String key, String value) {
		if (key.startsWith("xmRadar") && !"xmRadarPreset".equals(key)) {
			readRadarOption(key, value);
			return;
		}
		try {
			switch (key) {
			case "xmEnabled":
				this.minimapEnabled = value.equals("true");
				break;
			case "xmSafeMode":
				this.safeMode = value.equals("true");
				break;
			case "xmRadarEnabled":
				this.radarEnabled = value.equals("true");
				break;
			case "xmCaveMaps":
				this.caveMaps = value.equals("true");
				break;
			case "xmMapWaypoints":
				this.displayWaypoints = value.equals("true");
				break;
			case "xmWorldWaypoints":
				this.ingameWaypoints = value.equals("true");
				break;
			case "xmSize":
				setNumeric(1006, Integer.parseInt(value));
				break;
			case "xmLockNorth":
				this.lockNorth = value.equals("true");
				break;
			case "xmShape":
				setNumeric(1008, Integer.parseInt(value));
				break;
			case "xmZoom":
				setNumeric(1009, Integer.parseInt(value));
				break;
			case "xmOpacity":
				setNumeric(1010, Integer.parseInt(value));
				break;
			case "xmLighting":
				this.lighting = value.equals("true");
				break;
			case "xmCaveZoom":
				setNumeric(1012, Integer.parseInt(value));
				break;
			case "xmUiScale":
				setNumeric(1013, Integer.parseInt(value));
				break;
			case "xmFrameStyle":
				setNumeric(1014, Integer.parseInt(value));
				break;
			case "xmFrameColor":
				setNumeric(1015, Integer.parseInt(value));
				break;
			case "xmCenterEnlarged":
				this.centerEnlarged = value.equals("true");
				break;
			case "xmZoomOutEnlarged":
				this.zoomOutEnlarged = value.equals("true");
				break;
			case "xmZoomEnlarged":
				setNumeric(1018, Integer.parseInt(value));
				break;
			case "xmKeepRotEnlarged":
				this.keepRotationEnlarged = value.equals("true");
				break;
			case "xmEnlargedToggle":
				this.enlargedToggle = value.equals("true");
				break;
			case "xmHideUnderF3":
				this.hideUnderF3 = value.equals("true");
				break;
			case "xmHideUnderScreen":
				this.hideUnderScreen = value.equals("true");
				break;
			case "xmBossPushBox":
				setNumeric(1023, Integer.parseInt(value));
				break;
			case "xmAvoidHudPlayer":
				this.avoidHudPlayer = value.equals("true");
				break;
			case "xmBlockColors":
				setNumeric(1025, Integer.parseInt(value));
				break;
			case "xmBiomesVanilla":
				this.biomesVanilla = value.equals("true");
				break;
			case "xmTerrainDepth":
				this.terrainDepth = value.equals("true");
				break;
			case "xmTerrainSlopes":
				setNumeric(1028, Integer.parseInt(value));
				break;
			case "xmBlockTransparency":
				this.blockTransparency = value.equals("true");
				break;
			case "xmShowFlowers":
				this.showFlowers = value.equals("true");
				break;
			case "xmShowRedstone":
				this.displayRedstone = value.equals("true");
				break;
			case "xmStainedGlass":
				this.displayStainedGlass = value.equals("true");
				break;
			case "xmAdjustShort":
				this.adjustHeightShortBlocks = value.equals("true");
				break;
			case "xmAntiAliasing":
				this.antiAliasing = value.equals("true");
				break;
			case "xmBiomeBlending":
				this.biomeBlending = value.equals("true");
				break;
			case "xmUndiscoveredOpacity":
				setNumeric(1036, Integer.parseInt(value));
				break;
			case "xmLightOverlay":
				this.lightOverlay = value.equals("true");
				break;
			case "xmLightOverlayType":
				setNumeric(1038, Integer.parseInt(value));
				break;
			case "xmLightOverlayMin":
				setNumeric(1039, Integer.parseInt(value));
				break;
			case "xmLightOverlayMax":
				setNumeric(1040, Integer.parseInt(value));
				break;
			case "xmLightOverlayColor":
				setNumeric(1041, Integer.parseInt(value));
				break;
			case "xmAutoCaveMode":
				this.autoCaveMode = value.equals("true");
				break;
			case "xmCaveRoof":
				setNumeric(1043, Integer.parseInt(value));
				break;
			case "xmCaveDepth":
				setNumeric(1044, Integer.parseInt(value));
				break;
			case "xmCaveToggleTimer":
				setNumeric(1045, Integer.parseInt(value));
				break;
			case "xmLegibleCaves":
				this.legibleCaveMaps = value.equals("true");
				break;
			case "xmManualCaveY":
				setNumeric(1047, Integer.parseInt(value));
				break;
			case "xmRadarPreset":
				setNumeric(1048, Integer.parseInt(value));
				break;
			case "xmEntityAmount":
				setNumeric(1049, Integer.parseInt(value));
				break;
			case "xmEntityHeightLimit":
				setNumeric(1050, Integer.parseInt(value));
				break;
			case "xmEntityDepth":
				this.entityDepth = value.equals("true");
				break;
			case "xmStartFadingAt":
				setNumeric(1052, Integer.parseInt(value));
				break;
			case "xmDotsSize":
				setNumeric(1053, Integer.parseInt(value));
				break;
			case "xmDotsStyle":
				setNumeric(1054, Integer.parseInt(value));
				break;
			case "xmSmoothDots":
				this.smoothDots = value.equals("true");
				break;
			case "xmMainEntityAs":
				setNumeric(1056, Integer.parseInt(value));
				break;
			case "xmMainDotSize":
				setNumeric(1057, Integer.parseInt(value));
				break;
			case "xmArrowScale":
				setNumeric(1058, Integer.parseInt(value));
				break;
			case "xmArrowColor":
				setNumeric(1059, Integer.parseInt(value));
				break;
			case "xmArrowOpacity":
				setNumeric(1060, Integer.parseInt(value));
				break;
			case "xmAlwaysNametags":
				this.alwaysEntityNametags = value.equals("true");
				break;
			case "xmRadarOverFrame":
				setNumeric(1062, Integer.parseInt(value));
				break;
			case "xmRadarItemFrames":
				this.radarItemFrames = value.equals("true");
				break;
			case "xmHideInvisible":
				this.hideInvisibleEntities = value.equals("true");
				break;
			case "xmChunkGrid":
				this.chunkGrid = value.equals("true");
				break;
			case "xmSlimeChunks":
				this.slimeChunks = value.equals("true");
				break;
			case "xmChunkGridWidth":
				setNumeric(1067, Integer.parseInt(value));
				break;
			case "xmCompassLocation":
				setNumeric(1068, Integer.parseInt(value));
				break;
			case "xmCompassOverWp":
				this.compassOverWaypoints = value.equals("true");
				break;
			case "xmCompassOverAll":
				this.compassOverEverything = value.equals("true");
				break;
			case "xmCompassScale":
				setNumeric(1071, Integer.parseInt(value));
				break;
			case "xmCompassColor":
				setNumeric(1072, Integer.parseInt(value));
				break;
			case "xmNorthCompassColor":
				setNumeric(1073, Integer.parseInt(value));
				break;
			case "xmDeathpoints":
				this.deathpoints = value.equals("true");
				break;
			case "xmKeepOldDeathpoints":
				this.keepOldDeathpoints = value.equals("true");
				break;
			case "xmDeleteReachedDp":
				this.deleteReachedDeathpoints = value.equals("true");
				break;
			case "xmSwitchAutoDeath":
				this.switchToAutoOnDeath = value.equals("true");
				break;
			case "xmRenderAllSets":
				this.renderAllWpSets = value.equals("true");
				break;
			case "xmWaypointsBottom":
				this.waypointsBottom = value.equals("true");
				break;
			case "xmHideWpCoords":
				this.hideWpCoords = value.equals("true");
				break;
			case "xmShowDistance":
				setNumeric(1081, Integer.parseInt(value));
				break;
			case "xmMultiWpDist":
				setNumeric(1082, Integer.parseInt(value));
				break;
			case "xmAlwaysDistance":
				this.alwaysShowDistance = value.equals("true");
				break;
			case "xmWpNameAbove":
				this.waypointNameAboveDistance = value.equals("true");
				break;
			case "xmWpScale":
				setNumeric(1085, Integer.parseInt(value));
				break;
			case "xmWpCloseScale":
				setNumeric(1086, Integer.parseInt(value));
				break;
			case "xmWpClampDepth":
				setNumeric(1087, Integer.parseInt(value));
				break;
			case "xmWpNameScale":
				setNumeric(1088, Integer.parseInt(value));
				break;
			case "xmWpDistScale":
				setNumeric(1089, Integer.parseInt(value));
				break;
			case "xmOnMapWpScale":
				setNumeric(1090, Integer.parseInt(value));
				break;
			case "xmWpOpacityWorld":
				setNumeric(1091, Integer.parseInt(value));
				break;
			case "xmWpOpacityMap":
				setNumeric(1092, Integer.parseInt(value));
				break;
			case "xmWpMaxDist":
				setNumeric(1093, Integer.parseInt(value));
				break;
			case "xmWpMinDist":
				setNumeric(1094, Integer.parseInt(value));
				break;
			case "xmDimScaledDist":
				this.dimensionScaledMaxDistance = value.equals("true");
				break;
			case "xmWpDistAngleH":
				setNumeric(1096, Integer.parseInt(value));
				break;
			case "xmWpDistAngleV":
				setNumeric(1097, Integer.parseInt(value));
				break;
			case "xmAutoKm":
				setNumeric(1098, Integer.parseInt(value));
				break;
			case "xmWpDistPrecision":
				setNumeric(1099, Integer.parseInt(value));
				break;
			case "xmCrossDimTp":
				this.crossDimensionalTp = value.equals("true");
				break;
			case "xmTempWpGlobal":
				this.tempWaypointsGlobal = value.equals("true");
				break;
			case "xmPartialYTp":
				this.partialYTeleportation = value.equals("true");
				break;
			case "xmDefaultTpCmd":
				setString(1103, value);
				break;
			case "xmInfoCoords":
				this.displayCoords = value.equals("true");
				break;
			case "xmInfoBiome":
				this.displayBiome = value.equals("true");
				break;
			case "xmInfoLight":
				this.displayLightLevel = value.equals("true");
				break;
			case "xmInfoLightType":
				setNumeric(1107, Integer.parseInt(value));
				break;
			case "xmInfoTime":
				setNumeric(1108, Integer.parseInt(value));
				break;
			case "xmInfoRealTime":
				setNumeric(1109, Integer.parseInt(value));
				break;
			case "xmInfoAngles":
				this.showAngles = value.equals("true");
				break;
			case "xmInfoDimension":
				this.showDimension = value.equals("true");
				break;
			case "xmInfoWeather":
				this.showWeather = value.equals("true");
				break;
			case "xmInfoChunk":
				this.showChunkCoords = value.equals("true");
				break;
			case "xmInfoOverworld":
				this.showOverworldCoords = value.equals("true");
				break;
			case "xmInfoCustomSub":
				this.showCustomSubWorld = value.equals("true");
				break;
			case "xmInfoLightOverlay":
				this.showLightOverlayIndicator = value.equals("true");
				break;
			case "xmInfoManualCave":
				this.showManualCaveIndicator = value.equals("true");
				break;
			case "xmInfoAlign":
				setNumeric(1118, Integer.parseInt(value));
				break;
			case "xmInfoBackground":
				this.infoBackground = value.equals("true");
				break;
			case "xmInfoBgOpacity":
				setNumeric(1120, Integer.parseInt(value));
				break;
			case "xmInfoTextColor":
				setNumeric(1121, Integer.parseInt(value));
				break;
			case "xmShowOptionsButton":
				this.showOptionsButton = value.equals("true");
				break;
			case "xmFairPlay":
				this.fairPlay = value.equals("true");
				break;
			case "xmHideIPs":
				setNumeric(1124, Integer.parseInt(value));
				break;
			case "xmPersistMap":
				this.persistMapData = value.equals("true");
				break;
			case "xmUpdateBudget":
				setNumeric(1126, Integer.parseInt(value));
				break;
			case "xmMinimapItem":
				setString(1127, value);
				break;
			case "xmPosition":
				setNumeric(1129, Integer.parseInt(value));
				break;
			case "xmCustomX":
				setNumeric(1130, Integer.parseInt(value));
				break;
			case "xmCustomY":
				setNumeric(1131, Integer.parseInt(value));
				break;
			default:
				break;
			}
		} catch (NumberFormatException ignored) {
		}
	}

	private void readRadarOption(String key, String value) {
		for (int c = 0; c < this.radar.length; ++c) {
			String prefix = RADAR_KEY_PREFIXES[c];
			if (!key.startsWith(prefix)) {
				continue;
			}
			String prop = key.substring(prefix.length());
			RadarCategory cat = this.radar[c];
			try {
				switch (prop) {
				case "Enabled":
					cat.enabled = value.equals("true");
					break;
				case "Color":
					cat.color = clampInt(Integer.parseInt(value), 0, 15);
					break;
				case "UntamedColor":
					cat.untamedColor = clampInt(Integer.parseInt(value), 0, 15);
					break;
				case "Icons":
					cat.icons = clampInt(Integer.parseInt(value), 0, 2);
					break;
				case "Names":
					cat.names = clampInt(Integer.parseInt(value), 0, 2);
					break;
				case "IconScale":
					cat.iconScale = clampInt(Integer.parseInt(value), 50, 200);
					break;
				case "NameScale":
					cat.nameScale = clampInt(Integer.parseInt(value), 50, 200);
					break;
				default:
					break;
				}
			} catch (NumberFormatException ignored) {
			}
			return;
		}
	}

	private static final String[] RADAR_KEY_PREFIXES = new String[] { "xmRadarPlayers", "xmRadarFriendly", "xmRadarHostile", "xmRadarTamed", "xmRadarItems", "xmRadarOther" };

	public void writeOptions(PrintWriter out) {
		out.println("xmEnabled:" + this.minimapEnabled);
		out.println("xmSafeMode:" + this.safeMode);
		out.println("xmRadarEnabled:" + this.radarEnabled);
		out.println("xmCaveMaps:" + this.caveMaps);
		out.println("xmMapWaypoints:" + this.displayWaypoints);
		out.println("xmWorldWaypoints:" + this.ingameWaypoints);
		out.println("xmSize:" + this.minimapSize);
		out.println("xmLockNorth:" + this.lockNorth);
		out.println("xmShape:" + this.minimapShape);
		out.println("xmZoom:" + this.zoom);
		out.println("xmOpacity:" + this.opacity);
		out.println("xmLighting:" + this.lighting);
		out.println("xmCaveZoom:" + this.caveZoom);
		out.println("xmUiScale:" + this.uiScale);
		out.println("xmFrameStyle:" + this.frameStyle);
		out.println("xmFrameColor:" + this.frameColor);
		out.println("xmCenterEnlarged:" + this.centerEnlarged);
		out.println("xmZoomOutEnlarged:" + this.zoomOutEnlarged);
		out.println("xmZoomEnlarged:" + this.zoomEnlarged);
		out.println("xmKeepRotEnlarged:" + this.keepRotationEnlarged);
		out.println("xmEnlargedToggle:" + this.enlargedToggle);
		out.println("xmHideUnderF3:" + this.hideUnderF3);
		out.println("xmHideUnderScreen:" + this.hideUnderScreen);
		out.println("xmBossPushBox:" + this.bossHealthPushBox);
		out.println("xmAvoidHudPlayer:" + this.avoidHudPlayer);
		out.println("xmBlockColors:" + this.blockColors);
		out.println("xmBiomesVanilla:" + this.biomesVanilla);
		out.println("xmTerrainDepth:" + this.terrainDepth);
		out.println("xmTerrainSlopes:" + this.terrainSlopes);
		out.println("xmBlockTransparency:" + this.blockTransparency);
		out.println("xmShowFlowers:" + this.showFlowers);
		out.println("xmShowRedstone:" + this.displayRedstone);
		out.println("xmStainedGlass:" + this.displayStainedGlass);
		out.println("xmAdjustShort:" + this.adjustHeightShortBlocks);
		out.println("xmAntiAliasing:" + this.antiAliasing);
		out.println("xmBiomeBlending:" + this.biomeBlending);
		out.println("xmUndiscoveredOpacity:" + this.undiscoveredOpacity);
		out.println("xmLightOverlay:" + this.lightOverlay);
		out.println("xmLightOverlayType:" + this.lightOverlayType);
		out.println("xmLightOverlayMin:" + this.lightOverlayMinLight);
		out.println("xmLightOverlayMax:" + this.lightOverlayMaxLight);
		out.println("xmLightOverlayColor:" + this.lightOverlayColor);
		out.println("xmAutoCaveMode:" + this.autoCaveMode);
		out.println("xmCaveRoof:" + this.caveRoofSize);
		out.println("xmCaveDepth:" + this.caveDepth);
		out.println("xmCaveToggleTimer:" + this.caveToggleTimerMs);
		out.println("xmLegibleCaves:" + this.legibleCaveMaps);
		out.println("xmManualCaveY:" + this.manualCaveStartY);
		out.println("xmRadarPreset:" + this.radarPreset);
		out.println("xmEntityAmount:" + this.entityAmount);
		out.println("xmEntityHeightLimit:" + this.entityHeightLimit);
		out.println("xmEntityDepth:" + this.entityDepth);
		out.println("xmStartFadingAt:" + this.startFadingAt);
		out.println("xmDotsSize:" + this.dotsSize);
		out.println("xmDotsStyle:" + this.dotsStyle);
		out.println("xmSmoothDots:" + this.smoothDots);
		out.println("xmMainEntityAs:" + this.mainEntityAs);
		out.println("xmMainDotSize:" + this.mainEntityDotSize);
		out.println("xmArrowScale:" + this.arrowScale);
		out.println("xmArrowColor:" + this.arrowColor);
		out.println("xmArrowOpacity:" + this.arrowOpacity);
		out.println("xmAlwaysNametags:" + this.alwaysEntityNametags);
		out.println("xmRadarOverFrame:" + this.renderOverFrame);
		out.println("xmRadarItemFrames:" + this.radarItemFrames);
		out.println("xmHideInvisible:" + this.hideInvisibleEntities);
		out.println("xmChunkGrid:" + this.chunkGrid);
		out.println("xmSlimeChunks:" + this.slimeChunks);
		out.println("xmChunkGridWidth:" + this.chunkGridLineWidth);
		out.println("xmCompassLocation:" + this.compassLocation);
		out.println("xmCompassOverWp:" + this.compassOverWaypoints);
		out.println("xmCompassOverAll:" + this.compassOverEverything);
		out.println("xmCompassScale:" + this.compassScale);
		out.println("xmCompassColor:" + this.compassColor);
		out.println("xmNorthCompassColor:" + this.northCompassColor);
		out.println("xmDeathpoints:" + this.deathpoints);
		out.println("xmKeepOldDeathpoints:" + this.keepOldDeathpoints);
		out.println("xmDeleteReachedDp:" + this.deleteReachedDeathpoints);
		out.println("xmSwitchAutoDeath:" + this.switchToAutoOnDeath);
		out.println("xmRenderAllSets:" + this.renderAllWpSets);
		out.println("xmWaypointsBottom:" + this.waypointsBottom);
		out.println("xmHideWpCoords:" + this.hideWpCoords);
		out.println("xmShowDistance:" + this.showDistance);
		out.println("xmMultiWpDist:" + this.multipleWaypointInfo);
		out.println("xmAlwaysDistance:" + this.alwaysShowDistance);
		out.println("xmWpNameAbove:" + this.waypointNameAboveDistance);
		out.println("xmWpScale:" + this.waypointsScale);
		out.println("xmWpCloseScale:" + this.waypointsCloseScale);
		out.println("xmWpClampDepth:" + this.waypointsClampDepth);
		out.println("xmWpNameScale:" + this.waypointsNameScale);
		out.println("xmWpDistScale:" + this.waypointsDistanceScale);
		out.println("xmOnMapWpScale:" + this.onMapWpScale);
		out.println("xmWpOpacityWorld:" + this.waypointOpacityIngame);
		out.println("xmWpOpacityMap:" + this.waypointOpacityMap);
		out.println("xmWpMaxDist:" + this.waypointsMaxDistance);
		out.println("xmWpMinDist:" + this.waypointsMinDistance);
		out.println("xmDimScaledDist:" + this.dimensionScaledMaxDistance);
		out.println("xmWpDistAngleH:" + this.distanceAngleH);
		out.println("xmWpDistAngleV:" + this.distanceAngleV);
		out.println("xmAutoKm:" + this.autoConvertKm);
		out.println("xmWpDistPrecision:" + this.waypointDistancePrecision);
		out.println("xmCrossDimTp:" + this.crossDimensionalTp);
		out.println("xmTempWpGlobal:" + this.tempWaypointsGlobal);
		out.println("xmPartialYTp:" + this.partialYTeleportation);
		out.println("xmDefaultTpCmd:" + this.defaultTeleportCommand);
		out.println("xmInfoCoords:" + this.displayCoords);
		out.println("xmInfoBiome:" + this.displayBiome);
		out.println("xmInfoLight:" + this.displayLightLevel);
		out.println("xmInfoLightType:" + this.lightLevelType);
		out.println("xmInfoTime:" + this.showTime);
		out.println("xmInfoRealTime:" + this.showRealTime);
		out.println("xmInfoAngles:" + this.showAngles);
		out.println("xmInfoDimension:" + this.showDimension);
		out.println("xmInfoWeather:" + this.showWeather);
		out.println("xmInfoChunk:" + this.showChunkCoords);
		out.println("xmInfoOverworld:" + this.showOverworldCoords);
		out.println("xmInfoCustomSub:" + this.showCustomSubWorld);
		out.println("xmInfoLightOverlay:" + this.showLightOverlayIndicator);
		out.println("xmInfoManualCave:" + this.showManualCaveIndicator);
		out.println("xmInfoAlign:" + this.infoTextAlign);
		out.println("xmInfoBackground:" + this.infoBackground);
		out.println("xmInfoBgOpacity:" + this.infoBackgroundOpacity);
		out.println("xmInfoTextColor:" + this.infoTextColor);
		out.println("xmShowOptionsButton:" + this.showOptionsButton);
		out.println("xmFairPlay:" + this.fairPlay);
		out.println("xmHideIPs:" + this.hideIPsWorldNames);
		out.println("xmPersistMap:" + this.persistMapData);
		out.println("xmUpdateBudget:" + this.updateBudgetLevel);
		out.println("xmMinimapItem:" + this.minimapItem);
		out.println("xmPosition:" + this.positionPreset);
		out.println("xmCustomX:" + this.customX);
		out.println("xmCustomY:" + this.customY);
		for (int c = 0; c < this.radar.length; ++c) {
			String p = RADAR_KEY_PREFIXES[c];
			RadarCategory cat = this.radar[c];
			out.println(p + "Enabled:" + cat.enabled);
			out.println(p + "Color:" + cat.color);
			out.println(p + "UntamedColor:" + cat.untamedColor);
			out.println(p + "Icons:" + cat.icons);
			out.println(p + "Names:" + cat.names);
			out.println(p + "IconScale:" + cat.iconScale);
			out.println(p + "NameScale:" + cat.nameScale);
		}
	}

	/** Resets only the options in one submenu (radar categories included for GROUP_RADAR). */
	public void resetGroup(int group) {
		MinimapConfig def = new MinimapConfig();
		switch (group) {
		case GROUP_MAIN:
			this.minimapEnabled = def.minimapEnabled;
			this.safeMode = def.safeMode;
			this.radarEnabled = def.radarEnabled;
			this.caveMaps = def.caveMaps;
			this.displayWaypoints = def.displayWaypoints;
			this.ingameWaypoints = def.ingameWaypoints;
			break;
		case GROUP_VIEW:
			this.minimapSize = def.minimapSize;
			this.lockNorth = def.lockNorth;
			this.minimapShape = def.minimapShape;
			this.zoom = def.zoom;
			this.opacity = def.opacity;
			this.lighting = def.lighting;
			this.caveZoom = def.caveZoom;
			this.uiScale = def.uiScale;
			this.frameStyle = def.frameStyle;
			this.frameColor = def.frameColor;
			this.centerEnlarged = def.centerEnlarged;
			this.zoomOutEnlarged = def.zoomOutEnlarged;
			this.zoomEnlarged = def.zoomEnlarged;
			this.keepRotationEnlarged = def.keepRotationEnlarged;
			this.enlargedToggle = def.enlargedToggle;
			this.hideUnderF3 = def.hideUnderF3;
			this.hideUnderScreen = def.hideUnderScreen;
			this.bossHealthPushBox = def.bossHealthPushBox;
			this.avoidHudPlayer = def.avoidHudPlayer;
			break;
		case GROUP_BLOCK_MAP:
			this.blockColors = def.blockColors;
			this.biomesVanilla = def.biomesVanilla;
			this.terrainDepth = def.terrainDepth;
			this.terrainSlopes = def.terrainSlopes;
			this.blockTransparency = def.blockTransparency;
			this.showFlowers = def.showFlowers;
			this.displayRedstone = def.displayRedstone;
			this.displayStainedGlass = def.displayStainedGlass;
			this.adjustHeightShortBlocks = def.adjustHeightShortBlocks;
			this.antiAliasing = def.antiAliasing;
			this.biomeBlending = def.biomeBlending;
			this.undiscoveredOpacity = def.undiscoveredOpacity;
			this.lightOverlay = def.lightOverlay;
			this.lightOverlayType = def.lightOverlayType;
			this.lightOverlayMinLight = def.lightOverlayMinLight;
			this.lightOverlayMaxLight = def.lightOverlayMaxLight;
			this.lightOverlayColor = def.lightOverlayColor;
			break;
		case GROUP_CAVE:
			this.autoCaveMode = def.autoCaveMode;
			this.caveRoofSize = def.caveRoofSize;
			this.caveDepth = def.caveDepth;
			this.caveToggleTimerMs = def.caveToggleTimerMs;
			this.legibleCaveMaps = def.legibleCaveMaps;
			this.manualCaveStartY = def.manualCaveStartY;
			break;
		case GROUP_RADAR:
			this.radarPreset = def.radarPreset;
			this.entityAmount = def.entityAmount;
			this.entityHeightLimit = def.entityHeightLimit;
			this.entityDepth = def.entityDepth;
			this.startFadingAt = def.startFadingAt;
			this.dotsSize = def.dotsSize;
			this.dotsStyle = def.dotsStyle;
			this.smoothDots = def.smoothDots;
			this.mainEntityAs = def.mainEntityAs;
			this.mainEntityDotSize = def.mainEntityDotSize;
			this.arrowScale = def.arrowScale;
			this.arrowColor = def.arrowColor;
			this.arrowOpacity = def.arrowOpacity;
			this.alwaysEntityNametags = def.alwaysEntityNametags;
			this.renderOverFrame = def.renderOverFrame;
			this.radarItemFrames = def.radarItemFrames;
			this.hideInvisibleEntities = def.hideInvisibleEntities;
			for (int c = 0; c < this.radar.length; ++c) {
				this.radar[c].copyFrom(def.radar[c]);
			}
			break;
		case GROUP_OVERLAYS:
			this.chunkGrid = def.chunkGrid;
			this.slimeChunks = def.slimeChunks;
			this.chunkGridLineWidth = def.chunkGridLineWidth;
			this.compassLocation = def.compassLocation;
			this.compassOverWaypoints = def.compassOverWaypoints;
			this.compassOverEverything = def.compassOverEverything;
			this.compassScale = def.compassScale;
			this.compassColor = def.compassColor;
			this.northCompassColor = def.northCompassColor;
			break;
		case GROUP_WAYPOINTS:
			this.deathpoints = def.deathpoints;
			this.keepOldDeathpoints = def.keepOldDeathpoints;
			this.deleteReachedDeathpoints = def.deleteReachedDeathpoints;
			this.switchToAutoOnDeath = def.switchToAutoOnDeath;
			this.renderAllWpSets = def.renderAllWpSets;
			this.waypointsBottom = def.waypointsBottom;
			this.hideWpCoords = def.hideWpCoords;
			this.showDistance = def.showDistance;
			this.multipleWaypointInfo = def.multipleWaypointInfo;
			this.alwaysShowDistance = def.alwaysShowDistance;
			this.waypointNameAboveDistance = def.waypointNameAboveDistance;
			this.waypointsScale = def.waypointsScale;
			this.waypointsCloseScale = def.waypointsCloseScale;
			this.waypointsClampDepth = def.waypointsClampDepth;
			this.waypointsNameScale = def.waypointsNameScale;
			this.waypointsDistanceScale = def.waypointsDistanceScale;
			this.onMapWpScale = def.onMapWpScale;
			this.waypointOpacityIngame = def.waypointOpacityIngame;
			this.waypointOpacityMap = def.waypointOpacityMap;
			this.waypointsMaxDistance = def.waypointsMaxDistance;
			this.waypointsMinDistance = def.waypointsMinDistance;
			this.dimensionScaledMaxDistance = def.dimensionScaledMaxDistance;
			this.distanceAngleH = def.distanceAngleH;
			this.distanceAngleV = def.distanceAngleV;
			this.autoConvertKm = def.autoConvertKm;
			this.waypointDistancePrecision = def.waypointDistancePrecision;
			this.crossDimensionalTp = def.crossDimensionalTp;
			this.tempWaypointsGlobal = def.tempWaypointsGlobal;
			this.partialYTeleportation = def.partialYTeleportation;
			this.defaultTeleportCommand = def.defaultTeleportCommand;
			break;
		case GROUP_INFO:
			this.displayCoords = def.displayCoords;
			this.displayBiome = def.displayBiome;
			this.displayLightLevel = def.displayLightLevel;
			this.lightLevelType = def.lightLevelType;
			this.showTime = def.showTime;
			this.showRealTime = def.showRealTime;
			this.showAngles = def.showAngles;
			this.showDimension = def.showDimension;
			this.showWeather = def.showWeather;
			this.showChunkCoords = def.showChunkCoords;
			this.showOverworldCoords = def.showOverworldCoords;
			this.showCustomSubWorld = def.showCustomSubWorld;
			this.showLightOverlayIndicator = def.showLightOverlayIndicator;
			this.showManualCaveIndicator = def.showManualCaveIndicator;
			this.infoTextAlign = def.infoTextAlign;
			this.infoBackground = def.infoBackground;
			this.infoBackgroundOpacity = def.infoBackgroundOpacity;
			this.infoTextColor = def.infoTextColor;
			break;
		case GROUP_MISC:
			this.showOptionsButton = def.showOptionsButton;
			this.fairPlay = def.fairPlay;
			this.hideIPsWorldNames = def.hideIPsWorldNames;
			this.persistMapData = def.persistMapData;
			this.updateBudgetLevel = def.updateBudgetLevel;
			this.minimapItem = def.minimapItem;
			break;
		default:
			resetAll();
			break;
		}
	}

	public void resetAll() {
		copyFrom(new MinimapConfig());
	}

	public void resetRadarDefaults() {
		MinimapConfig def = new MinimapConfig();
		for (int c = 0; c < this.radar.length; ++c) {
			this.radar[c].copyFrom(def.radar[c]);
		}
		syncRadarPreset();
	}

	/**
	 * Which radar preset the current category enables match, or
	 * {@link #RADAR_PRESET_CUSTOM} when they match none. Only the enabled
	 * flags are compared; colors, icons and names are user settings.
	 */
	public int getRadarPreset() {
		if (matchesRadarPreset(RADAR_PRESET_PLAYERS)) {
			return RADAR_PRESET_PLAYERS;
		}
		if (matchesRadarPreset(RADAR_PRESET_PLAYERS_HOSTILE)) {
			return RADAR_PRESET_PLAYERS_HOSTILE;
		}
		if (matchesRadarPreset(RADAR_PRESET_ALL)) {
			return RADAR_PRESET_ALL;
		}
		return RADAR_PRESET_CUSTOM;
	}

	private boolean matchesRadarPreset(int preset) {
		switch (preset) {
		case RADAR_PRESET_PLAYERS:
			return this.radar[CAT_PLAYERS].enabled && !this.radar[CAT_FRIENDLY].enabled && !this.radar[CAT_HOSTILE].enabled && !this.radar[CAT_TAMED].enabled && !this.radar[CAT_ITEMS].enabled && !this.radar[CAT_OTHER].enabled;
		case RADAR_PRESET_PLAYERS_HOSTILE:
			return this.radar[CAT_PLAYERS].enabled && !this.radar[CAT_FRIENDLY].enabled && this.radar[CAT_HOSTILE].enabled && !this.radar[CAT_TAMED].enabled && !this.radar[CAT_ITEMS].enabled && !this.radar[CAT_OTHER].enabled;
		case RADAR_PRESET_ALL:
			return this.radar[CAT_PLAYERS].enabled && this.radar[CAT_FRIENDLY].enabled && this.radar[CAT_HOSTILE].enabled && this.radar[CAT_TAMED].enabled && this.radar[CAT_ITEMS].enabled && this.radar[CAT_OTHER].enabled;
		default:
			return false;
		}
	}

	/**
	 * Applies a radar preset: sets which categories show dots and turns
	 * the radar on. {@link #RADAR_PRESET_CUSTOM} only records the
	 * selection and keeps the current categories. Colors, icons and
	 * names are left untouched.
	 */
	public void applyRadarPreset(int preset) {
		if (preset < RADAR_PRESET_CUSTOM || preset >= RADAR_PRESET_COUNT) {
			return;
		}
		this.radarPreset = preset;
		if (preset == RADAR_PRESET_CUSTOM) {
			return;
		}
		switch (preset) {
		case RADAR_PRESET_PLAYERS:
			setRadarEnabledMask(true, false, false, false, false, false);
			break;
		case RADAR_PRESET_PLAYERS_HOSTILE:
			setRadarEnabledMask(true, false, true, false, false, false);
			break;
		case RADAR_PRESET_ALL:
			setRadarEnabledMask(true, true, true, true, true, true);
			break;
		default:
			break;
		}
		if (preset == RADAR_PRESET_ALL) {
			this.radarItemFrames = true;
		}
		this.radarEnabled = true;
	}

	private void setRadarEnabledMask(boolean players, boolean friendly, boolean hostile,
			boolean tamed, boolean items, boolean other) {
		this.radar[CAT_PLAYERS].enabled = players;
		this.radar[CAT_FRIENDLY].enabled = friendly;
		this.radar[CAT_HOSTILE].enabled = hostile;
		this.radar[CAT_TAMED].enabled = tamed;
		this.radar[CAT_ITEMS].enabled = items;
		this.radar[CAT_OTHER].enabled = other;
	}

	/** Re-derives the stored preset after a manual category toggle. */
	public void syncRadarPreset() {
		this.radarPreset = getRadarPreset();
	}

	public void copyFrom(MinimapConfig def) {
		this.minimapEnabled = def.minimapEnabled;
		this.safeMode = def.safeMode;
		this.radarEnabled = def.radarEnabled;
		this.caveMaps = def.caveMaps;
		this.displayWaypoints = def.displayWaypoints;
		this.ingameWaypoints = def.ingameWaypoints;
		this.minimapSize = def.minimapSize;
		this.lockNorth = def.lockNorth;
		this.minimapShape = def.minimapShape;
		this.zoom = def.zoom;
		this.opacity = def.opacity;
		this.lighting = def.lighting;
		this.caveZoom = def.caveZoom;
		this.uiScale = def.uiScale;
		this.frameStyle = def.frameStyle;
		this.frameColor = def.frameColor;
		this.centerEnlarged = def.centerEnlarged;
		this.zoomOutEnlarged = def.zoomOutEnlarged;
		this.zoomEnlarged = def.zoomEnlarged;
		this.keepRotationEnlarged = def.keepRotationEnlarged;
		this.enlargedToggle = def.enlargedToggle;
		this.hideUnderF3 = def.hideUnderF3;
		this.hideUnderScreen = def.hideUnderScreen;
		this.bossHealthPushBox = def.bossHealthPushBox;
		this.avoidHudPlayer = def.avoidHudPlayer;
		this.blockColors = def.blockColors;
		this.biomesVanilla = def.biomesVanilla;
		this.terrainDepth = def.terrainDepth;
		this.terrainSlopes = def.terrainSlopes;
		this.blockTransparency = def.blockTransparency;
		this.showFlowers = def.showFlowers;
		this.displayRedstone = def.displayRedstone;
		this.displayStainedGlass = def.displayStainedGlass;
		this.adjustHeightShortBlocks = def.adjustHeightShortBlocks;
		this.antiAliasing = def.antiAliasing;
		this.biomeBlending = def.biomeBlending;
		this.undiscoveredOpacity = def.undiscoveredOpacity;
		this.lightOverlay = def.lightOverlay;
		this.lightOverlayType = def.lightOverlayType;
		this.lightOverlayMinLight = def.lightOverlayMinLight;
		this.lightOverlayMaxLight = def.lightOverlayMaxLight;
		this.lightOverlayColor = def.lightOverlayColor;
		this.autoCaveMode = def.autoCaveMode;
		this.caveRoofSize = def.caveRoofSize;
		this.caveDepth = def.caveDepth;
		this.caveToggleTimerMs = def.caveToggleTimerMs;
		this.legibleCaveMaps = def.legibleCaveMaps;
		this.manualCaveStartY = def.manualCaveStartY;
		this.radarPreset = def.radarPreset;
		this.entityAmount = def.entityAmount;
		this.entityHeightLimit = def.entityHeightLimit;
		this.entityDepth = def.entityDepth;
		this.startFadingAt = def.startFadingAt;
		this.dotsSize = def.dotsSize;
		this.dotsStyle = def.dotsStyle;
		this.smoothDots = def.smoothDots;
		this.mainEntityAs = def.mainEntityAs;
		this.mainEntityDotSize = def.mainEntityDotSize;
		this.arrowScale = def.arrowScale;
		this.arrowColor = def.arrowColor;
		this.arrowOpacity = def.arrowOpacity;
		this.alwaysEntityNametags = def.alwaysEntityNametags;
		this.renderOverFrame = def.renderOverFrame;
		this.radarItemFrames = def.radarItemFrames;
		this.hideInvisibleEntities = def.hideInvisibleEntities;
		this.chunkGrid = def.chunkGrid;
		this.slimeChunks = def.slimeChunks;
		this.chunkGridLineWidth = def.chunkGridLineWidth;
		this.compassLocation = def.compassLocation;
		this.compassOverWaypoints = def.compassOverWaypoints;
		this.compassOverEverything = def.compassOverEverything;
		this.compassScale = def.compassScale;
		this.compassColor = def.compassColor;
		this.northCompassColor = def.northCompassColor;
		this.deathpoints = def.deathpoints;
		this.keepOldDeathpoints = def.keepOldDeathpoints;
		this.deleteReachedDeathpoints = def.deleteReachedDeathpoints;
		this.switchToAutoOnDeath = def.switchToAutoOnDeath;
		this.renderAllWpSets = def.renderAllWpSets;
		this.waypointsBottom = def.waypointsBottom;
		this.hideWpCoords = def.hideWpCoords;
		this.showDistance = def.showDistance;
		this.multipleWaypointInfo = def.multipleWaypointInfo;
		this.alwaysShowDistance = def.alwaysShowDistance;
		this.waypointNameAboveDistance = def.waypointNameAboveDistance;
		this.waypointsScale = def.waypointsScale;
		this.waypointsCloseScale = def.waypointsCloseScale;
		this.waypointsClampDepth = def.waypointsClampDepth;
		this.waypointsNameScale = def.waypointsNameScale;
		this.waypointsDistanceScale = def.waypointsDistanceScale;
		this.onMapWpScale = def.onMapWpScale;
		this.waypointOpacityIngame = def.waypointOpacityIngame;
		this.waypointOpacityMap = def.waypointOpacityMap;
		this.waypointsMaxDistance = def.waypointsMaxDistance;
		this.waypointsMinDistance = def.waypointsMinDistance;
		this.dimensionScaledMaxDistance = def.dimensionScaledMaxDistance;
		this.distanceAngleH = def.distanceAngleH;
		this.distanceAngleV = def.distanceAngleV;
		this.autoConvertKm = def.autoConvertKm;
		this.waypointDistancePrecision = def.waypointDistancePrecision;
		this.crossDimensionalTp = def.crossDimensionalTp;
		this.tempWaypointsGlobal = def.tempWaypointsGlobal;
		this.partialYTeleportation = def.partialYTeleportation;
		this.defaultTeleportCommand = def.defaultTeleportCommand;
		this.displayCoords = def.displayCoords;
		this.displayBiome = def.displayBiome;
		this.displayLightLevel = def.displayLightLevel;
		this.lightLevelType = def.lightLevelType;
		this.showTime = def.showTime;
		this.showRealTime = def.showRealTime;
		this.showAngles = def.showAngles;
		this.showDimension = def.showDimension;
		this.showWeather = def.showWeather;
		this.showChunkCoords = def.showChunkCoords;
		this.showOverworldCoords = def.showOverworldCoords;
		this.showCustomSubWorld = def.showCustomSubWorld;
		this.showLightOverlayIndicator = def.showLightOverlayIndicator;
		this.showManualCaveIndicator = def.showManualCaveIndicator;
		this.infoTextAlign = def.infoTextAlign;
		this.infoBackground = def.infoBackground;
		this.infoBackgroundOpacity = def.infoBackgroundOpacity;
		this.infoTextColor = def.infoTextColor;
		this.showOptionsButton = def.showOptionsButton;
		this.fairPlay = def.fairPlay;
		this.hideIPsWorldNames = def.hideIPsWorldNames;
		this.persistMapData = def.persistMapData;
		this.updateBudgetLevel = def.updateBudgetLevel;
		this.minimapItem = def.minimapItem;
		this.positionPreset = def.positionPreset;
		this.customX = def.customX;
		this.customY = def.customY;
		for (int c = 0; c < this.radar.length; ++c) {
			this.radar[c].copyFrom(def.radar[c]);
		}
	}

	private static int clampInt(int v, int min, int max) {
		return v < min ? min : (v > max ? max : v);
	}
}
