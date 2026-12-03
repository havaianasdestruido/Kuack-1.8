package net.minecraft.client.settings;

import net.lax1dude.eaglercraft.v1_8.log4j.LogManager;
import net.lax1dude.eaglercraft.v1_8.log4j.Logger;
import net.minecraft.client.resources.I18n;

/**
 * Distant Horizons (DH) client-side configuration for Kuack.
 *
 * <p>This is a TeaVM-compatible, data-driven port of the Distant Horizons
 * configuration model. It holds the quality presets, thread presets, fog
 * settings, and world-generator options that drive the baked-in LOD terrain
 * renderer. No threads, no JVM-only reflection, and no unbounded caches are
 * used, so this stays within the TeaVM constraints described in PROMPT.md.
 *
 * <p>Because client worlds in EaglercraftX are always constructed with seed
 * {@code 0L} ({@code NetHandlerPlayClient.handleJoinGame} builds a
 * {@code WorldClient} from {@code new WorldSettings(0L, ...)}), the client
 * cannot reproduce the server's terrain by generation. LOD geometry is therefore
 * sourced from the chunks the client has already loaded (data-driven), not from
 * a client-side world generator.
 *
 * <p>All fields are persisted through {@link GameSettings#writeOptions()} /
 * {@link GameSettings#loadOptions(byte[])} and are key-sorted in the lang files.
 */
public class DistantHorizonsSettings {

	private static final Logger logger = LogManager.getLogger();

	/** Master toggle: whether DH LOD rendering is enabled at all. */
	public boolean enableRendering = false;

	/** How many chunks beyond vanilla render distance the LOD renderer draws. */
	public int lodChunkRenderDistanceRadius = 32;

	/** Whether to show the DH options button in the Minecraft UI (video settings). */
	public boolean showDhOptionsButtonInMinecraftUi = true;

	/** Whether to show world-generation progress while building LODs. */
	public boolean showWorldGenProgress = false;

	//---------------------------------------------------------------//
	// Quality preset                                                //
	//---------------------------------------------------------------//

	/** Currently selected quality preset. */
	public EDhApiQualityPreset qualityPreset = EDhApiQualityPreset.CUSTOM;

	/** Currently selected thread (performance) preset. */
	public EDhApiThreadPreset threadPreset = EDhApiThreadPreset.CUSTOM;

	/** Quality fields (independent when qualityPreset == CUSTOM). */
	public EDhApiMaxHorizontalResolution maxHorizontalResolution = EDhApiMaxHorizontalResolution.BLOCK;
	public EDhApiVerticalQuality verticalQuality = EDhApiVerticalQuality.MEDIUM;
	public EDhApiHorizontalQuality horizontalQuality = EDhApiHorizontalQuality.MEDIUM;
	public EDhApiTransparency transparency = EDhApiTransparency.COMPLETE;
	public boolean enableSsao = true;
	public boolean enableAntiAliasing = true;
	public EDhApiMcRenderingFadeMode vanillaFadeMode = EDhApiMcRenderingFadeMode.DOUBLE_PASS;
	public boolean ditherDhFade = true;
	public boolean enableCaveCulling = true;
	public int lodBiomeBlending = 3;
	public float brightnessMultiplier = 1.0F;
	public float saturationMultiplier = 1.0F;
	public boolean enableCloudRendering = true;
	public boolean enableMultiLayerClouds = false;

	//---------------------------------------------------------------//
	// Threading / performance                                       //
	//---------------------------------------------------------------//

	/** Threading fields (independent when threadPreset == CUSTOM). TeaVM has no
	 *  real threads, so these values configure the LOD builder's work budget
	 *  rather than spawning threads. */
	public int numberOfThreads = 1;
	public float threadRunTimeRatio = 1.0F;
	public int threadPriority = 5;

	//---------------------------------------------------------------//
	// Fog                                                           //
	//---------------------------------------------------------------//

