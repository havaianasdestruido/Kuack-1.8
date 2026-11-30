package perfbench;

import java.lang.management.ManagementFactory;

import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.ViewFrustum;
import net.minecraft.client.renderer.chunk.IRenderChunkFactory;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Benchmarks the REAL production {@code net.minecraft.client.renderer.ViewFrustum.updateChunkPositions}
 * (called from RenderGlobal.setupTerrain every time the view entity moves more than 4 blocks or
 * changes chunk) against a verbatim copy of the pre-patch implementation, which allocated a fresh
 * BlockPos for every one of the (2R+1)^2 * 16 render-chunk slots on every call.
 *
 * Reports both wall time (median of N trials) and bytes allocated per call, measured with
 * {@code com.sun.management.ThreadMXBean.getThreadAllocatedBytes} on HotSpot.
 */
public class ViewFrustumBench {
    static volatile Object blackhole;

    /** Plain RenderChunk factory: avoids ListedRenderChunk's display-list allocation. */
    static final IRenderChunkFactory FACTORY = new IRenderChunkFactory() {
        public RenderChunk makeRenderChunk(World worldIn, RenderGlobal globalRenderer, BlockPos pos,
                int index) {
            return new RenderChunk(worldIn, globalRenderer, pos, index);
        }
    };

    static ViewFrustum newFrustum(int renderDistanceChunks) {
        return new ViewFrustum(null, renderDistanceChunks, null, FACTORY);
    }

    /** ViewFrustum.setCountChunksXYZ always uses countChunksY = 16. */
    static int countChunksX(ViewFrustum frustum) {
        return (int) Math.round(Math.sqrt(frustum.renderChunks.length / 16.0D));
    }

    /** Verbatim copy of ViewFrustum.func_178157_a. */
    static int func_178157_a(int parInt1, int parInt2, int parInt3) {
        int i = parInt3 * 16;
        int j = i - parInt1 + parInt2 / 2;
        if (j < 0) {
            j -= parInt2 - 1;
        }

        return i - j / parInt2 * parInt2;
    }

    /**
     * Verbatim copy of the pre-patch ViewFrustum.updateChunkPositions body (the private/protected
     * fields are passed in because the bench lives in another package).
     */
    static void vanillaUpdateChunkPositions(RenderChunk[] renderChunks, int countChunksX, int countChunksY,
            int countChunksZ, double viewEntityX, double viewEntityZ) {
        int i = MathHelper.floor_double(viewEntityX) - 8;
        int j = MathHelper.floor_double(viewEntityZ) - 8;
        int k = countChunksX * 16;

        for (int l = 0; l < countChunksX; ++l) {
            int i1 = func_178157_a(i, k, l);

            for (int j1 = 0; j1 < countChunksZ; ++j1) {
                int k1 = func_178157_a(j, k, j1);

                for (int l1 = 0; l1 < countChunksY; ++l1) {
                    int i2 = l1 * 16;
                    RenderChunk renderchunk = renderChunks[(j1 * countChunksY + l1) * countChunksX + l];
                    BlockPos blockpos = new BlockPos(i1, i2, k1);
                    if (!blockpos.equals(renderchunk.getPosition())) {
                        renderchunk.setPosition(blockpos);
                    }
                }
            }
        }
    }

    private static final com.sun.management.ThreadMXBean ALLOC = (com.sun.management.ThreadMXBean) ManagementFactory
            .getThreadMXBean();

    static long allocatedBytes() {
        return ALLOC.getThreadAllocatedBytes(Thread.currentThread().getId());
    }

    interface Workload {
        double x(int call);
    }

    public static void main(String[] args) {
        System.out.println("=== ViewFrustumBench: updateChunkPositions, vanilla (BlockPos per slot) vs patched ===");
        System.out.println("  steady state: camera walks +5 blocks in X per call (RenderGlobal's >4 block trigger)");
        run(new Workload() {
            public double x(int call) {
                return 1000.0D + call * 5.0D;
            }
        }, 0.0D);
        System.out.println();
        System.out.println("  worst case: camera alternates between two positions 1000 blocks apart (every slot moves)");
        run(new Workload() {
            public double x(int call) {
                return (call & 1) * 1000.0D;
            }
        }, 0.0D);
    }

    static void run(Workload workload, double z) {
        int[] radii = { 4, 8, 12, 16 };
        int calls = 64;
        int trials = 15;
        for (int r : radii) {
            ViewFrustum vanilla = newFrustum(r);
            ViewFrustum patched = newFrustum(r);
            int cx = countChunksX(vanilla);
            int slots = vanilla.renderChunks.length;
            vanillaUpdateChunkPositions(vanilla.renderChunks, cx, 16, cx, 0.0D, z);
            patched.updateChunkPositions(0.0D, z);

            for (int i = 0; i < 256; ++i) {
                vanillaUpdateChunkPositions(vanilla.renderChunks, cx, 16, cx, workload.x(i), z);
                patched.updateChunkPositions(workload.x(i), z);
            }

            long[] vanillaNs = new long[trials];
            long[] patchedNs = new long[trials];
            long[] vanillaAlloc = new long[trials];
            long[] patchedAlloc = new long[trials];
            for (int t = 0; t < trials; ++t) {
                long a0 = allocatedBytes();
                long t0 = System.nanoTime();
                for (int i = 0; i < calls; ++i) {
                    vanillaUpdateChunkPositions(vanilla.renderChunks, cx, 16, cx, workload.x(256 + t * calls + i), z);
                }
                long t1 = System.nanoTime();
                vanillaAlloc[t] = (allocatedBytes() - a0) / calls;
                vanillaNs[t] = (t1 - t0) / calls;

                long a1 = allocatedBytes();
                long t2 = System.nanoTime();
                for (int i = 0; i < calls; ++i) {
                    patched.updateChunkPositions(workload.x(256 + t * calls + i), z);
                }
                long t3 = System.nanoTime();
                patchedAlloc[t] = (allocatedBytes() - a1) / calls;
                patchedNs[t] = (t3 - t2) / calls;
                blackhole = patched.renderChunks[0].getPosition();
            }

            long vMed = BenchUtil.median(vanillaNs);
            long pMed = BenchUtil.median(patchedNs);
            System.out.printf("  R=%2d (%6d slots): vanilla %9.1f us/call -> patched %9.1f us/call (%.2fx);"
                    + " allocated %,9d -> %,8d B/call (%.1fx less)%n",
                    r, slots, vMed / 1e3, pMed / 1e3, (double) vMed / Math.max(1L, pMed),
                    BenchUtil.median(vanillaAlloc), BenchUtil.median(patchedAlloc),
                    (double) BenchUtil.median(vanillaAlloc) / Math.max(1L, BenchUtil.median(patchedAlloc)));
        }
    }
}
