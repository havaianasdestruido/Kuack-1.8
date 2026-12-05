package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/**
 * Copyright (c) 2022-2026 lax1dude, ayunami2000, Kuack contributors. All Rights Reserved.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT
 * NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,
 * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 */

/**
 * Owns the port's map tile database and the tile textures the minimap draws.
 *
 * <p>
 * This is the browser-native equivalent of the mod's {@code MapProcessor} /
 * region texture store. The upstream mod builds 4x4-chunk region images on a
 * background thread; the browser runtime is single threaded and TeaVM has no
 * threads, so tiles are built here on demand and paced by a per-frame budget,
 * nearest-first, the same scheduling rule the Distant Horizons port uses for
 * its LOD imports and the Sodium port uses for chunk mesh rebuilds.
 *
 * <p>
 * <b>Tiles.</b> A level 0 tile covers {@link #TILE_SIZE} x {@link #TILE_SIZE}
 * blocks in a {@link #TILE_PIXELS} x {@link #TILE_PIXELS} texture (8x8 blocks
 * per pixel), and every higher level doubles the covered area, down to one
 * pixel per chunk on level 3. A 256-pixel minimap therefore needs only one
 * tile per frame, and zooming out just moves it up a level, exactly how the
 * mod scales its region textures.
 *
 * <p>
 * <b>Colours.</b> Surface colours follow the vanilla map palette
 * ({@code Block.getMapColor}) with the biome tint multiplied in for grass,
 * leaves, plants and water, and the vanilla-map height shade, so the minimap
 * looks like the mod's vanilla colouring. Weather is applied as the mod's
 * "Enforce Weather" option describes: rain and thunder darken and desaturate
 * the map while the world has them switched on.
 *
 * <p>
 * No threads, no JVM-only APIs, bounded storage: TeaVM compatible.
 */
public class XaeroMinimapMap {

	/** Blocks per tile edge at tile level 0. */
	public static final int TILE_SIZE = 256;
	/** Texture pixels per tile edge. */
	public static final int TILE_PIXELS = 32;
	/** Map levels 0 (full detail) .. 3 (one pixel per 16x16 chunk). */
	public static final int LEVELS = 4;
	/** Hard cap on cached tile textures across all levels. */
	public static final int MAX_TILES = 512;
	/** Radius, in tiles, that is kept resident around the player. */
	public static final int RESIDENT_RADIUS = 1;

	private static final BlockPos.MutableBlockPos TMP = new BlockPos.MutableBlockPos();

	/** One cached tile: its pixels, texture and bookkeeping. */
	public static class Tile {
		public final int level;
		public final int tileX;
		public final int tileZ;
		public DynamicTexture texture;
		public ResourceLocation location;
		public final int[] pixels = new int[TILE_PIXELS * TILE_PIXELS];
		/** True once the tile has been sampled at least once. */
		public boolean built = false;
		/** World revision at build time, for staleness checks. */
		public int builtRevision = -1;
		/** Accumulated average colour, for waypoint/entity off-map shading. */
		public long builtTime = 0L;

		Tile(int level, int tileX, int tileZ) {
			this.level = level;
			this.tileX = tileX;
			this.tileZ = tileZ;
			for (int i = 0; i < pixels.length; ++i) {
				pixels[i] = 0xFF808080;
			}
		}

		/** World-space origin of this tile in blocks. */
		public int originX() {
			return tileX * (TILE_SIZE << level);
		}

		public int originZ() {
			return tileZ * (TILE_SIZE << level);
		}

		/** Blocks covered by one texture pixel. */
		public int blocksPerPixel() {
			return (TILE_SIZE << level) / TILE_PIXELS;
		}
	}

	/** Storage, LRU capped like the Distant Horizons LOD store. */
	private final Map<Long, Tile> tiles = new LinkedHashMap<Long, Tile>(128, 0.75F, true) {
		protected boolean removeEldestEntry(Map.Entry<Long, Tile> eldest) {
			if (size() > MAX_TILES) {
				destroyTile(eldest.getValue());
				return true;
			}
			return false;
		}
	};

	private static class BuildRequest {
		final int level;
		final int tileX;
		final int tileZ;

		BuildRequest(int level, int tileX, int tileZ) {
			this.level = level;
			this.tileX = tileX;
			this.tileZ = tileZ;
		}
	}

	/** Tiles waiting to be sampled, nearest-first at pop time. */
	private final List<BuildRequest> buildQueue = new ArrayList<BuildRequest>();

