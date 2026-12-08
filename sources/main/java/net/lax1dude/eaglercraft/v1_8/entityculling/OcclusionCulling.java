package net.lax1dude.eaglercraft.v1_8.entityculling;

import java.util.Arrays;

/**
 * Allocation-free AABB occlusion queries over a voxel grid.
 *
 * <p>This is a native, bounded adaptation of the grid-DDA approach used by
 * tr7zw/EntityCulling and LogisticsCraft/OcclusionCulling. It samples the
 * camera-facing voxel faces of an expanded hitbox, allows the initial ray to
 * escape a wall containing the camera, and treats every unknown or over-budget
 * query as visible.</p>
 *
 * <p>The cache is a fixed-size direct-mapped cache, not an unbounded bit set.
 * Call {@link #reset()} at the start of each render pass (and whenever the
 * voxel source changes). No threads or JVM-only APIs are used.</p>
 */
public final class OcclusionCulling {
	public static final int TRANSPARENT = 0;
	public static final int OPAQUE = 1;
	public static final int UNKNOWN = -1;

	private static final double AABB_EXPANSION = 0.5D;
	private static final double SAMPLE_INSET = 0.05D;
	private static final int CACHE_SIZE = 4096;
	private static final int CACHE_MASK = CACHE_SIZE - 1;
	private static final int MAX_TARGET_VOXELS = 512;
	private static final int MAX_CELL_VISITS = 32768;
	private static final int MAX_RAY_STEPS = 1024;
	private static final double MAX_COORDINATE = 30000000.0D;

	private static final int FACE_MIN_X = 1;
	private static final int FACE_MAX_X = 2;
	private static final int FACE_MIN_Y = 4;
	private static final int FACE_MAX_Y = 8;
	private static final int FACE_MIN_Z = 16;
	private static final int FACE_MAX_Z = 32;
	private static final int ALL_FACES = 63;

	private final int[] cacheX = new int[CACHE_SIZE];
	private final int[] cacheY = new int[CACHE_SIZE];
	private final int[] cacheZ = new int[CACHE_SIZE];
	private final int[] cacheGeneration = new int[CACHE_SIZE];
	private final byte[] cacheState = new byte[CACHE_SIZE];
	private int generation = 1;
	private int cellVisits;
	private int cacheHits;
	private int cacheMisses;

	/** Returns TRANSPARENT, OPAQUE, or UNKNOWN without loading chunks. */
	public interface VoxelSource {
		int getVoxel(int x, int y, int z);
	}

	/** Invalidate per-frame block results and reset diagnostics. */
	public void reset() {
		if (++generation == 0) {
			Arrays.fill(cacheGeneration, 0);
			generation = 1;
		}
		cacheHits = 0;
		cacheMisses = 0;
	}

	public int getCacheHits() {
		return cacheHits;
	}

	public int getCacheMisses() {
		return cacheMisses;
	}

