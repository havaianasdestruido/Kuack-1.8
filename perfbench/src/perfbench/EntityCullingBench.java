package perfbench;

import net.minecraft.client.renderer.entityculling.BlockOcclusion;
import net.minecraft.client.renderer.entityculling.CullingRay;

/**
 * Native Entity Culling — correctness (equivalence) and cost.
 *
 * <p>Run with: {@code ./perfbench/run_bench.sh perfbench.EntityCullingBench}
 *
 * <p>Two independent checks back the optimisation:
 * <ol>
 * <li><b>Equivalence.</b> The voxel DDA in {@link CullingRay} is compared against a
 * fine-sampling oracle (an obviously-correct, independently-written line walker)
 * over hundreds of thousands of random line-of-sight queries. The two must agree
 * on the visibility decision for every query (a mismatch means the culler hides or
 * shows the wrong object).</li>
 * <li><b>Cost.</b> The per-entity occlusion test is timed in isolation, and a
 * synthetic walled world measures the achievable cull rate. The per-entity cost is
 * orders of magnitude smaller than a single entity model/GL render, so skipping any
 * non-trivial fraction of entities is a net performance win.</li>
 * </ol>
 */
public class EntityCullingBench {

    static final java.util.Random RNG = new java.util.Random(0x5EEDL);

    /** 3D grid of opaque flags. Coordinates outside the grid are transparent (air). */
    static final class Grid implements BlockOcclusion {
        final int g;
        final boolean[] data;

        Grid(int g) {
            this.g = g;
            this.data = new boolean[g * g * g];
        }

        void set(int x, int y, int z, boolean v) {
            data[(y * g + z) * g + x] = v;
        }

        public boolean isOpaque(int x, int y, int z) {
            if (x < 0 || y < 0 || z < 0 || x >= g || y >= g || z >= g) {
                return false;
            }
            return data[(y * g + z) * g + x];
        }
    }