	/** Weather overlay multiplier, eased towards the target on every update. */
	private float weatherDarkening = 0.0F;
	/** World revision bumped whenever stored colours are invalidated. */
	private int worldRevision = 0;

	// stats for the F3 line
	public int statTilesBuilt = 0;
	public int statTilesQueued = 0;
	public long statLastBuildNanos = 0L;

	private long lastWorldIdentity = Long.MIN_VALUE;
	private int lastColorSerial = -1;

	/** Invalidates every stored tile (world change, cave slice change, colour change). */
	public void reset() {
		for (Tile t : tiles.values()) {
			destroyTile(t);
		}
		tiles.clear();
		buildQueue.clear();
		++worldRevision;
	}

	private static void destroyTile(Tile t) {
		if (t.location != null) {
			Minecraft.getMinecraft().getTextureManager().deleteTexture(t.location);
			t.location = null;
		}
		t.texture = null;
	}

	private static long key(int level, int tileX, int tileZ) {
		return ((long) (level & 3) << 48) | ((long) (tileX & 0xFFFFFF) << 24) | (long) (tileZ & 0xFFFFFF);
	}

	/** Integer floor division that stays inside the TeaVM-supported API set. */
	public static int floorDiv(int a, int b) {
		int q = a / b;
		if ((a % b != 0) && ((a ^ b) < 0)) {
			--q;
		}
		return q;
	}

	/** Finds the cached tile for a tile coordinate at a level, or null. */
	public Tile getTile(int level, int tileX, int tileZ) {
		return tiles.get(key(level, tileX, tileZ));
	}

	/** The tile containing a world block position at a level, or null. */
	public Tile getTileAtBlock(int level, int blockX, int blockZ) {
		int shift = 8 + level;
		return getTile(level, blockX >> shift, blockZ >> shift);
	}

	public int getRevision() {
		return worldRevision;
	}

	/** Marks every tile stale so the next queued build re-samples the world. */
	public void invalidateAll() {
		++worldRevision;
		buildQueue.clear();
		for (Tile t : tiles.values()) {
			t.built = false;
		}
	}

	/** Marks all tiles covering a block position stale (block change / chunk update). */
	public void markBlockDirty(int blockX, int blockZ) {
		++worldRevision;
		for (int level = 0; level < LEVELS; ++level) {
			int shift = 8 + level;
			Tile t = tiles.get(key(level, blockX >> shift, blockZ >> shift));
			if (t != null) {
				t.built = false;
			}
		}
	}

	/**
	 * Per-frame map work: eases the weather tint, refreshes the resident tile
	 * ring around the player and spends the passed time budget on queued
	 * nearest-first tile builds.
	 *
	 * @param budgetNanos time slice this frame may spend sampling terrain
	 * @return the tile containing the player at level 0, for the minimap to draw
	 */
	public Tile update(Minecraft mc, XaeroMinimapConfig cfg, long budgetNanos) {
		World world = mc.theWorld;
		if (world == null || mc.getRenderViewEntity() == null) {
			if (!tiles.isEmpty()) {
				reset();
			}
			return null;
		}

		long identity = world.getWorldInfo().getSeed() * 31L + world.provider.getDimensionId();
		if (identity != lastWorldIdentity) {
			lastWorldIdentity = identity;
			reset();
		}
		// a colour-affecting setting changed: resample everything
		int colorSerial = (cfg.caveMaps << 8) | (cfg.caveDepth & 0xFF) | (cfg.customColors ? 0x10000 : 0)
				| (cfg.enforceWeather ? 0x20000 : 0);
		if (colorSerial != lastColorSerial) {
			lastColorSerial = colorSerial;
			invalidateAll();
		}

		double px = mc.getRenderViewEntity().posX;
		double pz = mc.getRenderViewEntity().posZ;
		int playerBlockX = (int) Math.floor(px);
		int playerBlockZ = (int) Math.floor(pz);

		// weather tint: the map is drawn as it is in the current weather
		float targetDark = 0.0F;
		if (cfg.enforceWeather) {
			float rain = world.getRainStrength(1.0F);
			targetDark = rain * 0.22F;
		}
		weatherDarkening += (targetDark - weatherDarkening) * 0.08F;

		// resident ring, coarse levels first so the whole view fills in before
		// the fine detail pass
		for (int level = LEVELS - 1; level >= 0; --level) {
			int size = TILE_SIZE << level;
			int cx = floorDiv(playerBlockX, size);
			int cz = floorDiv(playerBlockZ, size);
			for (int dz = -RESIDENT_RADIUS; dz <= RESIDENT_RADIUS; ++dz) {
				for (int dx = -RESIDENT_RADIUS; dx <= RESIDENT_RADIUS; ++dx) {
					requestTile(level, cx + dx, cz + dz);
				}
			}
		}
		statTilesQueued = buildQueue.size();

		// budgeted build loop: nearest queued tile first, never more than a
		// couple of tiles per frame so the world render stays smooth
		long deadline = System.nanoTime() + budgetNanos;
		int builtThisFrame = 0;
		while (!buildQueue.isEmpty() && builtThisFrame < 4 && System.nanoTime() < deadline) {
			BuildRequest req = consumeNearest(playerBlockX, playerBlockZ);
			buildTile(mc, world, cfg, req);
			++builtThisFrame;
		}
		if (builtThisFrame > 0) {
			statTilesBuilt += builtThisFrame;
		}

		return getTileAtBlock(0, playerBlockX, playerBlockZ);
	}

