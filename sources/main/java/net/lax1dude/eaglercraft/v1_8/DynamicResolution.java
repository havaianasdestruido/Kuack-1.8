package net.lax1dude.eaglercraft.v1_8;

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
 * Adaptive internal render scale for the Bare Metal "dynamic resolution"
 * sub-toggle (see {@link BareMetal#isDynamicResolutionEnabled}). Pure
 * decision logic only: no GL, no settings, no allocation after construction,
 * TeaVM-safe. The GL coupling lives in
 * {@code net.lax1dude.eaglercraft.v1_8.opengl.DynamicResolutionFramebuffer}
 * and the call sites in {@code EntityRenderer.renderWorld}.
 *
 * <p>
 * The world is rendered into an offscreen framebuffer at one of five
 * discrete scales and upscaled to the native canvas; HUD/GUI, mouse
 * coordinates and picking never see the reduced size. Step 0 is exactly
 * 1.0 and the caller bypasses the framebuffer entirely at that step, so
 * both "toggle OFF" and "toggle ON but fast enough" run the original
 * direct-to-canvas path unchanged.
 *
 * <p>
 * Anti-oscillation is layered, because a scale that flips every second is
 * worse than a slightly-too-low stable scale:
 * <ul>
 * <li>frametime is smoothed with an EMA and clamped, so one hitch (tab
 * switch, chunk burst) cannot tank the scale; the EMA re-seeds after
 * every step change, so its lag cannot overshoot into an extra step
 * before it reflects the new scale's frametime;</li>
 * <li>downscale and upscale thresholds form a dead band
 * ({@link #UPSCALE_BELOW_MS}..{@link #DOWNSCALE_ABOVE_MS}) around the
 * 16.7 ms / 60 fps budget;</li>
 * <li>a change needs the EMA past the threshold for several consecutive
 * frames <em>and</em> a cooldown since the previous change;</li>
 * <li>upscaling is a slow probe (one step per
 * {@link #INITIAL_PROBE_INTERVAL_FRAMES} frames); if a probe is followed
 * by a downscale soon after, the probe interval doubles (up to
 * {@link #MAX_PROBE_INTERVAL_FRAMES}), so a borderline scene converges
 * instead of ping-ponging.</li>
 * </ul>
 *
 * <p>
 * The input signal is the frame interval measured by the caller. On a
 * vsync-locked display that interval is quantised to the refresh period:
 * a scene that only just misses 60 fps reads ~33 ms and steps down, and
 * once it holds 60 fps again it reads ~16.7 ms, inside the dead band, so
 * it stays at the reduced scale until the scene gets genuinely cheap
 * (EMA below {@link #UPSCALE_BELOW_MS}, e.g. a higher-refresh display or
 * vsync off). That is deliberate: probing back up into a vsync cliff
 * would reintroduce the oscillation this class exists to prevent.
 */
public final class DynamicResolution {

	/** Discrete internal scales, index 0 = native. Lowest = BareMetal floor. */
	public static final float[] STEP_SCALES = { 1.0F, 0.875F, 0.75F, 0.625F, 0.5F };

	public static final int MAX_STEP = STEP_SCALES.length - 1;

	/** EMA smoothing factor per frame (~12-frame time constant). */
	public static final float EMA_ALPHA = 0.08F;

	/** Frametimes are clamped to this before smoothing (hitch guard). */
	public static final float MAX_FRAME_TIME_MS = 50.0F;

	/** Downscale when the EMA stays above this (60 fps budget is 16.7 ms). */
	public static final float DOWNSCALE_ABOVE_MS = 18.0F;

	/** Upscale probe only when the EMA stays below this (dead band). */
	public static final float UPSCALE_BELOW_MS = 14.0F;

	/** Frames after (re)start during which the scale never changes. */
	public static final int WARMUP_FRAMES = 30;

	/** Consecutive over-threshold frames required to step down. */
	public static final int DOWNSCALE_SUSTAIN_FRAMES = 12;

	/** Consecutive under-threshold frames required to probe up. */
	public static final int UPSCALE_SUSTAIN_FRAMES = 60;

	/** Minimum frames between a change and the next downscale. */
	public static final int DOWNSCALE_COOLDOWN_FRAMES = 20;

	/** Minimum frames between a change and the next upscale probe. */
	public static final int INITIAL_PROBE_INTERVAL_FRAMES = 120;

	/** Cap for the doubling probe interval after failed probes. */
	public static final int MAX_PROBE_INTERVAL_FRAMES = 1440;

	/** A downscale this soon after an upscale counts as a failed probe. */
	public static final int FAILED_PROBE_WINDOW_FRAMES = 240;

	private int step;
	private float emaMs;
	private boolean emaInitialized;
	private int framesSeen;
	private int framesSinceChange;
	private int overFrames;
	private int underFrames;
	private int framesSinceUpscale;
	private int probeIntervalFrames;
	private int changeCount;

	public DynamicResolution() {
		this.reset();
	}

	/** Back to native scale with all counters cleared (toggle turned OFF). */
	public void reset() {
		this.step = 0;
		this.emaMs = 0.0F;
		this.emaInitialized = false;
		this.framesSeen = 0;
		this.framesSinceChange = 0;
		this.overFrames = 0;
		this.underFrames = 0;
		this.framesSinceUpscale = -1;
		this.probeIntervalFrames = INITIAL_PROBE_INTERVAL_FRAMES;
		this.changeCount = 0;
	}

	/**
	 * Window resized / fullscreen toggled: keep the current step (the
	 * framebuffer reallocates lazily on size mismatch) but restart the
	 * cooldown and sustain counters so the resize hitch cannot trigger an
	 * immediate extra step change and reallocation.
	 */
	public void onResize() {
		this.framesSinceChange = 0;
		this.overFrames = 0;
		this.underFrames = 0;
	}

	/**
	 * Feed one rendered frame's interval and get the step to render the
	 * next frame at. Allocation-free; safe to call every frame.
	 */
	public int update(float frameTimeMs) {
		if (!(frameTimeMs > 0.0F)) {
			return this.step; // zero, negative or NaN: no signal
		}
		float clamped = frameTimeMs > MAX_FRAME_TIME_MS ? MAX_FRAME_TIME_MS : frameTimeMs;
		if (clamped < 1.0F) {
			clamped = 1.0F;
		}
		if (!this.emaInitialized) {
			this.emaMs = clamped;
			this.emaInitialized = true;
		} else {
			this.emaMs += EMA_ALPHA * (clamped - this.emaMs);
		}
		++this.framesSeen;
		++this.framesSinceChange;
		if (this.framesSinceUpscale >= 0) {
			++this.framesSinceUpscale;
		}
		if (this.emaMs > DOWNSCALE_ABOVE_MS) {
			++this.overFrames;
			this.underFrames = 0;
		} else if (this.emaMs < UPSCALE_BELOW_MS) {
			++this.underFrames;
			this.overFrames = 0;
		} else {
			this.overFrames = 0;
			this.underFrames = 0;
		}
		if (this.framesSeen <= WARMUP_FRAMES) {
			return this.step;
		}
		if (this.step < MAX_STEP && this.overFrames >= DOWNSCALE_SUSTAIN_FRAMES
				&& this.framesSinceChange >= DOWNSCALE_COOLDOWN_FRAMES) {
			if (this.framesSinceUpscale >= 0
					&& this.framesSinceUpscale < FAILED_PROBE_WINDOW_FRAMES) {
				int doubled = this.probeIntervalFrames * 2;
				this.probeIntervalFrames = doubled > MAX_PROBE_INTERVAL_FRAMES
						? MAX_PROBE_INTERVAL_FRAMES : doubled;
			} else if (this.framesSinceUpscale >= FAILED_PROBE_WINDOW_FRAMES) {
				// The last probe held for a long time before this
				// downscale: it was not a failed probe, reset the backoff.
				// (framesSinceUpscale == -1 keeps the current backoff, so a
				// second downscale in the same heavy episode cannot undo it.)
				this.probeIntervalFrames = INITIAL_PROBE_INTERVAL_FRAMES;
			}
			++this.step;
			this.framesSinceChange = 0;
			this.overFrames = 0;
			this.emaInitialized = false;
			this.framesSinceUpscale = -1;
			++this.changeCount;
			return this.step;
		}
		if (this.step > 0 && this.underFrames >= UPSCALE_SUSTAIN_FRAMES
				&& this.framesSinceChange >= this.probeIntervalFrames) {
			--this.step;
			this.framesSinceChange = 0;
			this.underFrames = 0;
			this.emaInitialized = false;
			this.framesSinceUpscale = 0;
			++this.changeCount;
		}
		return this.step;
	}

	public int getStep() {
		return this.step;
	}

	public float getScale() {
		return STEP_SCALES[this.step];
	}

	/** True when the world must go through the offscreen framebuffer. */
	public boolean isReduced() {
		return this.step > 0;
	}

	public float getEmaMs() {
		return this.emaMs;
	}

	public int getChangeCount() {
		return this.changeCount;
	}

	public int getProbeIntervalFrames() {
		return this.probeIntervalFrames;
	}

	public static float scaleForStep(int step) {
		if (step < 0) {
			return STEP_SCALES[0];
		}
		if (step > MAX_STEP) {
			return STEP_SCALES[MAX_STEP];
		}
		return STEP_SCALES[step];
	}

	/**
	 * Internal framebuffer dimension for one axis: rounded scaled size,
	 * never below 1. At step 0 this is the display size unchanged.
	 */
	public static int scaledDimension(int displayDimension, int step) {
		if (displayDimension <= 1 || step <= 0) {
			return Math.max(1, displayDimension);
		}
		int scaled = Math.round(displayDimension * scaleForStep(step));
		return scaled < 1 ? 1 : scaled;
	}
}
