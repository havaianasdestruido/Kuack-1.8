package perfbench;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.LongHashMap;

/**
 * Benchmarks BiomeCache.cleanupCache():
 *  Vanilla forward ArrayList.remove(k--) O(N * E) vs single-pass two-pointer compaction O(N)
 *  across cache sizes N = 256, 512, 1024, 2048, 4096 (50% expired after travel) plus 0% expired.
 */
public class BiomeCacheCleanupBench {
    static volatile long blackhole;

    static final class StubBlock {
        final int x, z;
        final long lastAccessTime;

        StubBlock(int x, int z, long lastAccessTime) {
            this.x = x;
            this.z = z;
            this.lastAccessTime = lastAccessTime;
        }
    }

    public static void main(String[] args) {
        int[] sizes = { 256, 512, 1024, 2048, 4096 };
        long now = 100000L;

        // Warmup
        StubBlock[] warm = buildBlocks(512, now, true);
        for (int w = 0; w < 200; ++w) {
            blackhole += runVanilla(warm, now);
            blackhole += runCompacted(warm, now);
        }

        BenchUtil.header("BiomeCache.cleanupCache() (E = N/2 expired blocks)");
        System.out.printf("  %6s %6s %16s %16s %10s%n", "N", "E", "vanilla us", "compacted us", "speedup");
        for (int n : sizes) {
            StubBlock[] blocks = buildBlocks(n, now, true);
            int reps = Math.max(20, 4000 / Math.max(1, n / 256));
            long[] before = new long[11], after = new long[11];
            for (int t = 0; t < 11; ++t) {
                long accNs = 0;
                for (int r = 0; r < reps; ++r) {
                    List<StubBlock> list = new ArrayList<StubBlock>(n);
                    LongHashMap<StubBlock> map = new LongHashMap<StubBlock>();
                    for (int i = 0; i < n; ++i) {
                        StubBlock b = blocks[i];
                        list.add(b);
                        map.add((long) b.x & 4294967295L | ((long) b.z & 4294967295L) << 32, b);
                    }
                    long t0 = System.nanoTime();
                    blackhole += cleanupVanilla(list, map, now);
                    accNs += System.nanoTime() - t0;
                }
                before[t] = accNs;
            }
            for (int t = 0; t < 11; ++t) {
                long accNs = 0;
                for (int r = 0; r < reps; ++r) {
                    List<StubBlock> list = new ArrayList<StubBlock>(n);
                    LongHashMap<StubBlock> map = new LongHashMap<StubBlock>();
                    for (int i = 0; i < n; ++i) {
                        StubBlock b = blocks[i];
                        list.add(b);
                        map.add((long) b.x & 4294967295L | ((long) b.z & 4294967295L) << 32, b);
                    }
                    long t0 = System.nanoTime();
                    blackhole += cleanupCompacted(list, map, now);
                    accNs += System.nanoTime() - t0;
                }
                after[t] = accNs;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  %6d %6d %16.2f %16.2f %9.2fx%n", n, n / 2, mb, ma, mb / ma);
        }

        // Steady-state E = 0 check
        BenchUtil.header("BiomeCache.cleanupCache() steady-state (N=2048, E=0 expired)");
        {
            int n = 2048, reps = 2000;
            StubBlock[] blocks = buildBlocks(n, now, false);
            List<StubBlock> list = new ArrayList<StubBlock>(n);
            LongHashMap<StubBlock> map = new LongHashMap<StubBlock>();
            for (StubBlock b : blocks) {
                list.add(b);
                map.add((long) b.x & 4294967295L | ((long) b.z & 4294967295L) << 32, b);
            }
            for (int w = 0; w < 200; ++w) {
                blackhole += cleanupVanilla(list, map, now);
                blackhole += cleanupCompacted(list, map, now);
            }
            long[] before = new long[11], after = new long[11];
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) blackhole += cleanupVanilla(list, map, now);
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) blackhole += cleanupCompacted(list, map, now);
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  N=2048 E=0: vanilla %.2f us   compacted %.2f us   %.2fx%n", mb, ma, mb / ma);
        }

        System.out.println("  blackhole " + blackhole);
    }

    static StubBlock[] buildBlocks(int n, long now, boolean halfExpired) {
        StubBlock[] out = new StubBlock[n];
        int side = (int) Math.ceil(Math.sqrt(n));
        for (int i = 0; i < n; ++i) {
            long access = (halfExpired && i < n / 2) ? (now - 35000L) : (now - 5000L);
            out[i] = new StubBlock(i % side - side / 2, i / side - side / 2, access);
        }
        return out;
    }

    static long runVanilla(StubBlock[] blocks, long now) {
        List<StubBlock> list = new ArrayList<StubBlock>(blocks.length);
        LongHashMap<StubBlock> map = new LongHashMap<StubBlock>();
        for (StubBlock b : blocks) {
            list.add(b);
            map.add((long) b.x & 4294967295L | ((long) b.z & 4294967295L) << 32, b);
        }
        return cleanupVanilla(list, map, now);
    }

    static long runCompacted(StubBlock[] blocks, long now) {
        List<StubBlock> list = new ArrayList<StubBlock>(blocks.length);
        LongHashMap<StubBlock> map = new LongHashMap<StubBlock>();
        for (StubBlock b : blocks) {
            list.add(b);
            map.add((long) b.x & 4294967295L | ((long) b.z & 4294967295L) << 32, b);
        }
        return cleanupCompacted(list, map, now);
    }

    static long cleanupVanilla(List<StubBlock> cache, LongHashMap<StubBlock> cacheMap, long i) {
        for (int k = 0; k < cache.size(); ++k) {
            StubBlock blk = cache.get(k);
            long l = i - blk.lastAccessTime;
            if (l > 30000L || l < 0L) {
                cache.remove(k--);
                long i1 = (long) blk.x & 4294967295L | ((long) blk.z & 4294967295L) << 32;
                cacheMap.remove(i1);
            }
        }
        return cache.size();
    }

    static long cleanupCompacted(List<StubBlock> cache, LongHashMap<StubBlock> cacheMap, long i) {
        int write = 0;
        int size = cache.size();
        for (int k = 0; k < size; ++k) {
            StubBlock blk = cache.get(k);
            long l = i - blk.lastAccessTime;
            if (l > 30000L || l < 0L) {
                long i1 = (long) blk.x & 4294967295L | ((long) blk.z & 4294967295L) << 32;
                cacheMap.remove(i1);
            } else {
                if (write != k) {
                    cache.set(write, blk);
                }
                ++write;
            }
        }
        for (int k = size - 1; k >= write; --k) {
            cache.remove(k);
        }
        return cache.size();
    }
}
