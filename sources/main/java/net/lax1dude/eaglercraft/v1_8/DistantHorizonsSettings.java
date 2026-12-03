package net.lax1dude.eaglercraft.v1_8;

import net.minecraft.client.settings.GameSettings;

/**
 * Native, browser-compatible Distant Horizons settings. The upstream mod targets
 * Fabric/Forge and cannot be loaded by Eaglercraft; these profiles configure the
 * engine's built-in extended terrain renderer instead.
 */
public final class DistantHorizonsSettings {
	public static final int PRESET_OFF = 0;
	public static final int PRESET_FAST = 1;
	public static final int PRESET_BALANCED = 2;
	public static final int PRESET_QUALITY = 3;
	public static final int PRESET_EXTREME = 4;
	public static final int PRESET_CUSTOM = 5;
	public static final int PRESET_COUNT = 6;

	private static final String[] PRESET_KEYS = { "off", "fast", "balanced", "quality", "extreme", "custom" };
	private static final String[] PRESET_NAMES = { "Off", "Fast", "Balanced", "Quality", "Extreme", "Custom" };
	private static final int[] EXTRA_DISTANCES = { 0, 4, 8, 12, 16, 8 };
	private static final int[] BUILD_BUDGETS = { 0, 1, 2, 3, 4, 2 };

	private DistantHorizonsSettings() {
	}

	public static boolean isValidPreset(int preset) {
		return preset >= 0 && preset < PRESET_COUNT;
	}

	public static String getPresetKey(int preset) {
		return PRESET_KEYS[isValidPreset(preset) ? preset : PRESET_CUSTOM];
	}

	public static int fromPresetKey(String key) {
		for (int i = 0; i < PRESET_KEYS.length; ++i) {
			if (PRESET_KEYS[i].equalsIgnoreCase(key)) {
				return i;
			}
		}
		return PRESET_CUSTOM;
	}

	public static String getPresetName(int preset) {
		return PRESET_NAMES[isValidPreset(preset) ? preset : PRESET_CUSTOM];
	}

	public static void applyPreset(GameSettings settings, int preset) {
		if (!isValidPreset(preset)) {
			preset = PRESET_CUSTOM;
		}
		settings.distantHorizonsPreset = preset;
		settings.distantHorizonsEnabled = preset != PRESET_OFF;
		settings.distantHorizonsExtraDistance = EXTRA_DISTANCES[preset];
		settings.distantHorizonsBuildBudget = BUILD_BUDGETS[preset];
	}

	public static int getExtraDistance(GameSettings settings) {
		return settings.distantHorizonsEnabled ? Math.max(0, Math.min(16, settings.distantHorizonsExtraDistance)) : 0;
	}

	public static int getBuildBudget(GameSettings settings) {
		return Math.max(1, Math.min(8, settings.distantHorizonsBuildBudget));
	}
}
