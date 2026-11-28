package perfbench;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.util.BlockPos;
import net.minecraft.world.NextTickListEntry;
import net.minecraft.world.gen.structure.StructureBoundingBox;

/**
 * Differential test for WorldServer.pendingTickListEntriesThisTick (ArrayList -> ArrayDeque + lazy
 * HashSet): proves identical drain order, identical isBlockTickPending() answers across 0, 1, and
 * many probes (before and after lazy-set promotion), and identical func_175712_a() query/removal
 * results (both before and after lazy-set promotion).
 */
public class VerifyPendingTicks {

    static final class TestBlock extends Block {
        TestBlock() {
            super(Material.rock);
        }
    }

    /** Exact mirror of the patched WorldServer pendingTickListEntriesThisTick state machine. */
    static final class OptimizedPendingTicks {
        final ArrayDeque<NextTickListEntry> deque = new ArrayDeque<NextTickListEntry>();
        final Set<NextTickListEntry> set = new HashSet<NextTickListEntry>();
        boolean setBuilt = false;
        int probeCount = 0;

        void beginTick() {
            setBuilt = false;
            probeCount = 0;
        }

        void add(NextTickListEntry e) {
            deque.addLast(e);
        }

        boolean isEmpty() {
            return deque.isEmpty();
        }

        int size() {
            return deque.size();
        }

        NextTickListEntry pollFirst() {
            NextTickListEntry e = deque.pollFirst();
            if (setBuilt && e != null) {
                set.remove(e);
            }
            return e;
        }

        boolean isBlockTickPending(BlockPos pos, Block block) {
            if (deque.isEmpty()) {
                return false;
            }
            NextTickListEntry probe = new NextTickListEntry(pos, block);
            if (setBuilt) {
                return set.contains(probe);
            }
            if (++probeCount >= 4 && deque.size() > 64) {
                set.clear();
                set.addAll(deque);
                setBuilt = true;
                return set.contains(probe);
            }
            return deque.contains(probe);
        }

        void endTick() {
            if (!deque.isEmpty()) deque.clear();
            if (setBuilt) {
                set.clear();
                setBuilt = false;
            }
            probeCount = 0;
        }

        List<NextTickListEntry> queryBox(TreeSet<NextTickListEntry> tree, Set<NextTickListEntry> hash,
                StructureBoundingBox box, boolean remove) {
            List<NextTickListEntry> out = null;
            for (int pass = 0; pass < 2; ++pass) {
                Iterator<NextTickListEntry> it = (pass == 0) ? tree.iterator() : deque.iterator();
                while (it.hasNext()) {
                    NextTickListEntry e = it.next();
                    BlockPos pos = e.position;
                    if (pos.getX() >= box.minX && pos.getX() < box.maxX
                            && pos.getZ() >= box.minZ && pos.getZ() < box.maxZ) {
                        if (remove) {
                            hash.remove(e);
                            it.remove();
                            if (pass == 1 && setBuilt) {
                                set.remove(e);
                            }
                        }
                        if (out == null) out = new ArrayList<NextTickListEntry>();
                        out.add(e);
                    }
                }
            }
            return out;
        }
    }