	public boolean enableDhFog = true;
	public boolean enableVanillaFog = true;
	public int fogColorMode = 0; // 0 = sky color, 1 = vanilla fog color
	public float farFogStartPercent = 0.55F;
	public float farFogEndPercent = 0.95F;
	public float heightFogStart = 0.0F;
	public float heightFogEnd = 64.0F;
	public float heightFogMin = 0.0F;
	public float heightFogMax = 1.0F;
	public float heightFogFalloff = 1.0F;
	public float heightFogDensity = 0.0F;

	//---------------------------------------------------------------//
	// World generator                                               //
	//---------------------------------------------------------------//

	public int generatorPlan = 0; // 0 = overworld, 1 = nether, 2 = end
	public int chunkGeneratorMode = 0; // 0 = data-driven (loaded chunks)
	public int ignoredDimensionsCsv = 0; // bitmask-ish placeholder

	//---------------------------------------------------------------//
	// Preset tables (mirror Distant Horizons 3.3.x values)         //
	//---------------------------------------------------------------//

	private static final EDhApiMaxHorizontalResolution[] QUALITY_MAX_HORIZ_RES = {
			EDhApiMaxHorizontalResolution.TWO_BLOCKS, // MINIMUM
			EDhApiMaxHorizontalResolution.BLOCK,      // LOW
			EDhApiMaxHorizontalResolution.BLOCK,      // MEDIUM
			EDhApiMaxHorizontalResolution.BLOCK,      // HIGH
			EDhApiMaxHorizontalResolution.BLOCK       // EXTREME
	};

	private static final EDhApiVerticalQuality[] QUALITY_VERTICAL = {
			EDhApiVerticalQuality.HEIGHT_MAP, // MINIMUM
			EDhApiVerticalQuality.LOW,        // LOW
			EDhApiVerticalQuality.MEDIUM,     // MEDIUM
			EDhApiVerticalQuality.HIGH,       // HIGH
			EDhApiVerticalQuality.EXTREME     // EXTREME
	};

	private static final EDhApiHorizontalQuality[] QUALITY_HORIZONTAL = {
			EDhApiHorizontalQuality.LOWEST, // MINIMUM
			EDhApiHorizontalQuality.LOW,    // LOW
			EDhApiHorizontalQuality.MEDIUM, // MEDIUM
			EDhApiHorizontalQuality.HIGH,   // HIGH
			EDhApiHorizontalQuality.EXTREME // EXTREME
	};

	private static final EDhApiTransparency[] QUALITY_TRANSPARENCY = {
			EDhApiTransparency.DISABLED, // MINIMUM
			EDhApiTransparency.DISABLED, // LOW
			EDhApiTransparency.COMPLETE, // MEDIUM
			EDhApiTransparency.COMPLETE, // HIGH
			EDhApiTransparency.COMPLETE  // EXTREME
	};

	private static final boolean[] QUALITY_SSAO = {
			false, // MINIMUM
			false, // LOW
			true,  // MEDIUM
			true,  // HIGH
			true   // EXTREME
	};

	private static final boolean[] QUALITY_ANTIALIASING = {
			false, // MINIMUM
			true,  // LOW
			true,  // MEDIUM
			true,  // HIGH
			true   // EXTREME
	};

	private static final EDhApiMcRenderingFadeMode[] QUALITY_FADE_MODE = {
			EDhApiMcRenderingFadeMode.NONE,        // MINIMUM
			EDhApiMcRenderingFadeMode.SINGLE_PASS, // LOW
			EDhApiMcRenderingFadeMode.DOUBLE_PASS, // MEDIUM
			EDhApiMcRenderingFadeMode.DOUBLE_PASS, // HIGH
			EDhApiMcRenderingFadeMode.DOUBLE_PASS  // EXTREME
	};

	private static final boolean[] QUALITY_DITHER = {
			false, // MINIMUM
			true,  // LOW
			true,  // MEDIUM
			true,  // HIGH
			true   // EXTREME
	};

