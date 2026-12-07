"""Single source of truth for the built-in Xaero's Minimap port options.

Consumed by gen_minimap_config.py (emits MinimapConfig.java) and
gen_minimap_translations.py (collects every label/tooltip/value key).
"""

# Option groups (submenus of the main Minimap Settings screen)
GROUP_MAIN = 0
GROUP_VIEW = 1
GROUP_BLOCK_MAP = 2
GROUP_CAVE = 3
GROUP_RADAR = 4
GROUP_OVERLAYS = 5
GROUP_WAYPOINTS = 6
GROUP_INFO = 7
GROUP_MISC = 8

GROUPS = [
    (GROUP_VIEW, "view", "gui.xaero_minimap_view_settings"),
    (GROUP_BLOCK_MAP, "block_map", "gui.xaero_minimap_block_map_settings"),
    (GROUP_CAVE, "cave", "gui.xaero_cave_maps"),
    (GROUP_RADAR, "radar", "gui.xaero_entity_radar_settings"),
    (GROUP_OVERLAYS, "overlays", "gui.xaero_overlay_settings"),
    (GROUP_WAYPOINTS, "waypoints", "gui.xaero_waypoint_settings"),
    (GROUP_INFO, "info", "gui.xaero_minimap_info_settings"),
    (GROUP_MISC, "misc", "gui.xaero_minimap_misc_settings"),
]

# Row types
T_BOOL = 0
T_ENUM = 1
T_INT = 2
T_FLOAT = 3
T_STRING = 4
T_ACTION = 5

# Numeric label formats
FMT_RAW = 0
FMT_PERCENT = 1
FMT_AUTO = 2          # 0 (min) displays "Auto"
FMT_UNLIMITED = 3     # 0 (min) displays "Unlimited"
FMT_NEVER = 4         # 0 (min) displays "Never"
FMT_MS = 5            # milliseconds shown as seconds (0.5s)
FMT_BLOCKS = 6        # " blocks"
FMT_CHUNKS = 7        # " chunks"
FMT_MULT = 8          # zoom multiplier ("1.0x")
FMT_OFF = 9           # 0 (min) displays "Off"
FMT_NONE_ITEM = 10    # "-" displays "None"

BOOL_VALUES = ["gui.xaero_false", "gui.xaero_true"]
CHAT_COLORS = [
    "gui.xaero_black", "gui.xaero_dark_blue", "gui.xaero_dark_green",
    "gui.xaero_dark_aqua", "gui.xaero_dark_red", "gui.xaero_dark_purple",
    "gui.xaero_gold", "gui.xaero_gray", "gui.xaero_dark_gray",
    "gui.xaero_blue", "gui.xaero_green", "gui.xaero_aqua",
    "gui.xaero_red", "gui.xaero_purple", "gui.xaero_yellow",
    "gui.xaero_white",
]
LIST_ALWAYS = ["gui.xaero_names_off", "gui.xaero_names_list", "gui.xaero_names_always"]
LIGHT_TYPES = ["gui.xaero_light_block", "gui.xaero_light_sky", "gui.xaero_light_both2", "gui.xaero_light_all"]


def opt(field, key, group, typ, default, label, tooltip=None, *,
        min_v=0, max_v=None, steps=1, values=None, fmt=FMT_RAW, rescan=False,
        action=None):
    if max_v is None:
        max_v = (len(values) - 1) if (typ == T_ENUM and values) else 1
    return {
        "field": field,
        "key": key,
        "group": group,
        "type": typ,
        "default": default,
        "label": label,
        "tooltip": tooltip,
        "min": min_v,
        "max": max_v,
        "steps": steps,
        "values": values,
        "fmt": fmt,
        "rescan": rescan,
        "action": action,
    }


