package perfbench;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.util.LongHashMap;
import net.minecraft.world.ChunkCoordIntPair;

/**
 * Differential test for ChunkProviderClient.chunkListing changing from ArrayList to LinkedHashSet:
 * verifies identical chunkMapping/chunkListing state, identical getLoadedChunkCount() / makeString()
 * counts, identical unloadQueuedChunks() iteration order, and identical behaviour on duplicate-coord
 * reloads and missing-chunk (blankChunk) unloads.
 */
public class VerifyClientChunkUnload {

    static final class StubChunk {
        final int x, z;
        final boolean empty;
        int unloads;

        StubChunk(int x, int z, boolean empty) {
            this.x = x;
            this.z = z;
            this.empty = empty;
        }
        // Identity equals/hashCode, matching net.minecraft.world.chunk.Chunk
    }

    public static void main(String[] args) {
        Random rng = new Random(0xC11E7002L);
        long checks = 0, failures = 0;

        for (int trial = 0; trial < 2000; ++trial) {
            StubChunk blankA = new StubChunk(0, 0, true);
            StubChunk blankB = new StubChunk(0, 0, true);
            LongHashMap<StubChunk> mapA = new LongHashMap<StubChunk>();
            LongHashMap<StubChunk> mapB = new LongHashMap<StubChunk>();
            List<StubChunk> listA = new ArrayList<StubChunk>();
            Set<StubChunk> setB = new LinkedHashSet<StubChunk>();

            int ops = 1 + rng.nextInt(150);
            int span = 12;
            for (int op = 0; op < ops; ++op) {
                int kind = rng.nextInt(5);
                int cx = rng.nextInt(span) - span / 2;
                int cz = rng.nextInt(span) - span / 2;
                long key = ChunkCoordIntPair.chunkXZ2Int(cx, cz);

                if (kind == 0 || kind == 1) { // loadChunk
                    StubChunk chA = new StubChunk(cx, cz, false);
                    StubChunk chB = new StubChunk(cx, cz, false);
                    mapA.add(key, chA);
                    listA.add(chA);
                    mapB.add(key, chB);
                    setB.add(chB);
                } else if (kind == 2 || kind == 3) { // unloadChunk (including absent coords -> blankChunk)
                    StubChunk chA = mapA.getValueByKey(key);
                    if (chA == null) chA = blankA;
                    if (!chA.empty) chA.unloads++;
                    mapA.remove(key);
                    listA.remove(chA);

                    StubChunk chB = mapB.getValueByKey(key);
                    if (chB == null) chB = blankB;
                    if (!chB.empty) chB.unloads++;
                    mapB.remove(key);
                    if (chB != blankB) {
                        setB.remove(chB);
                    }
                } else { // unloadQueuedChunks iteration order + counts
                    ++checks;
                    if (listA.size() != setB.size()
                            || mapA.getNumHashElements() != mapB.getNumHashElements()) {
                        ++failures;
                        System.out.println("MISMATCH size at trial " + trial);
                    }
                    int idx = 0;
                    for (StubChunk chB : setB) {
                        StubChunk chA = listA.get(idx++);
                        ++checks;
                        if (chA.x != chB.x || chA.z != chB.z || chA.unloads != chB.unloads) {
                            ++failures;
                            System.out.println("MISMATCH order at trial " + trial + " idx=" + (idx - 1));
                            break;
                        }
                    }
                }
            }

            ++checks;
            if (listA.size() != setB.size()) {
                ++failures;
                System.out.println("MISMATCH final size at trial " + trial);
            }
            int idx = 0;
            for (StubChunk chB : setB) {
                StubChunk chA = listA.get(idx++);
                if (chA.x != chB.x || chA.z != chB.z) {
                    ++failures;
                    System.out.println("MISMATCH final order at trial " + trial);
                    break;
                }
            }
        }

        System.out.println("checks=" + checks + " failures=" + failures);
        if (failures != 0) {
            throw new AssertionError("ChunkProviderClient.chunkListing behaviour changed");
        }
    }
}
