package tests.entityculling;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import net.lax1dude.eaglercraft.v1_8.entityculling.EntityCullingConfig;
import net.lax1dude.eaglercraft.v1_8.entityculling.EntityCullingEngine;
import net.lax1dude.eaglercraft.v1_8.entityculling.OcclusionCulling;

/** Deterministic correctness tests for the production occlusion core. */
public final class EntityCullingFixture {
	private static int checks;

	private static final class Grid implements OcclusionCulling.VoxelSource {
		final Set<Long> opaque = new HashSet<Long>();
		final Set<Long> unknown = new HashSet<Long>();
		boolean throwsOnQuery;

		Grid wallX(int x, int minY, int maxY, int minZ, int maxZ) {
			for (int y = minY; y <= maxY; ++y) {
				for (int z = minZ; z <= maxZ; ++z) {
					opaque.add(key(x, y, z));
				}
			}
			return this;
		}

		Grid remove(int x, int y, int z) {
			opaque.remove(key(x, y, z));
			return this;
		}

		Grid unknown(int x, int y, int z) {
			unknown.add(key(x, y, z));
			return this;
		}

		@Override
		public int getVoxel(int x, int y, int z) {
			if (throwsOnQuery) {
				throw new IllegalStateException("provider failure");
			}
			long key = key(x, y, z);
			if (unknown.contains(key)) {
				return OcclusionCulling.UNKNOWN;
			}
			return opaque.contains(key) ? OcclusionCulling.OPAQUE : OcclusionCulling.TRANSPARENT;
		}

		private static long key(int x, int y, int z) {
			return ((long) (x + 128) << 32) | ((long) (y + 128) << 16) | (z + 128);
		}
	}

	public static void main(String[] args) {
		testBasicVisibility();
		testFailOpenCases();
		testCacheLifecycle();
		testFrameBudget();
		testConfigPersistence();
		testRandomizedAgainstDenseReference();
		System.out.println("ENTITY_CULLING_OK checks=" + checks);
	}

	private static void testBasicVisibility() {
		OcclusionCulling culling = new OcclusionCulling();
		Grid open = new Grid();
		check(visible(culling, open, 5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5), "open line is visible");

		Grid wall = new Grid().wallX(3, -2, 8, -2, 8);
		check(!visible(culling, wall, 5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5), "full wall occludes");
		check(visible(culling, wall.remove(3, 0, 0), 5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5),
				"one-block gap is visible");

		Grid cameraWall = new Grid().wallX(0, -2, 8, -2, 8).wallX(3, -2, 8, -2, 8);
		check(!visible(culling, cameraWall, 5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5),
				"camera wall is escaped before the second wall occludes");
		check(visible(culling, new Grid().wallX(0, -2, 8, -2, 8), 5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5),
				"camera wall alone does not occlude");

		Grid negative = new Grid().wallX(-3, -2, 8, -2, 8);
		check(!visible(culling, negative, -1, 0, 0, 0, 1, 1, -5.5, 0.5, 0.5),
				"negative coordinates use floor division correctly");

		Grid diagonal = new Grid();
		for (int x = 0; x <= 20; ++x) {
			for (int y = 0; y <= 20; ++y) {
				for (int z = 0; z <= 20; ++z) {
					if (x + y + z == 12) {
						diagonal.opaque.add(Grid.key(x, y, z));
					}
				}
			}
		}
		check(!visible(culling, diagonal, 8, 4, 4, 9, 5, 5, 0.5, 0.5, 0.5),
				"diagonal opaque plane occludes");
	}