# Fields listed here are emitted in order within their group.
# Every option is persisted in options.txt with its `key`.
OPTIONS = [
    # --- Quick toggles on the main screen ---
    opt("minimapEnabled", "xmEnabled", GROUP_MAIN, T_BOOL, True,
        "gui.xaero_minimap", "minimap.tooltip.minimapEnabled"),
    opt("safeMode", "xmSafeMode", GROUP_MAIN, T_BOOL, False,
        "gui.xaero_safe_mode", "gui.xaero_safe_mode_box"),
    opt("radarEnabled", "xmRadarEnabled", GROUP_MAIN, T_BOOL, True,
        "gui.xaero_entity_radar", "minimap.tooltip.radarEnabled"),
    opt("caveMaps", "xmCaveMaps", GROUP_MAIN, T_BOOL, True,
        "gui.xaero_cave_maps", "gui.xaero_box_cave_maps2"),
    opt("displayWaypoints", "xmMapWaypoints", GROUP_MAIN, T_BOOL, True,
        "gui.xaero_display_waypoints", "minimap.tooltip.displayWaypoints"),
    opt("ingameWaypoints", "xmWorldWaypoints", GROUP_MAIN, T_BOOL, True,
        "gui.xaero_ingame_waypoints", "minimap.tooltip.ingameWaypoints"),

    # --- View Settings ---
    opt("minimapSize", "xmSize", GROUP_VIEW, T_INT, 0,
        "gui.xaero_minimap_size", "gui.xaero_box_minimap_size",
        min_v=0, max_v=300, steps=30, fmt=FMT_AUTO),
    opt("lockNorth", "xmLockNorth", GROUP_VIEW, T_BOOL, False,
        "gui.xaero_lock_north", "minimap.tooltip.lockNorth"),
    opt("minimapShape", "xmShape", GROUP_VIEW, T_ENUM, 0,
        "gui.xaero_minimap_shape", "minimap.tooltip.shape",
        values=["gui.xaero_minimap_shape_square", "gui.xaero_minimap_shape_circle"]),
    opt("zoom", "xmZoom", GROUP_VIEW, T_ENUM, 1,
        "gui.xaero_zoom", "minimap.tooltip.zoom",
        values=["minimap.value.zoom.05", "minimap.value.zoom.10", "minimap.value.zoom.15",
                "minimap.value.zoom.20", "minimap.value.zoom.30"]),
    opt("opacity", "xmOpacity", GROUP_VIEW, T_INT, 100,
        "gui.xaero_opacity", "minimap.tooltip.opacity",
        min_v=10, max_v=100, steps=90, fmt=FMT_PERCENT),
    opt("lighting", "xmLighting", GROUP_VIEW, T_BOOL, True,
        "gui.xaero_lighting", "minimap.tooltip.lighting", rescan=True),
    opt("caveZoom", "xmCaveZoom", GROUP_VIEW, T_ENUM, 0,
        "gui.xaero_cave_zoom", "gui.xaero_box_cave_zoom",
        values=["options.off", "minimap.value.caveZoom.125", "minimap.value.caveZoom.15",
                "minimap.value.caveZoom.20", "minimap.value.caveZoom.30"]),
    opt("uiScale", "xmUiScale", GROUP_VIEW, T_INT, 0,
        "gui.xaero_ui_scale", "gui.xaero_box_ui_scale",
        min_v=0, max_v=4, steps=4, fmt=FMT_AUTO),
    opt("frameStyle", "xmFrameStyle", GROUP_VIEW, T_ENUM, 0,
        "gui.xaero_minimap_frame", "minimap.tooltip.frameStyle",
        values=["gui.xaero_minimap_frame_default", "gui.xaero_minimap_frame_colored_thick",
                "gui.xaero_minimap_frame_colored_thin", "options.off"]),
    opt("frameColor", "xmFrameColor", GROUP_VIEW, T_ENUM, 0,
        "gui.xaero_minimap_frame_color", "gui.xaero_box_minimap_frame_color", values=CHAT_COLORS),
    opt("centerEnlarged", "xmCenterEnlarged", GROUP_VIEW, T_BOOL, False,
        "gui.xaero_centered_enlarged", "minimap.tooltip.centerEnlarged"),
    opt("zoomOutEnlarged", "xmZoomOutEnlarged", GROUP_VIEW, T_BOOL, False,
        "gui.xaero_zoomed_out_enlarged", "minimap.tooltip.zoomOutEnlarged"),
    opt("zoomEnlarged", "xmZoomEnlarged", GROUP_VIEW, T_ENUM, 0,
        "gui.xaero_zoom_on_enlarge", "minimap.tooltip.zoomEnlarged",
        values=["gui.xaero_zoom_on_enlarge_auto", "minimap.value.zoom.025", "minimap.value.zoom.05",
                "minimap.value.zoom.10", "minimap.value.zoom.15"]),
    opt("keepRotationEnlarged", "xmKeepRotEnlarged", GROUP_VIEW, T_BOOL, False,
        "gui.xaero_keep_enlarged_minimap_unlocked", "gui.xaero_box_keep_enlarged_minimap_unlocked"),
    opt("enlargedToggle", "xmEnlargedToggle", GROUP_VIEW, T_BOOL, False,
        "gui.xaero_enlarged_minimap_a_toggle", "gui.xaero_box_enlarged_minimap_a_toggle"),
    opt("hideUnderF3", "xmHideUnderF3", GROUP_VIEW, T_BOOL, False,
        "gui.xaero_hide_minimap_under_f3", "gui.xaero_box_hide_minimap_under_f3"),
    opt("hideUnderScreen", "xmHideUnderScreen", GROUP_VIEW, T_BOOL, False,
        "gui.xaero_hide_minimap_under_screen", "gui.xaero_box_hide_minimap_under_screen"),
    opt("bossHealthPushBox", "xmBossPushBox", GROUP_VIEW, T_ENUM, 1,
        "gui.xaero_pushbox_boss_health", "gui.xaero_box_pushbox_boss_health",
        values=["gui.xaero_pushbox_normal", "gui.xaero_pushbox_screen_height", "options.off"]),
    opt("avoidHudPlayer", "xmAvoidHudPlayer", GROUP_VIEW, T_BOOL, True,
        "minimap.option.avoidHudPlayer", "minimap.tooltip.avoidHudPlayer"),

    # --- Block Map Settings ---
    opt("blockColors", "xmBlockColors", GROUP_BLOCK_MAP, T_ENUM, 0,
        "gui.xaero_block_colours", "minimap.tooltip.blockColors",
        values=["gui.xaero_accurate", "gui.xaero_vanilla"], rescan=True),
    opt("biomesVanilla", "xmBiomesVanilla", GROUP_BLOCK_MAP, T_BOOL, True,
        "gui.xaero_biomes_vanilla", "minimap.tooltip.biomesVanilla", rescan=True),
    opt("terrainDepth", "xmTerrainDepth", GROUP_BLOCK_MAP, T_BOOL, True,
        "gui.xaero_terrain_depth", "minimap.tooltip.terrainDepth"),
    opt("terrainSlopes", "xmTerrainSlopes", GROUP_BLOCK_MAP, T_ENUM, 0,
        "gui.xaero_terrain_slopes", "minimap.tooltip.terrainSlopes",
        values=["gui.xaero_slopes_default_3d", "gui.xaero_slopes_default_2d",
                "gui.xaero_slopes_legacy", "options.off"]),
    opt("blockTransparency", "xmBlockTransparency", GROUP_BLOCK_MAP, T_BOOL, True,
        "gui.xaero_block_transparency", "minimap.tooltip.blockTransparency", rescan=True),
    opt("showFlowers", "xmShowFlowers", GROUP_BLOCK_MAP, T_BOOL, True,
        "gui.xaero_show_flowers", "minimap.tooltip.showFlowers", rescan=True),
    opt("displayRedstone", "xmShowRedstone", GROUP_BLOCK_MAP, T_BOOL, False,
        "gui.xaero_display_redstone", "minimap.tooltip.displayRedstone", rescan=True),
    opt("displayStainedGlass", "xmStainedGlass", GROUP_BLOCK_MAP, T_BOOL, True,
        "gui.xaero_display_stained_glass", "minimap.tooltip.displayStainedGlass", rescan=True),
    opt("adjustHeightShortBlocks", "xmAdjustShort", GROUP_BLOCK_MAP, T_BOOL, True,
        "gui.xaero_adjust_height_for_carpetlike_blocks",
        "gui.xaero_box_adjust_height_for_carpetlike_blocks", rescan=True),
    opt("antiAliasing", "xmAntiAliasing", GROUP_BLOCK_MAP, T_BOOL, False,
        "gui.xaero_antialiasing", "minimap.tooltip.antiAliasing"),
    opt("biomeBlending", "xmBiomeBlending", GROUP_BLOCK_MAP, T_BOOL, True,
        "gui.xaero_biome_blending", "gui.xaero_box_biome_blending", rescan=True),
    opt("undiscoveredOpacity", "xmUndiscoveredOpacity", GROUP_BLOCK_MAP, T_INT, 85,
        "gui.xaero_minimap_undiscovered_opacity", "gui.xaero_box_minimap_undiscovered_opacity",
        min_v=0, max_v=100, steps=100, fmt=FMT_PERCENT),
    opt("lightOverlay", "xmLightOverlay", GROUP_BLOCK_MAP, T_BOOL, False,
        "gui.xaero_light_overlay", "gui.xaero_box_light_overlay_type"),
    opt("lightOverlayType", "xmLightOverlayType", GROUP_BLOCK_MAP, T_ENUM, 0,
        "gui.xaero_light_overlay_type", "gui.xaero_box_light_overlay_type",
        values=["gui.xaero_light_block", "gui.xaero_light_sky", "gui.xaero_light_both2"]),
    opt("lightOverlayMinLight", "xmLightOverlayMin", GROUP_BLOCK_MAP, T_INT, 0,
        "gui.xaero_light_overlay_min_light", "minimap.tooltip.lightOverlayMin",
        min_v=0, max_v=15, steps=15),
    opt("lightOverlayMaxLight", "xmLightOverlayMax", GROUP_BLOCK_MAP, T_INT, 7,
        "gui.xaero_light_overlay_max_light", "minimap.tooltip.lightOverlayMax",
        min_v=0, max_v=15, steps=15),
    opt("lightOverlayColor", "xmLightOverlayColor", GROUP_BLOCK_MAP, T_ENUM, 12,
        "gui.xaero_light_overlay_color", "minimap.tooltip.lightOverlayColor", values=CHAT_COLORS),

    # --- Cave Mode Settings ---
    opt("autoCaveMode", "xmAutoCaveMode", GROUP_CAVE, T_BOOL, True,
        "gui.xaero_mm_auto_cave_mode", "gui.xaero_mm_box_auto_cave_mode"),
    opt("caveRoofSize", "xmCaveRoof", GROUP_CAVE, T_INT, 3,
        "gui.xaero_roof", "gui.xaero_box_cave_maps2",
        min_v=1, max_v=11, steps=5, fmt=FMT_CHUNKS),  # odd NxN roof size (1x1, 3x3, ... 11x11)
    opt("caveDepth", "xmCaveDepth", GROUP_CAVE, T_INT, 10,
        "gui.xaero_cave_maps_depth", "minimap.tooltip.caveDepth",
        min_v=1, max_v=32, steps=31, fmt=FMT_BLOCKS),
    opt("caveToggleTimerMs", "xmCaveToggleTimer", GROUP_CAVE, T_INT, 1000,
        "gui.xaero_cave_mode_toggle_timer", "gui.xaero_box_cave_mode_toggle_timer",
        min_v=0, max_v=5000, steps=20, fmt=FMT_MS),
    opt("legibleCaveMaps", "xmLegibleCaves", GROUP_CAVE, T_BOOL, True,
        "gui.xaero_legible_cave_maps", "gui.xaero_box_legible_cave_maps"),
    opt("manualCaveStartY", "xmManualCaveY", GROUP_CAVE, T_INT, 0,
        "gui.xaero_manual_cave_mode_start", "gui.xaero_box_manual_cave_mode_start",
        min_v=0, max_v=255, steps=255, fmt=FMT_AUTO),

    # --- Entity Radar Settings (global) ---
    opt("radarPreset", "xmRadarPreset", GROUP_RADAR, T_ENUM, 0,
        "minimap.option.radarPreset", "minimap.tooltip.radarPreset",
        values=["minimap.value.radarPreset.custom", "minimap.value.radarPreset.players",
                "minimap.value.radarPreset.playersHostile", "minimap.value.radarPreset.all"]),
    opt("entityAmount", "xmEntityAmount", GROUP_RADAR, T_INT, 100,
        "gui.xaero_entity_amount", "gui.xaero_box_entity_amount",
        min_v=10, max_v=1000, steps=99),
    opt("entityHeightLimit", "xmEntityHeightLimit", GROUP_RADAR, T_INT, 30,
        "gui.xaero_height_limit", "gui.xaero_box_height_limit",
        min_v=0, max_v=255, steps=51, fmt=FMT_UNLIMITED),
    opt("entityDepth", "xmEntityDepth", GROUP_RADAR, T_BOOL, True,
        "gui.xaero_entity_depth", "gui.xaero_box_entity_depth"),
    opt("startFadingAt", "xmStartFadingAt", GROUP_RADAR, T_INT, 0,
        "gui.xaero_start_fading_at", "gui.xaero_box_start_fading_at",
        min_v=0, max_v=64, steps=64, fmt=FMT_AUTO),
    opt("dotsSize", "xmDotsSize", GROUP_RADAR, T_INT, 2,
        "gui.xaero_dots_size", "minimap.tooltip.dotsSize",
        min_v=1, max_v=6, steps=5),
    opt("dotsStyle", "xmDotsStyle", GROUP_RADAR, T_ENUM, 0,
        "gui.xaero_dots_style", "minimap.tooltip.dotsStyle",
        values=["gui.xaero_dots_style_default", "gui.xaero_dots_style_legacy"]),
    opt("smoothDots", "xmSmoothDots", GROUP_RADAR, T_BOOL, True,
        "gui.xaero_smooth_dots", "minimap.tooltip.smoothDots"),
    opt("mainEntityAs", "xmMainEntityAs", GROUP_RADAR, T_ENUM, 0,
        "gui.xaero_main_entity_as", "minimap.tooltip.mainEntityAs",
        values=["gui.xaero_arrow", "gui.xaero_dot", "gui.xaero_crosshair"]),
    opt("mainEntityDotSize", "xmMainDotSize", GROUP_RADAR, T_INT, 2,
        "gui.xaero_main_entity_dot_size", "minimap.tooltip.mainEntityDotSize",
        min_v=1, max_v=6, steps=5),
    opt("arrowScale", "xmArrowScale", GROUP_RADAR, T_INT, 100,
        "gui.xaero_arrow_scale", "gui.xaero_box_arrow_scale",
        min_v=50, max_v=300, steps=25, fmt=FMT_PERCENT),
    opt("arrowColor", "xmArrowColor", GROUP_RADAR, T_ENUM, 12,
        "gui.xaero_arrow_colour", "gui.xaero_box_arrow_color", values=CHAT_COLORS),
    opt("arrowOpacity", "xmArrowOpacity", GROUP_RADAR, T_INT, 100,
        "gui.xaero_player_arrow_opacity", "minimap.tooltip.arrowOpacity",
        min_v=10, max_v=100, steps=90, fmt=FMT_PERCENT),
    opt("alwaysEntityNametags", "xmAlwaysNametags", GROUP_RADAR, T_BOOL, False,
        "gui.xaero_always_entity_nametags", "gui.xaero_box_always_entity_nametags2"),
    opt("renderOverFrame", "xmRadarOverFrame", GROUP_RADAR, T_ENUM, 0,
        "gui.xaero_radar_render_over_minimap", "gui.xaero_box_radar_render_over_minimap",
        values=["gui.xaero_radar_over_map_never", "gui.xaero_radar_over_map_list",
                "gui.xaero_radar_over_map_always"]),
    opt("radarItemFrames", "xmRadarItemFrames", GROUP_RADAR, T_BOOL, True,
        "gui.xaero_radar_item_frames", "minimap.tooltip.radarItemFrames"),
    opt("hideInvisibleEntities", "xmHideInvisible", GROUP_RADAR, T_BOOL, False,
        "gui.xaero_hide_invisible_entities", "minimap.tooltip.hideInvisible"),

    # --- Overlay Settings ---
    opt("chunkGrid", "xmChunkGrid", GROUP_OVERLAYS, T_BOOL, False,
        "gui.xaero_chunkgrid", "minimap.tooltip.chunkGrid"),
    opt("slimeChunks", "xmSlimeChunks", GROUP_OVERLAYS, T_BOOL, False,
        "gui.xaero_slime_chunks", "minimap.tooltip.slimeChunks"),
    opt("chunkGridLineWidth", "xmChunkGridWidth", GROUP_OVERLAYS, T_INT, 1,
        "gui.xaero_chunk_grid_line_width", "minimap.tooltip.chunkGridWidth",
        min_v=1, max_v=4, steps=3),
    opt("compassLocation", "xmCompassLocation", GROUP_OVERLAYS, T_ENUM, 1,
        "gui.xaero_compass", "gui.xaero_box_compass",
        values=["options.off", "gui.xaero_minimap_compass_on_frame",
                "gui.xaero_minimap_compass_inside_frame"]),
    opt("compassOverWaypoints", "xmCompassOverWp", GROUP_OVERLAYS, T_BOOL, False,
        "gui.xaero_compass_over_wp", "gui.xaero_box_compass_over_wp2"),
    opt("compassOverEverything", "xmCompassOverAll", GROUP_OVERLAYS, T_BOOL, False,
        "gui.xaero_compass_over_everything", "gui.xaero_box_compass_over_everything"),
    opt("compassScale", "xmCompassScale", GROUP_OVERLAYS, T_INT, 100,
        "gui.xaero_compass_scale2", "gui.xaero_box_compass_scale2",
        min_v=0, max_v=200, steps=20, fmt=FMT_AUTO),
    opt("compassColor", "xmCompassColor", GROUP_OVERLAYS, T_ENUM, 0,
        "gui.xaero_compass_color", "gui.xaero_box_compass_color", values=CHAT_COLORS),
    opt("northCompassColor", "xmNorthCompassColor", GROUP_OVERLAYS, T_ENUM, 12,
        "gui.xaero_north_compass_color", "gui.xaero_box_north_compass_color", values=CHAT_COLORS),

    # --- Waypoint Settings ---
    opt("deathpoints", "xmDeathpoints", GROUP_WAYPOINTS, T_BOOL, True,
        "gui.xaero_deathpoints", "minimap.tooltip.deathpoints"),
    opt("keepOldDeathpoints", "xmKeepOldDeathpoints", GROUP_WAYPOINTS, T_BOOL, True,
        "gui.xaero_old_deathpoints", "minimap.tooltip.keepOldDeathpoints"),
    opt("deleteReachedDeathpoints", "xmDeleteReachedDp", GROUP_WAYPOINTS, T_BOOL, False,
        "gui.xaero_delete_reached_deathpoints", "gui.xaero_box_delete_reached_deathpoints"),
    opt("switchToAutoOnDeath", "xmSwitchAutoDeath", GROUP_WAYPOINTS, T_BOOL, True,
        "gui.xaero_switch_to_auto_on_death", "gui.xaero_box_switch_to_auto_on_death"),
    opt("renderAllWpSets", "xmRenderAllSets", GROUP_WAYPOINTS, T_BOOL, False,
        "gui.xaero_render_all_wp_sets", "minimap.tooltip.renderAllWpSets"),
    opt("waypointsBottom", "xmWaypointsBottom", GROUP_WAYPOINTS, T_BOOL, False,
        "gui.xaero_waypoints_bottom", "gui.xaero_box_waypoints_bottom"),
    opt("hideWpCoords", "xmHideWpCoords", GROUP_WAYPOINTS, T_BOOL, False,
        "gui.xaero_hide_wp_coords", "minimap.tooltip.hideWpCoords"),
    opt("showDistance", "xmShowDistance", GROUP_WAYPOINTS, T_ENUM, 1,
        "gui.xaero_show_distance", "gui.xaero_box_distance2",
        values=["options.off", "gui.xaero_looking_at", "gui.xaero_all"]),
    opt("multipleWaypointInfo", "xmMultiWpDist", GROUP_WAYPOINTS, T_ENUM, 0,
        "gui.xaero_multiple_waypoint_info", "gui.xaero_box_multiple_waypoint_info",
        values=["options.off", "gui.xaero_while_sneaking", "gui.xaero_multiple_waypoints_always"]),
    opt("alwaysShowDistance", "xmAlwaysDistance", GROUP_WAYPOINTS, T_BOOL, False,
        "gui.xaero_always_show_distance", "gui.xaero_box_always_distance"),
    opt("waypointNameAboveDistance", "xmWpNameAbove", GROUP_WAYPOINTS, T_BOOL, True,
        "gui.xaero_waypoint_names", "minimap.tooltip.wpNameAbove"),
    opt("waypointsScale", "xmWpScale", GROUP_WAYPOINTS, T_INT, 250,
        "gui.xaero_waypoints_scale", "gui.xaero_box_waypoints_scale",
        min_v=50, max_v=600, steps=55, fmt=FMT_PERCENT),
    opt("waypointsCloseScale", "xmWpCloseScale", GROUP_WAYPOINTS, T_INT, 100,
        "gui.xaero_ingame_waypoint_close_scale", "gui.xaero_box_ingame_waypoint_close_scale",
        min_v=25, max_v=400, steps=15, fmt=FMT_PERCENT),
    opt("waypointsClampDepth", "xmWpClampDepth", GROUP_WAYPOINTS, T_INT, 0,
        "gui.xaero_waypoints_clamp_depth", "gui.xaero_box_waypoints_clamp_depth",
        min_v=0, max_v=100, steps=100, fmt=FMT_AUTO),
    opt("waypointsNameScale", "xmWpNameScale", GROUP_WAYPOINTS, T_INT, 50,
        "gui.xaero_waypoints_name_scale", "gui.xaero_box_waypoints_name_scale",
        min_v=25, max_v=300, steps=22, fmt=FMT_PERCENT),
    opt("waypointsDistanceScale", "xmWpDistScale", GROUP_WAYPOINTS, T_INT, 80,
        "gui.xaero_waypoints_distance_scale", "gui.xaero_box_waypoints_distance_scale",
        min_v=25, max_v=300, steps=22, fmt=FMT_PERCENT),
    opt("onMapWpScale", "xmOnMapWpScale", GROUP_WAYPOINTS, T_INT, 0,
        "gui.xaero_waypoint_onmap_scale", "minimap.tooltip.onMapWpScale",
        min_v=0, max_v=300, steps=30, fmt=FMT_AUTO),
    opt("waypointOpacityIngame", "xmWpOpacityWorld", GROUP_WAYPOINTS, T_INT, 80,
        "gui.xaero_waypoint_opacity_ingame", "minimap.tooltip.wpOpacityWorld",
        min_v=10, max_v=100, steps=90, fmt=FMT_PERCENT),
    opt("waypointOpacityMap", "xmWpOpacityMap", GROUP_WAYPOINTS, T_INT, 100,
        "gui.xaero_waypoint_opacity_map", "minimap.tooltip.wpOpacityMap",
        min_v=10, max_v=100, steps=90, fmt=FMT_PERCENT),
    opt("waypointsMaxDistance", "xmWpMaxDist", GROUP_WAYPOINTS, T_INT, 0,
        "gui.xaero_waypoints_distance", "gui.xaero_box_waypoints_distance2",
        min_v=0, max_v=10000, steps=100, fmt=FMT_UNLIMITED),
    opt("waypointsMinDistance", "xmWpMinDist", GROUP_WAYPOINTS, T_INT, 0,
        "gui.xaero_waypoints_distance_min", "minimap.tooltip.wpMinDist",
        min_v=0, max_v=500, steps=50, fmt=FMT_OFF),
    opt("dimensionScaledMaxDistance", "xmDimScaledDist", GROUP_WAYPOINTS, T_BOOL, True,
        "gui.xaero_dimension_scaled_max_waypoint_distance",
        "gui.xaero_box_dimension_scaled_max_waypoint_distance"),
    opt("distanceAngleH", "xmWpDistAngleH", GROUP_WAYPOINTS, T_INT, 60,
        "gui.xaero_waypoint_distance_visibility_angle", "minimap.tooltip.distAngleH",
        min_v=0, max_v=180, steps=36),
    opt("distanceAngleV", "xmWpDistAngleV", GROUP_WAYPOINTS, T_INT, 60,
        "gui.xaero_waypoint_distance_vertical_visibility_angle", "minimap.tooltip.distAngleV",
        min_v=0, max_v=180, steps=36),
    opt("autoConvertKm", "xmAutoKm", GROUP_WAYPOINTS, T_INT, 1000,
        "gui.xaero_auto_convert_wp_distance_km", "minimap.tooltip.autoConvertKm",
        min_v=0, max_v=10000, steps=100, fmt=FMT_NEVER),
    opt("waypointDistancePrecision", "xmWpDistPrecision", GROUP_WAYPOINTS, T_INT, 1,
        "gui.xaero_waypoint_distance_precision", "minimap.tooltip.wpDistPrecision",
        min_v=0, max_v=2, steps=2),
    opt("crossDimensionalTp", "xmCrossDimTp", GROUP_WAYPOINTS, T_BOOL, False,
        "gui.xaero_cross_tp", "minimap.tooltip.crossDimTp"),
    opt("tempWaypointsGlobal", "xmTempWpGlobal", GROUP_WAYPOINTS, T_BOOL, True,
        "gui.xaero_temp_waypoints_global", "gui.xaero_box_temp_waypoints_global"),
    opt("partialYTeleportation", "xmPartialYTp", GROUP_WAYPOINTS, T_BOOL, False,
        "gui.xaero_partial_y_teleportation", "gui.xaero_box_partial_y_teleportation"),
    opt("defaultTeleportCommand", "xmDefaultTpCmd", GROUP_WAYPOINTS, T_STRING, "/tp {x} {y} {z}",
        "gui.xaero_teleport_default_command", "gui.xaero_box_teleport_default_command"),

    # --- Information Settings ---
    opt("displayCoords", "xmInfoCoords", GROUP_INFO, T_BOOL, True,
        "gui.xaero_display_coords", "minimap.tooltip.displayCoords"),
    opt("displayBiome", "xmInfoBiome", GROUP_INFO, T_BOOL, False,
        "gui.xaero_current_biome", "minimap.tooltip.displayBiome"),
    opt("displayLightLevel", "xmInfoLight", GROUP_INFO, T_BOOL, False,
        "gui.xaero_show_light_level", "minimap.tooltip.displayLightLevel"),
    opt("lightLevelType", "xmInfoLightType", GROUP_INFO, T_ENUM, 0,
        "gui.xaero_light_overlay_type", "gui.xaero_box_light_overlay_type", values=LIGHT_TYPES),
    opt("showTime", "xmInfoTime", GROUP_INFO, T_ENUM, 0,
        "gui.xaero_show_time", "minimap.tooltip.showTime",
        values=["options.off", "gui.xaero_24h", "gui.xaero_12h"]),
    opt("showRealTime", "xmInfoRealTime", GROUP_INFO, T_ENUM, 0,
        "gui.xaero_infodisplay_real_time", "minimap.tooltip.showRealTime",
        values=["options.off", "gui.xaero_24h", "gui.xaero_12h"]),
    opt("showAngles", "xmInfoAngles", GROUP_INFO, T_BOOL, False,
        "gui.xaero_show_angles", "minimap.tooltip.showAngles"),
    opt("showDimension", "xmInfoDimension", GROUP_INFO, T_BOOL, False,
        "gui.xaero_show_dimension_name", "minimap.tooltip.showDimension"),
    opt("showWeather", "xmInfoWeather", GROUP_INFO, T_BOOL, False,
        "gui.xaero_weather_display", "minimap.tooltip.showWeather"),
    opt("showChunkCoords", "xmInfoChunk", GROUP_INFO, T_BOOL, False,
        "gui.xaero_infodisplay_chunk_coords", "minimap.tooltip.showChunkCoords"),
    opt("showOverworldCoords", "xmInfoOverworld", GROUP_INFO, T_BOOL, False,
        "gui.xaero_infodisplay_overworld_coords", "minimap.tooltip.showOverworldCoords"),
    opt("showCustomSubWorld", "xmInfoCustomSub", GROUP_INFO, T_BOOL, True,
        "gui.xaero_infodisplay_custom_sub_world", "minimap.tooltip.showCustomSubWorld"),
    opt("showLightOverlayIndicator", "xmInfoLightOverlay", GROUP_INFO, T_BOOL, True,
        "gui.xaero_infodisplay_light_overlay_indicator", "minimap.tooltip.showLightOverlayIndicator"),
    opt("showManualCaveIndicator", "xmInfoManualCave", GROUP_INFO, T_BOOL, True,
        "gui.xaero_infodisplay_manual_cave_mode_indicator", "minimap.tooltip.showManualCaveIndicator"),
    opt("infoTextAlign", "xmInfoAlign", GROUP_INFO, T_ENUM, 1,
        "gui.xaero_minimap_text_align", "minimap.tooltip.infoTextAlign",
        values=["gui.xaero_left", "gui.xaero_center", "gui.xaero_right"]),
    opt("infoBackground", "xmInfoBackground", GROUP_INFO, T_BOOL, True,
        "gui.xaero_dropdown_info_display_background_color", "minimap.tooltip.infoBackground"),
    opt("infoBackgroundOpacity", "xmInfoBgOpacity", GROUP_INFO, T_INT, 40,
        "gui.xaero_info_display_background_opacity", "gui.xaero_box_info_display_background_opacity",
        min_v=0, max_v=100, steps=100, fmt=FMT_PERCENT),
    opt("infoTextColor", "xmInfoTextColor", GROUP_INFO, T_ENUM, 15,
        "gui.xaero_dropdown_info_display_text_color", "minimap.tooltip.infoTextColor",
        values=CHAT_COLORS),

    # --- Miscellaneous Settings ---
    opt("showOptionsButton", "xmShowOptionsButton", GROUP_MISC, T_BOOL, True,
        "minimap.option.showOptionsButton", "minimap.tooltip.showOptionsButton"),
    opt("fairPlay", "xmFairPlay", GROUP_MISC, T_BOOL, False,
        "minimap.option.fairPlay", "minimap.tooltip.fairPlay"),
    opt("hideIPsWorldNames", "xmHideIPs", GROUP_MISC, T_ENUM, 1,
        "gui.xaero_hide_world_names", "minimap.tooltip.hideIPs",
        values=["options.off", "gui.xaero_partial", "gui.xaero_full"]),
    opt("persistMapData", "xmPersistMap", GROUP_MISC, T_BOOL, True,
        "minimap.option.persistMapData", "minimap.tooltip.persistMapData"),
    opt("updateBudgetLevel", "xmUpdateBudget", GROUP_MISC, T_ENUM, 2,
        "minimap.option.updateBudget", "minimap.tooltip.updateBudget",
        values=["minimap.value.budget.minimal", "minimap.value.budget.low",
                "minimap.value.budget.balanced", "minimap.value.budget.high"]),
    opt("minimapItem", "xmMinimapItem", GROUP_MISC, T_STRING, "-",
        "gui.xaero_minimap_item", "gui.xaero_box_minimap_item", fmt=FMT_NONE_ITEM),
    opt("clearMapCacheAction", "", GROUP_MISC, T_ACTION, 0,
        "minimap.option.clearMapCache", "minimap.tooltip.clearMapCache",
        action="clearMapCache"),

    # --- Position (persisted, edited on the Change Position screen) ---
    opt("positionPreset", "xmPosition", -1, T_ENUM, 1,
        "minimap.option.position", None,
        values=["gui.xaero_preset_topleft", "gui.xaero_preset_topright",
                "gui.xaero_preset_bottom_right", "gui.xaero_preset_bottom_left",
                "minimap.value.position.custom"]),
    opt("customX", "xmCustomX", -1, T_INT, -1, "minimap.option.customX", None,
        min_v=-1, max_v=10000, steps=1),
    opt("customY", "xmCustomY", -1, T_INT, -1, "minimap.option.customY", None,
        min_v=-1, max_v=10000, steps=1),
]