	/**
	 * @return false only when every sampled path to the hitbox is occluded;
	 *         true means visible or conservatively failed open
	 */
	public boolean isAABBVisible(double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
			double cameraX, double cameraY, double cameraZ, int tracingDistance, int hitboxLimit, VoxelSource source) {
		if (source == null || !isFinite(minX) || !isFinite(minY) || !isFinite(minZ) || !isFinite(maxX)
				|| !isFinite(maxY) || !isFinite(maxZ) || !isFinite(cameraX) || !isFinite(cameraY)
				|| !isFinite(cameraZ)) {
			return true;
		}
		if (minX > maxX || minY > maxY || minZ > maxZ || maxX - minX > hitboxLimit || maxY - minY > hitboxLimit
				|| maxZ - minZ > hitboxLimit) {
			return true;
		}
		if (Math.abs(minX) > MAX_COORDINATE || Math.abs(minY) > MAX_COORDINATE || Math.abs(minZ) > MAX_COORDINATE
				|| Math.abs(maxX) > MAX_COORDINATE || Math.abs(maxY) > MAX_COORDINATE
				|| Math.abs(maxZ) > MAX_COORDINATE || Math.abs(cameraX) > MAX_COORDINATE
				|| Math.abs(cameraY) > MAX_COORDINATE || Math.abs(cameraZ) > MAX_COORDINATE) {
			return true;
		}
		int reach = Math.max(1, tracingDistance);

		// The half-block margin matches the reference implementation and keeps
		// entities rubbing against a wall from popping at the silhouette.
		double expandedMinX = minX - AABB_EXPANSION;
		double expandedMinY = minY - AABB_EXPANSION;
		double expandedMinZ = minZ - AABB_EXPANSION;
		double expandedMaxX = maxX + AABB_EXPANSION;
		double expandedMaxY = maxY + AABB_EXPANSION;
		double expandedMaxZ = maxZ + AABB_EXPANSION;
		if (cameraX >= expandedMinX && cameraX <= expandedMaxX && cameraY >= expandedMinY
				&& cameraY <= expandedMaxY && cameraZ >= expandedMinZ && cameraZ <= expandedMaxZ) {
			return true;
		}

		double nearestX = clamp(cameraX, minX, maxX);
		double nearestY = clamp(cameraY, minY, maxY);
		double nearestZ = clamp(cameraZ, minZ, maxZ);
		double distanceX = cameraX - nearestX;
		double distanceY = cameraY - nearestY;
		double distanceZ = cameraZ - nearestZ;
		if (distanceX * distanceX + distanceY * distanceY + distanceZ * distanceZ > (double) reach * reach) {
			return true;
		}

		int targetMinX = (int) Math.floor(expandedMinX);
		int targetMinY = (int) Math.floor(expandedMinY);
		int targetMinZ = (int) Math.floor(expandedMinZ);
		int targetMaxX = (int) Math.floor(expandedMaxX);
		int targetMaxY = (int) Math.floor(expandedMaxY);
		int targetMaxZ = (int) Math.floor(expandedMaxZ);
		int cameraCellX = (int) Math.floor(cameraX);
		int cameraCellY = (int) Math.floor(cameraY);
		int cameraCellZ = (int) Math.floor(cameraZ);

		cellVisits = 0;
		try {
			// Most visible entities are settled by one ray. Hidden entities go
			// on to the more conservative camera-facing surface traversal.
			if (traceRay(cameraX, cameraY, cameraZ, (minX + maxX) * 0.5D, (minY + maxY) * 0.5D,
					(minZ + maxZ) * 0.5D, reach, source) != 0) {
				return true;
			}

			int faces = visibleFaces(targetMinX, targetMaxX, targetMinY, targetMaxY, targetMinZ, targetMaxZ,
					cameraCellX, cameraCellY, cameraCellZ);
			if (faces == 0) {
				faces = ALL_FACES;
			}

			int targetVoxels = 0;
			for (int x = targetMinX; x <= targetMaxX; ++x) {
				for (int y = targetMinY; y <= targetMaxY; ++y) {
					for (int z = targetMinZ; z <= targetMaxZ; ++z) {
						int voxelFaces = facesForVoxel(x, y, z, targetMinX, targetMaxX, targetMinY, targetMaxY,
								targetMinZ, targetMaxZ, faces);
						if (voxelFaces == 0) {
							continue;
						}
						if (++targetVoxels > MAX_TARGET_VOXELS) {
							return true;
						}
						if (isVoxelVisible(cameraX, cameraY, cameraZ, x, y, z, voxelFaces, reach, source)) {
							return true;
						}
					}
				}
			}
			return false;
		} catch (RuntimeException ex) {
			// A malformed world or provider must never make the client disappear
			// entities as a side effect of an optimization.
			return true;
		}
	}