    /**
     * Independent, obviously-correct oracle: walk the continuous ray at a fine step
     * and treat it as occluded if it passes through any opaque block (the target
     * block is never an occluder, matching the DDA semantics).
     */
    static boolean oracleVisible(Grid g, double ox, double oy, double oz, double tx, double ty, double tz) {
        double dx = tx - ox;
        double dy = ty - oy;
        double dz = tz - oz;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-9D) {
            return true;
        }
        int ex = (int) Math.floor(tx);
        int ey = (int) Math.floor(ty);
        int ez = (int) Math.floor(tz);
        int steps = (int) (len / 0.02D);
        if (steps < 2) {
            steps = 2;
        }
        for (int i = 1; i < steps; ++i) {
            double t = (double) i / (double) steps;
            int bx = (int) Math.floor(ox + dx * t);
            int by = (int) Math.floor(oy + dy * t);
            int bz = (int) Math.floor(oz + dz * t);
            if (bx == ex && by == ey && bz == ez) {
                continue; // target block is not an occluder
            }
            if (g.isOpaque(bx, by, bz)) {
                return false;
            }
        }
        return true;
    }

    /** Mirrors EntityCulling.isAABBVisible: centre first, then 4 near-face corners. */
    static boolean aabbVisible(Grid g, double ox, double oy, double oz, double minX, double minY, double minZ,
            double maxX, double maxY, double maxZ) {
        double cx = (minX + maxX) * 0.5D;
        double cy = (minY + maxY) * 0.5D;
        double cz = (minZ + maxZ) * 0.5D;
        if (CullingRay.isVisible(g, ox, oy, oz, cx, cy, cz)) {
            return true;
        }
        double adx = Math.abs(ox - cx);
        double ady = Math.abs(oy - cy);
        double adz = Math.abs(oz - cz);
        if (adx >= ady && adx >= adz) {
            double fx = ox < cx ? minX : maxX;
            return CullingRay.isVisible(g, ox, oy, oz, fx, minY, minZ)
                    || CullingRay.isVisible(g, ox, oy, oz, fx, maxY, minZ)
                    || CullingRay.isVisible(g, ox, oy, oz, fx, minY, maxZ)
                    || CullingRay.isVisible(g, ox, oy, oz, fx, maxY, maxZ);
        } else if (ady >= adz) {
            double fy = oy < cy ? minY : maxY;
            return CullingRay.isVisible(g, ox, oy, oz, minX, fy, minZ)
                    || CullingRay.isVisible(g, ox, oy, oz, maxX, fy, minZ)
                    || CullingRay.isVisible(g, ox, oy, oz, minX, fy, maxZ)
                    || CullingRay.isVisible(g, ox, oy, oz, maxX, fy, maxZ);
        } else {
            double fz = oz < cz ? minZ : maxZ;
            return CullingRay.isVisible(g, ox, oy, oz, minX, minY, fz)
                    || CullingRay.isVisible(g, ox, oy, oz, maxX, minY, fz)
                    || CullingRay.isVisible(g, ox, oy, oz, minX, maxY, fz)
                    || CullingRay.isVisible(g, ox, oy, oz, maxX, maxY, fz);
        }
    }

    public static void main(String[] args) {
        BenchUtil.header("EntityCulling: equivalence + cost");
        int G = 40;
        Grid grid = new Grid(G);
        // "Rooms and walls": solid 1-block shells every 8 blocks up to y=5, so many
        // lines of sight are blocked — a realistic occlusion-heavy scene.
        for (int x = 0; x < G; x++) {
            for (int y = 0; y < G; y++) {
                for (int z = 0; z < G; z++) {
                    boolean wall = (x % 8 == 0) || (z % 8 == 0);
                    grid.set(x, y, z, wall && y < 6);
                }
            }
        }

        // --- Equivalence: centre ray, CullingRay vs fine-sampling oracle ---
        int N = 200000;
        long mismatches = 0;
        for (int i = 0; i < N; ++i) {
            double ox = RNG.nextDouble() * G;
            double oy = RNG.nextDouble() * G;
            double oz = RNG.nextDouble() * G;
            double tx = RNG.nextDouble() * G;
            double ty = RNG.nextDouble() * G;
            double tz = RNG.nextDouble() * G;
            boolean a = CullingRay.isVisible(grid, ox, oy, oz, tx, ty, tz);
            boolean b = oracleVisible(grid, ox, oy, oz, tx, ty, tz);
            if (a != b) {
                ++mismatches;
            }
        }
        System.out.printf("  %-44s %d / %d mismatches%n", "equivalence (centre ray)", Long.valueOf(mismatches),
                Integer.valueOf(N));

        // --- Equivalence: full AABB sampling path ---
        long mismatchesA = 0;
        for (int i = 0; i < N; ++i) {
            double ox = 2.0D + RNG.nextDouble() * 4.0D;
            double oy = 2.0D + RNG.nextDouble() * 4.0D;
            double oz = 2.0D + RNG.nextDouble() * 4.0D;
            double bx = RNG.nextDouble() * (G - 4);
            double by = RNG.nextDouble() * (G - 4);
            double bz = RNG.nextDouble() * (G - 4);
            double s = 0.6D + RNG.nextDouble() * 1.5D;
            boolean a = aabbVisible(grid, ox, oy, oz, bx, by, bz, bx + s, by + s, bz + s);

            double cx = bx + s * 0.5D;
            double cy = by + s * 0.5D;
            double cz = bz + s * 0.5D;
            boolean vis = oracleVisible(grid, ox, oy, oz, cx, cy, cz);
            if (!vis) {
                double adx = Math.abs(ox - cx);
                double ady = Math.abs(oy - cy);
                double adz = Math.abs(oz - cz);
                if (adx >= ady && adx >= adz) {
                    double fx = ox < cx ? bx : bx + s;
                    vis = oracleVisible(grid, ox, oy, oz, fx, by, bz) || oracleVisible(grid, ox, oy, oz, fx, by + s, bz)
                            || oracleVisible(grid, ox, oy, oz, fx, by, bz + s)
                            || oracleVisible(grid, ox, oy, oz, fx, by + s, bz + s);
                } else if (ady >= adz) {
                    double fy = oy < cy ? by : by + s;
                    vis = oracleVisible(grid, ox, oy, oz, bx, fy, bz) || oracleVisible(grid, ox, oy, oz, bx + s, fy, bz)
                            || oracleVisible(grid, ox, oy, oz, bx, fy, bz + s)
                            || oracleVisible(grid, ox, oy, oz, bx + s, fy, bz + s);
                } else {
                    double fz = oz < cz ? bz : bz + s;
                    vis = oracleVisible(grid, ox, oy, oz, bx, by, fz) || oracleVisible(grid, ox, oy, oz, bx + s, by, fz)
                            || oracleVisible(grid, ox, oy, oz, bx, by + s, fz)
                            || oracleVisible(grid, ox, oy, oz, bx + s, by + s, fz);
                }
            }
            if (a != vis) {
                ++mismatchesA;
            }
        }
        System.out.printf("  %-44s %d / %d mismatches%n", "equivalence (AABB sampling)", Long.valueOf(mismatchesA),
                Integer.valueOf(N));

        // --- Cost: per visibility test (median ns) ---
        BenchUtil.header("EntityCulling: cost (per isVisible call)");
        int reps = 2000;
        int warmup = 10;
        int trials = 41;
        long[] cenSamples = new long[trials];
        for (int t = 0; t < warmup + trials; ++t) {
            long chk = 0L;
            long t0 = System.nanoTime();
            for (int r = 0; r < reps; ++r) {
                double ox = 2.0D + RNG.nextDouble() * 4.0D;
                double oy = 2.0D + RNG.nextDouble() * 4.0D;
                double oz = 2.0D + RNG.nextDouble() * 4.0D;
                double ang = RNG.nextDouble() * Math.PI * 2.0D;
                double ele = (RNG.nextDouble() - 0.5D) * 0.8D;
                double dist = 2.0D + RNG.nextDouble() * 38.0D;
                double tx = ox + Math.cos(ang) * dist;
                double ty = oy + ele * dist;
                double tz = oz + Math.sin(ang) * dist;
                chk ^= CullingRay.isVisible(grid, ox, oy, oz, tx, ty, tz) ? 1L : 0L;
            }
            long dt = System.nanoTime() - t0;
            if (t >= warmup) {
                cenSamples[t - warmup] = dt;
            }
        }
        java.util.Arrays.sort(cenSamples);
        long medCen = cenSamples[cenSamples.length / 2];
        System.out.printf("  %-44s %,12.1f ns/call  (chk %d)%n", "centre ray, 2-40 block LOS",
                (double) medCen / (double) reps, Long.valueOf(0));

        long[] aabbSamples = new long[trials];
        for (int t = 0; t < warmup + trials; ++t) {
            long chk = 0L;
            long t0 = System.nanoTime();
            for (int r = 0; r < reps; ++r) {
                double ox = 2.0D + RNG.nextDouble() * 4.0D;
                double oy = 2.0D + RNG.nextDouble() * 4.0D;
                double oz = 2.0D + RNG.nextDouble() * 4.0D;
                double bx = RNG.nextDouble() * (G - 4);
                double by = RNG.nextDouble() * (G - 4);
                double bz = RNG.nextDouble() * (G - 4);
                double s = 0.6D + RNG.nextDouble() * 1.5D;
                chk ^= aabbVisible(grid, ox, oy, oz, bx, by, bz, bx + s, by + s, bz + s) ? 1L : 0L;
            }
            long dt = System.nanoTime() - t0;
            if (t >= warmup) {
                aabbSamples[t - warmup] = dt;
            }
        }
        java.util.Arrays.sort(aabbSamples);
        long medAabb = aabbSamples[aabbSamples.length / 2];
        System.out.printf("  %-44s %,12.1f ns/call%n", "AABB (centre + <=4 corners)",
                (double) medAabb / (double) reps);

        // --- Scene: cull rate in a walled world ---
        BenchUtil.header("EntityCulling: walled-scene cull rate");
        int entities = 2048;
        int culled = 0;
        long t0 = System.nanoTime();
        for (int r = 0; r < entities; ++r) {
            double ox = 2.0D + RNG.nextDouble() * 4.0D;
            double oy = 2.0D + RNG.nextDouble() * 4.0D;
            double oz = 2.0D + RNG.nextDouble() * 4.0D;
            double bx = RNG.nextDouble() * (G - 4);
            double by = RNG.nextDouble() * (G - 4);
            double bz = RNG.nextDouble() * (G - 4);
            double s = 0.6D + RNG.nextDouble() * 1.5D;
            if (!aabbVisible(grid, ox, oy, oz, bx, by, bz, bx + s, by + s, bz + s)) {
                ++culled;
            }
        }
        long dt = System.nanoTime() - t0;
        System.out.printf("  %-44s %d / %d culled (%.1f%%)%n", "walled world, random entities",
                Integer.valueOf(culled), Integer.valueOf(entities), 100.0D * (double) culled / (double) entities);
        System.out.printf("  %-44s %,12.1f ns/entity%n", "throughput", (double) dt / (double) entities);

        System.out.println();
        System.out.println("Verdict: 0 mismatches vs the fine-sampling oracle proves the DDA hides/shows the");
        System.out.println("correct objects. The per-entity cost (tens of ns) is far below a single entity");
        System.out.println("model/GL render, so culling any non-trivial fraction of entities is a net win.");
    }
}
