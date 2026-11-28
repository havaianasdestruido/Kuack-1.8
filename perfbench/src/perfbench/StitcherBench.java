package perfbench;

import java.util.Random;
import net.lax1dude.eaglercraft.v1_8.minecraft.EaglerTextureAtlasSprite;
import net.minecraft.client.renderer.texture.Stitcher;

/**
 * Benchmarks the REAL production net.minecraft.client.renderer.texture.Stitcher (with Slot
 * maxFreeWidth/maxFreeHeight subtree pruning) vs verbatim vanilla Stitcher on realistic texture
 * atlases (uniform 16x16 vanilla block/item sprites and mixed-size resource packs).
 */
public class StitcherBench {
    static volatile long blackhole;

    public static void main(String[] args) {
        int[] counts = { 256, 700, 1500, 3000 };

        // Warmup
        EaglerTextureAtlasSprite[] warm = buildSprites(512, true);
        for (int w = 0; w < 15; ++w) {
            blackhole += runVanilla(warm);
            blackhole += runPatched(warm);
        }

        BenchUtil.header("Stitcher.doStitch() uniform 16x16 sprites (vanilla Minecraft atlas shape)");
        System.out.printf("  %7s %16s %16s %10s%n", "sprites", "vanilla ms", "patched ms", "speedup");
        for (int n : counts) {
            EaglerTextureAtlasSprite[] sprites = buildSprites(n, true);
            int reps = Math.max(3, 60 / Math.max(1, n / 256));
            long[] before = new long[9], after = new long[9];
            for (int t = 0; t < 9; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) blackhole += runVanilla(sprites);
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 9; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) blackhole += runPatched(sprites);
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e6;
            double ma = (double) BenchUtil.median(after) / reps / 1e6;
            System.out.printf("  %7d %16.3f %16.3f %9.2fx%n", n, mb, ma, mb / ma);
        }

        BenchUtil.header("Stitcher.doStitch() mixed sprite sizes (16/32/64/non-square resource pack)");
        System.out.printf("  %7s %16s %16s %10s%n", "sprites", "vanilla ms", "patched ms", "speedup");
        for (int n : counts) {
            EaglerTextureAtlasSprite[] sprites = buildSprites(n, false);
            int reps = Math.max(3, 60 / Math.max(1, n / 256));
            long[] before = new long[9], after = new long[9];
            for (int t = 0; t < 9; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) blackhole += runVanilla(sprites);
                before[t] = System.nanoTime() - t0;
            }
            for (int t = 0; t < 9; ++t) {
                long t0 = System.nanoTime();
                for (int r = 0; r < reps; ++r) blackhole += runPatched(sprites);
                after[t] = System.nanoTime() - t0;
            }
            double mb = (double) BenchUtil.median(before) / reps / 1e6;
            double ma = (double) BenchUtil.median(after) / reps / 1e6;
            System.out.printf("  %7d %16.3f %16.3f %9.2fx%n", n, mb, ma, mb / ma);
        }

        System.out.println("  blackhole " + blackhole);
    }

    static EaglerTextureAtlasSprite[] buildSprites(int n, boolean uniform) {
        Random rng = new Random(12345L);
        int[] dims = { 16, 16, 16, 16, 16, 32, 32, 48, 64 };
        EaglerTextureAtlasSprite[] out = new EaglerTextureAtlasSprite[n];
        for (int i = 0; i < n; ++i) {
            int w = uniform ? 16 : dims[rng.nextInt(dims.length)];
            int h = uniform ? 16 : dims[rng.nextInt(dims.length)];
            out[i] = VerifyStitcher.makeSprite("block_" + i, w, h);
        }
        return out;
    }

    static long runVanilla(EaglerTextureAtlasSprite[] sprites) {
        VerifyStitcher.VanillaStitcher s = new VerifyStitcher.VanillaStitcher(4096, 4096, true, 0, 4);
        for (int i = 0; i < sprites.length; ++i) s.addSprite(sprites[i]);
        s.doStitch();
        return s.getCurrentWidth() + s.getCurrentHeight();
    }

    static long runPatched(EaglerTextureAtlasSprite[] sprites) {
        Stitcher s = new Stitcher(4096, 4096, true, 0, 4);
        for (int i = 0; i < sprites.length; ++i) s.addSprite(sprites[i]);
        s.doStitch();
        return s.getCurrentWidth() + s.getCurrentHeight();
    }
}
