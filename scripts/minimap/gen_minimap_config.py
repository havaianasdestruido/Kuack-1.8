#!/usr/bin/env python3
"""Generates MinimapConfig.java from config_spec.py.

Usage:
    python3 scripts/minimap/gen_minimap_config.py           # write file
    python3 scripts/minimap/gen_minimap_config.py --check   # verify up to date
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from config_spec import (  # noqa: E402
    GROUPS, OPTIONS, RADAR_CATEGORIES, RADAR_PRESETS, CHAT_COLORS, LIST_ALWAYS,
    T_BOOL, T_ENUM, T_INT, T_FLOAT, T_STRING, T_ACTION,
)

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT_PATH = os.path.join(
    ROOT, "sources", "main", "java", "net", "lax1dude", "eaglercraft",
    "v1_8", "xaerominimap", "MinimapConfig.java",
)

HEADER = """package net.lax1dude.eaglercraft.v1_8.xaerominimap;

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
"""

TYPE_NAMES = {
    T_BOOL: "TYPE_BOOL",
    T_ENUM: "TYPE_ENUM",
    T_INT: "TYPE_INT",
    T_FLOAT: "TYPE_FLOAT",
    T_STRING: "TYPE_STRING",
    T_ACTION: "TYPE_ACTION",
}
FMT_NAMES = [
    "FMT_RAW", "FMT_PERCENT", "FMT_AUTO", "FMT_UNLIMITED", "FMT_NEVER",
    "FMT_MS", "FMT_BLOCKS", "FMT_CHUNKS", "FMT_MULT", "FMT_OFF", "FMT_NONE_ITEM",
]


def jtype(o):
    if o["type"] == T_BOOL:
        return "boolean"
    if o["type"] == T_FLOAT:
        return "float"
    if o["type"] == T_STRING:
        return "String"
    return "int"


def jdefault(o):
    d = o["default"]
    if o["type"] == T_BOOL:
        return "true" if d else "false"
    if o["type"] == T_FLOAT:
        return "%sF" % d
    if o["type"] == T_STRING:
        return '"%s"' % d.replace("\\", "\\\\").replace('"', '\\"')
    return str(d)


def jfloat(v):
    return "%sF" % float(v)


def opt_id(idx):
    return 1000 + idx


def generate():
    L = [HEADER]

    # Group constants
    L.append("\t// Option groups (submenus)")
    L.append("\tpublic static final int GROUP_MAIN = 0;")
    for gid, _, _ in GROUPS:
        L.append("\tpublic static final int GROUP_%s = %d;" % (_name_const(gid), gid))
    L.append("")

    # Type & format constants
    L.append("\tpublic static final int TYPE_BOOL = 0, TYPE_ENUM = 1, TYPE_INT = 2, TYPE_FLOAT = 3,")
    L.append("\t\t\tTYPE_STRING = 4, TYPE_ACTION = 5;")
    for i, n in enumerate(FMT_NAMES):
        L.append("\tpublic static final int %s = %d;" % (n, i))
    L.append("")

    # Enum value constants used by engine code
    L.extend([
        "\tpublic static final int SHAPE_SQUARE = 0, SHAPE_CIRCLE = 1;",
        "\tpublic static final int COLOR_ACCURATE = 0, COLOR_VANILLA = 1;",
        "\tpublic static final int SLOPES_3D = 0, SLOPES_2D = 1, SLOPES_LEGACY = 2, SLOPES_OFF = 3;",
        "\tpublic static final int FRAME_DEFAULT = 0, FRAME_COLORED = 1, FRAME_THIN = 2, FRAME_OFF = 3;",
        "\tpublic static final int MAIN_ARROW = 0, MAIN_DOT = 1, MAIN_CROSSHAIR = 2;",
        "\tpublic static final int OVER_NEVER = 0, OVER_LIST = 1, OVER_ALWAYS = 2;",
        "\tpublic static final int COMPASS_OFF = 0, COMPASS_FRAME = 1, COMPASS_MAP = 2;",
        "\tpublic static final int POS_TOP_LEFT = 0, POS_TOP_RIGHT = 1, POS_BOTTOM_RIGHT = 2,",
        "\t\t\tPOS_BOTTOM_LEFT = 3, POS_CUSTOM = 4;",
        "\tpublic static final int DIST_OFF = 0, DIST_LOOKING = 1, DIST_ALL = 2;",
        "\tpublic static final int MULTI_OFF = 0, MULTI_SNEAK = 1, MULTI_ALWAYS = 2;",
        "\tpublic static final int PUSH_NORMAL = 0, PUSH_SCREEN_HEIGHT = 1, PUSH_OFF = 2;",
        "\tpublic static final int LIGHT_BLOCK = 0, LIGHT_SKY = 1, LIGHT_BOTH = 2, LIGHT_ALL = 3;",
        "\tpublic static final int ALIGN_LEFT = 0, ALIGN_CENTER = 1, ALIGN_RIGHT = 2;",
        "\tpublic static final int HIDE_OFF = 0, HIDE_PARTIAL = 1, HIDE_FULL = 2;",
        "\tpublic static final int CAT_PLAYERS = 0, CAT_FRIENDLY = 1, CAT_HOSTILE = 2, CAT_TAMED = 3,",
        "\t\t\tCAT_ITEMS = 4, CAT_OTHER = 5, CAT_COUNT = 6;",
        "\tpublic static final int RADAR_PRESET_CUSTOM = 0, RADAR_PRESET_PLAYERS = 1,",
        "\t\t\tRADAR_PRESET_PLAYERS_HOSTILE = 2, RADAR_PRESET_ALL = 3, RADAR_PRESET_COUNT = 4;",
        "",
        "\t/** Vanilla chat colors, indexed 0..15. */",
        "\tpublic static final int[] CHAT_COLOR_RGB = new int[] { 0x000000, 0x0000AA, 0x00AA00, 0x00AAAA,",
        "\t\t\t0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA, 0x555555, 0x5555FF, 0x55FF55, 0x55FFFF,",
        "\t\t\t0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF };",
        "",
        "\t/** Waypoint / radar palette: darker chat colors brightened so they read on a dark map. */",
        "\tpublic static final int[] WAYPOINT_COLOR_RGB = new int[] { 0x1A1A1A, 0x3333FF, 0x00AA00, 0x00AAAA,",
        "\t\t\t0xCC2222, 0xBB33CC, 0xFFAA00, 0xAAAAAA, 0x666666, 0x5555FF, 0x55FF55, 0x55FFFF,",
        "\t\t\t0xFF4444, 0xFF55FF, 0xFFFF55, 0xFFFFFF };",
        "",
        "\tprivate static final float[] ZOOM_FACTORS = new float[] { 0.5F, 1.0F, 1.5F, 2.0F, 3.0F };",
        "\tprivate static final float[] CAVE_ZOOM_FACTORS = new float[] { 1.0F, 1.25F, 1.5F, 2.0F, 3.0F };",
        "\tprivate static final float[] ENLARGED_ZOOM_FACTORS = new float[] { 0.5F, 0.25F, 0.5F, 1.0F, 1.5F };",
        "\tprivate static final long[] UPDATE_BUDGET_NANOS = new long[] { 400000L, 900000L, 1800000L, 3500000L };",
        "",
    ])

    # Option IDs
    L.append("\t// Option IDs")
    for idx, o in enumerate(OPTIONS):
        const = "OPT_" + camel_to_const(o["field"])
        L.append("\tpublic static final int %s = %d;" % (const, opt_id(idx)))
    L.append("")

    # Fields
    L.append("\t// Persisted fields")
    for o in OPTIONS:
        if o["type"] == T_ACTION:
            continue
        L.append("\t/** %s */" % o["label"])
        L.append("\tpublic %s %s = %s;" % (jtype(o), o["field"], jdefault(o)))
    L.append("")

    # Radar categories
    L.extend([
        "\t/** Per-category entity radar configuration. */",
        "\tpublic static class RadarCategory {",
        "\t\tpublic final String nameKey;",
        "\t\tpublic final boolean hasUntamedColor;",
        "\t\tpublic boolean enabled;",
        "\t\tpublic int color;",
        "\t\tpublic int untamedColor;",
        "\t\tpublic int icons;",
        "\t\tpublic int names;",
        "\t\tpublic int iconScale;",
        "\t\tpublic int nameScale;",
        "",
        "\t\tpublic RadarCategory(String nameKey, boolean hasUntamedColor, boolean enabled, int color,",
        "\t\t\t\tint icons, int names) {",
        "\t\t\tthis.nameKey = nameKey;",
        "\t\t\tthis.hasUntamedColor = hasUntamedColor;",
        "\t\t\tthis.enabled = enabled;",
        "\t\t\tthis.color = color;",
        "\t\t\tthis.untamedColor = 14;",
        "\t\t\tthis.icons = icons;",
        "\t\t\tthis.names = names;",
        "\t\t\tthis.iconScale = 100;",
        "\t\t\tthis.nameScale = 100;",
        "\t\t}",
        "",
        "\t\tpublic void copyFrom(RadarCategory o) {",
        "\t\t\tthis.enabled = o.enabled;",
        "\t\t\tthis.color = o.color;",
        "\t\t\tthis.untamedColor = o.untamedColor;",
        "\t\t\tthis.icons = o.icons;",
        "\t\t\tthis.names = o.names;",
        "\t\t\tthis.iconScale = o.iconScale;",
        "\t\t\tthis.nameScale = o.nameScale;",
        "\t\t}",
        "\t}",
        "",
        "\tpublic final RadarCategory[] radar = new RadarCategory[] {",
    ])
    for _, _, key, color, enabled, icons, names in RADAR_CATEGORIES:
        has_untamed = "true" if key == "gui.xaero_tamed" else "false"
        L.append('\t\t\tnew RadarCategory("%s", %s, %s, %d, %d, %d),' % (
            key, has_untamed, "true" if enabled else "false", color, icons, names))
    L.extend([
        "\t};",
        "",
        "\t// Transient per-session state (not persisted in options.txt)",
        "\tpublic transient boolean manualCaveActive = false;",
        "\tpublic transient boolean enlargedToggledOn = false;",
        "\tpublic transient int editCategory = CAT_PLAYERS;",
        "",
    ])

    # OptionDef
    L.extend([
        "\t/** Static metadata describing one configurable row on a settings screen. */",
        "\tpublic static final class OptionDef {",
        "\t\tpublic final int id;",
        "\t\tpublic final int group;",
        "\t\tpublic final int type;",
        "\t\tpublic final String labelKey;",
        "\t\tpublic final String tooltipKey;",
        "\t\tpublic final float min;",
        "\t\tpublic final float max;",
        "\t\tpublic final float def;",
        "\t\tpublic final int steps;",
        "\t\tpublic final int format;",
        "\t\tpublic final String[] enumValueKeys;",
        "\t\tpublic final boolean needsRescan;",
        "\t\tpublic final String action;",
        "",
        "\t\tOptionDef(int id, int group, int type, String labelKey, String tooltipKey, float min, float max,",
        "\t\t\t\tfloat def, int steps, int format, String[] enumValueKeys, boolean needsRescan, String action) {",
        "\t\t\tthis.id = id;",
        "\t\t\tthis.group = group;",
        "\t\t\tthis.type = type;",
        "\t\t\tthis.labelKey = labelKey;",
        "\t\t\tthis.tooltipKey = tooltipKey;",
        "\t\t\tthis.min = min;",
        "\t\t\tthis.max = max;",
        "\t\t\tthis.def = def;",
        "\t\t\tthis.steps = steps;",
        "\t\t\tthis.format = format;",
        "\t\t\tthis.enumValueKeys = enumValueKeys;",
        "\t\t\tthis.needsRescan = needsRescan;",
        "\t\t\tthis.action = action;",
        "\t\t}",
        "\t}",
        "",
    ])

    # Collect distinct enum value arrays
    enum_arrays = {}
    for o in OPTIONS:
        if o["values"]:
            t = tuple(o["values"])
            if t not in enum_arrays:
                enum_arrays[t] = "ENUM_%d" % len(enum_arrays)
    for t, name in enum_arrays.items():
        L.append("\tprivate static final String[] %s = new String[] { %s };" % (
            name, ", ".join('"%s"' % k for k in t)))
    L.append("\tpublic static final String[] CHAT_COLOR_KEYS = new String[] { %s };" % (
        ", ".join('"%s"' % k for k in CHAT_COLORS)))
    L.append("\tpublic static final String[] LIST_ALWAYS_KEYS = new String[] { %s };" % (
        ", ".join('"%s"' % k for k in LIST_ALWAYS)))
    L.append("")

    L.append("\tpublic static final OptionDef[] OPTIONS = new OptionDef[] {")
    for idx, o in enumerate(OPTIONS):
        vals = enum_arrays[tuple(o["values"])] if o["values"] else "null"
        tooltip = '"%s"' % o["tooltip"] if o["tooltip"] else "null"
        dnum = 1 if (o["type"] == T_BOOL and o["default"]) else (o["default"] if isinstance(o["default"], (int, float)) else 0)
        L.append("\t\t\tnew OptionDef(%d, %d, %s, \"%s\", %s, %s, %s, %s, %d, %s, %s, %s, %s)," % (
            opt_id(idx), o["group"], TYPE_NAMES[o["type"]], o["label"], tooltip,
            jfloat(o["min"]), jfloat(o["max"]), jfloat(dnum), o["steps"],
            FMT_NAMES[o["fmt"]], vals, "true" if o["rescan"] else "false",
            '"%s"' % o["action"] if o["action"] else "null"))
    L.append("\t};")
    L.append("")

    # Group helper
    L.append("\t/** Rows belonging to a submenu, in display order. */")
    L.append("\tpublic static OptionDef[] groupOptions(int group) {")
    L.append("\t\tint count = 0;")
    L.append("\t\tfor (int i = 0; i < OPTIONS.length; ++i) {")
    L.append("\t\t\tif (OPTIONS[i].group == group) {")
    L.append("\t\t\t\t++count;")
    L.append("\t\t\t}")
    L.append("\t\t}")
    L.append("\t\tOptionDef[] out = new OptionDef[count];")
    L.append("\t\tint j = 0;")
    L.append("\t\tfor (int i = 0; i < OPTIONS.length; ++i) {")
    L.append("\t\t\tif (OPTIONS[i].group == group) {")
    L.append("\t\t\t\tout[j++] = OPTIONS[i];")
    L.append("\t\t\t}")
    L.append("\t\t}")
    L.append("\t\treturn out;")
    L.append("\t}")
    L.append("")
    L.append("\tpublic static OptionDef findOption(int id) {")
    L.append("\t\tif (id >= 1000 && id - 1000 < OPTIONS.length && OPTIONS[id - 1000].id == id) {")
    L.append("\t\t\treturn OPTIONS[id - 1000];")
    L.append("\t\t}")
    L.append("\t\tfor (int i = 0; i < OPTIONS.length; ++i) {")
    L.append("\t\t\tif (OPTIONS[i].id == id) {")
    L.append("\t\t\t\treturn OPTIONS[i];")
    L.append("\t\t\t}")
    L.append("\t\t}")
    L.append("\t\treturn null;")
    L.append("\t}")
    L.append("")

    # Accessors
    numeric_opts = [(i, o) for i, o in enumerate(OPTIONS) if o["type"] in (T_ENUM, T_INT, T_FLOAT)]
    bool_opts = [(i, o) for i, o in enumerate(OPTIONS) if o["type"] == T_BOOL]
    string_opts = [(i, o) for i, o in enumerate(OPTIONS) if o["type"] == T_STRING]

    L.append("\tpublic float getNumeric(int id) {")
    L.append("\t\tswitch (id) {")
    for i, o in numeric_opts:
        L.append("\t\tcase %d:" % opt_id(i))
        L.append("\t\t\treturn %s;" % o["field"])
    L.append("\t\tdefault:")
    L.append("\t\t\treturn 0.0F;")
    L.append("\t\t}")
    L.append("\t}")
    L.append("")

    L.append("\tpublic void setNumeric(int id, float value) {")
    L.append("\t\tOptionDef def = findOption(id);")
    L.append("\t\tif (def != null) {")
    L.append("\t\t\tif (value < def.min) {")
    L.append("\t\t\t\tvalue = def.min;")
    L.append("\t\t\t} else if (value > def.max) {")
    L.append("\t\t\t\tvalue = def.max;")
    L.append("\t\t\t}")
    L.append("\t\t}")
    L.append("\t\tswitch (id) {")
    for i, o in numeric_opts:
        L.append("\t\tcase %d:" % opt_id(i))
        if o["type"] == T_FLOAT:
            L.append("\t\t\tthis.%s = value;" % o["field"])
        else:
            L.append("\t\t\tthis.%s = Math.round(value);" % o["field"])
        L.append("\t\t\tbreak;")
    L.append("\t\tdefault:")
    L.append("\t\t\tbreak;")
    L.append("\t\t}")
    L.append("\t}")
    L.append("")

    L.append("\tpublic void cycleEnum(int id, int dir) {")
    L.append("\t\tOptionDef def = findOption(id);")
    L.append("\t\tif (def == null || def.enumValueKeys == null || def.enumValueKeys.length == 0) {")
    L.append("\t\t\treturn;")
    L.append("\t\t}")
    L.append("\t\tint n = def.enumValueKeys.length;")
    L.append("\t\tint v = ((int) getNumeric(id) + dir) % n;")
    L.append("\t\tif (v < 0) {")
    L.append("\t\t\tv += n;")
    L.append("\t\t}")
    L.append("\t\tsetNumeric(id, v);")
    L.append("\t}")
    L.append("")

    L.append("\tpublic boolean getBool(int id) {")
    L.append("\t\tswitch (id) {")
    for i, o in bool_opts:
        L.append("\t\tcase %d:" % opt_id(i))
        L.append("\t\t\treturn this.%s;" % o["field"])
    L.append("\t\tdefault:")
    L.append("\t\t\treturn false;")
    L.append("\t\t}")
    L.append("\t}")
    L.append("")

    L.append("\tpublic void setBool(int id, boolean value) {")
    L.append("\t\tswitch (id) {")
    for i, o in bool_opts:
        L.append("\t\tcase %d:" % opt_id(i))
        L.append("\t\t\tthis.%s = value;" % o["field"])
        L.append("\t\t\tbreak;")
    L.append("\t\tdefault:")
    L.append("\t\t\tbreak;")
    L.append("\t\t}")
    L.append("\t}")
    L.append("")

    L.append("\tpublic String getString(int id) {")
    L.append("\t\tswitch (id) {")
    for i, o in string_opts:
        L.append("\t\tcase %d:" % opt_id(i))
        L.append("\t\t\treturn this.%s;" % o["field"])
    L.append("\t\tdefault:")
    L.append("\t\t\treturn \"\";")
    L.append("\t\t}")
    L.append("\t}")
    L.append("")

    L.append("\tpublic void setString(int id, String value) {")
    L.append("\t\tif (value == null) {")
    L.append("\t\t\treturn;")
    L.append("\t\t}")
    L.append("\t\tif (value.length() > 96) {")
    L.append("\t\t\tvalue = value.substring(0, 96);")
    L.append("\t\t}")
    L.append("\t\tswitch (id) {")
    for i, o in string_opts:
        L.append("\t\tcase %d:" % opt_id(i))
        L.append("\t\t\tthis.%s = value;" % o["field"])
        L.append("\t\t\tbreak;")
    L.append("\t\tdefault:")
    L.append("\t\t\tbreak;")
    L.append("\t\t}")
    L.append("\t}")
    L.append("")

    # Context-sensitive row enablement
    L.extend([
        "\t/** Whether a row is currently applicable (dependent rows grey out like the upstream UI). */",
        "\tpublic boolean isRowEnabled(OptionDef def) {",
        "\t\tif (def == null) {",
        "\t\t\treturn false;",
        "\t\t}",
        "\t\tswitch (def.id) {",
        "\t\tcase OPT_BIOMES_VANILLA:",
        "\t\t\treturn this.blockColors == COLOR_VANILLA;",
        "\t\tcase OPT_FRAME_COLOR:",
        "\t\t\treturn this.frameStyle == FRAME_COLORED || this.frameStyle == FRAME_THIN;",
        "\t\tcase OPT_LIGHT_OVERLAY_TYPE:",
        "\t\tcase OPT_LIGHT_OVERLAY_MIN_LIGHT:",
        "\t\tcase OPT_LIGHT_OVERLAY_MAX_LIGHT:",
        "\t\tcase OPT_LIGHT_OVERLAY_COLOR:",
        "\t\t\treturn this.lightOverlay;",
        "\t\tcase OPT_AUTO_CAVE_MODE:",
        "\t\tcase OPT_CAVE_DEPTH:",
        "\t\tcase OPT_CAVE_TOGGLE_TIMER_MS:",
        "\t\tcase OPT_LEGIBLE_CAVE_MAPS:",
        "\t\tcase OPT_MANUAL_CAVE_START_Y:",
        "\t\t\treturn this.caveMaps;",
        "\t\tcase OPT_CAVE_ROOF_SIZE:",
        "\t\t\treturn this.caveMaps && this.autoCaveMode;",
        "\t\tcase OPT_CHUNK_GRID_LINE_WIDTH:",
        "\t\t\treturn this.chunkGrid || this.slimeChunks;",
        "\t\tcase OPT_COMPASS_OVER_WAYPOINTS:",
        "\t\t\treturn this.compassLocation == COMPASS_FRAME;",
        "\t\tcase OPT_COMPASS_OVER_EVERYTHING:",
        "\t\tcase OPT_COMPASS_SCALE:",
        "\t\tcase OPT_COMPASS_COLOR:",
        "\t\tcase OPT_NORTH_COMPASS_COLOR:",
        "\t\t\treturn this.compassLocation != COMPASS_OFF;",
        "\t\tcase OPT_KEEP_ROTATION_ENLARGED:",
        "\t\t\treturn this.minimapShape == SHAPE_CIRCLE;",
        "\t\tcase OPT_INFO_BACKGROUND_OPACITY:",
        "\t\t\treturn this.infoBackground;",
        "\t\tcase OPT_LIGHT_LEVEL_TYPE:",
        "\t\t\treturn this.displayLightLevel;",
        "\t\tcase OPT_DIMENSION_SCALED_MAX_DISTANCE:",
        "\t\tcase OPT_WAYPOINTS_MIN_DISTANCE:",
        "\t\t\treturn this.waypointsMaxDistance > 0 || def.id == OPT_WAYPOINTS_MIN_DISTANCE;",
        "\t\tdefault:",
        "\t\t\treturn true;",
        "\t\t}",
        "\t}",
        "",
    ])

    # Derived helpers
    L.extend([
        "\tpublic float getZoomMultiplier() {",
        "\t\treturn ZOOM_FACTORS[this.zoom < 0 ? 1 : (this.zoom >= ZOOM_FACTORS.length ? 1 : this.zoom)];",
        "\t}",
        "",
        "\tpublic float getCaveZoomMultiplier() {",
        "\t\treturn CAVE_ZOOM_FACTORS[this.caveZoom < 0 ? 0",
        "\t\t\t\t: (this.caveZoom >= CAVE_ZOOM_FACTORS.length ? 0 : this.caveZoom)];",
        "\t}",
        "",
        "\tpublic float getEnlargedZoomMultiplier() {",
        "\t\tif (this.zoomOutEnlarged) {",
        "\t\t\treturn 0.25F;",
        "\t\t}",
        "\t\tint z = this.zoomEnlarged;",
        "\t\treturn ENLARGED_ZOOM_FACTORS[z < 0 ? 0 : (z >= ENLARGED_ZOOM_FACTORS.length ? 0 : z)];",
        "\t}",
        "",
        "\t/** Per-tick chunk sampling budget in nanoseconds (single-threaded TeaVM runtime). */",
        "\tpublic long getUpdateBudgetNanos() {",
        "\t\tint b = this.updateBudgetLevel;",
        "\t\treturn UPDATE_BUDGET_NANOS[b < 0 ? 2 : (b >= UPDATE_BUDGET_NANOS.length ? 2 : b)];",
        "\t}",
        "",
        "\t/** Effective UI scale multiplier for minimap text and markers. */",
        "\tpublic float getEffectiveUiScale(int guiScaleFactor) {",
        "\t\tif (this.uiScale > 0) {",
        "\t\t\treturn (float) this.uiScale;",
        "\t\t}",
        "\t\treturn guiScaleFactor >= 3 ? 1.5F : 1.0F;",
        "\t}",
        "",
        "\t/** Signature of every setting that changes how raw block columns are sampled. */",
        "\tpublic int getRescanSignature() {",
        "\t\tint h = 17;",
    ])
    rescan_opts = [o for o in OPTIONS if o["rescan"]]
    for o in rescan_opts:
        if o["type"] == T_BOOL:
            L.append("\t\th = h * 31 + (this.%s ? 1 : 0);" % o["field"])
        else:
            L.append("\t\th = h * 31 + this.%s;" % o["field"])
    L.extend([
        "\t\treturn h;",
        "\t}",
        "",
    ])

    # Persistence
    persisted = [(i, o) for i, o in enumerate(OPTIONS) if o["key"]]
    L.append("\tpublic void readOption(String key, String value) {")
    L.append("\t\tif (key.startsWith(\"xmRadar\") && !\"xmRadarPreset\".equals(key)) {")
    L.append("\t\t\treadRadarOption(key, value);")
    L.append("\t\t\treturn;")
    L.append("\t\t}")
    L.append("\t\ttry {")
    L.append("\t\t\tswitch (key) {")
    for i, o in persisted:
        L.append('\t\t\tcase "%s":' % o["key"])
        if o["type"] == T_BOOL:
            L.append("\t\t\t\tthis.%s = value.equals(\"true\");" % o["field"])
        elif o["type"] == T_STRING:
            L.append("\t\t\t\tsetString(%d, value);" % opt_id(i))
        elif o["type"] == T_FLOAT:
            L.append("\t\t\t\tsetNumeric(%d, Float.parseFloat(value));" % opt_id(i))
        else:
            L.append("\t\t\t\tsetNumeric(%d, Integer.parseInt(value));" % opt_id(i))
        L.append("\t\t\t\tbreak;")
    L.append("\t\t\tdefault:")
    L.append("\t\t\t\tbreak;")
    L.append("\t\t\t}")
    L.append("\t\t} catch (NumberFormatException ignored) {")
    L.append("\t\t}")
    L.append("\t}")
    L.append("")

    L.append("\tprivate void readRadarOption(String key, String value) {")
    L.append("\t\tfor (int c = 0; c < this.radar.length; ++c) {")
    L.append("\t\t\tString prefix = RADAR_KEY_PREFIXES[c];")
    L.append("\t\t\tif (!key.startsWith(prefix)) {")
    L.append("\t\t\t\tcontinue;")
    L.append("\t\t\t}")
    L.append("\t\t\tString prop = key.substring(prefix.length());")
    L.append("\t\t\tRadarCategory cat = this.radar[c];")
    L.append("\t\t\ttry {")
    L.append("\t\t\t\tswitch (prop) {")
    L.append('\t\t\t\tcase "Enabled":')
    L.append("\t\t\t\t\tcat.enabled = value.equals(\"true\");")
    L.append("\t\t\t\t\tbreak;")
    L.append('\t\t\t\tcase "Color":')
    L.append("\t\t\t\t\tcat.color = clampInt(Integer.parseInt(value), 0, 15);")
    L.append("\t\t\t\t\tbreak;")
    L.append('\t\t\t\tcase "UntamedColor":')
    L.append("\t\t\t\t\tcat.untamedColor = clampInt(Integer.parseInt(value), 0, 15);")
    L.append("\t\t\t\t\tbreak;")
    L.append('\t\t\t\tcase "Icons":')
    L.append("\t\t\t\t\tcat.icons = clampInt(Integer.parseInt(value), 0, 2);")
    L.append("\t\t\t\t\tbreak;")
    L.append('\t\t\t\tcase "Names":')
    L.append("\t\t\t\t\tcat.names = clampInt(Integer.parseInt(value), 0, 2);")
    L.append("\t\t\t\t\tbreak;")
    L.append('\t\t\t\tcase "IconScale":')
    L.append("\t\t\t\t\tcat.iconScale = clampInt(Integer.parseInt(value), 50, 200);")
    L.append("\t\t\t\t\tbreak;")
    L.append('\t\t\t\tcase "NameScale":')
    L.append("\t\t\t\t\tcat.nameScale = clampInt(Integer.parseInt(value), 50, 200);")
    L.append("\t\t\t\t\tbreak;")
    L.append("\t\t\t\tdefault:")
    L.append("\t\t\t\t\tbreak;")
    L.append("\t\t\t\t}")
    L.append("\t\t\t} catch (NumberFormatException ignored) {")
    L.append("\t\t\t}")
    L.append("\t\t\treturn;")
    L.append("\t\t}")
    L.append("\t}")
    L.append("")
    L.append("\tprivate static final String[] RADAR_KEY_PREFIXES = new String[] { %s };" % (
        ", ".join('"xmRadar%s"' % suffix for _, suffix, _, _, _, _, _ in RADAR_CATEGORIES)))
    L.append("")

    L.append("\tpublic void writeOptions(PrintWriter out) {")
    for i, o in persisted:
        L.append('\t\tout.println("%s:" + this.%s);' % (o["key"], o["field"]))
    L.append("\t\tfor (int c = 0; c < this.radar.length; ++c) {")
    L.append("\t\t\tString p = RADAR_KEY_PREFIXES[c];")
    L.append("\t\t\tRadarCategory cat = this.radar[c];")
    L.append('\t\t\tout.println(p + "Enabled:" + cat.enabled);')
    L.append('\t\t\tout.println(p + "Color:" + cat.color);')
    L.append('\t\t\tout.println(p + "UntamedColor:" + cat.untamedColor);')
    L.append('\t\t\tout.println(p + "Icons:" + cat.icons);')
    L.append('\t\t\tout.println(p + "Names:" + cat.names);')
    L.append('\t\t\tout.println(p + "IconScale:" + cat.iconScale);')
    L.append('\t\t\tout.println(p + "NameScale:" + cat.nameScale);')
    L.append("\t\t}")
    L.append("\t}")
    L.append("")

    # resetGroup / resetAll / copyFrom
    stored = [(i, o) for i, o in enumerate(OPTIONS) if o["type"] != T_ACTION]
    L.append("\t/** Resets only the options in one submenu (radar categories included for GROUP_RADAR). */")
    L.append("\tpublic void resetGroup(int group) {")
    L.append("\t\tMinimapConfig def = new MinimapConfig();")
    L.append("\t\tswitch (group) {")
    for gid in sorted(set(o["group"] for _, o in stored if o["group"] >= 0)):
        L.append("\t\tcase GROUP_%s:" % _name_const(gid))
        for i, o in stored:
            if o["group"] == gid:
                L.append("\t\t\tthis.%s = def.%s;" % (o["field"], o["field"]))
        if gid == 4:
            L.append("\t\t\tfor (int c = 0; c < this.radar.length; ++c) {")
            L.append("\t\t\t\tthis.radar[c].copyFrom(def.radar[c]);")
            L.append("\t\t\t}")
        L.append("\t\t\tbreak;")
    L.append("\t\tdefault:")
    L.append("\t\t\tresetAll();")
    L.append("\t\t\tbreak;")
    L.append("\t\t}")
    L.append("\t}")
    L.append("")

    L.append("\tpublic void resetAll() {")
    L.append("\t\tcopyFrom(new MinimapConfig());")
    L.append("\t}")
    L.append("")
    L.append("\tpublic void resetRadarDefaults() {")
    L.append("\t\tMinimapConfig def = new MinimapConfig();")
    L.append("\t\tfor (int c = 0; c < this.radar.length; ++c) {")
    L.append("\t\t\tthis.radar[c].copyFrom(def.radar[c]);")
    L.append("\t\t}")
    L.append("\t\tsyncRadarPreset();")
    L.append("\t}")
    L.append("")

    # Radar presets (RADAR_PRESETS in config_spec.py): which categories show
    # dots. Presets never touch colors, icons or names.
    cat_consts = ["CAT_" + slug.upper() for slug, *_ in RADAR_CATEGORIES]
    preset_consts = ["RADAR_PRESET_" + camel_to_const(slug) for slug, _, _ in RADAR_PRESETS]
    L.extend([
        "\t/**",
        "\t * Which radar preset the current category enables match, or",
        "\t * {@link #RADAR_PRESET_CUSTOM} when they match none. Only the enabled",
        "\t * flags are compared; colors, icons and names are user settings.",
        "\t */",
        "\tpublic int getRadarPreset() {",
    ])
    for idx, (slug, mask, _) in enumerate(RADAR_PRESETS):
        if mask is None:
            continue
        L.append("\t\tif (matchesRadarPreset(%s)) {" % preset_consts[idx])
        L.append("\t\t\treturn %s;" % preset_consts[idx])
        L.append("\t\t}")
    L.extend([
        "\t\treturn RADAR_PRESET_CUSTOM;",
        "\t}",
        "",
        "\tprivate boolean matchesRadarPreset(int preset) {",
        "\t\tswitch (preset) {",
    ])
    for idx, (slug, mask, _) in enumerate(RADAR_PRESETS):
        if mask is None:
            continue
        L.append("\t\tcase %s:" % preset_consts[idx])
        parts = []
        for c, on in enumerate(mask):
            parts.append("%sthis.radar[%s].enabled" % ("" if on else "!", cat_consts[c]))
        L.append("\t\t\treturn " + " && ".join(parts) + ";")
    L.extend([
        "\t\tdefault:",
        "\t\t\treturn false;",
        "\t\t}",
        "\t}",
        "",
        "\t/**",
        "\t * Applies a radar preset: sets which categories show dots and turns",
        "\t * the radar on. {@link #RADAR_PRESET_CUSTOM} only records the",
        "\t * selection and keeps the current categories. Colors, icons and",
        "\t * names are left untouched.",
        "\t */",
        "\tpublic void applyRadarPreset(int preset) {",
        "\t\tif (preset < RADAR_PRESET_CUSTOM || preset >= RADAR_PRESET_COUNT) {",
        "\t\t\treturn;",
        "\t\t}",
        "\t\tthis.radarPreset = preset;",
        "\t\tif (preset == RADAR_PRESET_CUSTOM) {",
        "\t\t\treturn;",
        "\t\t}",
        "\t\tswitch (preset) {",
    ])
    for idx, (slug, mask, item_frames) in enumerate(RADAR_PRESETS):
        if mask is None:
            continue
        L.append("\t\tcase %s:" % preset_consts[idx])
        L.append("\t\t\tsetRadarEnabledMask(%s);" % ", ".join(
            "true" if on else "false" for on in mask))
        L.append("\t\t\tbreak;")
    L.extend([
        "\t\tdefault:",
        "\t\t\tbreak;",
        "\t\t}",
        "\t\tif (preset == RADAR_PRESET_ALL) {",
        "\t\t\tthis.radarItemFrames = true;",
        "\t\t}",
        "\t\tthis.radarEnabled = true;",
        "\t}",
        "",
        "\tprivate void setRadarEnabledMask(boolean players, boolean friendly, boolean hostile,",
        "\t\t\tboolean tamed, boolean items, boolean other) {",
        "\t\tthis.radar[CAT_PLAYERS].enabled = players;",
        "\t\tthis.radar[CAT_FRIENDLY].enabled = friendly;",
        "\t\tthis.radar[CAT_HOSTILE].enabled = hostile;",
        "\t\tthis.radar[CAT_TAMED].enabled = tamed;",
        "\t\tthis.radar[CAT_ITEMS].enabled = items;",
        "\t\tthis.radar[CAT_OTHER].enabled = other;",
        "\t}",
        "",
        "\t/** Re-derives the stored preset after a manual category toggle. */",
        "\tpublic void syncRadarPreset() {",
        "\t\tthis.radarPreset = getRadarPreset();",
        "\t}",
        "",
    ])

    L.append("\tpublic void copyFrom(MinimapConfig def) {")
    for _, o in stored:
        L.append("\t\tthis.%s = def.%s;" % (o["field"], o["field"]))
    L.append("\t\tfor (int c = 0; c < this.radar.length; ++c) {")
    L.append("\t\t\tthis.radar[c].copyFrom(def.radar[c]);")
    L.append("\t\t}")
    L.append("\t}")
    L.append("")

    L.extend([
        "\tprivate static int clampInt(int v, int min, int max) {",
        "\t\treturn v < min ? min : (v > max ? max : v);",
        "\t}",
        "}",
        "",
    ])
    return "\n".join(L)


def camel_to_const(s):
    out = []
    for i, ch in enumerate(s):
        if ch.isupper() and i > 0:
            out.append("_")
        out.append(ch.upper())
    return "".join(out)


def _name_const(gid):
    from config_spec import GROUPS as G
    for g, slug, _ in G:
        if g == gid:
            return slug.upper()
    return "MAIN"


def main():
    content = generate()
    check = "--check" in sys.argv[1:]
    existing = None
    if os.path.exists(OUT_PATH):
        with open(OUT_PATH, "r", encoding="utf-8", newline="") as f:
            existing = f.read()
    if check:
        if existing != content:
            print("OUT OF DATE: %s" % os.path.relpath(OUT_PATH, ROOT))
            sys.exit(1)
        print("IDENTICAL: %s" % os.path.relpath(OUT_PATH, ROOT))
        return
    os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
    with open(OUT_PATH, "w", encoding="utf-8", newline="\n") as f:
        f.write(content)
    print("Wrote %s (%d lines)" % (os.path.relpath(OUT_PATH, ROOT), content.count("\n")))


if __name__ == "__main__":
    main()
