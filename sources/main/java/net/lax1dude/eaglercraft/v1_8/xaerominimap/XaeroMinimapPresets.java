package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import net.minecraft.client.resources.I18n;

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
 * The "Minimap Presets" list of the Xaero's Minimap config screen: ready-made
 * combinations of the grouped minimap settings (size, scale, opacity, chunk
 * grid, entity radar, cave layer and coordinates), mirroring the mod's own
 * preset selector. Applying a preset writes every grouped setting at once, so
 * the result is a complete, known-good configuration.
 */
public class XaeroMinimapPresets {

	public static final int PRESET_COUNT = 6;

	public static final int PRESET_DEFAULT = 0;
	public static final int PRESET_MINIMAL = 1;
	public static final int PRESET_CAVE = 2;
	public static final int PRESET_LARGE_MAP = 3;
	public static final int PRESET_SCREENSHOT = 4;
	public static final int PRESET_SURVIVAL = 5;

	private static final String[] LABEL_KEYS = new String[] { "xaerominimap.preset.default",
			"xaerominimap.preset.minimal", "xaerominimap.preset.cave", "xaerominimap.preset.largeMap",
			"xaerominimap.preset.screenshot", "xaerominimap.preset.survival" };

	private static final String[] DESC_KEYS = new String[] { "xaerominimap.preset.default.desc",
			"xaerominimap.preset.minimal.desc", "xaerominimap.preset.cave.desc", "xaerominimap.preset.largeMap.desc",
			"xaerominimap.preset.screenshot.desc", "xaerominimap.preset.survival.desc" };

	public static String getPresetLabel(int preset) {
		return I18n.format(valid(preset) ? LABEL_KEYS[preset] : LABEL_KEYS[0]);
	}

	public static String getPresetDescription(int preset) {
		return I18n.format(valid(preset) ? DESC_KEYS[preset] : DESC_KEYS[0]);
	}

	private static boolean valid(int preset) {
		return preset >= 0 && preset < PRESET_COUNT;
	}

	/** Applies every grouped minimap setting of a preset at once. */
	public static void applyPreset(int preset, XaeroMinimapConfig cfg) {
		switch (preset) {
		case PRESET_MINIMAL:
			cfg.minimapSize = XaeroMinimapConfig.SIZE_SMALL;
			cfg.minimapScale = 85;
			cfg.minimapOpacity = 55;
			cfg.backgroundOpacity = 70;
			cfg.showMinimapBorder = false;
			cfg.chunkGrid = false;
			cfg.entityRadar = false;
			cfg.coordinatesMode = XaeroMinimapConfig.COORDS_AUTO;
			cfg.caveMaps = XaeroMinimapConfig.CAVE_MODE_AUTO;
			cfg.showInfoPlate = false;
			cfg.showNorthCompass = true;
			break;
		case PRESET_CAVE:
			cfg.minimapSize = XaeroMinimapConfig.SIZE_MEDIUM;
			cfg.minimapScale = 100;
			cfg.minimapOpacity = 80;
			cfg.backgroundOpacity = 100;
			cfg.showMinimapBorder = true;
			cfg.chunkGrid = false;
			cfg.entityRadar = true;
			cfg.coordinatesMode = XaeroMinimapConfig.COORDS_ALWAYS;
			cfg.caveMaps = XaeroMinimapConfig.CAVE_MODE_DEPTH;
			cfg.caveDepth = 30;
			cfg.showInfoPlate = true;
			cfg.showFlamesOnDangerousMobs = true;
			break;
		case PRESET_LARGE_MAP:
			cfg.minimapSize = XaeroMinimapConfig.SIZE_LARGE;
			cfg.minimapScale = 100;
			cfg.minimapOpacity = 85;
			cfg.backgroundOpacity = 100;
			cfg.showMinimapBorder = true;
			cfg.chunkGrid = true;
			cfg.chunkGridOpacity = 25;
			cfg.entityRadar = true;
			cfg.coordinatesMode = XaeroMinimapConfig.COORDS_ALWAYS;
			cfg.caveMaps = XaeroMinimapConfig.CAVE_MODE_AUTO;
			cfg.showInfoPlate = true;
			break;
		case PRESET_SCREENSHOT:
			cfg.minimapSize = XaeroMinimapConfig.SIZE_MEDIUM;
			cfg.minimapScale = 100;
			cfg.minimapOpacity = 100;
			cfg.backgroundOpacity = 100;
			cfg.showMinimapBorder = true;
			cfg.chunkGrid = false;
			cfg.entityRadar = false;
			cfg.coordinatesMode = XaeroMinimapConfig.COORDS_HIDDEN;
			cfg.caveMaps = XaeroMinimapConfig.CAVE_MODE_AUTO;
			cfg.showInfoPlate = false;
			cfg.showNorthCompass = false;
			break;
		case PRESET_SURVIVAL:
			cfg.minimapSize = XaeroMinimapConfig.SIZE_MEDIUM;
			cfg.minimapScale = 100;
			cfg.minimapOpacity = 75;
			cfg.backgroundOpacity = 90;
			cfg.showMinimapBorder = true;
			cfg.chunkGrid = true;
			cfg.chunkGridOpacity = 30;
			cfg.entityRadar = true;
			cfg.entityRadarShowItems = true;
			cfg.coordinatesMode = XaeroMinimapConfig.COORDS_ALWAYS;
			cfg.caveMaps = XaeroMinimapConfig.CAVE_MODE_AUTO;
			cfg.showInfoPlate = true;
			cfg.showWaypointsOnMinimap = true;
			break;
		case PRESET_DEFAULT:
		default:
			XaeroMinimapConfig def = new XaeroMinimapConfig();
			cfg.minimapSize = def.minimapSize;
			cfg.minimapScale = def.minimapScale;
			cfg.minimapOpacity = def.minimapOpacity;
			cfg.backgroundOpacity = def.backgroundOpacity;
			cfg.showMinimapBorder = def.showMinimapBorder;
			cfg.chunkGrid = def.chunkGrid;
			cfg.chunkGridOpacity = def.chunkGridOpacity;
			cfg.entityRadar = def.entityRadar;
			cfg.entityRadarShowItems = def.entityRadarShowItems;
			cfg.coordinatesMode = def.coordinatesMode;
			cfg.caveMaps = def.caveMaps;
			cfg.showInfoPlate = def.showInfoPlate;
			cfg.showNorthCompass = def.showNorthCompass;
			cfg.showWaypointsOnMinimap = def.showWaypointsOnMinimap;
			cfg.showFlamesOnDangerousMobs = def.showFlamesOnDangerousMobs;
			break;
		}
	}
}