	private static int visibleFaces(int minX, int maxX, int minY, int maxY, int minZ, int maxZ, int cameraX,
			int cameraY, int cameraZ) {
		int faces = 0;
		if (cameraX < minX) {
			faces |= FACE_MIN_X;
		} else if (cameraX > maxX) {
			faces |= FACE_MAX_X;
		}
		if (cameraY < minY) {
			faces |= FACE_MIN_Y;
		} else if (cameraY > maxY) {
			faces |= FACE_MAX_Y;
		}
		if (cameraZ < minZ) {
			faces |= FACE_MIN_Z;
		} else if (cameraZ > maxZ) {
			faces |= FACE_MAX_Z;
		}
		return faces;
	}

	private static int facesForVoxel(int x, int y, int z, int minX, int maxX, int minY, int maxY, int minZ,
			int maxZ, int visibleFaces) {
		int faces = 0;
		if (x == minX) {
			faces |= visibleFaces & FACE_MIN_X;
		}
		if (x == maxX) {
			faces |= visibleFaces & FACE_MAX_X;
		}
		if (y == minY) {
			faces |= visibleFaces & FACE_MIN_Y;
		}
		if (y == maxY) {
			faces |= visibleFaces & FACE_MAX_Y;
		}
		if (z == minZ) {
			faces |= visibleFaces & FACE_MIN_Z;
		}
		if (z == maxZ) {
			faces |= visibleFaces & FACE_MAX_Z;
		}
		return faces;
	}

	private boolean isVoxelVisible(double cameraX, double cameraY, double cameraZ, int x, int y, int z, int faces,
			int reach, VoxelSource source) {
		double low = SAMPLE_INSET;
		double high = 1.0D - SAMPLE_INSET;
		double mid = 0.5D;
		if ((faces & FACE_MIN_X) != 0) {
			if (sample(cameraX, cameraY, cameraZ, x + low, y + mid, z + mid, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + low, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + low, z + high, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + high, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + high, z + high, reach, source)) {
				return true;
			}
		}
		if ((faces & FACE_MAX_X) != 0) {
			if (sample(cameraX, cameraY, cameraZ, x + high, y + mid, z + mid, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + low, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + low, z + high, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + high, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + high, z + high, reach, source)) {
				return true;
			}
		}
		if ((faces & FACE_MIN_Y) != 0) {
			if (sample(cameraX, cameraY, cameraZ, x + mid, y + low, z + mid, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + low, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + low, z + high, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + low, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + low, z + high, reach, source)) {
				return true;
			}
		}
		if ((faces & FACE_MAX_Y) != 0) {
			if (sample(cameraX, cameraY, cameraZ, x + mid, y + high, z + mid, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + high, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + high, z + high, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + high, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + high, z + high, reach, source)) {
				return true;
			}
		}
		if ((faces & FACE_MIN_Z) != 0) {
			if (sample(cameraX, cameraY, cameraZ, x + mid, y + mid, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + low, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + high, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + low, z + low, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + high, z + low, reach, source)) {
				return true;
			}
		}
		if ((faces & FACE_MAX_Z) != 0) {
			if (sample(cameraX, cameraY, cameraZ, x + mid, y + mid, z + high, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + low, z + high, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + low, y + high, z + high, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + low, z + high, reach, source)
					|| sample(cameraX, cameraY, cameraZ, x + high, y + high, z + high, reach, source)) {
				return true;
			}
		}
		return false;
	}

	/** Unknown/limit results are visible, so only a definite block returns false. */
	private boolean sample(double cameraX, double cameraY, double cameraZ, double targetX, double targetY,
			double targetZ, int reach, VoxelSource source) {
		return traceRay(cameraX, cameraY, cameraZ, targetX, targetY, targetZ, reach, source) != 0;
	}

