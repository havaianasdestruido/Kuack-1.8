package perfbench;

import java.util.Arrays;

import net.lax1dude.eaglercraft.v1_8.entityculling.EntityCullingEngine;
import net.lax1dude.eaglercraft.v1_8.entityculling.OcclusionCulling;

/**
 * Algorithm-level before/after benchmark for native Entity Culling.
 *
 * <p>The "before" path dispatches every synthetic entity draw. The "after"
 * path runs the real production occlusion engine and dispatches only visible
 * entities. The draw body is a fixed CPU proxy, not OpenGL: these numbers do
 * not represent game FPS, GPU time or browser frame time.</p>
 */
public final class EntityCullingBench {
    private static volatile long sink;
    private static final long FRAME_BUDGET_NANOS = 1500000L;

    private static final class Grid implements OcclusionCulling.VoxelSource {
        private final boolean wall;
        private final boolean holes;

        Grid(boolean wall, boolean holes) {
            this.wall = wall;
            this.holes = holes;
        }

        @Override
        public int getVoxel(int x, int y, int z) {
            if (wall && x == 8) {
                if (holes && ((Math.floorMod(z, 4) == 0) || (Math.floorMod(y, 5) == 0))) {
                    return OcclusionCulling.TRANSPARENT;
                }
                return OcclusionCulling.OPAQUE;
            }
            return OcclusionCulling.TRANSPARENT;
        }
    }

    private static final class Entities {
        final double[] boxes;
        final int count;

        Entities(int count, boolean mixed) {
            this.count = count;
            this.boxes = new double[count * 6];
            for (int i = 0; i < count; ++i) {
                int lane = i % 16;
                int row = (i / 16) % 8;
                double x = 12.0D + (i % 5) * 0.2D;
                double y = 1.0D + row * 2.0D;
                double z = 1.0D + lane * 2.0D;
                if (mixed && lane % 4 == 0) {
                    z -= 0.8D;
                }
                int p = i * 6;
                boxes[p] = x;
                boxes[p + 1] = y;
                boxes[p + 2] = z;
                boxes[p + 3] = x + 0.6D;
                boxes[p + 4] = y + 1.8D;
                boxes[p + 5] = z + 0.6D;
            }
        }
    }

    public static void main(String[] args) {
        System.out.println("EntityCullingBench: synthetic CPU dispatch proxy, median of 11 trials x 20 frames");
        System.out.println("scene       entities draw   before ns/entity   after ns/entity   speedup   culled   deferred");
        runScene("hidden", 64, new Grid(true, false), false, 400);
        runScene("hidden", 256, new Grid(true, false), false, 400);
        runScene("hidden", 1024, new Grid(true, false), false, 400);
        runScene("mixed", 256, new Grid(true, true), true, 400);
        runScene("open", 256, new Grid(false, false), false, 400);
        System.out.println("-- same scenes with a heavier 20,000-operation draw proxy --");
        runScene("hidden", 64, new Grid(true, false), false, 20000);
        runScene("hidden", 256, new Grid(true, false), false, 20000);
        runScene("mixed", 256, new Grid(true, true), true, 20000);
        runScene("open", 256, new Grid(false, false), false, 20000);
    }

    private static void runScene(String name, int count, Grid grid, boolean mixed, int drawWork) {
        Entities entities = new Entities(count, mixed);
        long[] checksums = new long[2];
        for (int i = 0; i < 120; ++i) {
            checksums[0] += runFrame(null, grid, entities, false, drawWork);
            checksums[1] += runFrame(new EntityCullingEngine(), grid, entities, true, drawWork);
        }
        sink ^= checksums[0] ^ checksums[1];

        long[] before = new long[11];
        long[] after = new long[11];
        long culled = 0;
        long deferred = 0;
        for (int trial = 0; trial < before.length; ++trial) {
            if ((trial & 1) == 0) {
                before[trial] = measure(null, grid, entities, false, drawWork).nanos;
                Measurement measurement = measure(new EntityCullingEngine(), grid, entities, true, drawWork);
                after[trial] = measurement.nanos;
                culled = measurement.culled;
                deferred = measurement.deferred;
            } else {
                Measurement measurement = measure(new EntityCullingEngine(), grid, entities, true, drawWork);
                after[trial] = measurement.nanos;
                culled = measurement.culled;
                deferred = measurement.deferred;
                before[trial] = measure(null, grid, entities, false, drawWork).nanos;
            }
        }
        Arrays.sort(before);
        Arrays.sort(after);
        double beforePerEntity = (before[before.length / 2] / 20.0D) / count;
        double afterPerEntity = (after[after.length / 2] / 20.0D) / count;
        System.out.printf("%-11s %8d %5d %18.1f %17.1f %8.2fx %8d %10d%n", name, count, drawWork,
                beforePerEntity, afterPerEntity, beforePerEntity / afterPerEntity, culled, deferred);
    }

    private static Measurement measure(EntityCullingEngine engine, Grid grid, Entities entities, boolean cull, int drawWork) {
        long start = System.nanoTime();
        long checksum = 0;
        for (int frame = 0; frame < 20; ++frame) {
            checksum += runFrame(engine, grid, entities, cull, drawWork);
        }
        Measurement result = new Measurement();
        result.nanos = System.nanoTime() - start;
        sink ^= checksum;
        if (engine != null) {
            result.culled = engine.getOccluded();
            result.deferred = engine.getDeferred();
        }
        return result;
    }

    private static long runFrame(EntityCullingEngine engine, Grid grid, Entities entities, boolean cull, int drawWork) {
        if (cull) {
            engine.beginFrame(System.nanoTime(), FRAME_BUDGET_NANOS);
        }
        long checksum = 0;
        for (int i = 0; i < entities.count; ++i) {
            int p = i * 6;
            boolean visible = !cull || engine.isAABBVisible(
                    entities.boxes[p], entities.boxes[p + 1], entities.boxes[p + 2],
                    entities.boxes[p + 3], entities.boxes[p + 4], entities.boxes[p + 5],
                    0.5D, 0.5D, 0.5D, 128, 50, System.nanoTime(), grid);
            if (visible) {
                checksum += draw(i, drawWork);
            }
        }
        return checksum;
    }

    private static long draw(int entity, int work) {
        long value = 0x9E3779B97F4A7C15L ^ entity;
        for (int i = 0; i < work; ++i) {
            value = value * 6364136223846793005L + 1442695040888963407L;
            value ^= value >>> 29;
        }
        return value;
    }

    private static final class Measurement {
        long nanos;
        long culled;
        long deferred;
    }
}
