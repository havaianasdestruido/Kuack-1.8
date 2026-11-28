package perfbench;

import net.minecraft.util.LongHashMap;
import net.minecraft.world.ChunkCoordIntPair;

/**
 * Benchmarks net.minecraft.util.LongHashMap (patched) vs verbatim vanilla LongHashMap (x ^ z hash)
 * on 2D chunk grids ChunkCoordIntPair.chunkXZ2Int(x, z) across view radii R = 5, 10, 16, 24, 32.
 * Reports both bucket distribution (occupied buckets, max chain, avg probe depth) and throughput
 * for chunk lookups (getValueByKey) and load+unload churn.
 */
public class LongHashMapBench {
    static volatile long blackhole;

    /** Verbatim vanilla LongHashMap with original getHashedKey(k) = hash((int)(k ^ (k >>> 32))). */
    static final class VanillaLongHashMap<V> {
        @SuppressWarnings("unchecked")
        private Entry<V>[] hashArray = new Entry[4096];
        private int numHashElements;
        private int mask = 4095;
        private int capacity = 3072;

        static int getHashedKey(long originalKey) {
            return hash((int) (originalKey ^ originalKey >>> 32));
        }

        static int hash(int integer) {
            integer = integer ^ integer >>> 20 ^ integer >>> 12;
            return integer ^ integer >>> 7 ^ integer >>> 4;
        }

        public V getValueByKey(long key) {
            int i = getHashedKey(key);
            for (Entry<V> e = hashArray[i & mask]; e != null; e = e.nextEntry) {
                if (e.key == key) return e.value;
            }
            return null;
        }

        public void add(long key, V val) {
            int i = getHashedKey(key);
            int j = i & mask;
            for (Entry<V> e = hashArray[j]; e != null; e = e.nextEntry) {
                if (e.key == key) {
                    e.value = val;
                    return;
                }
            }
            hashArray[j] = new Entry<V>(i, key, val, hashArray[j]);
            if (numHashElements++ >= capacity) {
                resizeTable(2 * hashArray.length);
            }
        }

        public V remove(long key) {
            int i = getHashedKey(key);
            int j = i & mask;
            Entry<V> prev = hashArray[j];
            Entry<V> cur = prev;
            while (cur != null) {
                Entry<V> next = cur.nextEntry;
                if (cur.key == key) {
                    --numHashElements;
                    if (prev == cur) hashArray[j] = next;
                    else prev.nextEntry = next;
                    return cur.value;
                }
                prev = cur;
                cur = next;
            }
            return null;
        }

        @SuppressWarnings("unchecked")
        private void resizeTable(int newSize) {
            Entry<V>[] old = hashArray;
            Entry<V>[] next = new Entry[newSize];
            int newMask = newSize - 1;
            for (int j = 0; j < old.length; ++j) {
                Entry<V> e = old[j];
                while (e != null) {
                    Entry<V> n = e.nextEntry;
                    int k = e.hash & newMask;
                    e.nextEntry = next[k];
                    next[k] = e;
                    e = n;
                }
            }
            hashArray = next;
            mask = newMask;
            capacity = (int) ((float) newSize * 0.75F);
        }

        static final class Entry<V> {
            final long key;
            V value;
            Entry<V> nextEntry;
            final int hash;

            Entry(int h, long k, V v, Entry<V> n) {
                hash = h; key = k; value = v; nextEntry = n;
            }
        }
    }

    static int patchedHash(long originalKey) {
        int lo = (int) originalKey;
        int hi = (int) (originalKey >>> 32);
        int h = (lo * 0x9E3779B9) ^ (hi * 0xC2B2AE35);
        h ^= h >>> 16;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return h;
    }