	private static final boolean[] QUALITY_CAVE_CULLING = {
			true,  // MINIMUM
			true,  // LOW
			true,  // MEDIUM
			false, // HIGH
			false  // EXTREME
	};

	private static final int[] QUALITY_BIOME_BLENDING = {
			0, // MINIMUM
			1, // LOW
			3, // MEDIUM
			3, // HIGH
			3  // EXTREME
	};

	// Thread preset tables: (threadCountFraction numerator/1000, runTimeRatio)
	private static final int[] THREAD_COUNT_NUMERATOR = {
			100, // MINIMAL_IMPACT  -> 10%
			250, // LOW_IMPACT      -> 25%
			500, // BALANCED        -> 50%
			750, // AGGRESSIVE      -> 75%
			1000 // I_PAID_FOR_THE_WHOLE_CPU -> 100%
	};

	private static final float[] THREAD_RUN_TIME_RATIO = {
			0.5F, // MINIMAL_IMPACT
			1.0F, // LOW_IMPACT
			1.0F, // BALANCED
			1.0F, // AGGRESSIVE
			1.0F  // I_PAID_FOR_THE_WHOLE_CPU
	};

	//---------------------------------------------------------------//
	// Enums                                                         //
	//---------------------------------------------------------------//

	public enum EDhApiQualityPreset {
		CUSTOM, MINIMUM, LOW, MEDIUM, HIGH, EXTREME
	}

	public enum EDhApiThreadPreset {
		CUSTOM, MINIMAL_IMPACT, LOW_IMPACT, BALANCED, AGGRESSIVE, I_PAID_FOR_THE_WHOLE_CPU
	}

	public enum EDhApiMcRenderingFadeMode {
		NONE, SINGLE_PASS, DOUBLE_PASS
	}

	public enum EDhApiVerticalQuality {
		HEIGHT_MAP, LOW, MEDIUM, HIGH, EXTREME
	}

	public enum EDhApiHorizontalQuality {
		LOWEST, LOW, MEDIUM, HIGH, EXTREME
	}

	public enum EDhApiTransparency {
		DISABLED, COMPLETE
	}

	public enum EDhApiMaxHorizontalResolution {
		TWO_BLOCKS, BLOCK
	}

	//---------------------------------------------------------------//
	// Display names                                                 //
	//---------------------------------------------------------------//

	public static String qualityPresetDisplayName(EDhApiQualityPreset preset) {
		switch (preset) {
			case MINIMUM: return I18n.format("distantHorizons.qualityPreset.minimum");
			case LOW: return I18n.format("distantHorizons.qualityPreset.low");
			case MEDIUM: return I18n.format("distantHorizons.qualityPreset.medium");
			case HIGH: return I18n.format("distantHorizons.qualityPreset.high");
			case EXTREME: return I18n.format("distantHorizons.qualityPreset.extreme");
			default: return I18n.format("distantHorizons.qualityPreset.custom");
		}
	}

	public static String threadPresetDisplayName(EDhApiThreadPreset preset) {
		switch (preset) {
			case MINIMAL_IMPACT: return I18n.format("distantHorizons.threadPreset.minimalImpact");
			case LOW_IMPACT: return I18n.format("distantHorizons.threadPreset.lowImpact");
			case BALANCED: return I18n.format("distantHorizons.threadPreset.balanced");
			case AGGRESSIVE: return I18n.format("distantHorizons.threadPreset.aggressive");
			case I_PAID_FOR_THE_WHOLE_CPU: return I18n.format("distantHorizons.threadPreset.wholeCpu");
			default: return I18n.format("distantHorizons.threadPreset.custom");
		}
	}

	//---------------------------------------------------------------//
	// Preset application                                            //
	//---------------------------------------------------------------//

