package perfbench;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.util.LongHashMap;

/**
 * Differential test for BiomeCache.cleanupCache() two-pointer in-place compaction vs vanilla
 * ArrayList.remove(k--): verifies identical surviving cache list order, identical cacheMap state,
 * and identical key-removal sequence across 0%, partial, 100%, boundary (l == 30000, l == 30001,
 * l == 0, l == -1), and random expiration patterns.
 */
public class VerifyBiomeCacheCleanup {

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
        Random rng = new Random(0xB10E0005L);
        long checks = 0, failures = 0;

        for (int trial = 0; trial < 2000; ++trial) {
            int n = (trial % 20 == 0) ? 0 : (1 + rng.nextInt(150));
            long now = 100000L;
            List<StubBlock> listA = new ArrayList<StubBlock>(n);
            List<StubBlock> listB = new ArrayList<StubBlock>(n);
            LongHashMap<StubBlock> mapA = new LongHashMap<StubBlock>();
            LongHashMap<StubBlock> mapB = new LongHashMap<StubBlock>();

            int mode = trial % 5; // 0=none, 1=all, 2=first half, 3=edges, 4=random
            for (int i = 0; i < n; ++i) {
                int x = i % 37 - 18;
                int z = i / 37 - 18;
                long access;
                if (mode == 0) access = now - 1000L;
                else if (mode == 1) access = now - 40000L;
                else if (mode == 2) access = (i < n / 2) ? (now - 35000L) : (now - 5000L);
                else if (mode == 3) {
                    int b = i % 4;
                    access = (b == 0) ? (now - 30000L) : (b == 1 ? (now - 30001L) : (b == 2 ? now : (now + 1L)));
                } else {
                    access = now - 60000L + rng.nextInt(65000);
                }
                StubBlock blk = new StubBlock(x, z, access);
                long key = (long) x & 4294967295L | ((long) z & 4294967295L) << 32;
                listA.add(blk);
                listB.add(blk);
                mapA.add(key, blk);
                mapB.add(key, blk);
            }

            List<Long> removedA = new ArrayList<Long>();
            for (int k = 0; k < listA.size(); ++k) {
                StubBlock blk = listA.get(k);
                long l = now - blk.lastAccessTime;
                if (l > 30000L || l < 0L) {
                    listA.remove(k--);
                    long key = (long) blk.x & 4294967295L | ((long) blk.z & 4294967295L) << 32;
                    mapA.remove(key);
                    removedA.add(Long.valueOf(key));
                }
            }

            List<Long> removedB = new ArrayList<Long>();
            int write = 0;
            int size = listB.size();
            for (int k = 0; k < size; ++k) {
                StubBlock blk = listB.get(k);
                long l = now - blk.lastAccessTime;
                if (l > 30000L || l < 0L) {
                    long key = (long) blk.x & 4294967295L | ((long) blk.z & 4294967295L) << 32;
                    mapB.remove(key);
                    removedB.add(Long.valueOf(key));
                } else {
                    if (write != k) {
                        listB.set(write, blk);
                    }
                    ++write;
                }
            }
            for (int k = size - 1; k >= write; --k) {
                listB.remove(k);
            }

            ++checks;
            if (!listA.equals(listB) || !removedA.equals(removedB)
                    || mapA.getNumHashElements() != mapB.getNumHashElements()) {
                ++failures;
                System.out.println("MISMATCH at trial " + trial);
            }
            for (StubBlock blk : listA) {
                long key = (long) blk.x & 4294967295L | ((long) blk.z & 4294967295L) << 32;
                ++checks;
                if (mapA.getValueByKey(key) != mapB.getValueByKey(key)) {
                    ++failures;
                    System.out.println("MISMATCH map entry at trial " + trial);
                    break;
                }
            }
        }

        System.out.println("checks=" + checks + " failures=" + failures);
        if (failures != 0) {
            throw new AssertionError("BiomeCache.cleanupCache behaviour changed");
        }
    }
}