	private static void testFailOpenCases() {
		OcclusionCulling culling = new OcclusionCulling();
		Grid wall = new Grid().wallX(3, -2, 8, -2, 8);
		check(visible(culling, wall.unknown(2, 0, 0), 5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5),
				"unknown chunk fails open");
		check(visible(culling, wall, 10, 0, 0, 11, 1, 1, 0.5, 0.5, 0.5, 4, 50),
				"target beyond tracing distance fails open");
		check(visible(culling, wall, 5, 0, 0, 56, 1, 1, 0.5, 0.5, 0.5, 128, 50),
				"oversized hitbox fails open");
		check(visible(culling, wall, 6, 0, 0, 5, 1, 1, 0.5, 0.5, 0.5), "reversed bounds fail open");
		check(visible(culling, wall, Double.NaN, 0, 0, 5, 1, 1, 0.5, 0.5, 0.5),
				"NaN bounds fail open");
		check(visible(culling, wall, 5, 0, 0, 6, 1, 1, Double.POSITIVE_INFINITY, 0.5, 0.5),
				"infinite camera fails open");
		check(visible(culling, wall, 5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5, 128, 0),
				"invalid hitbox limit fails open");
		check(visible(culling, new Grid(), 0.5, 0.5, 0.5, 1, 1, 1, 0.5, 0.5, 0.5),
				"camera inside hitbox is visible");
		check(visible(culling, new Grid().wallX(5, -2, 8, -2, 8), 5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5),
				"target voxel itself is not an occluder");

		Grid throwing = new Grid();
		throwing.throwsOnQuery = true;
		check(visible(culling, throwing, 5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5),
				"provider exceptions fail open");

		Grid hugeSurface = new Grid().wallX(3, -2, 55, -2, 55);
		check(visible(culling, hugeSurface, 5, 0, 0, 55, 50, 50, 0.5, 0.5, 0.5),
				"target voxel/work cap fails open");
	}

	private static void testCacheLifecycle() {
		OcclusionCulling culling = new OcclusionCulling();
		Grid wall = new Grid().wallX(3, -2, 8, -2, 8);
		check(!visible(culling, wall, 5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5), "cache records occluded query");
		wall.remove(3, 0, 0);
		culling.reset();
		check(visible(culling, wall, 5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5),
				"new frame observes removed block");
	}

	private static void testFrameBudget() {
		EntityCullingEngine engine = new EntityCullingEngine();
		Grid open = new Grid();
		engine.beginFrame(0L, 1000L);
		check(engine.isAABBVisible(5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5, 128, 50, 0L, open),
				"query inside budget runs");
		check(engine.isAABBVisible(5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5, 128, 50, 1001L, open),
				"expired budget fails open");
		check(engine.getDeferred() == 1, "deferred query is counted");

		engine.beginFrame(10L, 1000000L);
		for (int i = 0; i < EntityCullingEngine.MAX_QUERIES_PER_FRAME; ++i) {
			engine.isAABBVisible(5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5, 128, 50, 10L, open);
		}
		check(engine.isAABBVisible(5, 0, 0, 6, 1, 1, 0.5, 0.5, 0.5, 128, 50, 10L, open),
				"hard query cap fails open");
		check(engine.getQueries() == EntityCullingEngine.MAX_QUERIES_PER_FRAME, "hard cap bounds work");
	}

	private static void testConfigPersistence() {
		EntityCullingConfig config = new EntityCullingConfig();
		check(config.enabled && config.renderNametagsThroughWalls && config.cullBlockEntities,
				"performance defaults are enabled");
		check(!config.treatLeavesAsOpaque && config.bypassThirdPerson && config.skipMarkerArmorStands,
				"safe policy defaults");
		check(config.readOption("ecTraceDistance", "999"), "trace key recognized");
		check(config.tracingDistance == EntityCullingConfig.MAX_TRACE_DISTANCE, "trace distance clamped");
		check(config.readOption("ecHitboxLimit", "-4"), "hitbox key recognized");
		check(config.hitboxLimit == EntityCullingConfig.MIN_HITBOX_LIMIT, "hitbox clamped");
		check(config.readOption("ecTimeBudget", "NaN"), "budget key recognized");
		check(config.timeBudgetMs == 1.5F, "NaN budget reset");
		check(!config.readOption("unrelated", "true"), "unrelated key ignored");
		config.enabled = false;
		config.treatLeavesAsOpaque = true;
		config.timeBudgetMs = 2.5F;
		StringWriter text = new StringWriter();
		config.writeOptions(new PrintWriter(text));
		EntityCullingConfig restored = new EntityCullingConfig();
		for (String line : text.toString().split("\\r?\\n")) {
			int colon = line.indexOf(':');
			if (colon > 0) {
				restored.readOption(line.substring(0, colon), line.substring(colon + 1));
			}
		}
		check(!restored.enabled && restored.treatLeavesAsOpaque && restored.timeBudgetMs == 2.5F,
				"options round-trip");
		restored.resetToDefaults();
		check(restored.enabled && !restored.treatLeavesAsOpaque && restored.tracingDistance == 128,
				"reset restores defaults");
	}

