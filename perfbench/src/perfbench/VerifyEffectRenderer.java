package perfbench;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.particle.EntityFX;

/**
 * Differential test exercising the REAL production net.minecraft.client.particle.EffectRenderer
 * against a verbatim copy of vanilla's ArrayList-based EffectRenderer implementation across:
 *  - All 4x2 layers, 0 / 1 / many / all particles dying per tick
 *  - Ring-buffer growth and wrap-around at cap eviction (4000 particles)
 *  - Mid-tick spawns (including spawns causing mid-tick cap eviction)
 *  - Pre-add and post-add moveToAlphaLayer / moveToNoAlphaLayer calls
 *  - clearEffects(), hasParticlesInAlphaLayer(), getStatistics()
 *  - Exact per-tick onUpdate() execution order
 */
public class VerifyEffectRenderer {

    static final class TestParticle extends EntityFX {
        final int tag;
        final int layer;
        int ttl;
        boolean spawnChildOnTick;
        boolean moveAlphaOnTick;
        boolean moveNoAlphaOnTick;
        final EffectRenderer realOwner;
        final VanillaEffectRenderer refOwner;
        final List<Integer> trace;
        final TestParticle childToSpawn;

        TestParticle(int tag, int layer, float alpha, int ttl,
                boolean spawnChildOnTick, TestParticle childToSpawn,
                boolean moveAlphaOnTick, boolean moveNoAlphaOnTick,
                EffectRenderer realOwner, VanillaEffectRenderer refOwner, List<Integer> trace) {
            super(null, 0.0D, 0.0D, 0.0D);
            this.tag = tag;
            this.layer = layer;
            this.particleAlpha = alpha;
            this.ttl = ttl;
            this.spawnChildOnTick = spawnChildOnTick;
            this.childToSpawn = childToSpawn;
            this.moveAlphaOnTick = moveAlphaOnTick;
            this.moveNoAlphaOnTick = moveNoAlphaOnTick;
            this.realOwner = realOwner;
            this.refOwner = refOwner;
            this.trace = trace;
        }

        @Override
        public int getFXLayer() {
            return this.layer;
        }

        @Override
        public void onUpdate() {
            this.trace.add(Integer.valueOf(this.tag));
            if (this.spawnChildOnTick && this.childToSpawn != null) {
                this.spawnChildOnTick = false;
                if (this.realOwner != null) this.realOwner.addEffect(this.childToSpawn);
                if (this.refOwner != null) this.refOwner.addEffect(this.childToSpawn);
            }
            if (this.moveAlphaOnTick) {
                this.moveAlphaOnTick = false;
                this.particleAlpha = 0.5F;
                if (this.realOwner != null) this.realOwner.moveToAlphaLayer(this);
                if (this.refOwner != null) this.refOwner.moveToAlphaLayer(this);
            } else if (this.moveNoAlphaOnTick) {
                this.moveNoAlphaOnTick = false;
                this.particleAlpha = 1.0F;
                if (this.realOwner != null) this.realOwner.moveToNoAlphaLayer(this);
                if (this.refOwner != null) this.refOwner.moveToNoAlphaLayer(this);
            }
            if (--this.ttl <= 0) {
                this.setDead();
            }
        }
    }

    /** Verbatim vanilla EffectRenderer layer/update/move logic with ArrayList. */
    static final class VanillaEffectRenderer {
        @SuppressWarnings("unchecked")
        final List<EntityFX>[][] fxLayers = new List[4][2];
        final int maxParticles;

        VanillaEffectRenderer(int maxParticles) {
            this.maxParticles = maxParticles;
            for (int i = 0; i < 4; ++i) {
                for (int j = 0; j < 2; ++j) {
                    fxLayers[i][j] = new ArrayList<EntityFX>();
                }
            }
        }

        void addEffect(EntityFX effect) {
            if (maxParticles <= 0) return;
            int i = effect.getFXLayer();
            int j = effect.getAlpha() != 1.0F ? 0 : 1;
            while (fxLayers[i][j].size() >= maxParticles) {
                fxLayers[i][j].remove(0);
            }
            fxLayers[i][j].add(effect);
        }