# Radar categories: index, field suffix, persistence prefix, label key, default color,
# default enabled, default icons, default names
RADAR_CATEGORIES = [
    ("players", "Players", "gui.xaero_players", 15, True, 1, 1),
    ("friendly", "Friendly", "gui.xaero_mobs", 14, True, 0, 0),
    ("hostile", "Hostile", "gui.xaero_hostile", 4, True, 0, 0),
    ("tamed", "Tamed", "gui.xaero_tamed", 11, True, 0, 0),
    ("items", "Items", "gui.xaero_items", 12, True, 0, 0),
    ("other", "Other", "gui.xaero_other", 13, False, 0, 0),
]

# Radar presets: (slug, enabled mask per RADAR_CATEGORIES index, item frames).
# A preset only toggles which categories show dots; colors, icons and names are
# left untouched. "custom" (index 0) keeps the current categories and is also
# what the preset reports when the enabled flags match no preset. Applying any
# other preset turns the radar on; "all" also enables item frames so that every
# entity (dropped items, XP orbs, arrows, ...) is covered. Hostile means the
# IMob category (zombies, creepers, skeletons, ...); tamed animals stay in
# their own category and are therefore not part of the hostile preset.
RADAR_PRESETS = [
    ("custom", None, None),
    ("players", (True, False, False, False, False, False), None),
    ("playersHostile", (True, False, True, False, False, False), None),
    ("all", (True, True, True, True, True, True), True),
]