	private static void testRandomizedAgainstDenseReference() {
		Random random = new Random(0xEC811L);
		OcclusionCulling culling = new OcclusionCulling();
		int hidden = 0;
		for (int trial = 0; trial < 600; ++trial) {
			Grid grid = new Grid();
			for (int y = -2; y <= 8; ++y) {
				for (int z = -2; z <= 8; ++z) {
					if (random.nextDouble() > 0.10D) {
						grid.opaque.add(Grid.key(3, y, z));
					}
				}
			}
			double cameraY = random.nextInt(4) + 0.2D + random.nextDouble() * 0.6D;
			double cameraZ = random.nextInt(4) + 0.2D + random.nextDouble() * 0.6D;
			double minY = random.nextInt(3);
			double minZ = random.nextInt(3);
			double maxY = minY + 0.6D + random.nextDouble() * 1.2D;
			double maxZ = minZ + 0.6D + random.nextDouble() * 1.2D;
			boolean actual = visible(culling, grid, 6, minY, minZ, 7, maxY, maxZ, 0.5, cameraY, cameraZ);
			if (!actual) {
				++hidden;
				boolean reference = denseReferenceVisible(grid, 6, minY, minZ, 7, maxY, maxZ, 0.5, cameraY,
						cameraZ);
				check(!reference, "random trial " + trial + " falsely culled a visible hitbox");
			}
		}
		check(hidden > 100, "random suite exercises occluded cases");
	}

	private static boolean denseReferenceVisible(Grid grid, double minX, double minY, double minZ, double maxX,
			double maxY, double maxZ, double cameraX, double cameraY, double cameraZ) {
		for (int ix = 0; ix < 5; ++ix) {
			for (int iy = 0; iy < 5; ++iy) {
				for (int iz = 0; iz < 5; ++iz) {
					double tx = minX + (maxX - minX) * (ix + 0.5D) / 5.0D;
					double ty = minY + (maxY - minY) * (iy + 0.5D) / 5.0D;
					double tz = minZ + (maxZ - minZ) * (iz + 0.5D) / 5.0D;
					if (referenceRayVisible(grid, cameraX, cameraY, cameraZ, tx, ty, tz)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	private static boolean referenceRayVisible(Grid grid, double sx, double sy, double sz, double tx, double ty,
			double tz) {
		boolean escapingCameraWall = true;
		int targetX = (int) Math.floor(tx);
		int targetY = (int) Math.floor(ty);
		int targetZ = (int) Math.floor(tz);
		for (int step = 0; step <= 200; ++step) {
			double t = step / 200.0D;
			int x = (int) Math.floor(sx + (tx - sx) * t);
			int y = (int) Math.floor(sy + (ty - sy) * t);
			int z = (int) Math.floor(sz + (tz - sz) * t);
			if (x == targetX && y == targetY && z == targetZ) {
				return true;
			}
			int state = grid.getVoxel(x, y, z);
			if (state == OcclusionCulling.TRANSPARENT) {
				escapingCameraWall = false;
			} else if (state == OcclusionCulling.OPAQUE && !escapingCameraWall) {
				return false;
			}
		}
		return true;
	}

	private static boolean visible(OcclusionCulling culling, Grid grid, double minX, double minY, double minZ,
			double maxX, double maxY, double maxZ, double cameraX, double cameraY, double cameraZ) {
		return visible(culling, grid, minX, minY, minZ, maxX, maxY, maxZ, cameraX, cameraY, cameraZ, 128, 50);
	}

	private static boolean visible(OcclusionCulling culling, Grid grid, double minX, double minY, double minZ,
			double maxX, double maxY, double maxZ, double cameraX, double cameraY, double cameraZ, int reach,
			int hitboxLimit) {
		culling.reset();
		return culling.isAABBVisible(minX, minY, minZ, maxX, maxY, maxZ, cameraX, cameraY, cameraZ, reach,
				hitboxLimit, grid);
	}

	private static void check(boolean condition, String message) {
		++checks;
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