	/**
	 * Apply a quality preset's values to this settings object, like DH's
	 * {@code RenderQualityPresetConfigEventHandler}. Sets {@link #qualityPreset}
	 * and all quality fields it controls. Does nothing for {@code CUSTOM}.
	 */
	public void applyQualityPreset(EDhApiQualityPreset preset) {
		if (preset == EDhApiQualityPreset.CUSTOM) {
			this.qualityPreset = EDhApiQualityPreset.CUSTOM;
			return;
		}
		int idx = preset.ordinal() - 1; // MINIMUM -> 0
		if (idx < 0 || idx >= QUALITY_MAX_HORIZ_RES.length) {
			logger.warn("Unknown DH quality preset: " + preset);
			return;
		}
		this.qualityPreset = preset;
		this.maxHorizontalResolution = QUALITY_MAX_HORIZ_RES[idx];
		this.verticalQuality = QUALITY_VERTICAL[idx];
		this.horizontalQuality = QUALITY_HORIZONTAL[idx];
		this.transparency = QUALITY_TRANSPARENCY[idx];
		this.enableSsao = QUALITY_SSAO[idx];
		this.enableAntiAliasing = QUALITY_ANTIALIASING[idx];
		this.vanillaFadeMode = QUALITY_FADE_MODE[idx];
		this.ditherDhFade = QUALITY_DITHER[idx];
		this.enableCaveCulling = QUALITY_CAVE_CULLING[idx];
		this.lodBiomeBlending = QUALITY_BIOME_BLENDING[idx];
	}

	/**
	 * Apply a thread preset's values to this settings object, like DH's
	 * {@code ThreadPresetConfigEventHandler}. Sets {@link #threadPreset},
	 * {@link #numberOfThreads}, and {@link #threadRunTimeRatio}. Does nothing
	 * for {@code CUSTOM}.
	 */
	public void applyThreadPreset(EDhApiThreadPreset preset, int availableProcessors) {
		if (preset == EDhApiThreadPreset.CUSTOM) {
			this.threadPreset = EDhApiThreadPreset.CUSTOM;
			return;
		}
		int idx = preset.ordinal() - 1; // MINIMAL_IMPACT -> 0
		if (idx < 0 || idx >= THREAD_COUNT_NUMERATOR.length) {
			logger.warn("Unknown DH thread preset: " + preset);
			return;
		}
		int total = Math.max(1, availableProcessors);
		int count = (total * THREAD_COUNT_NUMERATOR[idx] + 999) / 1000; // ceil
		count = Math.max(1, Math.min(count, total));
		this.threadPreset = preset;
		this.numberOfThreads = count;
		this.threadRunTimeRatio = THREAD_RUN_TIME_RATIO[idx];
	}

	//---------------------------------------------------------------//
	// Serialization key names (kept in sync with GameSettings)     //
	//---------------------------------------------------------------//