    public static void main(String[] args) {
        Block[] blocks = new Block[] { new TestBlock(), new TestBlock(), new TestBlock(), new TestBlock() };
        Random rng = new Random(0x5EED1001L);
        long checks = 0, failures = 0;
        OptimizedPendingTicks opt = new OptimizedPendingTicks();

        for (int trial = 0; trial < 600; ++trial) {
            TreeSet<NextTickListEntry> treeA = new TreeSet<NextTickListEntry>();
            Set<NextTickListEntry> hashA = new HashSet<NextTickListEntry>();
            TreeSet<NextTickListEntry> treeB = new TreeSet<NextTickListEntry>();
            Set<NextTickListEntry> hashB = new HashSet<NextTickListEntry>();

            int count = (trial % 25 == 0) ? 0 : (1 + rng.nextInt(250));
            int coordRange = 6 + rng.nextInt(24);
            long now = 1000L;

            for (int i = 0; i < count; ++i) {
                BlockPos pos = new BlockPos(rng.nextInt(coordRange), rng.nextInt(16), rng.nextInt(coordRange));
                Block blk = blocks[rng.nextInt(blocks.length)];
                long sched = now - 5L + rng.nextInt(12);
                int prio = rng.nextInt(5) - 2;

                NextTickListEntry eA = new NextTickListEntry(pos, blk);
                eA.setScheduledTime(sched);
                eA.setPriority(prio);
                if (!hashA.contains(eA)) {
                    hashA.add(eA);
                    treeA.add(eA);
                }

                NextTickListEntry eB = new NextTickListEntry(pos, blk);
                eB.setScheduledTime(sched);
                eB.setPriority(prio);
                if (!hashB.contains(eB)) {
                    hashB.add(eB);
                    treeB.add(eB);
                }
            }

            List<NextTickListEntry> listA = new ArrayList<NextTickListEntry>();
            opt.beginTick();

            boolean forceAll = (trial % 4 == 0);
            int limitA = Math.min(treeA.size(), 1000);
            for (int j = 0; j < limitA; ++j) {
                NextTickListEntry e = treeA.first();
                if (!forceAll && e.scheduledTime > now) break;
                treeA.remove(e);
                hashA.remove(e);
                listA.add(e);
            }
            int limitB = Math.min(treeB.size(), 1000);
            for (int j = 0; j < limitB; ++j) {
                NextTickListEntry e = treeB.first();
                if (!forceAll && e.scheduledTime > now) break;
                treeB.remove(e);
                hashB.remove(e);
                opt.add(e);
            }

            // Probe before draining (sometimes triggering lazy set build before queryBox)
            if ((trial % 3) == 0) {
                for (int p = 0; p < 5; ++p) {
                    BlockPos pos = new BlockPos(rng.nextInt(coordRange), rng.nextInt(16), rng.nextInt(coordRange));
                    Block blk = blocks[rng.nextInt(blocks.length)];
                    boolean pA = listA.contains(new NextTickListEntry(pos, blk));
                    boolean pB = opt.isBlockTickPending(pos, blk);
                    ++checks;
                    if (pA != pB) {
                        ++failures;
                        System.out.println("MISMATCH pre-drain probe at trial " + trial);
                    }
                }
            }

            // Verify func_175712_a (both read-only and destructive, both before and after setBuilt)
            if ((trial & 1) == 0) {
                StructureBoundingBox box = new StructureBoundingBox(
                        rng.nextInt(coordRange / 2), 0, rng.nextInt(coordRange / 2),
                        coordRange / 2 + rng.nextInt(coordRange / 2 + 1), 256,
                        coordRange / 2 + rng.nextInt(coordRange / 2 + 1));
                boolean remove = (trial % 4 == 0);
                List<NextTickListEntry> resA = queryBoxVanilla(treeA, hashA, listA, box, remove);
                List<NextTickListEntry> resB = opt.queryBox(treeB, hashB, box, remove);
                ++checks;
                if (!sameSequence(resA, resB)) {
                    ++failures;
                    System.out.println("MISMATCH func_175712_a at trial " + trial);
                }
            }

            // Drain both in lockstep, probing isBlockTickPending() at every step
            Iterator<NextTickListEntry> itA = listA.iterator();
            while (itA.hasNext() && !opt.isEmpty()) {
                NextTickListEntry curA = itA.next();
                itA.remove();
                NextTickListEntry curB = opt.pollFirst();

                ++checks;
                if (!curA.equals(curB) || curA.scheduledTime != curB.scheduledTime
                        || curA.priority != curB.priority) {
                    ++failures;
                    System.out.println("MISMATCH pop order at trial " + trial);
                }

                // Vary probes per tick (0, 1, or 4) to exercise all branches
                int probesPerStep = (trial % 5 == 0) ? 0 : ((trial % 5 == 1) ? 1 : 4);
                for (int p = 0; p < probesPerStep; ++p) {
                    BlockPos probePos = (p == 0) ? curA.position
                            : new BlockPos(rng.nextInt(coordRange), rng.nextInt(16), rng.nextInt(coordRange));
                    Block probeBlk = blocks[rng.nextInt(blocks.length)];
                    boolean pA = listA.contains(new NextTickListEntry(probePos, probeBlk));
                    boolean pB = opt.isBlockTickPending(probePos, probeBlk);
                    ++checks;
                    if (pA != pB) {
                        ++failures;
                        System.out.println("MISMATCH isBlockTickPending at trial " + trial + " pos=" + probePos);
                    }
                }
            }

            ++checks;
            if (itA.hasNext() || !opt.isEmpty() || listA.size() != opt.size()) {
                ++failures;
                System.out.println("MISMATCH drain length at trial " + trial);
            }

            // Probe on empty
            BlockPos emptyPos = new BlockPos(0, 0, 0);
            ++checks;
            if (listA.contains(new NextTickListEntry(emptyPos, blocks[0]))
                    != opt.isBlockTickPending(emptyPos, blocks[0])) {
                ++failures;
                System.out.println("MISMATCH empty probe at trial " + trial);
            }

            listA.clear();
            opt.endTick();
        }

        System.out.println("checks=" + checks + " failures=" + failures);
        if (failures != 0) {
            throw new AssertionError("WorldServer.pendingTickListEntriesThisTick behaviour changed");
        }
    }

    static List<NextTickListEntry> queryBoxVanilla(TreeSet<NextTickListEntry> tree, Set<NextTickListEntry> hash,
            List<NextTickListEntry> thisTick, StructureBoundingBox box, boolean remove) {
        List<NextTickListEntry> out = null;
        for (int pass = 0; pass < 2; ++pass) {
            Iterator<NextTickListEntry> it = (pass == 0) ? tree.iterator() : thisTick.iterator();
            while (it.hasNext()) {
                NextTickListEntry e = it.next();
                BlockPos pos = e.position;
                if (pos.getX() >= box.minX && pos.getX() < box.maxX
                        && pos.getZ() >= box.minZ && pos.getZ() < box.maxZ) {
                    if (remove) {
                        hash.remove(e);
                        it.remove();
                    }
                    if (out == null) out = new ArrayList<NextTickListEntry>();
                    out.add(e);
                }
            }
        }
        return out;
    }

    static boolean sameSequence(List<NextTickListEntry> a, List<NextTickListEntry> b) {
        if (a == null && b == null) return true;
        if (a == null || b == null || a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); ++i) {
            NextTickListEntry ea = a.get(i), eb = b.get(i);
            if (!ea.equals(eb) || ea.scheduledTime != eb.scheduledTime || ea.priority != eb.priority) {
                return false;
            }
        }
        return true;
    }
}
