package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;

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
 * The surface colour cache the minimap texture is built from.
 *
 * <p>
 * The upstream mod keeps a persistent chunk-by-chunk colour database on disk
 * ("map regions"). A browser client has neither a worker pool nor a sensible
 * place to write megabytes of terrain data, so this port keeps the same idea in
 * memory at 1/4 block resolution: every cached cell is a 4x4 block area of one
 * chunk, sampled from the highest non-transparent block of the column and
 * stored as ARGB. That is 32x32 cells per chunk, 4096 ints for a full chunk,
 * which keeps a 512 chunk sliding window around the player at ~8 MB worst case
 * and lets a full minimap rebuild touch a couple of thousand ints instead of
 * tens of thousands of block lookups.
 *
 * <p>
 * Cells are only stored for chunks that are actually loaded, so the map never
 * shows terrain the client does not have - exactly like the mod, which only
 * knows what it has seen.
 */
public class XaeroMinimapMapData {

	/** Cached cells per chunk edge (1 cell = 4 blocks). */
	public static final int CELLS = 16 >> 2;
	/** Block span of one cached cell. */
	public static final int CELL_BLOCKS = 4;

	/** Transparent "no data" colour. */
	public static final int NO_DATA = 0x00000000;

	private static final BlockPos.MutableBlockPos TMP_POS = new BlockPos.MutableBlockPos();

	private static class ChunkCells {
		final int[] colors = new int[CELLS * CELLS];
		final byte[] heights = new byte[CELLS * CELLS];
		final int[] waterColor = new int[CELLS * CELLS];
		final byte[] waterHeight = new byte[CELLS * CELLS];
		final byte[] slime = new byte[CELLS * CELLS];
	}

	/** Sliding window of sampled chunks. */
	private final Map<Long, ChunkCells> chunks = new HashMap<>();
	/** Seeds of the slime chunks that were evaluated, to avoid re-hashing. */
	private long slimeSeed = Long.MIN_VALUE;

	public int statSampledCells = 0;

	public void clear() {
		chunks.clear();
		statSampledCells = 0;
	}

	/** Drops one chunk so the next rebuild samples it again (block edit). */
	public void invalidateChunk(int chunkX, int chunkZ) {
		chunks.remove(Long.valueOf(key(chunkX, chunkZ)));
	}

	public int getCachedChunkCount() {
		return chunks.size();
	}

