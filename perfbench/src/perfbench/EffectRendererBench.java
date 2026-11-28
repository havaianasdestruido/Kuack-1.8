package perfbench;

import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;

/**
 * Benchmarks the REAL production net.minecraft.client.particle.EffectRenderer vs verbatim vanilla
 * ArrayList EffectRenderer across all three algorithmic bottlenecks (pre-allocating particles outside
 * the timed region so Entity.<init> setup cost never pollutes the measurements):
 *  (1) updateEffects() dead-particle removal: O(N * D) ArrayList.removeAll(ArrayList) vs O(N + D)
 *  (2) addEffect() cap eviction at maxParticles=4000: O(S * M) ArrayList.remove(0) vs O(S) ring buffer
 *  (3) moveToAlphaLayer() on newly constructed firework/spell particles: O(S * N) vs O(S)
 */
public class EffectRendererBench {
    static volatile long blackhole;

    static final class BenchParticle extends EntityFX {
        final int layer;
        boolean dieNextTick;

        BenchParticle(int layer, float alpha) {
            super(null, 0.0D, 0.0D, 0.0D);
            this.layer = layer;
            this.particleAlpha = alpha;
        }

        @Override
        public int getFXLayer() {
            return this.layer;
        }

        @Override
        public void onUpdate() {
            if (this.dieNextTick) {
                this.isDead = true;
            }
        }
    }

    public static void main(String[] args) {
        BenchParticle[] livePool = pool(4000);
        BenchParticle[] extraPool = pool(2000);
        BenchParticle[] unaddedPool = pool(200);

        // Warmup
        VerifyEffectRenderer.VanillaEffectRenderer warmRef = new VerifyEffectRenderer.VanillaEffectRenderer(4000);
        EffectRenderer warmReal = new EffectRenderer(null, null);
        for (int w = 0; w < 50; ++w) {
            setupTick(warmRef, livePool, 512, 128);
            warmRef.updateEffects();
            setupTick(warmReal, livePool, 512, 128);
            warmReal.updateEffects();
        }
        blackhole += warmRef.fxLayers[0][1].size() + warmReal.getStatistics().length();

        // 1. updateEffects() dead-particle removal across layer sizes N (D = N/4 dying)
        BenchUtil.header("EffectRenderer.updateEffects() dead-particle removal (D = N/4 dying)");
        System.out.printf("  %6s %6s %16s %16s %10s%n", "N", "D", "vanilla us", "patched us", "speedup");
        int[] tickSizes = { 128, 512, 1024, 2048, 4000 };
        VerifyEffectRenderer.VanillaEffectRenderer refEr = new VerifyEffectRenderer.VanillaEffectRenderer(4000);
        EffectRenderer realEr = new EffectRenderer(null, null);
        for (int n : tickSizes) {
            int d = n / 4;
            int reps = Math.max(20, 600 / Math.max(1, (n * d) / 8192));
            long[] before = new long[11], after = new long[11];
            for (int t = 0; t < 11; ++t) {
                long accNs = 0;
                for (int r = 0; r < reps; ++r) {
                    setupTick(refEr, livePool, n, d);
                    long t0 = System.nanoTime();
                    refEr.updateEffects();
                    accNs += System.nanoTime() - t0;
                    blackhole += refEr.fxLayers[0][1].size();
                }
                before[t] = accNs;
            }
            for (int t = 0; t < 11; ++t) {
                long accNs = 0;
                for (int r = 0; r < reps; ++r) {
                    setupTick(realEr, livePool, n, d);
                    long t0 = System.nanoTime();
                    realEr.updateEffects();
                    accNs += System.nanoTime() - t0;
                    blackhole += realEr.hasParticlesInAlphaLayer() ? 1 : 0;
                }
                after[t] = accNs;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  %6d %6d %16.2f %16.2f %9.2fx%n", n, d, mb, ma, mb / ma);
        }

        // 1b. Steady-state D = 0 tick (no particles dying)
        BenchUtil.header("EffectRenderer.updateEffects() steady-state (N=4000, D=0 dying)");
        {
            int n = 4000, reps = 200;
            setupTick(refEr, livePool, n, 0);
            setupTick(realEr, livePool, n, 0);
            for (int w = 0; w < 20; ++w) {
                refEr.updateEffects();
                realEr.updateEffects();
            }
            long[] before = new long[11], after = new long[11];
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) refEr.updateEffects();
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) realEr.updateEffects();
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  N=4000 D=0: vanilla %.2f us   patched %.2f us   %.2fx%n", mb, ma, mb / ma);
        }

