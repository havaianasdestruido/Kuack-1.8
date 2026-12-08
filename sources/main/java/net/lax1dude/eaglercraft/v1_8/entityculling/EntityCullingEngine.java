package net.lax1dude.eaglercraft.v1_8.entityculling;

/**
 * Main-thread scheduling and diagnostics for occlusion queries.
 *
 * <p>The clock is supplied by the caller so deterministic tests can advance it
 * without sleeping. Production uses {@link System#nanoTime()}.</p>
 */
public final class EntityCullingEngine {
	/** Hard ceiling independent of clock resolution and wall-clock budget. */
	public static final int MAX_QUERIES_PER_FRAME = 256;

	private final OcclusionCulling occlusion = new OcclusionCulling();
	private long startNanos;
	private long deadlineNanos;
	private int queries;
	private int occluded;
	private int deferred;
	private boolean budgetExhausted;

	public void beginFrame(long nowNanos, long budgetNanos) {
		occlusion.reset();
		startNanos = nowNanos;
		deadlineNanos = nowNanos + Math.max(0L, budgetNanos);
		queries = 0;
		occluded = 0;
		deferred = 0;
		budgetExhausted = false;
	}

	/**
	 * @return true when visible, false when occluded; an exhausted budget
	 *         always returns true
	 */
	public boolean isAABBVisible(double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
			double cameraX, double cameraY, double cameraZ, int tracingDistance, int hitboxLimit, long nowNanos,
			OcclusionCulling.VoxelSource source) {
		if (isBudgetExhausted(nowNanos)) {
			++deferred;
			return true;
		}
		++queries;
		boolean visible = occlusion.isAABBVisible(minX, minY, minZ, maxX, maxY, maxZ, cameraX, cameraY, cameraZ,
				tracingDistance, hitboxLimit, source);
		if (!visible) {
			++occluded;
		}
		return visible;
	}

	public boolean isBudgetExhausted(long nowNanos) {
		if (!budgetExhausted && (queries >= MAX_QUERIES_PER_FRAME || nowNanos >= deadlineNanos)) {
			budgetExhausted = true;
		}
		return budgetExhausted;
	}

	public long getElapsedNanos(long nowNanos) {
		return Math.max(0L, nowNanos - startNanos);
	}

	public int getQueries() {
		return queries;
	}

	public int getOccluded() {
		return occluded;
	}

	public int getDeferred() {
		return deferred;
	}

	public boolean isBudgetExhausted() {
		return budgetExhausted;
	}

	public int getCacheHits() {
		return occlusion.getCacheHits();
	}

	public int getCacheMisses() {
		return occlusion.getCacheMisses();
	}
}
