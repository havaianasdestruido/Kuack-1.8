package perfbench;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.util.BlockPos;
import net.minecraft.world.NextTickListEntry;

/**
 * Benchmarks WorldServer.pendingTickListEntriesThisTick:
 *  (1) tickUpdates() head-drain (water/fire/crops, no isBlockTickPending):
 *      ArrayList iterator.remove() O(K^2) vs ArrayDeque pollFirst() O(K)
 *  (2) tickUpdates() + redstone diode isBlockTickPending() probes:
 *      ArrayList O(K^2) vs ArrayDeque + lazy HashSet O(K)
 */
public class PendingTicksBench {
    static volatile long blackhole;

    static final class TestBlock extends Block {
        TestBlock() {
            super(Material.rock);
        }
    }

    public static void main(String[] args) {
        Block blockA = new TestBlock();
        Block blockB = new TestBlock();
        int[] sizes = { 16, 64, 128, 250, 500, 1000 };

        BenchUtil.header("WorldServer.tickUpdates head-drain (no diode probes)");
        System.out.printf("  %7s %16s %16s %10s%n", "K", "ArrayList us", "ArrayDeque us", "speedup");
        // JIT warmup across both paths before measuring any size
        NextTickListEntry[] warmE = buildEntries(128, blockA);
        NextTickListEntry[] warmP = buildProbes(128, blockA, blockB);
        for (int w = 0; w < 200; ++w) {
            blackhole += drainArrayList(warmE, 50);
            blackhole += drainArrayDeque(warmE, 50);
            blackhole += drainAndProbeArrayList(warmE, warmP, 20);
            blackhole += drainAndProbeOptimized(warmE, warmP, 20);
        }
        for (int k : sizes) {
            NextTickListEntry[] entries = buildEntries(k, blockA);
            long[] before = new long[11], after = new long[11];
            int reps = Math.max(200, 40000 / Math.max(1, k / 16));
            for (int w = 0; w < 5; ++w) {
                blackhole += drainArrayList(entries, reps / 4);
                blackhole += drainArrayDeque(entries, reps / 4);
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                blackhole += drainArrayList(entries, reps);
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                blackhole += drainArrayDeque(entries, reps);
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  %7d %16.3f %16.3f %9.2fx%n", k, mb, ma, mb / ma);
        }

        BenchUtil.header("WorldServer.tickUpdates + isBlockTickPending (1 probe/entry, redstone diodes)");
        System.out.printf("  %7s %16s %16s %10s%n", "K", "ArrayList us", "Deque+LazySet us", "speedup");
        for (int k : sizes) {
            NextTickListEntry[] entries = buildEntries(k, blockA);
            NextTickListEntry[] probes = buildProbes(k, blockA, blockB);
            long[] before = new long[11], after = new long[11];
            int reps = Math.max(40, 20000 / Math.max(1, (k * k) / 256));
            for (int w = 0; w < 5; ++w) {
                blackhole += drainAndProbeArrayList(entries, probes, Math.max(1, reps / 4));
                blackhole += drainAndProbeOptimized(entries, probes, Math.max(1, reps / 4));
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                blackhole += drainAndProbeArrayList(entries, probes, reps);
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                blackhole += drainAndProbeOptimized(entries, probes, reps);
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  %7d %16.3f %16.3f %9.2fx%n", k, mb, ma, mb / ma);
        }

        System.out.println("  blackhole " + blackhole);
    }

    static NextTickListEntry[] buildEntries(int k, Block block) {
        NextTickListEntry[] out = new NextTickListEntry[k];
        for (int i = 0; i < k; ++i) {
            out[i] = new NextTickListEntry(new BlockPos(i & 63, (i >> 6) & 63, (i >> 12) + i), block);
        }
        return out;
    }

    static NextTickListEntry[] buildProbes(int k, Block blockA, Block blockB) {
        NextTickListEntry[] out = new NextTickListEntry[k];
        for (int i = 0; i < k; ++i) {
            if ((i & 1) == 0) {
                int target = (i + k / 2) % k;
                out[i] = new NextTickListEntry(new BlockPos(target & 63, (target >> 6) & 63, (target >> 12) + target),
                        blockA);
            } else {
                out[i] = new NextTickListEntry(new BlockPos(i & 63, (i >> 6) & 63, (i >> 12) + i), blockB);
            }
        }
        return out;
    }

    static long drainArrayList(NextTickListEntry[] entries, int reps) {
        List<NextTickListEntry> list = new ArrayList<NextTickListEntry>();
        long acc = 0;
        for (int r = 0; r < reps; ++r) {
            for (int i = 0; i < entries.length; ++i) list.add(entries[i]);
            Iterator<NextTickListEntry> it = list.iterator();
            while (it.hasNext()) {
                NextTickListEntry e = it.next();
                it.remove();
                acc += e.position.getX();
            }
            list.clear();
        }
        return acc;
    }

    static long drainArrayDeque(NextTickListEntry[] entries, int reps) {
        ArrayDeque<NextTickListEntry> deque = new ArrayDeque<NextTickListEntry>();
        long acc = 0;
        for (int r = 0; r < reps; ++r) {
            for (int i = 0; i < entries.length; ++i) deque.addLast(entries[i]);
            while (!deque.isEmpty()) {
                NextTickListEntry e = deque.pollFirst();
                acc += e.position.getX();
            }
            if (!deque.isEmpty()) deque.clear();
        }
        return acc;
    }

    static long drainAndProbeArrayList(NextTickListEntry[] entries, NextTickListEntry[] probes, int reps) {
        List<NextTickListEntry> list = new ArrayList<NextTickListEntry>();
        long acc = 0;
        for (int r = 0; r < reps; ++r) {
            for (int i = 0; i < entries.length; ++i) list.add(entries[i]);
            Iterator<NextTickListEntry> it = list.iterator();
            int idx = 0;
            while (it.hasNext()) {
                NextTickListEntry e = it.next();
                it.remove();
                if (list.contains(probes[idx++])) ++acc;
                acc += e.position.getX();
            }
            list.clear();
        }
        return acc;
    }

    static long drainAndProbeOptimized(NextTickListEntry[] entries, NextTickListEntry[] probes, int reps) {
        ArrayDeque<NextTickListEntry> deque = new ArrayDeque<NextTickListEntry>();
        Set<NextTickListEntry> set = new HashSet<NextTickListEntry>();
        long acc = 0;
        for (int r = 0; r < reps; ++r) {
            for (int i = 0; i < entries.length; ++i) deque.addLast(entries[i]);
            boolean setBuilt = false;
            int probeCount = 0;
            int idx = 0;
            while (!deque.isEmpty()) {
                NextTickListEntry e = deque.pollFirst();
                if (setBuilt) set.remove(e);
                NextTickListEntry probe = probes[idx++];
                boolean hit;
                if (deque.isEmpty()) {
                    hit = false;
                } else if (setBuilt) {
                    hit = set.contains(probe);
                } else if (++probeCount >= 4 && deque.size() > 64) {
                    set.clear();
                    set.addAll(deque);
                    setBuilt = true;
                    hit = set.contains(probe);
                } else {
                    hit = deque.contains(probe);
                }
                if (hit) ++acc;
                acc += e.position.getX();
            }
            if (!deque.isEmpty()) deque.clear();
            if (setBuilt) set.clear();
        }
        return acc;
    }
}