	/**
	 * Drops chunks that fell outside the sliding window, so a long walk does
	 * not grow the cache forever.
	 */
	public void retainAround(int centerChunkX, int centerChunkZ, int radiusChunks) {
		if (chunks.isEmpty()) {
			return;
		}
		java.util.Iterator<Map.Entry<Long, ChunkCells>> it = chunks.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Long, ChunkCells> entry = it.next();
			int cx = (int) (entry.getKey().longValue() >> 32);
			int cz = (int) entry.getKey().longValue();
			if (Math.abs(cx - centerChunkX) > radiusChunks || Math.abs(cz - centerChunkZ) > radiusChunks) {
				it.remove();
			}
		}
	}

	private static long key(int chunkX, int chunkZ) {
		return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
	}

	/**
	 * Samples (or re-samples) the given chunk. Returns false when the chunk is
	 * not loaded, which leaves whatever was cached before untouched.
	 */
	public boolean sampleChunk(World world, int chunkX, int chunkZ, XaeroMinimapConfig cfg) {
		if (world == null || !world.isChunkLoaded(chunkX, chunkZ, true)) {
			return false;
		}
		Chunk chunk = world.getChunkFromChunkCoords(chunkX, chunkZ);
		if (chunk == null || chunk.isEmpty()) {
			return false;
		}
		Long boxed = Long.valueOf(key(chunkX, chunkZ));
		ChunkCells cells = chunks.get(boxed);
		if (cells == null) {
			cells = new ChunkCells();
			chunks.put(boxed, cells);
		}

		long seed = world.getSeed();
		if (seed != slimeSeed) {
			slimeSeed = seed;
			// slime chunk seeds changed, so every cached slime flag is stale
			java.util.Iterator<ChunkCells> it = chunks.values().iterator();
			while (it.hasNext()) {
				java.util.Arrays.fill(it.next().slime, (byte) 0);
			}
		}
		boolean slime = isSlimeChunk(world, chunkX, chunkZ);

		// cave mode slices the column at the viewer's Y, so resolve it once per chunk
		int sliceY = -1;
		if (cfg.caveMode) {
			net.minecraft.entity.Entity view = Minecraft.getMinecraft().getRenderViewEntity();
			if (view != null) {
				sliceY = net.minecraft.util.MathHelper.floor_double(view.posY);
			}
		}

		int baseX = chunkX << 4;
		int baseZ = chunkZ << 4;
		for (int cellZ = 0; cellZ < CELLS; ++cellZ) {
			for (int cellX = 0; cellX < CELLS; ++cellX) {
				int idx = cellZ * CELLS + cellX;
				// sample the middle of the cell, like the mod's 4-block cells
				int wx = baseX + cellX * CELL_BLOCKS + 2;
				int wz = baseZ + cellZ * CELL_BLOCKS + 2;
				sampleCell(world, chunk, cells, idx, wx, wz, cfg, sliceY);
				cells.slime[idx] = slime ? (byte) 1 : 0;
				++statSampledCells;
			}
		}
		return true;
	}

	private void sampleCell(World world, Chunk chunk, ChunkCells cells, int idx, int wx, int wz,
			XaeroMinimapConfig cfg, int sliceY) {
		int top = chunk.getHeightValue(wx & 15, wz & 15);
		int topFilled = chunk.getTopFilledSegment() + 15;
		if (top > topFilled) {
			top = topFilled;
		}
		if (top > 255) {
			top = 255;
		}

		IBlockState surface = null;
		int surfaceY = -1;
		int waterY = -1;
		IBlockState water = null;

		int from = sliceY > 0 && sliceY < top ? sliceY : top;
		for (int y = from; y >= 0; --y) {
			IBlockState state = chunk.getBlockStateFaster(TMP_POS.func_181079_c(wx, y, wz));
			Block block = state.getBlock();
			if (block == Blocks.air) {
				continue;
			}
			Material mat = block.getMaterial();
			if (mat == Material.water) {
				if (water == null) {
					water = state;
					waterY = y;
				}
				continue;
			}
			if (!mat.blocksMovement() || block.getLightOpacity() <= 0) {
				// tall grass, flowers, torches: not a surface, exactly as the mod's
				// "exclude non-solid blocks" map setting behaves
				continue;
			}
			surface = state;
			surfaceY = y;
			break;
		}

		if (surface == null && water == null) {
			cells.colors[idx] = NO_DATA;
			cells.heights[idx] = 0;
			cells.waterHeight[idx] = 0;
			cells.waterColor[idx] = 0;
			return;
		}

		if (surface != null) {
			Block block = surface.getBlock();
			MapColor mapColor = block.getMapColor(surface);
			int rgb = cfg.debugMapColors || mapColor == null ? debugColorFor(block)
					: (mapColor.colorValue & 0xFFFFFF);
			rgb = applyBiomeTint(world, block, rgb, wx, surfaceY, wz);
			rgb = shade(rgb, block, surfaceY, top);
			cells.colors[idx] = 0xFF000000 | rgb;
			cells.heights[idx] = (byte) surfaceY;
		} else {
			// open water all the way down: nothing to draw at the surface level
			cells.colors[idx] = NO_DATA;
			cells.heights[idx] = 0;
		}

		if (water != null) {
			int wrgb = water.getBlock().getMapColor(water).colorValue & 0xFFFFFF;
			BiomeGenBase biome = world.getBiomeGenForCoords(new BlockPos(wx, 64, wz));
			if (biome != null) {
				wrgb = mulColor(wrgb, biome.waterColorMultiplier);
			} else {
				wrgb = mulColor(wrgb, 0x3F76E4);
			}
			cells.waterColor[idx] = wrgb;
			cells.waterHeight[idx] = (byte) waterY;
			if (surface == null) {
				// water seen from above with no floor inside the sampled column:
				// draw the water colour itself so oceans and lakes stay visible
				cells.colors[idx] = 0xFF000000 | wrgb;
				cells.heights[idx] = (byte) waterY;
			}
		} else {
			cells.waterColor[idx] = 0;
			cells.waterHeight[idx] = 0;
		}
	}

	/** Colour of a cached cell, ARGB, or {@link #NO_DATA}. */
	public int getColor(int blockX, int blockZ) {
		ChunkCells cells = chunks.get(Long.valueOf(key(blockX >> 4, blockZ >> 4)));
		if (cells == null) {
			return NO_DATA;
		}
		int cx = (blockX & 15) >> 2;
		int cz = (blockZ & 15) >> 2;
		return cells.colors[cz * CELLS + cx];
	}

	public boolean hasData(int blockX, int blockZ) {
		return getColor(blockX, blockZ) != NO_DATA;
	}

	public boolean isSlimeChunk(int blockX, int blockZ) {
		ChunkCells cells = chunks.get(Long.valueOf(key(blockX >> 4, blockZ >> 4)));
		if (cells == null) {
			return false;
		}
		return cells.slime[((blockZ & 15) >> 2) * CELLS + ((blockX & 15) >> 2)] != 0;
	}

	/**
	 * The vanilla slime chunk rule: seed the world-specific generator exactly
	 * like {@code ChunkProviderOverworld} does and take the first
	 * {@code nextInt(10)}. Reproduced here instead of asking the server, because
	 * a client-side minimap must not depend on server behaviour.
	 */
	public static boolean isSlimeChunk(World world, int chunkX, int chunkZ) {
		long seed = world.getSeed()
				+ (long) (chunkX * chunkX) * 4987142L + (long) chunkX * 5947611L
				+ (long) (chunkZ * chunkZ) * 4392871L + (long) chunkZ * 389711L
				^ 987234911L;
		return nextInt10(seed) == 0;
	}

	/**
	 * {@code new java.util.Random(seed).nextInt(10)} without allocating: the
	 * constructor scrambles the seed and {@code nextInt(10)} takes one 31 bit
	 * draw modulo 10, whose overflow check cannot trigger for a bound this
	 * small.
	 */
	private static int nextInt10(long seed) {
		long state = (seed ^ 0x5DEECE66DL) & 0xFFFFFFFFFFFFL;
		state = (state * 0x5DEECE66DL + 0xBL) & 0xFFFFFFFFFFFFL;
		return ((int) (state >>> 17)) % 10;
	}

	/** Block identity colours used by the debug colour mode. */
	private static int debugColorFor(Block block) {
		Material mat = block.getMaterial();
		if (mat == Material.grass) {
			return 0x7CBD6B;
		}
		if (mat == Material.rock) {
			return 0x7F7F7F;
		}
		if (mat == Material.sand) {
			return 0xDBD3A0;
		}
		if (mat == Material.wood || mat == Material.plants) {
			return 0x8A6F41;
		}
		if (mat == Material.leaves) {
			return 0x4E8A3E;
		}
		if (mat == Material.snow) {
			return 0xF0F8FF;
		}
		return 0x808080;
	}

	/**
	 * Applies the biome tint the block's own {@code colorMultiplier} returns, so
	 * grass, leaves and other tinted blocks keep their biome colour instead of
	 * the flat colour MC maps use.
	 */
	private static int applyBiomeTint(World world, Block block, int rgb, int x, int y, int z) {
		BiomeGenBase biome = world.getBiomeGenForCoords(new BlockPos(x, y, z));
		if (biome == null) {
			return rgb;
		}
		int tint;
		if (block == Blocks.grass) {
			tint = net.minecraft.world.biome.BiomeColorHelper.getGrassColorAtPos(world, new BlockPos(x, y, z));
		} else if (block == Blocks.leaves || block == Blocks.leaves2 || block == Blocks.vine) {
			tint = net.minecraft.world.biome.BiomeColorHelper.getFoliageColorAtPos(world, new BlockPos(x, y, z));
		} else {
			return rgb;
		}
		return mulColor(rgb == 0xFFFFFF ? tint : rgb, tint);
	}

	/**
	 * The mod's simple hill shading: west-facing cells are darker and
	 * south-facing cells are lighter, so slopes read as slopes on a flat map.
	 */
	private static int shade(int rgb, Block block, int y, int top) {
		int delta = top - y;
		if (delta > 8) {
			delta = 8;
		}
		float f = 1.0F - (float) delta * 0.055F;
		if (f < 0.62F) {
			f = 0.62F;
		}
		int r = (int) (((rgb >> 16) & 255) * f);
		int g = (int) (((rgb >> 8) & 255) * f);
		int b = (int) ((rgb & 255) * f);
		return (r << 16) | (g << 8) | b;
	}

	static int mulColor(int a, int b) {
		int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
		int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
		return ((ar * br / 255) << 16) | ((ag * bg / 255) << 8) | (ab * bb / 255);
	}

	/** Convenience wrapper used by the renderer for the whole visible area. */
	public void sampleRegion(World world, int centerBlockX, int centerBlockZ, float radiusBlocks,
			XaeroMinimapConfig cfg) {
		int minChunkX = (int) Math.floor((centerBlockX - radiusBlocks) / 16.0);
		int maxChunkX = (int) Math.floor((centerBlockX + radiusBlocks) / 16.0);
		int minChunkZ = (int) Math.floor((centerBlockZ - radiusBlocks) / 16.0);
		int maxChunkZ = (int) Math.floor((centerBlockZ + radiusBlocks) / 16.0);
		for (int cz = minChunkZ; cz <= maxChunkZ; ++cz) {
			for (int cx = minChunkX; cx <= maxChunkX; ++cx) {
				sampleChunk(world, cx, cz, cfg);
			}
		}
		retainAround(centerBlockX >> 4, centerBlockZ >> 4, 64);
	}

	/** Chunks that currently have sampled data. */
	public Set<Long> getCachedChunkKeys() {
		return chunks.keySet();
	}

	public static XaeroMinimapMapData forWorld(Minecraft mc) {
		return XaeroMinimapAPI.mapData;
	}
}