        // 2. addEffect() at cap (4000 particles): S new spawns evicting oldest
        BenchUtil.header("EffectRenderer.addEffect() at cap (maxParticles=4000, S spawns/tick)");
        System.out.printf("  %6s %16s %16s %10s%n", "S", "vanilla us", "patched us", "speedup");
        int[] spawnCounts = { 32, 128, 512, 2000 };
        refEr.clearEffects();
        realEr.clearEffects(null);
        for (int i = 0; i < 4000; ++i) {
            livePool[i].isDead = false;
            livePool[i].dieNextTick = false;
            refEr.addEffect(livePool[i]);
            realEr.addEffect(livePool[i]);
        }
        for (int w = 0; w < 50; ++w) {
            for (int i = 0; i < 64; ++i) {
                refEr.addEffect(extraPool[i]);
                realEr.addEffect(extraPool[i]);
            }
        }
        for (int s : spawnCounts) {
            int reps = Math.max(40, 4000 / Math.max(1, s / 32));
            long[] before = new long[11], after = new long[11];
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) {
                    for (int i = 0; i < s; ++i) refEr.addEffect(extraPool[i]);
                }
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) {
                    for (int i = 0; i < s; ++i) realEr.addEffect(extraPool[i]);
                }
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  %6d %16.2f %16.2f %9.2fx%n", s, mb, ma, mb / ma);
        }

        // 3. Pre-add moveToAlphaLayer() (firework spark / ambient potion particle creation)
        BenchUtil.header("EffectRenderer.moveToAlphaLayer() on S=200 newly created particles with N live");
        System.out.printf("  %6s %16s %16s %10s%n", "N", "vanilla us", "patched us", "speedup");
        for (int n : tickSizes) {
            refEr.clearEffects();
            realEr.clearEffects(null);
            for (int i = 0; i < n; ++i) {
                refEr.addEffect(livePool[i]);
                realEr.addEffect(livePool[i]);
            }
            int s = unaddedPool.length;
            int reps = Math.max(40, 2000 / Math.max(1, n / 128));
            for (int w = 0; w < 20; ++w) {
                for (int i = 0; i < s; ++i) {
                    refEr.moveToAlphaLayer(unaddedPool[i]);
                    realEr.moveToAlphaLayer(unaddedPool[i]);
                }
            }
            long[] before = new long[11], after = new long[11];
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) {
                    for (int i = 0; i < s; ++i) refEr.moveToAlphaLayer(unaddedPool[i]);
                }
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 11; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) {
                    for (int i = 0; i < s; ++i) realEr.moveToAlphaLayer(unaddedPool[i]);
                }
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e3;
            double ma = (double) BenchUtil.median(after) / reps / 1e3;
            System.out.printf("  %6d %16.2f %16.2f %9.2fx%n", n, mb, ma, mb / ma);
        }

        System.out.println("  blackhole " + blackhole);
    }

    static BenchParticle[] pool(int n) {
        BenchParticle[] arr = new BenchParticle[n];
        for (int i = 0; i < n; ++i) arr[i] = new BenchParticle(0, 1.0F);
        return arr;
    }

    static void setupTick(VerifyEffectRenderer.VanillaEffectRenderer er, BenchParticle[] pool, int n, int d) {
        er.clearEffects();
        for (int i = 0; i < n; ++i) {
            BenchParticle p = pool[i];
            p.isDead = false;
            p.dieNextTick = (i < d);
            er.addEffect(p);
        }
    }

    static void setupTick(EffectRenderer er, BenchParticle[] pool, int n, int d) {
        er.clearEffects(null);
        for (int i = 0; i < n; ++i) {
            BenchParticle p = pool[i];
            p.isDead = false;
            p.dieNextTick = (i < d);
            er.addEffect(p);
        }
    }
}