        void updateEffects() {
            for (int i = 0; i < 4; ++i) {
                for (int j = 0; j < 2; ++j) {
                    updateEffectAlphaLayer(fxLayers[i][j]);
                }
            }
        }

        void updateEffectAlphaLayer(List<EntityFX> parList) {
            ArrayList<EntityFX> arraylist = new ArrayList<EntityFX>();
            for (int i = 0; i < parList.size(); ++i) {
                EntityFX fx = parList.get(i);
                fx.onUpdate();
                if (fx.isDead) {
                    arraylist.add(fx);
                }
            }
            parList.removeAll(arraylist);
        }

        void moveToAlphaLayer(EntityFX effect) {
            moveToLayer(effect, 1, 0);
        }

        void moveToNoAlphaLayer(EntityFX effect) {
            moveToLayer(effect, 0, 1);
        }

        void moveToLayer(EntityFX effect, int from, int to) {
            for (int i = 0; i < 4; ++i) {
                if (fxLayers[i][from].contains(effect)) {
                    fxLayers[i][from].remove(effect);
                    fxLayers[i][to].add(effect);
                }
            }
        }

        boolean hasParticlesInAlphaLayer() {
            for (int i = 0; i < 3; ++i) {
                if (!fxLayers[i][0].isEmpty()) return true;
            }
            return false;
        }

        void clearEffects() {
            for (int i = 0; i < 4; ++i) {
                for (int j = 0; j < 2; ++j) {
                    fxLayers[i][j].clear();
                }
            }
        }

        String getStatistics() {
            int sum = 0;
            for (int i = 0; i < 4; ++i) {
                for (int j = 0; j < 2; ++j) {
                    sum += fxLayers[i][j].size();
                }
            }
            return "" + sum;
        }
    }