    public static void main(String[] args) {
        int[] radii = { 5, 10, 16, 24, 32 }; // C = 121, 441, 1089, 2401, 4225

        BenchUtil.header("LongHashMap bucket distribution on (2R+1)^2 chunk grid");
        System.out.printf("  %4s %6s | %8s %8s %8s | %8s %8s %8s%n",
                "R", "chunks", "oldBkts", "oldMax", "oldAvg", "newBkts", "newMax", "newAvg");
        for (int r : radii) {
            long[] keys = buildGridKeys(r);
            int tableSize = keys.length > 3072 ? 8192 : 4096;
            int mask = tableSize - 1;
            int[] oldCnt = new int[tableSize];
            int[] newCnt = new int[tableSize];
            for (long k : keys) {
                oldCnt[VanillaLongHashMap.getHashedKey(k) & mask]++;
                newCnt[patchedHash(k) & mask]++;
            }
            System.out.printf("  %4d %6d | %8d %8d %8.2f | %8d %8d %8.2f%n",
                    r, keys.length,
                    usedBuckets(oldCnt), maxChain(oldCnt), avgProbes(oldCnt, keys.length),
                    usedBuckets(newCnt), maxChain(newCnt), avgProbes(newCnt, keys.length));
        }

        // Warmup
        long[] warmKeys = buildGridKeys(16);
        VanillaLongHashMap<Object> warmOld = new VanillaLongHashMap<Object>();
        LongHashMap<Object> warmNew = new LongHashMap<Object>();
        Object val = new Object();
        for (long k : warmKeys) { warmOld.add(k, val); warmNew.add(k, val); }
        for (int w = 0; w < 500; ++w) {
            blackhole += lookupOld(warmOld, warmKeys);
            blackhole += lookupNew(warmNew, warmKeys);
        }

        BenchUtil.header("LongHashMap.getValueByKey(): 1 full-grid sweep over all C loaded chunks");
        System.out.printf("  %4s %6s %16s %16s %10s%n", "R", "chunks", "vanilla us", "patched us", "speedup");
        for (int r : radii) {
            long[] keys = buildGridKeys(r);
            long[] probeOrder = shuffleKeys(keys);
            VanillaLongHashMap<Object> oldMap = new VanillaLongHashMap<Object>();
            LongHashMap<Object> newMap = new LongHashMap<Object>();
            for (int i = 0; i < keys.length; ++i) {
                Object o = Integer.valueOf(i);
                oldMap.add(keys[i], o);
                newMap.add(keys[i], o);
            }
            int reps = Math.max(80, 40000 / Math.max(1, keys.length / 100));
            for (int w = 0; w < 3; ++w) {
                for (int i = 0; i < Math.max(1, reps / 4); ++i) {
                    blackhole += lookupOld(oldMap, probeOrder);
                    blackhole += lookupNew(newMap, probeOrder);
                }
            }
            long[] before = new long[11], after = new long[11];
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int i = 0; i < reps; ++i) blackhole += lookupOld(oldMap, probeOrder);
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int i = 0; i < reps; ++i) blackhole += lookupNew(newMap, probeOrder);
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  %4d %6d %16.2f %16.2f %9.2fx%n", r, keys.length, mb, ma, mb / ma);
        }

        BenchUtil.header("LongHashMap add + remove all C chunks (bulk load/unload)");
        System.out.printf("  %4s %6s %16s %16s %10s%n", "R", "chunks", "vanilla us", "patched us", "speedup");
        for (int r : radii) {
            long[] keys = buildGridKeys(r);
            int reps = Math.max(10, 4000 / Math.max(1, keys.length / 100));
            for (int w = 0; w < 5; ++w) {
                blackhole += churnOld(keys, val);
                blackhole += churnNew(keys, val);
            }
            long[] before = new long[11], after = new long[11];
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int i = 0; i < reps; ++i) blackhole += churnOld(keys, val);
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int i = 0; i < reps; ++i) blackhole += churnNew(keys, val);
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  %4d %6d %16.2f %16.2f %9.2fx%n", r, keys.length, mb, ma, mb / ma);
        }

        System.out.println("  blackhole " + blackhole);
    }

    static long[] buildGridKeys(int r) {
        int side = 2 * r + 1;
        long[] keys = new long[side * side];
        int k = 0;
        for (int x = -r; x <= r; ++x) {
            for (int z = -r; z <= r; ++z) {
                keys[k++] = ChunkCoordIntPair.chunkXZ2Int(x, z);
            }
        }
        return keys;
    }

    static long[] shuffleKeys(long[] keys) {
        long[] out = keys.clone();
        java.util.Random rng = new java.util.Random(99L);
        for (int i = out.length - 1; i > 0; --i) {
            int j = rng.nextInt(i + 1);
            long t = out[i]; out[i] = out[j]; out[j] = t;
        }
        return out;
    }

    static int usedBuckets(int[] cnt) {
        int u = 0;
        for (int c : cnt) if (c > 0) ++u;
        return u;
    }

    static int maxChain(int[] cnt) {
        int m = 0;
        for (int c : cnt) if (c > m) m = c;
        return m;
    }

    static double avgProbes(int[] cnt, int total) {
        long sum = 0;
        for (int c : cnt) sum += (long) c * (c + 1) / 2;
        return (double) sum / total;
    }

    static long lookupOld(VanillaLongHashMap<Object> map, long[] keys) {
        long s = 0;
        for (int i = 0; i < keys.length; ++i) {
            if (map.getValueByKey(keys[i]) != null) ++s;
        }
        return s;
    }

    static long lookupNew(LongHashMap<Object> map, long[] keys) {
        long s = 0;
        for (int i = 0; i < keys.length; ++i) {
            if (map.getValueByKey(keys[i]) != null) ++s;
        }
        return s;
    }

    static long churnOld(long[] keys, Object val) {
        VanillaLongHashMap<Object> map = new VanillaLongHashMap<Object>();
        for (int i = 0; i < keys.length; ++i) map.add(keys[i], val);
        long s = 0;
        for (int i = 0; i < keys.length; ++i) if (map.remove(keys[i]) != null) ++s;
        return s;
    }

    static long churnNew(long[] keys, Object val) {
        LongHashMap<Object> map = new LongHashMap<Object>();
        for (int i = 0; i < keys.length; ++i) map.add(keys[i], val);
        long s = 0;
        for (int i = 0; i < keys.length; ++i) if (map.remove(keys[i]) != null) ++s;
        return s;
    }
}
