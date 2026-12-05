package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import net.lax1dude.eaglercraft.v1_8.EaglercraftRandom;

/**
 * Pure math helpers for the built-in Xaero's Minimap port.
 *
 * <p>
 * Pixel rotation uses 16.16 fixed point so per-pixel sampling never calls
 * {@code Math.sin}/{@code Math.cos} or {@code Math.sqrt} inside the inner loop
 * (important on both the TeaVM JS and WASM backends).
 */
public final class MinimapMath {

	private MinimapMath() {
	}

	public static final int FIXED_SHIFT = 16;
	public static final int FIXED_ONE = 1 << FIXED_SHIFT;

	public static int toFixed(float f) {
		return Math.round(f * (float) FIXED_ONE);
	}

	public static float clamp(float v, float min, float max) {
		return v < min ? min : (v > max ? max : v);
	}

	public static int clamp(int v, int min, int max) {
		return v < min ? min : (v > max ? max : v);
	}

	public static float clampF(float v, float min, float max) {
		return v < min ? min : (v > max ? max : v);
	}

	public static int lerp(int a, int b, int t256) {
		return a + (((b - a) * t256 + 128) >> 8);
	}

	/** Multiplies 0xRRGGBB by a 0..256 brightness factor, clamping per channel. */
	public static int shadeRGB(int rgb, int bright256) {
		int r = ((rgb >> 16) & 0xFF) * bright256;
		int g = ((rgb >> 8) & 0xFF) * bright256;
		int b = (rgb & 0xFF) * bright256;
		r = r > 65280 ? 255 : (r >> 8);
		g = g > 65280 ? 255 : (g >> 8);
		b = b > 65280 ? 255 : (b >> 8);
		return (r << 16) | (g << 8) | b;
	}

	/** Multiplies 0xRRGGBB by a 0xRRGGBB tint. */
	public static int mulRGB(int a, int b) {
		int r = (((a >> 16) & 0xFF) * ((b >> 16) & 0xFF)) / 255;
		int g = (((a >> 8) & 0xFF) * ((b >> 8) & 0xFF)) / 255;
		int bl = ((a & 0xFF) * (b & 0xFF)) / 255;
		return (r << 16) | (g << 8) | bl;
	}

	/** Linear blend between two 0xRRGGBB colors, t in [0, 256]. */
	public static int blendRGB(int a, int b, int t256) {
		int inv = 256 - t256;
		int r = ((((a >> 16) & 0xFF) * inv) + (((b >> 16) & 0xFF) * t256) + 128) >> 8;
		int g = ((((a >> 8) & 0xFF) * inv) + (((b >> 8) & 0xFF) * t256) + 128) >> 8;
		int bl = (((a & 0xFF) * inv) + ((b & 0xFF) * t256) + 128) >> 8;
		return (r << 16) | (g << 8) | bl;
	}

	/** Converts 0xAARRGGBB to Eaglercraft DynamicTexture 0xAABBGGRR. */
	public static int argbToAbgr(int argb) {
		return (argb & 0xFF00FF00) | ((argb >> 16) & 0xFF) | ((argb & 0xFF) << 16);
	}

	/** Converts Eaglercraft DynamicTexture 0xAABBGGRR to 0xAARRGGBB. */
	public static int abgrToArgb(int abgr) {
		return (abgr & 0xFF00FF00) | ((abgr >> 16) & 0xFF) | ((abgr & 0xFF) << 16);
	}

	/** Alpha-composites {@code src} (0xAARRGGBB) over {@code dst} (0xAARRGGBB). */
	public static int compositeOver(int dst, int src) {
		int sa = (src >>> 24);
		if (sa == 255) {
			return src;
		}
		if (sa == 0) {
			return dst;
		}
		int da = (dst >>> 24);
		int inv = 255 - sa;
		int outA = sa + ((da * inv + 127) / 255);
		if (outA == 0) {
			return 0;
		}
		int sr = (src >> 16) & 0xFF, sg = (src >> 8) & 0xFF, sb = src & 0xFF;
		int dr = (dst >> 16) & 0xFF, dg = (dst >> 8) & 0xFF, db = dst & 0xFF;
		int daInv = da * inv;
		int r = (sr * sa * 255 + dr * daInv) / (outA * 255);
		int g = (sg * sa * 255 + dg * daInv) / (outA * 255);
		int b = (sb * sa * 255 + db * daInv) / (outA * 255);
		return (outA << 24) | (r << 16) | (g << 8) | b;
	}

	/**
	 * Vanilla 1.8 slime-chunk predicate (EntitySlime.getCanSpawnHere).
	 *
	 * <p>
	 * Uses Eaglercraft's Random implementation so the scramble matches the active
	 * client compatibility mode.
	 */
	public static boolean isSlimeChunk(long seed, boolean oldRandom, int chunkX, int chunkZ) {
		long rngSeed = seed + (long) (chunkX * chunkX * 4987142) + (long) (chunkX * 5947611)
				+ (long) (chunkZ * chunkZ) * 4392871L + (long) (chunkZ * 389711) ^ 987234911L;
		EaglercraftRandom rand = new EaglercraftRandom(rngSeed, !oldRandom);
		return rand.nextInt(10) == 0;
	}

	public static long chunkKey(int chunkX, int chunkZ) {
		return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
	}

	/** Wraps degrees into [0, 360). */
	public static float wrapDegrees(float deg) {
		deg %= 360.0F;
		if (deg < 0.0F) {
			deg += 360.0F;
		}
		return deg;
	}

	/** Wraps degrees into [-180, 180). */
	public static float wrapAngle180(float deg) {
		deg = wrapDegrees(deg);
		return deg >= 180.0F ? deg - 360.0F : deg;
	}

	/** Converts a world day-time tick count to minutes since midnight. */
	public static int worldTimeToMinutes(long worldTime) {
		int t = (int) ((worldTime + 6000L) % 24000L);
		if (t < 0) {
			t += 24000;
		}
		return (int) ((long) t * 1440L / 24000L);
	}

	public static String formatClock(int minutes, boolean twelveHour) {
		int h = minutes / 60;
		int m = minutes % 60;
		if (twelveHour) {
			boolean pm = h >= 12;
			int h12 = h % 12;
			if (h12 == 0) {
				h12 = 12;
			}
			return h12 + ":" + (m < 10 ? "0" : "") + m + (pm ? " PM" : " AM");
		}
		return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
	}
}