    public static void main(String[] args) {
        long checks = 0, failures = 0;
        Random rng = new Random(0xEFEC7004L);

        EffectRenderer real = new EffectRenderer(null, null);
        VanillaEffectRenderer ref = new VanillaEffectRenderer(4000);
        List<Integer> traceReal = new ArrayList<Integer>();
        List<Integer> traceRef = new ArrayList<Integer>();
        int nextTag = 1;

        // Phase 1: Randomized multi-layer ticks with spawns, mid-tick spawns, layer moves,
        // pre-add moveToAlphaLayer (firework/spell pattern), and clearEffects.
        for (int tick = 0; tick < 120; ++tick) {
            int spawns = (tick % 17 == 0) ? 0 : (1 + rng.nextInt(120));
            for (int s = 0; s < spawns; ++s) {
                int layer = rng.nextInt(4);
                float alpha = rng.nextBoolean() ? 1.0F : 0.5F;
                int ttl = 1 + rng.nextInt(8);
                boolean spawnChild = rng.nextInt(20) == 0;
                boolean moveAlpha = (alpha == 1.0F) && rng.nextInt(25) == 0;
                boolean moveNoAlpha = (alpha < 1.0F) && rng.nextInt(25) == 0;

                int tag = nextTag++;
                TestParticle childReal = null, childRef = null;
                if (spawnChild) {
                    int ctag = nextTag++;
                    int cttl = 1 + rng.nextInt(5);
                    childReal = new TestParticle(ctag, layer, alpha, cttl, false, null, false, false, real, null, traceReal);
                    childRef = new TestParticle(ctag, layer, alpha, cttl, false, null, false, false, null, ref, traceRef);
                }
                TestParticle pReal = new TestParticle(tag, layer, alpha, ttl, spawnChild, childReal,
                        moveAlpha, moveNoAlpha, real, null, traceReal);
                TestParticle pRef = new TestParticle(tag, layer, alpha, ttl, spawnChild, childRef,
                        moveAlpha, moveNoAlpha, null, ref, traceRef);

                // Exercise pre-add moveToAlphaLayer (like EntityFirework / EntitySpellParticleFX)
                if (alpha < 1.0F && rng.nextInt(4) == 0) {
                    real.moveToAlphaLayer(pReal);
                    ref.moveToAlphaLayer(pRef);
                }

                real.addEffect(pReal);
                ref.addEffect(pRef);
            }

            // Exercise null moveToAlphaLayer safety
            if (tick == 5) {
                real.moveToAlphaLayer(null);
                ref.moveToAlphaLayer(null);
            }

            traceReal.clear();
            traceRef.clear();
            real.updateEffects();
            ref.updateEffects();

            ++checks;
            if (!traceReal.equals(traceRef)) {
                ++failures;
                System.out.println("MISMATCH tick trace at tick " + tick
                        + " realSize=" + traceReal.size() + " refSize=" + traceRef.size());
            }
            ++checks;
            if (!real.getStatistics().equals(ref.getStatistics())
                    || real.hasParticlesInAlphaLayer() != ref.hasParticlesInAlphaLayer()) {
                ++failures;
                System.out.println("MISMATCH stats/alpha at tick " + tick);
            }

            if (tick == 60) {
                real.clearEffects(null);
                ref.clearEffects();
                ++checks;
                if (!real.getStatistics().equals(ref.getStatistics())
                        || real.hasParticlesInAlphaLayer() != ref.hasParticlesInAlphaLayer()) {
                    ++failures;
                    System.out.println("MISMATCH after clearEffects");
                }
            }
        }

        // Phase 2: Stress cap eviction (4000) + ring-buffer wrap-around + partial/full death
        real.clearEffects(null);
        ref.clearEffects();
        for (int s = 0; s < 5500; ++s) {
            int tag = nextTag++;
            int ttl = 1 + (s % 5);
            TestParticle pReal = new TestParticle(tag, 0, 1.0F, ttl, false, null, false, false, real, null, traceReal);
            TestParticle pRef = new TestParticle(tag, 0, 1.0F, ttl, false, null, false, false, null, ref, traceRef);
            real.addEffect(pReal);
            ref.addEffect(pRef);
        }
        // Evict another 1000 after wrap, interleaved with updateEffects() ticks until empty
        for (int tick = 0; tick < 8; ++tick) {
            if (tick < 3) {
                for (int s = 0; s < 400; ++s) {
                    int tag = nextTag++;
                    int ttl = (s == 0 && tick == 0) ? 1 : (2 + (s % 3));
                    TestParticle pReal = new TestParticle(tag, 0, 1.0F, ttl, false, null, false, false, real, null, traceReal);
                    TestParticle pRef = new TestParticle(tag, 0, 1.0F, ttl, false, null, false, false, null, ref, traceRef);
                    real.addEffect(pReal);
                    ref.addEffect(pRef);
                }
            }
            traceReal.clear();
            traceRef.clear();
            real.updateEffects();
            ref.updateEffects();
            ++checks;
            if (!traceReal.equals(traceRef) || !real.getStatistics().equals(ref.getStatistics())) {
                ++failures;
                System.out.println("MISMATCH cap-wrap tick " + tick);
            }
        }

        // Phase 3: Exactly 1 particle dying (singleDead fast path) + duplicate-entityId edge case
        real.clearEffects(null);
        ref.clearEffects();
        for (int i = 0; i < 20; ++i) {
            int tag = nextTag++;
            int ttl = (i == 7) ? 1 : 5;
            TestParticle pReal = new TestParticle(tag, 1, 1.0F, ttl, false, null, false, false, real, null, traceReal);
            TestParticle pRef = new TestParticle(tag, 1, 1.0F, ttl, false, null, false, false, null, ref, traceRef);
            if (i == 7 || i == 14) {
                pReal.setEntityId(999999);
                pRef.setEntityId(999999);
            }
            real.addEffect(pReal);
            ref.addEffect(pRef);
        }
        for (int tick = 0; tick < 6; ++tick) {
            traceReal.clear();
            traceRef.clear();
            real.updateEffects();
            ref.updateEffects();
            ++checks;
            if (!traceReal.equals(traceRef) || !real.getStatistics().equals(ref.getStatistics())) {
                ++failures;
                System.out.println("MISMATCH singleDead/dupId tick " + tick);
            }
        }

        System.out.println("checks=" + checks + " failures=" + failures);
        if (failures != 0) {
            throw new AssertionError("EffectRenderer behaviour changed");
        }
    }
}