	public static final String KEY_ENABLE_RENDERING = "distantHorizons.enableRendering";
	public static final String KEY_LOD_DISTANCE = "distantHorizons.lodDistance";
	public static final String KEY_SHOW_BUTTON = "distantHorizons.showButton";
	public static final String KEY_SHOW_WORLDGEN = "distantHorizons.showWorldGenProgress";
	public static final String KEY_QUALITY_PRESET = "distantHorizons.qualityPreset";
	public static final String KEY_THREAD_PRESET = "distantHorizons.threadPreset";
	public static final String KEY_MAX_HORIZ_RES = "distantHorizons.maxHorizontalResolution";
	public static final String KEY_VERTICAL_QUALITY = "distantHorizons.verticalQuality";
	public static final String KEY_HORIZONTAL_QUALITY = "distantHorizons.horizontalQuality";
	public static final String KEY_TRANSPARENCY = "distantHorizons.transparency";
	public static final String KEY_SSAO = "distantHorizons.enableSsao";
	public static final String KEY_ANTIALIASING = "distantHorizons.enableAntiAliasing";
	public static final String KEY_FADE_MODE = "distantHorizons.vanillaFadeMode";
	public static final String KEY_DITHER = "distantHorizons.ditherDhFade";
	public static final String KEY_CAVE_CULLING = "distantHorizons.enableCaveCulling";
	public static final String KEY_BIOME_BLENDING = "distantHorizons.lodBiomeBlending";
	public static final String KEY_BRIGHTNESS = "distantHorizons.brightnessMultiplier";
	public static final String KEY_SATURATION = "distantHorizons.saturationMultiplier";
	public static final String KEY_CLOUD_RENDERING = "distantHorizons.enableCloudRendering";
	public static final String KEY_MULTI_LAYER_CLOUDS = "distantHorizons.enableMultiLayerClouds";
	public static final String KEY_NUM_THREADS = "distantHorizons.numberOfThreads";
	public static final String KEY_THREAD_RUN_TIME = "distantHorizons.threadRunTimeRatio";
	public static final String KEY_THREAD_PRIORITY = "distantHorizons.threadPriority";
	public static final String KEY_DH_FOG = "distantHorizons.enableDhFog";
	public static final String KEY_VANILLA_FOG = "distantHorizons.enableVanillaFog";
	public static final String KEY_FOG_COLOR_MODE = "distantHorizons.fogColorMode";
	public static final String KEY_FAR_FOG_START = "distantHorizons.farFogStartPercent";
	public static final String KEY_FAR_FOG_END = "distantHorizons.farFogEndPercent";
	public static final String KEY_HEIGHT_FOG_START = "distantHorizons.heightFogStart";
	public static final String KEY_HEIGHT_FOG_END = "distantHorizons.heightFogEnd";
	public static final String KEY_HEIGHT_FOG_MIN = "distantHorizons.heightFogMin";
	public static final String KEY_HEIGHT_FOG_MAX = "distantHorizons.heightFogMax";
	public static final String KEY_HEIGHT_FOG_FALLOFF = "distantHorizons.heightFogFalloff";
	public static final String KEY_HEIGHT_FOG_DENSITY = "distantHorizons.heightFogDensity";
	public static final String KEY_GENERATOR_PLAN = "distantHorizons.generatorPlan";
	public static final String KEY_CHUNK_GEN_MODE = "distantHorizons.chunkGeneratorMode";
	public static final String KEY_IGNORED_DIMS = "distantHorizons.ignoredDimensions";

	//---------------------------------------------------------------//
	// Read / write                                                  //
	//---------------------------------------------------------------//