	private int traceRay(double startX, double startY, double startZ, double targetX, double targetY,
			double targetZ, int reach, VoxelSource source) {
		int x = (int) Math.floor(startX);
		int y = (int) Math.floor(startY);
		int z = (int) Math.floor(startZ);
		int targetCellX = (int) Math.floor(targetX);
		int targetCellY = (int) Math.floor(targetY);
		int targetCellZ = (int) Math.floor(targetZ);
		if (x == targetCellX && y == targetCellY && z == targetCellZ) {
			return 1;
		}

		double deltaX = targetX - startX;
		double deltaY = targetY - startY;
		double deltaZ = targetZ - startZ;
		double maxAxis = Math.max(Math.abs(deltaX), Math.max(Math.abs(deltaY), Math.abs(deltaZ)));
		if (maxAxis > reach + 2.0D) {
			return -1;
		}
		int stepX = deltaX > 0.0D ? 1 : (deltaX < 0.0D ? -1 : 0);
		int stepY = deltaY > 0.0D ? 1 : (deltaY < 0.0D ? -1 : 0);
		int stepZ = deltaZ > 0.0D ? 1 : (deltaZ < 0.0D ? -1 : 0);
		double stepDistanceX = stepX == 0 ? Double.POSITIVE_INFINITY : 1.0D / Math.abs(deltaX);
		double stepDistanceY = stepY == 0 ? Double.POSITIVE_INFINITY : 1.0D / Math.abs(deltaY);
		double stepDistanceZ = stepZ == 0 ? Double.POSITIVE_INFINITY : 1.0D / Math.abs(deltaZ);
		double nextX = stepX > 0 ? (x + 1.0D - startX) / deltaX
				: (stepX < 0 ? (startX - x) / -deltaX : Double.POSITIVE_INFINITY);
		double nextY = stepY > 0 ? (y + 1.0D - startY) / deltaY
				: (stepY < 0 ? (startY - y) / -deltaY : Double.POSITIVE_INFINITY);
		double nextZ = stepZ > 0 ? (z + 1.0D - startZ) / deltaZ
				: (stepZ < 0 ? (startZ - z) / -deltaZ : Double.POSITIVE_INFINITY);
		int maxSteps = Math.min(MAX_RAY_STEPS, (int) Math.ceil(maxAxis * 3.0D) + 16);
		boolean escapingCameraWall = true;

		for (int step = 0; step < maxSteps; ++step) {
			if (x == targetCellX && y == targetCellY && z == targetCellZ) {
				return 1;
			}
			if (++cellVisits > MAX_CELL_VISITS) {
				return -1;
			}
			int state = getCachedVoxel(x, y, z, source);
			if (state == UNKNOWN) {
				return -1;
			}
			if (state == TRANSPARENT) {
				escapingCameraWall = false;
			} else if (!escapingCameraWall) {
				return 0;
			}

			// At a grid-corner tie, visit the two orthogonal neighbours in
			// succession rather than jumping diagonally across a one-voxel wall.
			if (nextX <= nextY && nextX <= nextZ) {
				x += stepX;
				nextX += stepDistanceX;
			} else if (nextY <= nextZ) {
				y += stepY;
				nextY += stepDistanceY;
			} else {
				z += stepZ;
				nextZ += stepDistanceZ;
			}
		}
		return -1;
	}

	private int getCachedVoxel(int x, int y, int z, VoxelSource source) {
		int index = (x * 0x9E3779B1 ^ y * 0x85EBCA77 ^ z * 0xC2B2AE3D) & CACHE_MASK;
		if (cacheGeneration[index] == generation && cacheX[index] == x && cacheY[index] == y
				&& cacheZ[index] == z) {
			++cacheHits;
			return cacheState[index];
		}
		++cacheMisses;
		int state = source.getVoxel(x, y, z);
		if (state != TRANSPARENT && state != OPAQUE) {
			state = UNKNOWN;
		}
		cacheGeneration[index] = generation;
		cacheX[index] = x;
		cacheY[index] = y;
		cacheZ[index] = z;
		cacheState[index] = (byte) state;
		return state;
	}

	private static double clamp(double value, double min, double max) {
		return value < min ? min : (value > max ? max : value);
	}

	private static boolean isFinite(double value) {
		return !Double.isNaN(value) && !Double.isInfinite(value);
	}
}
