package net.minecraft.client.renderer.entityculling;

import net.minecraft.util.MathHelper;

/**
 * Synchronous, allocation-free voxel line-of-sight test used by native Entity
 * Culling. It re-implements the core of tr7zw/EntityCulling's occlusion check
 * (https://github.com/tr7zw/EntityCulling) as a single-threaded Amanatides-Woo
 * 3D DDA, so it runs on the render thread without a background worker
 * (EaglercraftX is single-threaded and compiled to JavaScript via TeaVM).
 *
 * <p>{@link #isVisible} returns {@code true} when the target point is visible
 * from the origin, i.e. no opaque block lies strictly between them. The origin
 * and target blocks themselves are never treated as occluders, so an object
 * sharing its block with the camera (or standing inside a non-opaque block) is
 * never culled by this test.
 */
public final class CullingRay {

    private CullingRay() {
    }

    /** Hard cap on the number of cells traversed, guarding against float pathologies. */
    private static final int MAX_STEPS = 2048;

    public static boolean isVisible(BlockOcclusion access, double ox, double oy, double oz, double tx, double ty,
            double tz) {
        double dx = tx - ox;
        double dy = ty - oy;
        double dz = tz - oz;
        if (dx * dx + dy * dy + dz * dz < 1.0E-8D) {
            return true; // origin and target coincide
        }

        int x = MathHelper.floor_double(ox);
        int y = MathHelper.floor_double(oy);
        int z = MathHelper.floor_double(oz);
        int ex = MathHelper.floor_double(tx);
        int ey = MathHelper.floor_double(ty);
        int ez = MathHelper.floor_double(tz);

        // Origin and target share a block -> nothing between them can occlude.
        if (x == ex && y == ey && z == ez) {
            return true;
        }

        int stepX = dx > 0.0D ? 1 : -1;
        int stepY = dy > 0.0D ? 1 : -1;
        int stepZ = dz > 0.0D ? 1 : -1;

        // tMax*: ray parameter at which we cross the next grid plane on each axis.
        // tDelta*: ray parameter between consecutive grid planes on each axis.
        double tMaxX = (stepX > 0) ? ((double) (x + 1) - ox) / dx : (ox - (double) x) / -dx;
        double tMaxY = (stepY > 0) ? ((double) (y + 1) - oy) / dy : (oy - (double) y) / -dy;
        double tMaxZ = (stepZ > 0) ? ((double) (z + 1) - oz) / dz : (oz - (double) z) / -dz;

        double tDeltaX = dx == 0.0D ? Double.POSITIVE_INFINITY : Math.abs(1.0D / dx);
        double tDeltaY = dy == 0.0D ? Double.POSITIVE_INFINITY : Math.abs(1.0D / dy);
        double tDeltaZ = dz == 0.0D ? Double.POSITIVE_INFINITY : Math.abs(1.0D / dz);

        for (int guard = 0; guard < MAX_STEPS; ++guard) {
            // Advance to the next cell along the earliest-crossed axis.
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    x += stepX;
                    tMaxX += tDeltaX;
                } else {
                    z += stepZ;
                    tMaxZ += tDeltaZ;
                }
            } else {
                if (tMaxY < tMaxZ) {
                    y += stepY;
                    tMaxY += tDeltaY;
                } else {
                    z += stepZ;
                    tMaxZ += tDeltaZ;
                }
            }

            // Reached the target block: the target is never its own occluder.
            if (x == ex && y == ey && z == ez) {
                return true;
            }
            // All axis crossings are past the target: the line has ended.
            if (tMaxX > 1.0D && tMaxY > 1.0D && tMaxZ > 1.0D) {
                return true;
            }
            if (access.isOpaque(x, y, z)) {
                return false; // opaque block strictly between camera and target
            }
        }
        return true;
    }

}