	public void readOption(String key, String value) {
		switch (key) {
			case KEY_ENABLE_RENDERING: this.enableRendering = Boolean.parseBoolean(value); break;
			case KEY_LOD_DISTANCE: this.lodChunkRenderDistanceRadius = Integer.parseInt(value); break;
			case KEY_SHOW_BUTTON: this.showDhOptionsButtonInMinecraftUi = Boolean.parseBoolean(value); break;
			case KEY_SHOW_WORLDGEN: this.showWorldGenProgress = Boolean.parseBoolean(value); break;
			case KEY_QUALITY_PRESET: this.qualityPreset = parseQualityPreset(value); break;
			case KEY_THREAD_PRESET: this.threadPreset = parseThreadPreset(value); break;
			case KEY_MAX_HORIZ_RES: this.maxHorizontalResolution = parseMaxHorizontalResolution(value); break;
			case KEY_VERTICAL_QUALITY: this.verticalQuality = parseVerticalQuality(value); break;
			case KEY_HORIZONTAL_QUALITY: this.horizontalQuality = parseHorizontalQuality(value); break;
			case KEY_TRANSPARENCY: this.transparency = parseTransparency(value); break;
			case KEY_SSAO: this.enableSsao = Boolean.parseBoolean(value); break;
			case KEY_ANTIALIASING: this.enableAntiAliasing = Boolean.parseBoolean(value); break;
			case KEY_FADE_MODE: this.vanillaFadeMode = parseFadeMode(value); break;
			case KEY_DITHER: this.ditherDhFade = Boolean.parseBoolean(value); break;
			case KEY_CAVE_CULLING: this.enableCaveCulling = Boolean.parseBoolean(value); break;
			case KEY_BIOME_BLENDING: this.lodBiomeBlending = Integer.parseInt(value); break;
			case KEY_BRIGHTNESS: this.brightnessMultiplier = Float.parseFloat(value); break;
			case KEY_SATURATION: this.saturationMultiplier = Float.parseFloat(value); break;
			case KEY_CLOUD_RENDERING: this.enableCloudRendering = Boolean.parseBoolean(value); break;
			case KEY_MULTI_LAYER_CLOUDS: this.enableMultiLayerClouds = Boolean.parseBoolean(value); break;
			case KEY_NUM_THREADS: this.numberOfThreads = Integer.parseInt(value); break;
			case KEY_THREAD_RUN_TIME: this.threadRunTimeRatio = Float.parseFloat(value); break;
			case KEY_THREAD_PRIORITY: this.threadPriority = Integer.parseInt(value); break;
			case KEY_DH_FOG: this.enableDhFog = Boolean.parseBoolean(value); break;
			case KEY_VANILLA_FOG: this.enableVanillaFog = Boolean.parseBoolean(value); break;
			case KEY_FOG_COLOR_MODE: this.fogColorMode = Integer.parseInt(value); break;
			case KEY_FAR_FOG_START: this.farFogStartPercent = Float.parseFloat(value); break;
			case KEY_FAR_FOG_END: this.farFogEndPercent = Float.parseFloat(value); break;
			case KEY_HEIGHT_FOG_START: this.heightFogStart = Float.parseFloat(value); break;
			case KEY_HEIGHT_FOG_END: this.heightFogEnd = Float.parseFloat(value); break;
			case KEY_HEIGHT_FOG_MIN: this.heightFogMin = Float.parseFloat(value); break;
			case KEY_HEIGHT_FOG_MAX: this.heightFogMax = Float.parseFloat(value); break;
			case KEY_HEIGHT_FOG_FALLOFF: this.heightFogFalloff = Float.parseFloat(value); break;
			case KEY_HEIGHT_FOG_DENSITY: this.heightFogDensity = Float.parseFloat(value); break;
			case KEY_GENERATOR_PLAN: this.generatorPlan = Integer.parseInt(value); break;
			case KEY_CHUNK_GEN_MODE: this.chunkGeneratorMode = Integer.parseInt(value); break;
			case KEY_IGNORED_DIMS: this.ignoredDimensionsCsv = Integer.parseInt(value); break;
		}
	}