# Extra non-option translation keys used by Java/GUI code that are not in config_spec.
EXTRA_LANG_KEYS = [
    "key.categories.xaerominimap",
    "minimap.gui.videoSettingsEntry",
    "minimap.gui.optionsButton",
    "gui.xaero_cave_maps",
    "minimap.gui.manualCaveOn",
    "minimap.gui.manualCaveOff",
    "minimap.gui.waypointAdded",
    "minimap.gui.mapCacheCleared",
    "minimap.gui.editModeOff",
    "minimap.gui.dimension.overworld",
    "minimap.gui.dimension.nether",
    "minimap.gui.dimension.end",
    "minimap.gui.dimension.unknown",
    "minimap.gui.subworld.auto",
    "minimap.gui.subworld.spawn",
    "minimap.gui.clearCacheConfirm1",
    "minimap.gui.clearCacheConfirm2",
    "minimap.gui.positionGuide",
    "minimap.chat.sharedAdded",
    "minimap.gui.subWorldName",
    "minimap.gui.keybindHint",
    "minimap.gui.noWaypoints",
    "minimap.gui.sort.angle",
    "minimap.gui.transferDone",
    "minimap.gui.renameSubWorld",
    "minimap.gui.subWorlds",
    "minimap.gui.renameSet",
    "minimap.gui.deleteWpConfirm",
    "minimap.value.none",
    "minimap.value.blocks",
    "minimap.value.never",
    "minimap.gui.categoryNameScale",
    "minimap.gui.categoryIconScale",
    "minimap.gui.categoryEnabled",
    "minimap.tooltip.resetSettings",
    "gui.xaero_config_redirect_fairplay",
    "minimap.gui.fairPlayRadarBlocked",
    "minimap.gui.fairPlayMapBlocked",
    "minimap.gui.resetConfirmLine2",
    "minimap.gui.resetConfirm",
    "minimap.gui.about",
    "minimap.gui.settingsTitle",
    "minimap.gui.crossDimDisabled",
    "minimap.about.title",
    "minimap.about.intro",
    "minimap.about.features",
    "minimap.about.features.body",
    "minimap.about.keys",
    "minimap.about.keys.body",
    "minimap.about.waypoints",
    "minimap.about.waypoints.body",
    "minimap.about.fairplay",
    "minimap.about.fairplay.body",
    "minimap.about.port",
    "minimap.about.port.body",
    "minimap.about.footer",
    "minimap.about.openLink",
    "minimap.about.openLink.tooltip",
]


def visible_options():
    return [o for o in OPTIONS if o["group"] >= 0]


def persisted_options():
    return [o for o in OPTIONS if o["key"]]


def all_lang_keys():
    keys = set(EXTRA_LANG_KEYS)
    for o in OPTIONS:
        keys.add(o["label"])
        if o["tooltip"]:
            keys.add(o["tooltip"])
        if o["values"]:
            keys.update(o["values"])
    for _, _, key in GROUPS:
        keys.add(key)
    for cat in RADAR_CATEGORIES:
        keys.add(cat[2])
    return keys
