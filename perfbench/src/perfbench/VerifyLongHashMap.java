package perfbench;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.util.LongHashMap;
import net.minecraft.world.ChunkCoordIntPair;

/**
 * Differential test for net.minecraft.util.LongHashMap after fixing getHashedKey() 2D coordinate
 * mixing: exercises add, overwrite, getValueByKey, containsItem, remove, getNumHashElements, and
 * table growth across 2D chunk grids (positive, negative, large coords, diagonal x == z), boundary
 * long keys (0, -1, MIN_VALUE, MAX_VALUE), and randomized mixed workloads against java.util.HashMap.
 */
public class VerifyLongHashMap {

    public static void main(String[] args) {
        Random rng = new Random(0x10964A54L);
        long checks = 0, failures = 0;

        // 1. Exhaustive 2D grid around origin, large positive/negative origins, and resize past 3072
        int[][] origins = { { 0, 0 }, { 10000, -10000 }, { -50000, -50000 }, { Integer.MAX_VALUE - 40, Integer.MIN_VALUE + 40 } };
        for (int[] orig : origins) {
            LongHashMap<Integer> map = new LongHashMap<Integer>();
            Map<Long, Integer> ref = new HashMap<Long, Integer>();
            int r = (orig[0] == 0) ? 35 : 16; // r=35 => 5041 entries (forces resize 4096 -> 8192)
            for (int x = orig[0] - r; x <= orig[0] + r; ++x) {
                for (int z = orig[1] - r; z <= orig[1] + r; ++z) {
                    long k = ChunkCoordIntPair.chunkXZ2Int(x, z);
                    Integer v = Integer.valueOf(x * 73856093 ^ z * 19349663);
                    map.add(k, v);
                    ref.put(Long.valueOf(k), v);
                }
            }
            ++checks;
            if (map.getNumHashElements() != ref.size()) {
                ++failures;
                System.out.println("MISMATCH size after grid load");
            }
            // Lookup hits and misses
            for (int x = orig[0] - r - 2; x <= orig[0] + r + 2; ++x) {
                for (int z = orig[1] - r - 2; z <= orig[1] + r + 2; ++z) {
                    long k = ChunkCoordIntPair.chunkXZ2Int(x, z);
                    Integer got = map.getValueByKey(k);
                    Integer exp = ref.get(Long.valueOf(k));
                    boolean hasGot = map.containsItem(k);
                    boolean hasExp = ref.containsKey(Long.valueOf(k));
                    ++checks;
                    if (hasGot != hasExp || (got == null ? exp != null : !got.equals(exp))) {
                        ++failures;
                        System.out.println("MISMATCH lookup at (" + x + "," + z + ")");
                    }
                }
            }
            // Overwrite + remove every other entry, then re-verify all
            for (int x = orig[0] - r; x <= orig[0] + r; ++x) {
                for (int z = orig[1] - r; z <= orig[1] + r; ++z) {
                    long k = ChunkCoordIntPair.chunkXZ2Int(x, z);
                    if (((x + z) & 1) == 0) {
                        Integer removed = map.remove(k);
                        Integer refRemoved = ref.remove(Long.valueOf(k));
                        ++checks;
                        if (removed == null ? refRemoved != null : !removed.equals(refRemoved)) {
                            ++failures;
                            System.out.println("MISMATCH remove at (" + x + "," + z + ")");
                        }
                    } else {
                        Integer nv = Integer.valueOf(-x - z);
                        map.add(k, nv);
                        ref.put(Long.valueOf(k), nv);
                    }
                }
            }
            ++checks;
            if (map.getNumHashElements() != ref.size()) {
                ++failures;
                System.out.println("MISMATCH size after partial remove");
            }
            for (int x = orig[0] - r; x <= orig[0] + r; ++x) {
                for (int z = orig[1] - r; z <= orig[1] + r; ++z) {
                    long k = ChunkCoordIntPair.chunkXZ2Int(x, z);
                    Integer got = map.getValueByKey(k);
                    Integer exp = ref.get(Long.valueOf(k));
                    ++checks;
                    if (got == null ? exp != null : !got.equals(exp)) {
                        ++failures;
                        System.out.println("MISMATCH post-remove lookup at (" + x + "," + z + ")");
                    }
                }
            }
        }

        // 2. Boundary long keys and randomized fuzz
        long[] edgeKeys = { 0L, 1L, -1L, Long.MIN_VALUE, Long.MAX_VALUE, 0x00000000FFFFFFFFL, 0xFFFFFFFF00000000L };
        LongHashMap<String> edgeMap = new LongHashMap<String>();
        Map<Long, String> edgeRef = new HashMap<Long, String>();
        for (int op = 0; op < 50000; ++op) {
            long k = (op % 7 == 0) ? edgeKeys[rng.nextInt(edgeKeys.length)]
                    : ((op % 3 == 0) ? ChunkCoordIntPair.chunkXZ2Int(rng.nextInt(40) - 20, rng.nextInt(40) - 20)
                            : rng.nextLong());
            int action = rng.nextInt(4);
            if (action == 0) {
                String v = (op % 13 == 0) ? null : ("v" + op);
                edgeMap.add(k, v);
                edgeRef.put(Long.valueOf(k), v);
            } else if (action == 1) {
                String got = edgeMap.remove(k);
                String exp = edgeRef.remove(Long.valueOf(k));
                ++checks;
                if (got == null ? exp != null : !got.equals(exp)) {
                    ++failures;
                    System.out.println("MISMATCH fuzz remove op=" + op);
                }
            } else if (action == 2) {
                String got = edgeMap.getValueByKey(k);
                String exp = edgeRef.get(Long.valueOf(k));
                ++checks;
                if (got == null ? exp != null : !got.equals(exp)) {
                    ++failures;
                    System.out.println("MISMATCH fuzz get op=" + op);
                }
            } else {
                ++checks;
                if (edgeMap.containsItem(k) != edgeRef.containsKey(Long.valueOf(k))
                        || edgeMap.getNumHashElements() != edgeRef.size()) {
                    ++failures;
                    System.out.println("MISMATCH fuzz contains/size op=" + op);
                }
            }
        }

        System.out.println("checks=" + checks + " failures=" + failures);
        if (failures != 0) {
            throw new AssertionError("LongHashMap behaviour changed");
        }
    }
}