	public void writeOptions(java.io.PrintWriter writer) {
		writer.println(KEY_ENABLE_RENDERING + ":" + this.enableRendering);
		writer.println(KEY_LOD_DISTANCE + ":" + this.lodChunkRenderDistanceRadius);
		writer.println(KEY_SHOW_BUTTON + ":" + this.showDhOptionsButtonInMinecraftUi);
		writer.println(KEY_SHOW_WORLDGEN + ":" + this.showWorldGenProgress);
		writer.println(KEY_QUALITY_PRESET + ":" + this.qualityPreset.name());
		writer.println(KEY_THREAD_PRESET + ":" + this.threadPreset.name());
		writer.println(KEY_MAX_HORIZ_RES + ":" + this.maxHorizontalResolution.name());
		writer.println(KEY_VERTICAL_QUALITY + ":" + this.verticalQuality.name());
		writer.println(KEY_HORIZONTAL_QUALITY + ":" + this.horizontalQuality.name());
		writer.println(KEY_TRANSPARENCY + ":" + this.transparency.name());
		writer.println(KEY_SSAO + ":" + this.enableSsao);
		writer.println(KEY_ANTIALIASING + ":" + this.enableAntiAliasing);
		writer.println(KEY_FADE_MODE + ":" + this.vanillaFadeMode.name());
		writer.println(KEY_DITHER + ":" + this.ditherDhFade);
		writer.println(KEY_CAVE_CULLING + ":" + this.enableCaveCulling);
		writer.println(KEY_BIOME_BLENDING + ":" + this.lodBiomeBlending);
		writer.println(KEY_BRIGHTNESS + ":" + this.brightnessMultiplier);
		writer.println(KEY_SATURATION + ":" + this.saturationMultiplier);
		writer.println(KEY_CLOUD_RENDERING + ":" + this.enableCloudRendering);
		writer.println(KEY_MULTI_LAYER_CLOUDS + ":" + this.enableMultiLayerClouds);
		writer.println(KEY_NUM_THREADS + ":" + this.numberOfThreads);
		writer.println(KEY_THREAD_RUN_TIME + ":" + this.threadRunTimeRatio);
		writer.println(KEY_THREAD_PRIORITY + ":" + this.threadPriority);
		writer.println(KEY_DH_FOG + ":" + this.enableDhFog);
		writer.println(KEY_VANILLA_FOG + ":" + this.enableVanillaFog);
		writer.println(KEY_FOG_COLOR_MODE + ":" + this.fogColorMode);
		writer.println(KEY_FAR_FOG_START + ":" + this.farFogStartPercent);
		writer.println(KEY_FAR_FOG_END + ":" + this.farFogEndPercent);
		writer.println(KEY_HEIGHT_FOG_START + ":" + this.heightFogStart);
		writer.println(KEY_HEIGHT_FOG_END + ":" + this.heightFogEnd);
		writer.println(KEY_HEIGHT_FOG_MIN + ":" + this.heightFogMin);
		writer.println(KEY_HEIGHT_FOG_MAX + ":" + this.heightFogMax);
		writer.println(KEY_HEIGHT_FOG_FALLOFF + ":" + this.heightFogFalloff);
		writer.println(KEY_HEIGHT_FOG_DENSITY + ":" + this.heightFogDensity);
		writer.println(KEY_GENERATOR_PLAN + ":" + this.generatorPlan);
		writer.println(KEY_CHUNK_GEN_MODE + ":" + this.chunkGeneratorMode);
		writer.println(KEY_IGNORED_DIMS + ":" + this.ignoredDimensionsCsv);
	}

	//---------------------------------------------------------------//
	// Enum parsing                                                  //
	//---------------------------------------------------------------//

	private EDhApiQualityPreset parseQualityPreset(String value) {
		try {
			return EDhApiQualityPreset.valueOf(value);
		} catch (IllegalArgumentException e) {
			return EDhApiQualityPreset.CUSTOM;
		}
	}

	private EDhApiThreadPreset parseThreadPreset(String value) {
		try {
			return EDhApiThreadPreset.valueOf(value);
		} catch (IllegalArgumentException e) {
			return EDhApiThreadPreset.CUSTOM;
		}
	}

	private EDhApiMaxHorizontalResolution parseMaxHorizontalResolution(String value) {
		try {
			return EDhApiMaxHorizontalResolution.valueOf(value);
		} catch (IllegalArgumentException e) {
			return EDhApiMaxHorizontalResolution.BLOCK;
		}
	}

	private EDhApiVerticalQuality parseVerticalQuality(String value) {
		try {
			return EDhApiVerticalQuality.valueOf(value);
		} catch (IllegalArgumentException e) {
			return EDhApiVerticalQuality.MEDIUM;
		}
	}

	private EDhApiHorizontalQuality parseHorizontalQuality(String value) {
		try {
			return EDhApiHorizontalQuality.valueOf(value);
		} catch (IllegalArgumentException e) {
			return EDhApiHorizontalQuality.MEDIUM;
		}
	}

	private EDhApiTransparency parseTransparency(String value) {
		try {
			return EDhApiTransparency.valueOf(value);
		} catch (IllegalArgumentException e) {
			return EDhApiTransparency.COMPLETE;
		}
	}

	private EDhApiMcRenderingFadeMode parseFadeMode(String value) {
		try {
			return EDhApiMcRenderingFadeMode.valueOf(value);
		} catch (IllegalArgumentException e) {
			return EDhApiMcRenderingFadeMode.DOUBLE_PASS;
		}
	}

}
