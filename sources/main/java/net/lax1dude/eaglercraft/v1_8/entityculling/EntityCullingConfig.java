package net.lax1dude.eaglercraft.v1_8.entityculling;

import java.io.PrintWriter;

/**
 * Native Entity Culling settings, persisted with the other client options.
 *
 * <p>The defaults mirror the useful safety policy of tr7zw/EntityCulling's 1.8
 * release, with one deliberate addition: a main-thread time budget. The browser
 * runtime has no worker threads, so unfinished queries fail open instead of
 * blocking the render thread for an unbounded amount of time.</p>
 *
 * <p>No upstream source or binaries are bundled here.</p>
 */
public final class EntityCullingConfig {
	public static final int MIN_TRACE_DISTANCE = 16;
	public static final int MAX_TRACE_DISTANCE = 256;
	public static final int MIN_HITBOX_LIMIT = 1;
	public static final int MAX_HITBOX_LIMIT = 64;
	public static final float MIN_TIME_BUDGET_MS = 0.25F;
	public static final float MAX_TIME_BUDGET_MS = 8.0F;

	public boolean enabled = true;
	public boolean renderNametagsThroughWalls = true;
	public boolean cullBlockEntities = true;
	/** When false, leaves follow Block.isOpaqueCube() and the graphics setting. */
	public boolean treatLeavesAsOpaque = false;
	/** Third-person camera placement is mod-specific in 1.8, so bypass it by default. */
	public boolean bypassThirdPerson = true;
	public boolean skipMarkerArmorStands = true;
	public int tracingDistance = 128;
	public int hitboxLimit = 50;
	public float timeBudgetMs = 1.5F;

	public void normalize() {
		tracingDistance = clampInt(tracingDistance, MIN_TRACE_DISTANCE, MAX_TRACE_DISTANCE);
		hitboxLimit = clampInt(hitboxLimit, MIN_HITBOX_LIMIT, MAX_HITBOX_LIMIT);
		if (Float.isNaN(timeBudgetMs) || Float.isInfinite(timeBudgetMs)) {
			timeBudgetMs = 1.5F;
		}
		timeBudgetMs = clampFloat(timeBudgetMs, MIN_TIME_BUDGET_MS, MAX_TIME_BUDGET_MS);
	}

	public void resetToDefaults() {
		enabled = true;
		renderNametagsThroughWalls = true;
		cullBlockEntities = true;
		treatLeavesAsOpaque = false;
		bypassThirdPerson = true;
		skipMarkerArmorStands = true;
		tracingDistance = 128;
		hitboxLimit = 50;
		timeBudgetMs = 1.5F;
	}

	/** @return true when the option key belongs to this config */
	public boolean readOption(String key, String value) {
		if ("ecEnabled".equals(key)) {
			enabled = Boolean.parseBoolean(value);
		} else if ("ecNametags".equals(key)) {
			renderNametagsThroughWalls = Boolean.parseBoolean(value);
		} else if ("ecBlockEntities".equals(key)) {
			cullBlockEntities = Boolean.parseBoolean(value);
		} else if ("ecLeavesOpaque".equals(key)) {
			treatLeavesAsOpaque = Boolean.parseBoolean(value);
		} else if ("ecThirdPerson".equals(key)) {
			bypassThirdPerson = Boolean.parseBoolean(value);
		} else if ("ecMarkerStands".equals(key)) {
			skipMarkerArmorStands = Boolean.parseBoolean(value);
		} else if ("ecTraceDistance".equals(key)) {
			tracingDistance = parseInt(value, tracingDistance);
		} else if ("ecHitboxLimit".equals(key)) {
			hitboxLimit = parseInt(value, hitboxLimit);
		} else if ("ecTimeBudget".equals(key)) {
			try {
				timeBudgetMs = Float.parseFloat(value);
			} catch (NumberFormatException ignored) {
				// Keep the previous value for malformed options.
			}
		} else {
			return false;
		}
		normalize();
		return true;
	}

	public void writeOptions(PrintWriter output) {
		output.println("ecEnabled:" + enabled);
		output.println("ecNametags:" + renderNametagsThroughWalls);
		output.println("ecBlockEntities:" + cullBlockEntities);
		output.println("ecLeavesOpaque:" + treatLeavesAsOpaque);
		output.println("ecThirdPerson:" + bypassThirdPerson);
		output.println("ecMarkerStands:" + skipMarkerArmorStands);
		output.println("ecTraceDistance:" + tracingDistance);
		output.println("ecHitboxLimit:" + hitboxLimit);
		output.println("ecTimeBudget:" + timeBudgetMs);
	}

	private static int parseInt(String value, int fallback) {
		try {
			return Integer.parseInt(value);
		} catch (NumberFormatException ignored) {
			return fallback;
		}
	}

	private static int clampInt(int value, int min, int max) {
		return value < min ? min : (value > max ? max : value);
	}

	private static float clampFloat(float value, float min, float max) {
		return value < min ? min : (value > max ? max : value);
	}
}