	/** Queues a tile build if it is not cached, not fresh, and not already queued. */
	private void requestTile(int level, int tileX, int tileZ) {
		Tile t = tiles.get(key(level, tileX, tileZ));
		if (t != null && t.built && t.builtRevision == worldRevision) {
			return;
		}
		for (int i = 0, l = buildQueue.size(); i < l; ++i) {
			BuildRequest req = buildQueue.get(i);
			if (req.level == level && req.tileX == tileX && req.tileZ == tileZ) {
				return;
			}
		}
		if (buildQueue.size() < MAX_TILES) {
			buildQueue.add(new BuildRequest(level, tileX, tileZ));
		}
	}

	/**
	 * Pops the queued tile whose centre is nearest to the player, in world
	 * blocks. Nearest-first keeps the map responsive while the player moves.
	 */
	private BuildRequest consumeNearest(int playerBlockX, int playerBlockZ) {
		int best = 0;
		long bestDist = Long.MAX_VALUE;
		for (int i = 0, l = buildQueue.size(); i < l; ++i) {
			BuildRequest req = buildQueue.get(i);
			int size = TILE_SIZE << req.level;
			long cx = (long) req.tileX * size + size / 2L;
			long cz = (long) req.tileZ * size + size / 2L;
			long dx = cx - playerBlockX;
			long dz = cz - playerBlockZ;
			long d = dx * dx + dz * dz;
			if (d < bestDist) {
				bestDist = d;
				best = i;
			}
		}
		return buildQueue.remove(best);
	}

	/** Samples one tile's pixels from the world and uploads its texture. */
	private void buildTile(Minecraft mc, World world, XaeroMinimapConfig cfg, BuildRequest req) {
		long start = System.nanoTime();
		long k = key(req.level, req.tileX, req.tileZ);
		Tile t = tiles.get(k);
		if (t == null) {
			t = new Tile(req.level, req.tileX, req.tileZ);
			tiles.put(k, t);
		}
		int bpp = t.blocksPerPixel();
		int originX = t.originX();
		int originZ = t.originZ();
		int caveSlice = cfg.getFixedCaveSlice();
		for (int pz = 0; pz < TILE_PIXELS; ++pz) {
			int wz = originZ + pz * bpp + (bpp >> 1);
			for (int px2 = 0; px2 < TILE_PIXELS; ++px2) {
				int wx = originX + px2 * bpp + (bpp >> 1);
				t.pixels[pz * TILE_PIXELS + px2] = samplePixel(world, cfg, wx, wz, caveSlice);
			}
		}
		t.built = true;
		t.builtRevision = worldRevision;
		t.builtTime = System.currentTimeMillis();
		upload(t);
		statLastBuildNanos = System.nanoTime() - start;
	}

	/** Creates or updates the dynamic texture of a tile. */
	private void upload(Tile t) {
		TextureManager tm = Minecraft.getMinecraft().getTextureManager();
		if (t.texture == null) {
			t.texture = new DynamicTexture(TILE_PIXELS, TILE_PIXELS);
			t.location = tm.getDynamicTextureLocation("xaerominimap/l" + t.level + "/" + t.tileX + "_" + t.tileZ,
					t.texture);
		}
		int[] data = t.texture.getTextureData();
		System.arraycopy(t.pixels, 0, data, 0, data.length);
		t.texture.updateDynamicTexture();
	}

