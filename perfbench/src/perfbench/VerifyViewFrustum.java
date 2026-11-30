package perfbench;

import java.util.Random;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.chunk.IRenderChunkFactory;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;

import net.minecraft.client.renderer.ViewFrustum;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.util.BlockPos;

/**
 * Differential test of the REAL production ViewFrustum.updateChunkPositions against a verbatim copy
 * of the pre-patch implementation (which built a new BlockPos for all (2R+1)^2 * 16 slots and
 * compared it with Vec3i.equals). Both run the same camera sequence on identical frustums; every
 * render chunk position is compared after every call.
 *
 * Covers: first call from the freshly constructed (0,0,0) state, sequential walking, sprint/fly
 * speed steps, chunk boundary crossings, negative world coordinates, fractional camera positions,
 * near-border magnitudes and randomized jumps.
 */
public class VerifyViewFrustum {
    static long checks;
    static long failures;
    static List<Integer> trace;

    static final class TracedChunk extends RenderChunk {
        final int slot;
        TracedChunk(World w, RenderGlobal g, BlockPos p, int i) {
            super(w, g, p, i);
            slot = i;
        }
        public void setPosition(BlockPos p) {
            if (trace != null) trace.add(slot);
            super.setPosition(p);
        }
    }

    static final IRenderChunkFactory FACTORY = new IRenderChunkFactory() {
        public RenderChunk makeRenderChunk(World w, RenderGlobal g, BlockPos p, int i) {
            return new TracedChunk(w, g, p, i);
        }
    };

    static void update(ViewFrustum a, ViewFrustum b, int cx, double x, double z) {
        List<Integer> oldTrace = new ArrayList<Integer>();
        List<Integer> newTrace = new ArrayList<Integer>();
        trace = oldTrace;
        ViewFrustumBench.vanillaUpdateChunkPositions(a.renderChunks, cx, 16, cx, x, z);
        trace = newTrace;
        b.updateChunkPositions(x, z);
        trace = null;
        ++checks;
        if (!oldTrace.equals(newTrace)) {
            ++failures;
            if (failures <= 10) System.out.println("setPosition call order differs at " + x + ", " + z);
        }
    }

    public static void main(String[] args) {
        System.out.println("=== VerifyViewFrustum: updateChunkPositions patched vs vanilla ===");
        int[] radii = { 2, 4, 8, 12, 16 };
        Random rng = new Random(20261130L);
        for (int r : radii) {
            ViewFrustum vanilla = new ViewFrustum(null, r, null, FACTORY);
            ViewFrustum patched = new ViewFrustum(null, r, null, FACTORY);
            int cx = ViewFrustumBench.countChunksX(vanilla);

            compare(r, vanilla, patched);

            // Repeated identical input must not trigger setPosition a second time.
            update(vanilla, patched, cx, 0, 0);
            update(vanilla, patched, cx, 0, 0);
            compare(r, vanilla, patched);

            // 1. plain walking in X and Z
            for (int i = 0; i < 64; ++i) {
                double x = i * 5.0D;
                double z = i * 3.0D;
                update(vanilla, patched, cx, x, z);
                compare(r, vanilla, patched);
            }

            // 2. negative coordinates / walking backwards across the origin
            for (int i = 0; i < 64; ++i) {
                double x = 512.0D - i * 7.0D;
                double z = -300.0D - i * 11.0D;
                update(vanilla, patched, cx, x, z);
                compare(r, vanilla, patched);
            }

            // 3. fractional camera positions exactly on chunk seams
            for (int i = -32; i <= 32; ++i) {
                double x = i * 16.0D + 0.5D;
                double z = i * 16.0D - 8.0D;
                update(vanilla, patched, cx, x, z);
                compare(r, vanilla, patched);
            }

            // 4. near-border magnitudes (wrap arithmetic edge)
            for (int i = 0; i < 32; ++i) {
                double x = 29999984.0D - i * 4096.0D;
                double z = -29999984.0D + i * 4096.0D;
                update(vanilla, patched, cx, x, z);
                compare(r, vanilla, patched);
            }

            // 5. randomized jumps (teleports, respawn, dimension change)
            for (int i = 0; i < 256; ++i) {
                double x = (rng.nextDouble() - 0.5D) * 60000.0D;
                double z = (rng.nextDouble() - 0.5D) * 60000.0D;
                update(vanilla, patched, cx, x, z);
                compare(r, vanilla, patched);
            }

            System.out.printf("  R=%2d: %6d render chunks x %4d states compared%n", r,
                    vanilla.renderChunks.length, 2 + 64 + 64 + 65 + 32 + 256);
        }

        System.out.println();
        System.out.println("checks: " + checks + "   failures: " + failures);
        if (failures != 0) {
            System.out.println("FAILED: patched updateChunkPositions diverges from the vanilla implementation.");
            System.exit(1);
        }
        System.out.println("OK: positions, bounds, facings and setPosition call order match.");
    }

    static void compare(int r, ViewFrustum vanilla, ViewFrustum patched) {
        RenderChunk[] a = vanilla.renderChunks;
        RenderChunk[] b = patched.renderChunks;
        for (int i = 0; i < a.length; ++i) {
            BlockPos pa = a[i].getPosition();
            BlockPos pb = b[i].getPosition();
            ++checks;
            if (pa == null || pb == null || pa.getX() != pb.getX() || pa.getY() != pb.getY()
                    || pa.getZ() != pb.getZ()) {
                ++failures;
                if (failures <= 10) {
                    System.out.printf("  MISMATCH R=%d slot %d: vanilla %s patched %s%n", r, i, pa, pb);
                }
            }
            for (EnumFacing f : EnumFacing._VALUES) {
                ++checks;
                if (!a[i].func_181701_a(f).equals(b[i].func_181701_a(f))) ++failures;
            }
            ++checks;
            if (a[i].boundingBox.minX != b[i].boundingBox.minX || a[i].boundingBox.minY != b[i].boundingBox.minY
                    || a[i].boundingBox.minZ != b[i].boundingBox.minZ || a[i].boundingBox.maxX != b[i].boundingBox.maxX
                    || a[i].boundingBox.maxY != b[i].boundingBox.maxY || a[i].boundingBox.maxZ != b[i].boundingBox.maxZ) ++failures;
        }
    }
}
