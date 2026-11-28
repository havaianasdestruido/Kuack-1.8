package perfbench;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.LongHashMap;
import net.minecraft.world.ChunkCoordIntPair;

/**
 * Benchmarks ChunkProviderClient.chunkListing:
 *  (1) Bulk unload (teleport / dimension change / respawn): ArrayList O(C^2) vs LinkedHashSet O(C)
 *  (2) Steady-state border crossing (unload 2R+1 + load 2R+1 + 4 absent unloads):
 *      ArrayList O(R * C) vs LinkedHashSet O(R)
 *  (3) Steady-state unloadQueuedChunks() iteration over C chunks
 */
public class ClientChunkUnloadBench {
    static volatile long blackhole;

    static final class StubChunk {
        final int x, z;
        int tickCounter;

        StubChunk(int x, int z) {
            this.x = x;
            this.z = z;
        }
    }

    public static void main(String[] args) {
        int[] radii = { 5, 10, 16, 32 }; // C = 121, 441, 1089, 4225

        // Warmup
        StubChunk[] warm = buildGrid(10);
        for (int w = 0; w < 200; ++w) {
            blackhole += bulkUnloadList(warm);
            blackhole += bulkUnloadSet(warm);
        }

        BenchUtil.header("ChunkProviderClient bulk unload (dimension change / teleport: unload all C chunks)");
        System.out.printf("  %6s %7s %16s %16s %10s%n", "R", "chunks", "ArrayList us", "LinkedHashSet us", "speedup");
        for (int r : radii) {
            StubChunk[] grid = buildGrid(r);
            int c = grid.length;
            int reps = Math.max(10, 4000 / Math.max(1, c / 100));
            long[] before = new long[11], after = new long[11];
            for (int w = 0; w < 3; ++w) {
                for (int i = 0; i < Math.max(1, reps / 4); ++i) {
                    blackhole += bulkUnloadList(grid);
                    blackhole += bulkUnloadSet(grid);
                }
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int i = 0; i < reps; ++i) blackhole += bulkUnloadList(grid);
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int i = 0; i < reps; ++i) blackhole += bulkUnloadSet(grid);
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  %6d %7d %16.2f %16.2f %9.2fx%n", r, c, mb, ma, mb / ma);
        }

        BenchUtil.header("ChunkProviderClient steady-state border crossing (unload 2R+1 + load 2R+1 + 4 misses)");
        System.out.printf("  %6s %7s %16s %16s %10s%n", "R", "chunks", "ArrayList us", "LinkedHashSet us", "speedup");
        for (int r : radii) {
            StubChunk[] grid = buildGrid(r);
            int c = grid.length;
            int strip = 2 * r + 1;
            StubChunk[] targets = new StubChunk[strip];
            int step = Math.max(1, c / strip);
            for (int i = 0; i < strip; ++i) targets[i] = grid[(i * step) % c];
            StubChunk blank = new StubChunk(0, 0);

            List<StubChunk> list = new ArrayList<StubChunk>(c);
            Set<StubChunk> set = new LinkedHashSet<StubChunk>(c * 2);
            for (int i = 0; i < c; ++i) {
                list.add(grid[i]);
                set.add(grid[i]);
            }

            int reps = Math.max(50, 20000 / Math.max(1, c / 100));
            for (int w = 0; w < 200; ++w) {
                blackhole += steadyStripList(list, targets, blank);
                blackhole += steadyStripSet(set, targets, blank);
            }
            long[] before = new long[11], after = new long[11];
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int i = 0; i < reps; ++i) blackhole += steadyStripList(list, targets, blank);
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int i = 0; i < reps; ++i) blackhole += steadyStripSet(set, targets, blank);
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  %6d %7d %16.2f %16.2f %9.2fx%n", r, c, mb, ma, mb / ma);
        }

        BenchUtil.header("ChunkProviderClient.unloadQueuedChunks() iteration over C chunks (20 Hz check)");
        System.out.printf("  %6s %7s %16s %16s %10s%n", "R", "chunks", "ArrayList us", "LinkedHashSet us", "ratio");
        for (int r : radii) {
            StubChunk[] grid = buildGrid(r);
            int c = grid.length;
            List<StubChunk> list = new ArrayList<StubChunk>(c);
            Set<StubChunk> set = new LinkedHashSet<StubChunk>(c * 2);
            for (int i = 0; i < c; ++i) {
                list.add(grid[i]);
                set.add(grid[i]);
            }
            int reps = Math.max(500, 100000 / Math.max(1, c / 100));
            for (int w = 0; w < 500; ++w) {
                blackhole += iterList(list);
                blackhole += iterSet(set);
            }
            long[] before = new long[11], after = new long[11];
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int i = 0; i < reps; ++i) blackhole += iterList(list);
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int i = 0; i < reps; ++i) blackhole += iterSet(set);
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  %6d %7d %16.3f %16.3f %9.2fx%n", r, c, mb, ma, mb / ma);
        }

        System.out.println("  blackhole " + blackhole);
    }

    static StubChunk[] buildGrid(int r) {
        int side = 2 * r + 1;
        StubChunk[] out = new StubChunk[side * side];
        int k = 0;
        for (int x = -r; x <= r; ++x) {
            for (int z = -r; z <= r; ++z) {
                out[k++] = new StubChunk(x, z);
            }
        }
        return out;
    }

    static long bulkUnloadList(StubChunk[] grid) {
        List<StubChunk> list = new ArrayList<StubChunk>(grid.length);
        for (int i = 0; i < grid.length; ++i) {
            list.add(grid[i]);
        }
        for (int i = 0; i < grid.length; ++i) {
            list.remove(grid[(i * 37) % grid.length]);
        }
        return list.size();
    }

    static long bulkUnloadSet(StubChunk[] grid) {
        Set<StubChunk> set = new LinkedHashSet<StubChunk>(grid.length * 2);
        for (int i = 0; i < grid.length; ++i) {
            set.add(grid[i]);
        }
        for (int i = 0; i < grid.length; ++i) {
            set.remove(grid[(i * 37) % grid.length]);
        }
        return set.size();
    }

    static long steadyStripList(List<StubChunk> list, StubChunk[] targets, StubChunk blank) {
        for (int i = 0; i < targets.length; ++i) list.remove(targets[i]);
        for (int i = 0; i < 4; ++i) list.remove(blank);
        for (int i = 0; i < targets.length; ++i) list.add(targets[i]);
        return list.size();
    }

    static long steadyStripSet(Set<StubChunk> set, StubChunk[] targets, StubChunk blank) {
        for (int i = 0; i < targets.length; ++i) set.remove(targets[i]);
        for (int i = 0; i < 4; ++i) {
            StubChunk ch = blank;
            if (ch != blank) set.remove(ch);
        }
        for (int i = 0; i < targets.length; ++i) set.add(targets[i]);
        return set.size();
    }

    static long iterList(List<StubChunk> list) {
        long s = 0;
        for (int j = 0, k = list.size(); j < k; ++j) {
            s += list.get(j).x;
        }
        return s;
    }

    static long iterSet(Set<StubChunk> set) {
        long s = 0;
        for (StubChunk ch : set) {
            s += ch.x;
        }
        return s;
    }
}
