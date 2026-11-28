package perfbench;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.util.BlockPos;

/**
 * Differential test for BlockRedstoneTorch toggle history (ArrayList -> ArrayDeque + per-BlockPos
 * reference counts): verifies identical burnout decisions across rapid single-torch burnout
 * (threshold 7 vs 8), exact 60-tick expiry boundary (dt == 60 vs dt == 61), non-monotonic world
 * time jumps, and large multi-torch redstone contraptions.
 */
public class VerifyRedstoneTorch {

    static final class Toggle {
        final BlockPos pos;
        final long time;

        Toggle(BlockPos pos, long time) {
            this.pos = pos;
            this.time = time;
        }
    }

    static final class VanillaHistory {
        final List<Toggle> list = new ArrayList<Toggle>();

        void prune(long worldTime) {
            while (!list.isEmpty() && worldTime - list.get(0).time > 60L) {
                list.remove(0);
            }
        }

        boolean isBurnedOut(BlockPos pos, long worldTime, boolean turnOff) {
            if (turnOff) {
                list.add(new Toggle(pos, worldTime));
            }
            int count = 0;
            for (int j = 0; j < list.size(); ++j) {
                if (list.get(j).pos.equals(pos)) {
                    if (++count >= 8) return true;
                }
            }
            return false;
        }
    }

    static final class PatchedHistory {
        final ArrayDeque<Toggle> queue = new ArrayDeque<Toggle>();
        final Map<BlockPos, int[]> counts = new HashMap<BlockPos, int[]>();

        void prune(long worldTime) {
            while (!queue.isEmpty() && worldTime - queue.peekFirst().time > 60L) {
                Toggle expired = queue.pollFirst();
                int[] cnt = counts.get(expired.pos);
                if (cnt != null && --cnt[0] <= 0) {
                    counts.remove(expired.pos);
                }
            }
        }

        boolean isBurnedOut(BlockPos pos, long worldTime, boolean turnOff) {
            if (turnOff) {
                BlockPos key = (pos instanceof BlockPos.MutableBlockPos) ? new BlockPos(pos) : pos;
                queue.addLast(new Toggle(key, worldTime));
                int[] cnt = counts.get(key);
                if (cnt == null) {
                    counts.put(key, new int[] { 1 });
                    return false;
                }
                return ++cnt[0] >= 8;
            }
            int[] cnt = counts.get(pos);
            return cnt != null && cnt[0] >= 8;
        }
    }

    public static void main(String[] args) {
        Random rng = new Random(0x708C4006L);
        long checks = 0, failures = 0;

        // 1. Exact boundary test: 7 vs 8 toggles, dt == 60 (retained) vs dt == 61 (expired)
        {
            VanillaHistory v = new VanillaHistory();
            PatchedHistory p = new PatchedHistory();
            BlockPos pos = new BlockPos(10, 64, -5);
            for (int i = 0; i < 9; ++i) {
                long t = 100L + i * 2L;
                v.prune(t);
                p.prune(t);
                boolean bV = v.isBurnedOut(pos, t, true);
                boolean bP = p.isBurnedOut(pos, t, true);
                ++checks;
                if (bV != bP || bP != (i >= 7)) {
                    ++failures;
                    System.out.println("MISMATCH burnout threshold at i=" + i);
                }
            }
            // At t = 160, entry at t=100 has dt=60 (NOT expired); at t=161, dt=61 (expired)
            for (long t : new long[] { 160L, 161L, 162L, 163L, 250L }) {
                v.prune(t);
                p.prune(t);
                boolean bV = v.isBurnedOut(pos, t, false);
                boolean bP = p.isBurnedOut(pos, t, false);
                ++checks;
                if (bV != bP || v.list.size() != p.queue.size()) {
                    ++failures;
                    System.out.println("MISMATCH expiry boundary at t=" + t);
                }
            }
            ++checks;
            if (!p.counts.isEmpty()) {
                ++failures;
                System.out.println("MISMATCH counts map not empty after full expiry");
            }
        }

        // 2. Randomized multi-torch fuzz (including non-monotonic time jumps and equal-coord fresh BlockPos)
        for (int trial = 0; trial < 300; ++trial) {
            VanillaHistory v = new VanillaHistory();
            PatchedHistory p = new PatchedHistory();
            int numTorches = 1 + rng.nextInt(40);
            BlockPos[] torches = new BlockPos[numTorches];
            for (int i = 0; i < numTorches; ++i) {
                torches[i] = new BlockPos(rng.nextInt(16), 64 + rng.nextInt(4), rng.nextInt(16));
            }
            long time = 1000L;
            for (int step = 0; step < 300; ++step) {
                int dt = (step % 40 == 0) ? (rng.nextInt(90) - 10) : rng.nextInt(4);
                time += dt;
                v.prune(time);
                p.prune(time);

                BlockPos base = torches[rng.nextInt(numTorches)];
                // Fresh equal BlockPos instance to test value equality
                BlockPos pos = new BlockPos(base.getX(), base.getY(), base.getZ());
                boolean turnOff = rng.nextBoolean();
                boolean bV = v.isBurnedOut(pos, time, turnOff);
                boolean bP = p.isBurnedOut(pos, time, turnOff);
                ++checks;
                if (bV != bP || v.list.size() != p.queue.size()) {
                    ++failures;
                    System.out.println("MISMATCH fuzz trial=" + trial + " step=" + step);
                }
            }
            // Final full expiry clears counts map completely
            time += 200L;
            v.prune(time);
            p.prune(time);
            ++checks;
            if (!v.list.isEmpty() || !p.queue.isEmpty() || !p.counts.isEmpty()) {
                ++failures;
                System.out.println("MISMATCH final drain trial=" + trial);
            }
        }

        System.out.println("checks=" + checks + " failures=" + failures);
        if (failures != 0) {
            throw new AssertionError("BlockRedstoneTorch toggle history behaviour changed");
        }
    }
}
