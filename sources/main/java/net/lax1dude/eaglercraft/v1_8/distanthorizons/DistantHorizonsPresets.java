package net.lax1dude.eaglercraft.v1_8.distanthorizons;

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
 * The two preset families of the Distant Horizons config screen:
 *
 * <ul>
 * <li><b>Quality Preset</b> - "1. Minimum" .. "5. Extreme", controls the
 * geometric resolution and voxel density of distant terrain meshes.</li>
 * <li><b>CPU Load</b> - "1. Minimal Impact" .. "5. I Paid For The Whole CPU",
 * regulates how much processing is allocated to LOD generation.</li>
 * </ul>
 *
 * Value names follow the upstream config screen exactly. Applying the quality
 * preset modifies the grouped graphical settings it controls upstream
 * (max horizontal resolution, vertical quality, quality drop-off and noise
 * texture intensity); the CPU load preset drives the per-frame work budget in
 * {@link DistantHorizonsConfig#getCpuBudgetNanos()}.
 */
public class DistantHorizonsPresets {

	public static final int QUALITY_COUNT = 5;
	public static final int CPU_COUNT = 5;

	// Quality Preset values, as displayed by the upstream config screen
	public static final int QUALITY_MINIMUM = 0; // "1. Minimum"
	public static final int QUALITY_LOW = 1; // "2. Low"
	public static final int QUALITY_MEDIUM = 2; // "3. Medium"
	public static final int QUALITY_HIGH = 3; // "4. High"
	public static final int QUALITY_EXTREME = 4; // "5. Extreme"

	// CPU Load values, as displayed by the upstream config screen
	public static final int CPU_MINIMAL_IMPACT = 0; // "1. Minimal Impact"
	public static final int CPU_LOW_IMPACT = 1; // "2. Low Impact"
	public static final int CPU_BALANCED = 2; // "3. Balanced"
	public static final int CPU_AGGRESSIVE = 3; // "4. Aggressive"
	public static final int CPU_WHOLE_CPU = 4; // "5. I Paid For The Whole CPU"

	private static final String[] QUALITY_LANG_KEYS = new String[] {
			"distanthorizons.qualityPreset.minimum",
			"distanthorizons.qualityPreset.low",
			"distanthorizons.qualityPreset.medium",
			"distanthorizons.qualityPreset.high",
			"distanthorizons.qualityPreset.extreme" };

	private static final String[] CPU_LANG_KEYS = new String[] {
			"distanthorizons.cpuLoad.minimal",
			"distanthorizons.cpuLoad.low",
			"distanthorizons.cpuLoad.balanced",
			"distanthorizons.cpuLoad.aggressive",
			"distanthorizons.cpuLoad.wholeCpu" };

	private static final String[] QUALITY_DESC_LANG_KEYS = new String[] {
			"distanthorizons.qualityPreset.minimum.desc",
			"distanthorizons.qualityPreset.low.desc",
			"distanthorizons.qualityPreset.medium.desc",
			"distanthorizons.qualityPreset.high.desc",
			"distanthorizons.qualityPreset.extreme.desc" };

	private static final String[] CPU_DESC_LANG_KEYS = new String[] {
			"distanthorizons.cpuLoad.minimal.desc",
			"distanthorizons.cpuLoad.low.desc",
			"distanthorizons.cpuLoad.balanced.desc",
			"distanthorizons.cpuLoad.aggressive.desc",
			"distanthorizons.cpuLoad.wholeCpu.desc" };

	// Grouped graphical settings each quality preset controls, matching the
	// upstream preset definitions (maxHorizontalResolution / verticalQuality /
	// horizontalQuality / noise texture).
	private static final int[] QUALITY_MAX_RES = new int[] {
			DistantHorizonsConfig.RES_CHUNK,
			DistantHorizonsConfig.RES_HALF_CHUNK,
			DistantHorizonsConfig.RES_FOUR_BLOCKS,
			DistantHorizonsConfig.RES_TWO_BLOCKS,
			DistantHorizonsConfig.RES_BLOCK };

	private static final int[] QUALITY_VERT = new int[] {
			DistantHorizonsConfig.VQUAL_HEIGHT_MAP,
			DistantHorizonsConfig.VQUAL_LOW,
			DistantHorizonsConfig.VQUAL_MEDIUM,
			DistantHorizonsConfig.VQUAL_HIGH,
			DistantHorizonsConfig.VQUAL_EXTREME };

	private static final int[] QUALITY_HORIZ = new int[] {
			DistantHorizonsConfig.HQUAL_LOW,
			DistantHorizonsConfig.HQUAL_LOW,
			DistantHorizonsConfig.HQUAL_MEDIUM,
			DistantHorizonsConfig.HQUAL_HIGH,
			DistantHorizonsConfig.HQUAL_EXTREME };

	private static final boolean[] QUALITY_NOISE = new boolean[] { false, true, true, true, true };

	private static final float[] QUALITY_NOISE_INTENSITY = new float[] { 3.0F, 3.0F, 5.0F, 5.0F, 7.0F };

	public static String getQualityLabel(int preset) {
		return (preset >= 0 && preset < QUALITY_COUNT) ? I18n.format(QUALITY_LANG_KEYS[preset])
				: I18n.format("distanthorizons.qualityPreset.medium");
	}

	public static String getCpuLabel(int preset) {
		return (preset >= 0 && preset < CPU_COUNT) ? I18n.format(CPU_LANG_KEYS[preset])
				: I18n.format("distanthorizons.cpuLoad.balanced");
	}

	public static String getQualityDescription(int preset) {
		return (preset >= 0 && preset < QUALITY_COUNT) ? I18n.format(QUALITY_DESC_LANG_KEYS[preset]) : "";
	}

	public static String getCpuDescription(int preset) {
		return (preset >= 0 && preset < CPU_COUNT) ? I18n.format(CPU_DESC_LANG_KEYS[preset]) : "";
	}

	/**
	 * Applies the grouped graphical settings of a Quality Preset, exactly the
	 * set of options the upstream preset modifies at once.
	 */
	public static void applyQualityPreset(int preset, DistantHorizonsConfig config) {
		if (preset < 0 || preset >= QUALITY_COUNT) {
			return;
		}
		config.qualityPreset = preset;
		config.maxHorizontalResolution = QUALITY_MAX_RES[preset];
		config.verticalQuality = QUALITY_VERT[preset];
		config.horizontalQuality = QUALITY_HORIZ[preset];
		config.enableNoiseTexture = QUALITY_NOISE[preset];
		config.noiseIntensity = QUALITY_NOISE_INTENSITY[preset];
	}

	/**
	 * Applies a CPU Load preset. The preset value itself is stored; the work
	 * budget is derived from it by {@link DistantHorizonsConfig#getCpuBudgetNanos()}.
	 */
	public static void applyCpuLoadPreset(int preset, DistantHorizonsConfig config) {
		if (preset < 0 || preset >= CPU_COUNT) {
			return;
		}
		config.cpuLoad = preset;
	}
}
