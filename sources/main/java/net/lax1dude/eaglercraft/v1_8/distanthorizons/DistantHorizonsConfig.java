package net.lax1dude.eaglercraft.v1_8.distanthorizons;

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
 * Settings model for the Distant Horizons port.
 *
 * <p>
 * Option names, value labels and defaults follow the upstream Distant
 * Horizons config screen (client.advanced.graphics / common.worldGenerator
 * of DistantHorizons.toml, plus the main "Distant Horizons" config screen).
 * No upstream source files are bundled; this is the port's own settings
 * model mirroring the mod's option surface.
 *
 * <p>
 * Persistence uses the same options-file hook as
 * {@code EaglerDeferredConfig}: every field is written as a {@code dh_*}
 * line by {@link #writeOptions(PrintWriter)} and restored by
 * {@link #readOption(String, String)}.
 *
 * <p>
 * No threads or JVM-only APIs are used here, so this stays TeaVM compatible.
 */
public class DistantHorizonsConfig {

	// ------------------------------------------------------------------
	// Main screen (the "Distant Horizons" config screen)
	// ------------------------------------------------------------------

	/** Enable Rendering */
	public boolean enableRendering = true;
	/** LOD Chunk Render Distance Radius, in chunks (32 .. 4096) */
	public int lodChunkRenderDistanceRadius = 256;
	/** Quality Preset: 0 = "1. Minimum" .. 4 = "5. Extreme" */
	public int qualityPreset = 2;
	/** CPU Load: 0 = "1. Minimal Impact" .. 4 = "5. I Paid For The Whole CPU" */
	public int cpuLoad = 2;
	/** Distant Generator Plan: see PLAN_* */
	public int distantGeneratorPlan = 0;
	/** Show Generation Progress: see GEN_PROGRESS_* */
	public int showGenerationProgress = 0;
	/** Enable Cloud Rendering */
	public boolean enableCloudRendering = true;

	// ------------------------------------------------------------------
	// Advanced Options -> Rendering
	// ------------------------------------------------------------------

	/** Override Vanilla Graphics Settings */
	public boolean overrideVanillaGraphicsSettings = true;
	/** Show The Options Button (client.showDhOptionsButtonInMinecraftUi) */
	public boolean showDhOptionsButtonInMinecraftUi = true;

	/** Noise Texture: enableNoiseTexture */
	public boolean enableNoiseTexture = true;
	/** Noise Texture: noiseIntensity (0 .. 10) */
	public float noiseIntensity = 5.0F;
	/** Noise Texture: noiseDropoff, in blocks (0 = never fades) */
	public int noiseDropoff = 1024;
	/** Noise Texture: noiseSteps (1 .. 8) */
	public int noiseSteps = 4;

	/** Quality: maxHorizontalResolution, see RES_* */
	public int maxHorizontalResolution = 2;
	/** Quality: verticalQuality, see VQUAL_* */
	public int verticalQuality = 2;
	/** Quality: horizontalQuality (quality drop-off), see HQUAL_*, default MEDIUM */
	public int horizontalQuality = 1;
	/** Quality: brightnessMultiplier (0 .. 2) */
	public float brightnessMultiplier = 1.0F;
	/** Quality: saturationMultiplier (0 .. 2) */
	public float saturationMultiplier = 1.0F;
	/** Quality: lodBiomeBlending (0 .. 5) */
	public int lodBiomeBlending = 3;
	/** Quality: grassSideRendering, see GRASS_SIDE_* */
	public int grassSideRendering = 1;
	/** Quality: tintWithAvoidedBlocks */
	public boolean tintWithAvoidedBlocks = true;
	/** Quality: blocksToIgnore, see BLOCKS_* */
	public int blocksToIgnore = 1;
	/** Quality: lodShading, see SHADING_* */
	public int lodShading = 0;
	/** Quality: transparency, see TRANSPARENCY_* */
	public int transparency = 0;
	/** Quality: ditherDhFade */
	public boolean ditherDhFade = true;
	/** Quality: vanillaFadeMode, see FADE_* */
	public int vanillaFadeMode = 2;
	/** Quality: dhFadeFarClipPlane */
	public boolean dhFadeFarClipPlane = true;

	/** Fog: enableDhFog */
	public boolean enableDhFog = true;
	/** Fog: enableVanillaFog */
	public boolean enableVanillaFog = false;
	/** Fog: farFogStart (0 .. 1.414) */
	public float farFogStart = 0.1F;
	/** Fog: farFogEnd (0 .. 1.414) */
	public float farFogEnd = 0.9F;
	/** Fog: farFogFalloff, see FOG_* */
	public int farFogFalloff = 1;
	/** Fog: farFogDensity */
	public float farFogDensity = 5.0F;
	/** Fog: farFogMin (0 .. 1) */
	public float farFogMin = 0.0F;
	/** Fog: farFogMax (0 .. 1) */
	public float farFogMax = 1.0F;
	/** Fog: colorMode, see FOG_COLOR_* */
	public int fogColorMode = 0;

	/** heightFog: heightFogDirection, see HFDIR_*, default BELOW_SET_HEIGHT */
	public int heightFogDirection = 4;
	/** heightFog: heightFogMin (0 .. 1) */
	public float heightFogMin = 0.0F;
	/** heightFog: heightFogBaseHeight */
	public float heightFogBaseHeight = 80.0F;
	/** heightFog: heightFogMax (0 .. 1) */
	public float heightFogMax = 1.0F;
	/** heightFog: heightFogFalloff, see FOG_*, default EXPONENTIAL_SQUARED */
	public int heightFogFalloff = 2;
	/** heightFog: heightFogDensity */
	public float heightFogDensity = 20.0F;
	/** heightFog: heightFogMixMode, see MIX_*, default SPHERICAL */
	public int heightFogMixMode = 0;
	/** heightFog: heightFogStart (0 .. 1) */
	public float heightFogStart = 0.0F;
	/** heightFog: heightFogEnd (0 .. 1) */
	public float heightFogEnd = 0.6F;

	/** genericRendering: enableGenericRendering */
	public boolean enableGenericRendering = true;
	/** genericRendering: enableBeaconRendering */
	public boolean enableBeaconRendering = true;
	/** genericRendering: beaconRenderHeight */
	public int beaconRenderHeight = 6000;

	/** Culling: overdrawPrevention (0 = auto, otherwise fraction of vanilla render distance) */
	public float overdrawPrevention = 0.0F;
	/** Culling: enableCaveCulling */
	public boolean enableCaveCulling = true;
	/** Culling: caveCullingHeight */
	public int caveCullingHeight = 60;
	/** Culling: disableFrustumCulling */
	public boolean disableFrustumCulling = false;

	// ------------------------------------------------------------------
	// Advanced Options -> World Generator
	// ------------------------------------------------------------------

	/** Should Distant Horizons slowly generate LODs outside the vanilla render distance? */
	public boolean enableDistantGeneration = true;
	/** distantGeneratorMode, see MODE_* */
	public int distantGeneratorMode = 2;
	/** generationProgressDisplayIntervalInSeconds */
	public int generationProgressDisplayIntervalInSeconds = 30;
	/** generationProgressIncludeChunksPerSecond */
	public boolean generationProgressIncludeChunksPerSecond = true;
	/** generationMaxChunkRadius (0 = disabled, the render distance is used) */
	public int generationMaxChunkRadius = 0;

	// ------------------------------------------------------------------
	// Advanced Options -> Debug
	// ------------------------------------------------------------------

	/** Debugging: lodOnlyMode */
	public boolean lodOnlyMode = false;
	/** Debugging: rendererMode, see RENDERER_* */
	public int rendererMode = 0;
	/** Debugging: renderWireframe */
	public boolean renderWireframe = false;
	/** Debugging: debugRendering, see DEBUG_RENDER_* */
	public int debugRendering = 0;
	/** Debugging: enableDebugKeybindings (F6 toggles LODs, F8 cycles debug modes) */
	public boolean enableDebugKeybindings = false;
	/** Debugging > Debug Wireframe: enableRendering */
	public boolean debugWireframeRendering = false;
	/** Debugging > Debug Wireframe: showWorldGenQueue */
	public boolean showWorldGenQueue = false;
	/** Debugging > F3 Screen: showQueuedChunkUpdateCount */
	public boolean showQueuedChunkUpdateCount = true;
	/** Debugging > F3 Screen: showPlayerPos */
	public boolean showPlayerPos = true;
	/** Debugging > F3 Screen: showLevelStatus */
	public boolean showLevelStatus = true;
	/** Debugging > F3 Screen: showThreadPools */
	public boolean showThreadPools = true;

	// ------------------------------------------------------------------
	// Enumerations (labels follow the upstream config screen exactly)
	// ------------------------------------------------------------------

	/** Distant Generator Plan */
	public static final int PLAN_SURFACE_THEN_CHUNKS = 0;
	public static final int PLAN_SURFACE = 1;
	public static final int PLAN_CHUNKS = 2;
	public static final int PLAN_PRE_EXISTING = 3;

	/** Show Generation Progress */
	public static final int GEN_PROGRESS_DISABLED = 0;
	public static final int GEN_PROGRESS_OVERLAY = 1;
	public static final int GEN_PROGRESS_CHAT = 2;
	public static final int GEN_PROGRESS_LOG = 3;

	/** Max Horizontal Resolution */
	public static final int RES_CHUNK = 0;
	public static final int RES_HALF_CHUNK = 1;
	public static final int RES_FOUR_BLOCKS = 2;
	public static final int RES_TWO_BLOCKS = 3;
	public static final int RES_BLOCK = 4;

	/** Vertical Quality */
	public static final int VQUAL_HEIGHT_MAP = 0;
	public static final int VQUAL_LOW = 1;
	public static final int VQUAL_MEDIUM = 2;
	public static final int VQUAL_HIGH = 3;
	public static final int VQUAL_EXTREME = 4;

	/** Horizontal Quality (how quickly LODs decrease in quality with distance) */
	public static final int HQUAL_LOW = 0;
	public static final int HQUAL_MEDIUM = 1;
	public static final int HQUAL_HIGH = 2;
	public static final int HQUAL_EXTREME = 3;

	/** Grass Side Rendering */
	public static final int GRASS_SIDE_AS_GRASS = 0;
	public static final int GRASS_SIDE_FADE_TO_DIRT = 1;
	public static final int GRASS_SIDE_AS_DIRT = 2;

	/** Blocks To Ignore */
	public static final int BLOCKS_NONE = 0;
	public static final int BLOCKS_NON_COLLIDING = 1;

	/** LOD Shading */
	public static final int SHADING_AUTO = 0;
	public static final int SHADING_ENABLED = 1;
	public static final int SHADING_DISABLED = 2;

	/** Transparency */
	public static final int TRANSPARENCY_COMPLETE = 0;
	public static final int TRANSPARENCY_FAKE = 1;
	public static final int TRANSPARENCY_DISABLED = 2;

	/** Vanilla Fade Mode */
	public static final int FADE_NONE = 0;
	public static final int FADE_SINGLE_PASS = 1;
	public static final int FADE_DOUBLE_PASS = 2;

	/** Fog Falloff */
	public static final int FOG_LINEAR = 0;
	public static final int FOG_EXPONENTIAL = 1;
	public static final int FOG_EXPONENTIAL_SQUARED = 2;

	/** Fog Color Mode */
	public static final int FOG_COLOR_WORLD = 0;
	public static final int FOG_COLOR_SKY = 1;

	/** Height Fog Direction (upstream heightFogDirection values) */
	public static final int HFDIR_ABOVE_CAMERA = 0;
	public static final int HFDIR_BELOW_CAMERA = 1;
	public static final int HFDIR_ABOVE_AND_BELOW_CAMERA = 2;
	public static final int HFDIR_ABOVE_SET_HEIGHT = 3;
	public static final int HFDIR_BELOW_SET_HEIGHT = 4;
	public static final int HFDIR_ABOVE_AND_BELOW_SET_HEIGHT = 5;

	/** Height Fog Mix Mode (upstream heightFogMixMode values) */
	public static final int MIX_SPHERICAL = 0;
	public static final int MIX_CYLINDRICAL = 1;
	public static final int MIX_MAX = 2;
	public static final int MIX_ADDITION = 3;
	public static final int MIX_MULTIPLY = 4;
	public static final int MIX_INVERSE_MULTIPLY = 5;
	public static final int MIX_LIMITED_ADDITION = 6;
	public static final int MIX_MULTIPLY_ADDITION = 7;
	public static final int MIX_INVERSE_MULTIPLY_ADDITION = 8;
	public static final int MIX_AVERAGE = 9;

	/** Distant Generator Mode */
	public static final int MODE_PRE_EXISTING_ONLY = 0;
	public static final int MODE_SURFACE = 1;
	public static final int MODE_FEATURES = 2;
	public static final int MODE_INTERNAL_SERVER = 3;

	/** Renderer Mode */
	public static final int RENDERER_DEFAULT = 0;
	public static final int RENDERER_DEBUG = 1;
	public static final int RENDERER_DISABLED = 2;

	/** Debug Rendering */
	public static final int DEBUG_RENDER_OFF = 0;
	public static final int DEBUG_RENDER_SHOW_DETAIL = 1;
	public static final int DEBUG_RENDER_SHOW_BLOCK_MATERIAL = 2;
	public static final int DEBUG_RENDER_SHOW_HEIGHT = 3;

	/** Cell size, in blocks, of each maxHorizontalResolution value. */
	public int getResolutionCellSize() {
		switch (maxHorizontalResolution) {
		case RES_CHUNK:
			return 16;
		case RES_HALF_CHUNK:
			return 8;
		case RES_FOUR_BLOCKS:
			return 4;
		case RES_TWO_BLOCKS:
			return 2;
		case RES_BLOCK:
			return 1;
		default:
			return 4;
		}
	}

	/** The LOD radius measured in blocks. */
	public int getLodRadiusBlocks() {
		int r = lodChunkRenderDistanceRadius;
		if (r < 32) {
			r = 32;
		} else if (r > 4096) {
			r = 4096;
		}
		return r * 16;
	}

	/**
	 * Per-frame CPU budget for LOD mesh building and distant generation, in
	 * nanoseconds. Derived from the CPU Load preset, which in the upstream mod
	 * regulates "how many background CPU threads and processing cycles are
	 * allocated to LOD generation". The browser runtime is single threaded, so
	 * the preset maps onto a per-frame work budget instead of thread counts.
	 */
	public long getCpuBudgetNanos() {
		switch (cpuLoad) {
		case 0:
			return 250000L; // 1. Minimal Impact
		case 1:
			return 500000L; // 2. Low Impact
		case 2:
			return 1000000L; // 3. Balanced
		case 3:
			return 2000000L; // 4. Aggressive
		case 4:
			return 4000000L; // 5. I Paid For The Whole CPU
		default:
			return 1000000L;
		}
	}

	/**
	 * How quickly the LOD detail level drops with distance, in tile levels per
	 * doubling of distance. Higher "Horizontal Quality" keeps more detail
	 * further out.
	 */
	public float getQualityDropoff() {
		switch (horizontalQuality) {
		case HQUAL_LOW:
			return 1.4F;
		case HQUAL_MEDIUM:
			return 1.0F;
		case HQUAL_HIGH:
			return 0.75F;
		case HQUAL_EXTREME:
			return 0.5F;
		default:
			return 1.0F;
		}
	}

	// ------------------------------------------------------------------
	// Persistence
	// ------------------------------------------------------------------

	public void readOption(String key, String value) {
		try {
			switch (key) {
			case "dhEnableRendering":
				enableRendering = value.equals("true");
				break;
			case "dhLodRadius":
				lodChunkRenderDistanceRadius = clampInt(Integer.parseInt(value), 32, 4096);
				break;
			case "dhQualityPreset":
				qualityPreset = clampInt(Integer.parseInt(value), 0, 4);
				break;
			case "dhCpuLoad":
				cpuLoad = clampInt(Integer.parseInt(value), 0, 4);
				break;
			case "dhGenPlan":
				distantGeneratorPlan = clampInt(Integer.parseInt(value), 0, 3);
				break;
			case "dhGenProgress":
				showGenerationProgress = clampInt(Integer.parseInt(value), 0, 3);
				break;
			case "dhClouds":
				enableCloudRendering = value.equals("true");
				break;
			case "dhOverrideVanilla":
				overrideVanillaGraphicsSettings = value.equals("true");
				break;
			case "dhOptionsButton":
				showDhOptionsButtonInMinecraftUi = value.equals("true");
				break;
			case "dhNoise":
				enableNoiseTexture = value.equals("true");
				break;
			case "dhNoiseIntensity":
				noiseIntensity = clampFloat(parseFloat(value), 0.0F, 10.0F);
				break;
			case "dhNoiseDropoff":
				noiseDropoff = clampInt(Integer.parseInt(value), 0, 4096);
				break;
			case "dhNoiseSteps":
				noiseSteps = clampInt(Integer.parseInt(value), 1, 8);
				break;
			case "dhMaxRes":
				maxHorizontalResolution = clampInt(Integer.parseInt(value), 0, 4);
				break;
			case "dhVertQuality":
				verticalQuality = clampInt(Integer.parseInt(value), 0, 4);
				break;
			case "dhHorizQuality":
				horizontalQuality = clampInt(Integer.parseInt(value), 0, 3);
				break;
			case "dhBrightness":
				brightnessMultiplier = clampFloat(parseFloat(value), 0.0F, 2.0F);
				break;
			case "dhSaturation":
				saturationMultiplier = clampFloat(parseFloat(value), 0.0F, 2.0F);
				break;
			case "dhBiomeBlend":
				lodBiomeBlending = clampInt(Integer.parseInt(value), 0, 5);
				break;
			case "dhGrassSide":
				grassSideRendering = clampInt(Integer.parseInt(value), 0, 2);
				break;
			case "dhTintAvoided":
				tintWithAvoidedBlocks = value.equals("true");
				break;
			case "dhBlocksToIgnore":
				blocksToIgnore = clampInt(Integer.parseInt(value), 0, 1);
				break;
			case "dhLodShading":
				lodShading = clampInt(Integer.parseInt(value), 0, 2);
				break;
			case "dhTransparency":
				transparency = clampInt(Integer.parseInt(value), 0, 2);
				break;
			case "dhDitherFade":
				ditherDhFade = value.equals("true");
				break;
			case "dhVanillaFade":
				vanillaFadeMode = clampInt(Integer.parseInt(value), 0, 2);
				break;
			case "dhFadeFarClip":
				dhFadeFarClipPlane = value.equals("true");
				break;
			case "dhFog":
				enableDhFog = value.equals("true");
				break;
			case "dhVanillaFog":
				enableVanillaFog = value.equals("true");
				break;
			case "dhFogStart":
				farFogStart = clampFloat(parseFloat(value), 0.0F, 1.414F);
				break;
			case "dhFogEnd":
				farFogEnd = clampFloat(parseFloat(value), 0.0F, 1.414F);
				break;
			case "dhFogFalloff":
				farFogFalloff = clampInt(Integer.parseInt(value), 0, 2);
				break;
			case "dhFogDensity":
				farFogDensity = clampFloat(parseFloat(value), 0.1F, 20.0F);
				break;
			case "dhFogMin":
				farFogMin = clampFloat(parseFloat(value), 0.0F, 1.0F);
				break;
			case "dhFogMax":
				farFogMax = clampFloat(parseFloat(value), 0.0F, 1.0F);
				break;
			case "dhFogColorMode":
				fogColorMode = clampInt(Integer.parseInt(value), 0, 1);
				break;
			case "dhHeightFogDir":
				heightFogDirection = clampInt(Integer.parseInt(value), 0, 5);
				break;
			case "dhHeightFogMin":
				heightFogMin = clampFloat(parseFloat(value), 0.0F, 1.0F);
				break;
			case "dhHeightFogBase":
				heightFogBaseHeight = clampFloat(parseFloat(value), -64.0F, 2048.0F);
				break;
			case "dhHeightFogMax":
				heightFogMax = clampFloat(parseFloat(value), 0.0F, 1.0F);
				break;
			case "dhHeightFogFalloff":
				heightFogFalloff = clampInt(Integer.parseInt(value), 0, 2);
				break;
			case "dhHeightFogDensity":
				heightFogDensity = clampFloat(parseFloat(value), 0.0F, 100.0F);
				break;
			case "dhHeightFogMix":
				heightFogMixMode = clampInt(Integer.parseInt(value), 0, 9);
				break;
			case "dhHeightFogStart":
				heightFogStart = clampFloat(parseFloat(value), 0.0F, 1.0F);
				break;
			case "dhHeightFogEnd":
				heightFogEnd = clampFloat(parseFloat(value), 0.0F, 1.0F);
				break;
			case "dhGenericRendering":
				enableGenericRendering = value.equals("true");
				break;
			case "dhBeaconRendering":
				enableBeaconRendering = value.equals("true");
				break;
			case "dhBeaconRenderHeight":
				beaconRenderHeight = clampInt(Integer.parseInt(value), -64, 2048);
				break;
			case "dhOverdraw":
				overdrawPrevention = clampFloat(parseFloat(value), 0.0F, 1.0F);
				break;
			case "dhCaveCulling":
				enableCaveCulling = value.equals("true");
				break;
			case "dhCaveCullingHeight":
				caveCullingHeight = clampInt(Integer.parseInt(value), -64, 255);
				break;
			case "dhNoFrustumCull":
				disableFrustumCulling = value.equals("true");
				break;
			case "dhDistantGen":
				enableDistantGeneration = value.equals("true");
				break;
			case "dhGenMode":
				distantGeneratorMode = clampInt(Integer.parseInt(value), 0, 3);
				break;
			case "dhGenInterval":
				generationProgressDisplayIntervalInSeconds = clampInt(Integer.parseInt(value), 5, 300);
				break;
			case "dhGenCps":
				generationProgressIncludeChunksPerSecond = value.equals("true");
				break;
			case "dhGenMaxRadius":
				generationMaxChunkRadius = clampInt(Integer.parseInt(value), 0, 4096);
				break;
			case "dhLodOnly":
				lodOnlyMode = value.equals("true");
				break;
			case "dhRendererMode":
				rendererMode = clampInt(Integer.parseInt(value), 0, 2);
				break;
			case "dhWireframe":
				renderWireframe = value.equals("true");
				break;
			case "dhDebugRendering":
				debugRendering = clampInt(Integer.parseInt(value), 0, 3);
				break;
			case "dhDebugKeys":
				enableDebugKeybindings = value.equals("true");
				break;
			case "dhDebugWireframe":
				debugWireframeRendering = value.equals("true");
				break;
			case "dhShowGenQueue":
				showWorldGenQueue = value.equals("true");
				break;
			case "dhF3Queue":
				showQueuedChunkUpdateCount = value.equals("true");
				break;
			case "dhF3Pos":
				showPlayerPos = value.equals("true");
				break;
			case "dhF3Levels":
				showLevelStatus = value.equals("true");
				break;
			case "dhF3Threads":
				showThreadPools = value.equals("true");
				break;
			default:
				break;
			}
		} catch (NumberFormatException ignored) {
		}
	}

	public void writeOptions(PrintWriter output) {
		output.println("dhEnableRendering:" + enableRendering);
		output.println("dhLodRadius:" + lodChunkRenderDistanceRadius);
		output.println("dhQualityPreset:" + qualityPreset);
		output.println("dhCpuLoad:" + cpuLoad);
		output.println("dhGenPlan:" + distantGeneratorPlan);
		output.println("dhGenProgress:" + showGenerationProgress);
		output.println("dhClouds:" + enableCloudRendering);
		output.println("dhOverrideVanilla:" + overrideVanillaGraphicsSettings);
		output.println("dhOptionsButton:" + showDhOptionsButtonInMinecraftUi);
		output.println("dhNoise:" + enableNoiseTexture);
		output.println("dhNoiseIntensity:" + noiseIntensity);
		output.println("dhNoiseDropoff:" + noiseDropoff);
		output.println("dhNoiseSteps:" + noiseSteps);
		output.println("dhMaxRes:" + maxHorizontalResolution);
		output.println("dhVertQuality:" + verticalQuality);
		output.println("dhHorizQuality:" + horizontalQuality);
		output.println("dhBrightness:" + brightnessMultiplier);
		output.println("dhSaturation:" + saturationMultiplier);
		output.println("dhBiomeBlend:" + lodBiomeBlending);
		output.println("dhGrassSide:" + grassSideRendering);
		output.println("dhTintAvoided:" + tintWithAvoidedBlocks);
		output.println("dhBlocksToIgnore:" + blocksToIgnore);
		output.println("dhLodShading:" + lodShading);
		output.println("dhTransparency:" + transparency);
		output.println("dhDitherFade:" + ditherDhFade);
		output.println("dhVanillaFade:" + vanillaFadeMode);
		output.println("dhFadeFarClip:" + dhFadeFarClipPlane);
		output.println("dhFog:" + enableDhFog);
		output.println("dhVanillaFog:" + enableVanillaFog);
		output.println("dhFogStart:" + farFogStart);
		output.println("dhFogEnd:" + farFogEnd);
		output.println("dhFogFalloff:" + farFogFalloff);
		output.println("dhFogDensity:" + farFogDensity);
		output.println("dhFogMin:" + farFogMin);
		output.println("dhFogMax:" + farFogMax);
		output.println("dhFogColorMode:" + fogColorMode);
		output.println("dhHeightFogDir:" + heightFogDirection);
		output.println("dhHeightFogMin:" + heightFogMin);
		output.println("dhHeightFogBase:" + heightFogBaseHeight);
		output.println("dhHeightFogMax:" + heightFogMax);
		output.println("dhHeightFogFalloff:" + heightFogFalloff);
		output.println("dhHeightFogDensity:" + heightFogDensity);
		output.println("dhHeightFogMix:" + heightFogMixMode);
		output.println("dhHeightFogStart:" + heightFogStart);
		output.println("dhHeightFogEnd:" + heightFogEnd);
		output.println("dhGenericRendering:" + enableGenericRendering);
		output.println("dhBeaconRendering:" + enableBeaconRendering);
		output.println("dhBeaconRenderHeight:" + beaconRenderHeight);
		output.println("dhOverdraw:" + overdrawPrevention);
		output.println("dhCaveCulling:" + enableCaveCulling);
		output.println("dhCaveCullingHeight:" + caveCullingHeight);
		output.println("dhNoFrustumCull:" + disableFrustumCulling);
		output.println("dhDistantGen:" + enableDistantGeneration);
		output.println("dhGenMode:" + distantGeneratorMode);
		output.println("dhGenInterval:" + generationProgressDisplayIntervalInSeconds);
		output.println("dhGenCps:" + generationProgressIncludeChunksPerSecond);
		output.println("dhGenMaxRadius:" + generationMaxChunkRadius);
		output.println("dhLodOnly:" + lodOnlyMode);
		output.println("dhRendererMode:" + rendererMode);
		output.println("dhWireframe:" + renderWireframe);
		output.println("dhDebugRendering:" + debugRendering);
		output.println("dhDebugKeys:" + enableDebugKeybindings);
		output.println("dhDebugWireframe:" + debugWireframeRendering);
		output.println("dhShowGenQueue:" + showWorldGenQueue);
		output.println("dhF3Queue:" + showQueuedChunkUpdateCount);
		output.println("dhF3Pos:" + showPlayerPos);
		output.println("dhF3Levels:" + showLevelStatus);
		output.println("dhF3Threads:" + showThreadPools);
	}

	/** Resets every field to the upstream config defaults. */
	public void resetToDefaults() {
		DistantHorizonsConfig def = new DistantHorizonsConfig();
		this.enableRendering = def.enableRendering;
		this.lodChunkRenderDistanceRadius = def.lodChunkRenderDistanceRadius;
		this.qualityPreset = def.qualityPreset;
		this.cpuLoad = def.cpuLoad;
		this.distantGeneratorPlan = def.distantGeneratorPlan;
		this.showGenerationProgress = def.showGenerationProgress;
		this.enableCloudRendering = def.enableCloudRendering;
		this.overrideVanillaGraphicsSettings = def.overrideVanillaGraphicsSettings;
		this.showDhOptionsButtonInMinecraftUi = def.showDhOptionsButtonInMinecraftUi;
		this.enableNoiseTexture = def.enableNoiseTexture;
		this.noiseIntensity = def.noiseIntensity;
		this.noiseDropoff = def.noiseDropoff;
		this.noiseSteps = def.noiseSteps;
		this.maxHorizontalResolution = def.maxHorizontalResolution;
		this.verticalQuality = def.verticalQuality;
		this.horizontalQuality = def.horizontalQuality;
		this.brightnessMultiplier = def.brightnessMultiplier;
		this.saturationMultiplier = def.saturationMultiplier;
		this.lodBiomeBlending = def.lodBiomeBlending;
		this.grassSideRendering = def.grassSideRendering;
		this.tintWithAvoidedBlocks = def.tintWithAvoidedBlocks;
		this.blocksToIgnore = def.blocksToIgnore;
		this.lodShading = def.lodShading;
		this.transparency = def.transparency;
		this.ditherDhFade = def.ditherDhFade;
		this.vanillaFadeMode = def.vanillaFadeMode;
		this.dhFadeFarClipPlane = def.dhFadeFarClipPlane;
		this.enableDhFog = def.enableDhFog;
		this.enableVanillaFog = def.enableVanillaFog;
		this.farFogStart = def.farFogStart;
		this.farFogEnd = def.farFogEnd;
		this.farFogFalloff = def.farFogFalloff;
		this.farFogDensity = def.farFogDensity;
		this.farFogMin = def.farFogMin;
		this.farFogMax = def.farFogMax;
		this.fogColorMode = def.fogColorMode;
		this.heightFogDirection = def.heightFogDirection;
		this.heightFogMin = def.heightFogMin;
		this.heightFogBaseHeight = def.heightFogBaseHeight;
		this.heightFogMax = def.heightFogMax;
		this.heightFogFalloff = def.heightFogFalloff;
		this.heightFogDensity = def.heightFogDensity;
		this.heightFogMixMode = def.heightFogMixMode;
		this.heightFogStart = def.heightFogStart;
		this.heightFogEnd = def.heightFogEnd;
		this.enableGenericRendering = def.enableGenericRendering;
		this.enableBeaconRendering = def.enableBeaconRendering;
		this.beaconRenderHeight = def.beaconRenderHeight;
		this.overdrawPrevention = def.overdrawPrevention;
		this.enableCaveCulling = def.enableCaveCulling;
		this.caveCullingHeight = def.caveCullingHeight;
		this.disableFrustumCulling = def.disableFrustumCulling;
		this.enableDistantGeneration = def.enableDistantGeneration;
		this.distantGeneratorMode = def.distantGeneratorMode;
		this.generationProgressDisplayIntervalInSeconds = def.generationProgressDisplayIntervalInSeconds;
		this.generationProgressIncludeChunksPerSecond = def.generationProgressIncludeChunksPerSecond;
		this.generationMaxChunkRadius = def.generationMaxChunkRadius;
		this.lodOnlyMode = def.lodOnlyMode;
		this.rendererMode = def.rendererMode;
		this.renderWireframe = def.renderWireframe;
		this.debugRendering = def.debugRendering;
		this.enableDebugKeybindings = def.enableDebugKeybindings;
		this.debugWireframeRendering = def.debugWireframeRendering;
		this.showWorldGenQueue = def.showWorldGenQueue;
		this.showQueuedChunkUpdateCount = def.showQueuedChunkUpdateCount;
		this.showPlayerPos = def.showPlayerPos;
		this.showLevelStatus = def.showLevelStatus;
		this.showThreadPools = def.showThreadPools;
	}

	private static int clampInt(int v, int min, int max) {
		return v < min ? min : (v > max ? max : v);
	}

	private static float clampFloat(float v, float min, float max) {
		return v < min ? min : (v > max ? max : v);
	}

	private static float parseFloat(String value) {
		if (value.equals("true")) {
			return 1.0F;
		}
		if (value.equals("false")) {
			return 0.0F;
		}
		return Float.parseFloat(value);
	}
}