	/**
	 * Samples one map pixel: the top solid block of the column (or the cave-slice
	 * block) shaded by its height, with grass/leaf/water biome tints.
	 */
	private int samplePixel(World world, XaeroMinimapConfig cfg, int wx, int wz, int caveSlice) {
		if (!world.isBlockLoaded(new BlockPos(wx, 64, wz))) {
			return 0;
		}
		boolean caveMode = cfg.caveMaps == XaeroMinimapConfig.CAVE_MODE_CAVE_ONLY
				|| cfg.caveMaps == XaeroMinimapConfig.CAVE_MODE_DEPTH;
		int y;
		if (caveSlice != Integer.MIN_VALUE) {
			y = caveSlice;
		} else if (caveMode) {
			y = cfg.caveDepth;
		} else {
			y = world.getTopSolidOrLiquidBlock(TMP.func_181079_c(wx, 200, wz)).getY();
		}
		if (y > 255) {
			y = 255;
		} else if (y < 0) {
			y = 0;
		}
		IBlockState state = world.getBlockState(TMP.func_181079_c(wx, y, wz));
		Block block = state.getBlock();
		int depth = 0;
		// a cave slice usually hits air at the exact Y; step down until a block
		while (block == Blocks.air && y > 0 && depth < 8) {
			--y;
			state = world.getBlockState(TMP.func_181079_c(wx, y, wz));
			block = state.getBlock();
			++depth;
		}
		if (block == Blocks.air) {
			return 0;
		}
		int rgb = colorFor(world, state, block, wx, y, wz);
		return applyShade(rgb, shadeFor(cfg, y));
	}

	/** Vanilla-map style colour of a block: map colour multiplied by biome tint. */
	private int colorFor(World world, IBlockState state, Block block, int wx, int wy, int wz) {
		Material mat = block.getMaterial();
		if (mat == Material.water) {
			int tint = block.colorMultiplier(world, TMP.func_181079_c(wx, wy, wz), 0);
			return mulColor(0x3F76E4, tint);
		}
		MapColor mc = block.getMapColor(state);
		int rgb = mc == null ? 0x808080 : mc.colorValue;
		if (isBiomeTinted(block)) {
			int tint = block.colorMultiplier(world, TMP.func_181079_c(wx, wy, wz), 0);
			rgb = mulColor(rgb, tint);
		}
		return rgb;
	}

	private static boolean isBiomeTinted(Block block) {
		return block == Blocks.grass || block == Blocks.tallgrass || block == Blocks.double_plant
				|| block == Blocks.leaves || block == Blocks.leaves2 || block == Blocks.vine;
	}

	/** Vanilla-map style height shade: higher columns are brighter. */
	private static int shadeFor(XaeroMinimapConfig cfg, int wy) {
		if (cfg.caveMaps == XaeroMinimapConfig.CAVE_MODE_CAVE_ONLY
				|| cfg.caveMaps == XaeroMinimapConfig.CAVE_MODE_DEPTH) {
			return 180; // underground: flat light so carved caves read clearly
		}
		int h = wy - 63;
		int shade = 220 - h * 2;
		if (shade < 150) {
			shade = 150;
		} else if (shade > 255) {
			shade = 255;
		}
		return shade;
	}

	private static int mulColor(int base, int tint) {
		int br = (base >> 16) & 255;
		int bg = (base >> 8) & 255;
		int bb = base & 255;
		int tr = (tint >> 16) & 255;
		int tg = (tint >> 8) & 255;
		int tb = tint & 255;
		return ((br * tr / 255) << 16) | ((bg * tg / 255) << 8) | (bb * tb / 255);
	}

	private int applyShade(int rgb, int shade) {
		int r = ((rgb >> 16) & 255) * shade / 255;
		int g = ((rgb >> 8) & 255) * shade / 255;
		int b = (rgb & 255) * shade / 255;
		// rain darkens and desaturates the map, like the vanilla map's weather
		if (weatherDarkening > 0.01F) {
			float sat = 1.0F - weatherDarkening;
			int gray = (r + g + b) / 3;
			r = (int) (gray + (r - gray) * sat);
			g = (int) (gray + (g - gray) * sat);
			b = (int) (gray + (b - gray) * sat);
			float dim = 1.0F - weatherDarkening * 0.6F;
			r = (int) (r * dim);
			g = (int) (g * dim);
			b = (int) (b * dim);
		}
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}
}
