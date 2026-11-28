package perfbench;

import net.minecraft.util.BlockPos;

/**
 * Benchmarks BlockRedstoneTorch toggle history in active redstone contraptions:
 *  T active torches toggling every 4 ticks over a 60-tick rolling window (~15*T entries live).
 *  Vanilla ArrayList (O(E*L) remove(0) + O(L) linear scan per update -> O(T^2)/tick)
 *  vs ArrayDeque + per-BlockPos int[] count map (O(1) amortized per update -> O(T)/tick).
 */
public class RedstoneTorchBench {
    static volatile long blackhole;

    public static void main(String[] args) {
        int[] torchCounts = { 16, 64, 128, 256, 512 };

        // Warmup
        BlockPos[] warm = buildTorches(64);
        for (int w = 0; w < 20; ++w) {
            blackhole += runVanilla(warm, 80);
            blackhole += runPatched(warm, 80);
        }

        BenchUtil.header("BlockRedstoneTorch: T active torches toggling every 4 ticks (measured per tick)");
        System.out.printf("  %7s %8s %16s %16s %10s%n", "torches", "windowL", "vanilla us", "patched us", "speedup");
        for (int tCount : torchCounts) {
            BlockPos[] torches = buildTorches(tCount);
            int ticks = 120; // 60-tick warmup to fill window + 60-tick steady-state window
            int reps = Math.max(5, 400 / Math.max(1, (tCount * tCount) / 1024));
            long[] before = new long[9], after = new long[9];
            for (int trial = 0; trial < 9; ++trial) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) blackhole += runVanilla(torches, ticks);
                before[trial] = System.nanoTime() - t0;
            }
            for (int trial = 0; trial < 9; ++trial) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) blackhole += runPatched(torches, ticks);
                after[trial] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / ticks / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / ticks / 1e3;
            System.out.printf("  %7d %8d %16.2f %16.2f %9.2fx%n", tCount, tCount * 15, mb, ma, mb / ma);
        }
        System.out.println("  blackhole " + blackhole);
    }

    static BlockPos[] buildTorches(int n) {
        BlockPos[] out = new BlockPos[n];
        for (int i = 0; i < n; ++i) {
            out[i] = new BlockPos(i & 31, 64 + ((i >> 5) & 7), i >> 8);
        }
        return out;
    }

    static long runVanilla(BlockPos[] torches, int ticks) {
        VerifyRedstoneTorch.VanillaHistory h = new VerifyRedstoneTorch.VanillaHistory();
        long acc = 0;
        for (int tick = 0; tick < ticks; ++tick) {
            long wt = 1000L + tick;
            boolean turnOff = (tick & 2) == 0;
            // Every tick 1/2 of torches update (staggered 2-tick clock => each toggles off every 4 ticks)
            for (int i = tick & 1; i < torches.length; i += 2) {
                h.prune(wt);
                if (h.isBurnedOut(torches[i], wt, turnOff)) ++acc;
            }
        }
        return acc + h.list.size();
    }

    static long runPatched(BlockPos[] torches, int ticks) {
        VerifyRedstoneTorch.PatchedHistory h = new VerifyRedstoneTorch.PatchedHistory();
        long acc = 0;
        for (int tick = 0; tick < ticks; ++tick) {
            long wt = 1000L + tick;
            boolean turnOff = (tick & 2) == 0;
            for (int i = tick & 1; i < torches.length; i += 2) {
                h.prune(wt);
                if (h.isBurnedOut(torches[i], wt, turnOff)) ++acc;
            }
        }
        return acc + h.queue.size();
    }
}
