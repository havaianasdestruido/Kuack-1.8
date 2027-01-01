package net.lax1dude.eaglercraft.v1_8;

import net.minecraft.client.settings.GameSettings;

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
 * "Bare Metal" extreme-optimisation master toggle: the single gate every
 * consumer must go through.
 *
 * <p>
 * The master toggle ({@link GameSettings#bareMetal}, default OFF) and its
 * sub-toggles (also default OFF, persisted as {@code bareMetal*} option
 * lines) only take effect together: a sub-toggle whose master is OFF is
 * inert, so turning the master OFF restores the exact previous behaviour
 * without losing the saved sub-choices. Performance presets deliberately
 * do not touch these fields; Bare Metal is an orthogonal overlay on top of
 * whichever preset is active.
 *
 * <p>
 * Every check here is allocation-free (two boolean field reads) and
 * TeaVM-compatible: no threads, no JVM-only APIs. Hot paths may call these
 * per frame / per entity; callers that already hold the settings object
 * should pass it in instead of re-fetching {@code Minecraft.getMinecraft()}.
 *
 * <p>
 * Intended consumer for each sub-toggle (wired by the integration fronts,
 * not here):
 * <ul>
 * <li>flatLighting — {@code EntityRenderer.enableLightmap()},
 * {@code enableLightmapStatic()}, {@code updateLightmap(float)} and
 * {@code onGlobalLightingChanged()}: treat as global lighting removed
 * (skip lightmap update/upload, bake fullbright, do not enable the
 * lightmap texture unit) without mutating {@code globalLighting}.</li>
 * <li>aggressiveCulling — {@code RenderGlobal.setupTerrain(...)} /
 * {@code renderEntities(...)} (and entity/tile-entity render dispatch):
 * tighter frustum/occlusion culling and shorter entity render distance.</li>
 * <li>dynamicResolution — {@code Minecraft.resize(int, int)} and the
 * framebuffer/viewport setup in {@code EntityRenderer}: render the world
 * at a reduced internal scale (down to
 * {@link #DYNAMIC_RESOLUTION_MIN_SCALE}) and upscale, HUD untouched.</li>
 * <li>cheapSky — {@code RenderGlobal.renderSky(float, int)},
 * {@code renderClouds(float, int)} and
 * {@code EntityRenderer.renderRainSnow(float)}: flat sky colour, no
 * stars/sun/moon/clouds detail, capped or skipped weather.</li>
 * <li>reducedFarTick — {@code World.updateEntities()}: tick entities
 * farther than {@link #FAR_TICK_DISTANCE_SQ} only every
 * {@link #FAR_TICK_INTERVAL} ticks (never the local player).</li>
 * <li>budgetedMeshing — {@code ChunkUpdateManager.updateChunks(long)}:
 * cap rebuilds per frame via {@link #chunkUpdateLimit(GameSettings, int)}.</li>
 * <li>particleCap — {@code EffectRenderer.addEffect(EntityFX)} /
 * {@code emitParticleAtEntity(...)}: cap live particles via
 * {@link #particleLimit(GameSettings, int)}.</li>
 * </ul>
 */
public final class BareMetal {

	/** Hard cap on live particles per layer while particleCap is effective. */
	public static final int PARTICLE_CAP_MAX = 250;

	/** Hard cap on chunk rebuilds per frame while budgetedMeshing is effective. */
	public static final int MAX_CHUNK_UPDATES_PER_FRAME = 1;

	/** Far entities tick once every this many ticks while reducedFarTick is effective. */
	public static final int FAR_TICK_INTERVAL = 4;

	/** Squared distance (blocks) beyond which an entity counts as "far". */
	public static final double FAR_TICK_DISTANCE_SQ = 32.0D * 32.0D;

	/** Lowest internal render scale dynamicResolution may drop to. */
	public static final float DYNAMIC_RESOLUTION_MIN_SCALE = 0.5F;

	private BareMetal() {
	}

	/** Whether the Bare Metal master toggle is ON. */
	public static boolean isEnabled(GameSettings settings) {
		return settings != null && settings.bareMetal;
	}

	/** Flat lighting / no dynamic lightmap (master + sub-toggle). */
	public static boolean isFlatLightingEnabled(GameSettings settings) {
		return settings != null && settings.bareMetal && settings.bareMetalFlatLighting;
	}

	/** Aggressive frustum/occlusion/entity culling (master + sub-toggle). */
	public static boolean isAggressiveCullingEnabled(GameSettings settings) {
		return settings != null && settings.bareMetal && settings.bareMetalAggressiveCulling;
	}

	/** Reduced internal render resolution (master + sub-toggle). */
	public static boolean isDynamicResolutionEnabled(GameSettings settings) {
		return settings != null && settings.bareMetal && settings.bareMetalDynamicResolution;
	}

	/** Cheap sky/clouds/weather rendering (master + sub-toggle). */
	public static boolean isCheapSkyEnabled(GameSettings settings) {
		return settings != null && settings.bareMetal && settings.bareMetalCheapSky;
	}

	/** Reduced tick rate for far entities (master + sub-toggle). */
	public static boolean isReducedFarTickEnabled(GameSettings settings) {
		return settings != null && settings.bareMetal && settings.bareMetalReducedFarTick;
	}

	/** Per-frame chunk meshing budget (master + sub-toggle). */
	public static boolean isBudgetedMeshingEnabled(GameSettings settings) {
		return settings != null && settings.bareMetal && settings.bareMetalBudgetedMeshing;
	}

	/** Hard particle cap (master + sub-toggle). */
	public static boolean isParticleCapEnabled(GameSettings settings) {
		return settings != null && settings.bareMetal && settings.bareMetalParticleCap;
	}

	/**
	 * Effective particle limit: the preset limit, tightened to
	 * {@link #PARTICLE_CAP_MAX} while particleCap is effective. A preset
	 * limit of 0 (particles disabled) stays 0.
	 */
	public static int particleLimit(GameSettings settings, int presetLimit) {
		if (presetLimit > PARTICLE_CAP_MAX && isParticleCapEnabled(settings)) {
			return PARTICLE_CAP_MAX;
		}
		return presetLimit;
	}

	/**
	 * Effective per-frame chunk rebuild limit: the preset limit, tightened
	 * to {@link #MAX_CHUNK_UPDATES_PER_FRAME} while budgetedMeshing is
	 * effective.
	 */
	public static int chunkUpdateLimit(GameSettings settings, int presetLimit) {
		if (presetLimit > MAX_CHUNK_UPDATES_PER_FRAME && isBudgetedMeshingEnabled(settings)) {
			return MAX_CHUNK_UPDATES_PER_FRAME;
		}
		return presetLimit;
	}
}
