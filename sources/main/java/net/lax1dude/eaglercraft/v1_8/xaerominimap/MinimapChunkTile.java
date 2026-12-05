package net.lax1dude.eaglercraft.v1_8.xaerominimap;

/**
 * Sampled 16x16 chunk tile for the minimap.
 *
 * <p>
 * Each of the 256 columns stores:
 * <ul>
 * <li>{@code topRGB[z<<4|x]} - tinted 0xRRGGBB color of the top visible block
 * (surface cover / cave floor)</li>
 * <li>{@code groundRGB[z<<4|x]} - tinted 0xRRGGBB color of the first solid block
 * beneath a translucent cover (water, ice, stained glass)</li>
 * <li>{@code meta[z<<4|x]} - packed height, water depth, raw light and flags:
 * <ul>
 * <li>bits 0..7: {@code topY} (0..255)</li>
 * <li>bits 8..15: {@code groundY} (0..255)</li>
 * <li>bits 16..19: {@code waterDepth} (0..15)</li>
 * <li>bits 20..23: raw {@code blockLight} (0..15)</li>
 * <li>bits 24..27: raw {@code skyLight} (0..15)</li>
 * <li>bit 28: {@link #HAS_SURFACE}</li>
 * <li>bit 29: {@link #HAS_GROUND}</li>
 * <li>bit 30: {@link #IS_WATER}</li>
 * <li>bit 31: {@link #IS_CAVE}</li>
 * </ul>
 * </li>
 * </ul>
 *
 * Raw skylight is stored so day/night darkening
 * ({@code World.getSkylightSubtracted()}) can be applied per frame without
 * resampling chunks.
 */
public final class MinimapChunkTile {

	public static final int HAS_SURFACE = 1 << 28;
	public static final int HAS_GROUND = 1 << 29;
	public static final int IS_WATER = 1 << 30;
	public static final int IS_CAVE = 1 << 31;

	public final int chunkX;
	public final int chunkZ;
	/** 4-block vertical band for cave tiles (playerY >> 2), or -1 for surface tiles. */
	public final int yBand;
	public final int[] topRGB = new int[256];
	public final int[] groundRGB = new int[256];
	public final int[] meta = new int[256];
	public long sampledMs;
	public int rescanSignature;

	public MinimapChunkTile(int chunkX, int chunkZ, int yBand) {
		this.chunkX = chunkX;
		this.chunkZ = chunkZ;
		this.yBand = yBand;
	}

	public static int packMeta(int topY, int groundY, int waterDepth, int blockLight, int skyLight, int flags) {
		return (topY & 0xFF) | ((groundY & 0xFF) << 8) | ((waterDepth & 15) << 16) | ((blockLight & 15) << 20)
				| ((skyLight & 15) << 24) | flags;
	}

	public static int topY(int meta) {
		return meta & 0xFF;
	}

	public static int groundY(int meta) {
		return (meta >>> 8) & 0xFF;
	}

	public static int waterDepth(int meta) {
		return (meta >>> 16) & 15;
	}

	public static int blockLight(int meta) {
		return (meta >>> 20) & 15;
	}

	public static int skyLight(int meta) {
		return (meta >>> 24) & 15;
	}
}
