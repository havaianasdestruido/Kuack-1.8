package net.lax1dude.eaglercraft.v1_8.distanthorizons;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.lax1dude.eaglercraft.v1_8.log4j.LogManager;
import net.lax1dude.eaglercraft.v1_8.log4j.Logger;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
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
 * Owns the port's LOD database and the work queues that fill it.
 *
 * <p>
 * A single expanding-ring cursor around the player does two jobs, mirroring
 * the upstream mod's two data sources: chunks that exist in the client world
 * are <b>imported</b> (real terrain always wins), and chunks that do not are
 * <b>generated</b> by the distant generator according to the Distant
 * Generator Plan / distant Generator Mode settings. Changed chunks (block
 * updates) are re-imported first.
 *
 * <p>
 * All work is budgeted per frame by the CPU Load preset
 * ({@link DistantHorizonsConfig#getCpuBudgetNanos()}); the browser runtime is
 * single threaded, so the preset's "background threads" become a per-frame
 * work budget here. The nearest-first scheduling and bounded queues follow the
 * same pattern this engine's Sodium port uses for chunk mesh rebuilds (see
 * {@code ChunkUpdateManager}).
 */
public class LodTerrainManager {

	private static final Logger LOGGER = LogManager.getLogger();

	/** Cap on stored chunk records (LRU beyond this). */
	private static final int MAX_STORED_CHUNKS = 4096;

	public static class LodAggregateQuery {
		public int height;
		public int color;
		public int sideColor;
		public int waterY;
		public int waterColor;
		public int secondY;
		public int secondColor;
		public int count;
	}

	private final Map<Long, LodChunkData> store = new LinkedHashMap<Long, LodChunkData>(256, 0.75F, true) {
		protected boolean removeEldestEntry(Map.Entry<Long, LodChunkData> eldest) {
			return size() > MAX_STORED_CHUNKS;
		}
	};

	private final Set<Long> dirtyChunks = new HashSet<>();
	private final List<Long> dirtyChunkList = new ArrayList<>();

	// expanding ring scan cursor
	private int scanRing = 1;
	private int scanRingIndex = 0;
	private int scanCenterX = Integer.MIN_VALUE;
	private int scanCenterZ = Integer.MIN_VALUE;
	private int scanPhase = LodNoiseGenerator.PHASE_SURFACE;

	// stats
	public int statImportedTotal = 0;
	public int statGeneratedTotal = 0;
	public int statStored = 0;
	public int statDirty = 0;
	public int statScanBacklog = 0;
	public long statLastProgressChat = 0L;
	public int statGeneratedAtLastChat = 0;
	public float statChunksPerSecond = 0.0F;

	/** Global revision bumped whenever any stored record changes. */
	public int dataRevision = 0;

	private long lastWorldSeed = Long.MIN_VALUE;

	public void reset() {
		store.clear();
		dirtyChunks.clear();
		dirtyChunkList.clear();
		scanRing = 1;
		scanRingIndex = 0;
		scanCenterX = Integer.MIN_VALUE;
		scanCenterZ = Integer.MIN_VALUE;
		scanPhase = LodNoiseGenerator.PHASE_SURFACE;
		statImportedTotal = 0;
		statGeneratedTotal = 0;
		statChunksPerSecond = 0.0F;
		++dataRevision;
	}

	/** Called when a block changes so the LOD record is re-imported. */
	public void markChunkDirty(int chunkX, int chunkZ) {
		long key = key(chunkX, chunkZ);
		if (dirtyChunks.add(key)) {
			dirtyChunkList.add(key);
			if (dirtyChunkList.size() > 2048) {
				long dropped = dirtyChunkList.remove(0);
				dirtyChunks.remove(dropped);
			}
		}
	}

	public LodChunkData getChunk(int chunkX, int chunkZ) {
		return store.get(key(chunkX, chunkZ));
	}

	/**
	 * Aggregates the LOD data of a world-aligned {@code size} x {@code size}
	 * block region whose top-left corner is at (x, z). The region must be
	 * aligned to {@code size}. Missing chunks contribute nothing; check
	 * {@code count} to know how much data was found.
	 */
	public void aggregateRegion(int x, int z, int size, LodAggregateQuery out) {
		out.height = Integer.MIN_VALUE;
		out.secondY = -1;
		out.waterY = -1;
		out.count = 0;
		long cr = 0, cg = 0, cb = 0;
		long sr = 0, sg = 0, sb = 0;
		long wr = 0, wg = 0, wb = 0;
		int wcnt = 0;

		if (size <= 16) {
			// region fits in at most 2x2 chunks; sample per-chunk at mip level log2(size)
			int mip = 0;
			int t = size;
			while (t > 1 && mip < 4) {
				t >>= 1;
				++mip;
			}
			int chunkMinX = x >> 4;
			int chunkMaxX = (x + size - 1) >> 4;
			int chunkMinZ = z >> 4;
			int chunkMaxZ = (z + size - 1) >> 4;
			for (int cz = chunkMinZ; cz <= chunkMaxZ; ++cz) {
				for (int cx = chunkMinX; cx <= chunkMaxX; ++cx) {
					LodChunkData data = store.get(key(cx, cz));
					if (data == null) {
						continue;
					}
					int baseX = cx << 4;
					int baseZ = cz << 4;
					int cell = size;
					int startX = (x > baseX ? x - baseX : 0) / cell;
					int endX = ((Math.min(x + size, baseX + 16) - baseX) - 1) / cell;
					int startZ = (z > baseZ ? z - baseZ : 0) / cell;
					int endZ = ((Math.min(z + size, baseZ + 16) - baseZ) - 1) / cell;
					int n = 16 >> mip;
					for (int sz = startZ; sz <= endZ; ++sz) {
						for (int sx = startX; sx <= endX; ++sx) {
							int idx = sz * n + sx;
							int h = data.mipHeight[mip][idx];
							if (h > out.height) {
								out.height = h;
							}
							int c = data.mipColor[mip][idx];
							cr += (c >> 16) & 255;
							cg += (c >> 8) & 255;
							cb += c & 255;
							c = data.mipSideColor[mip][idx];
							sr += (c >> 16) & 255;
							sg += (c >> 8) & 255;
							sb += c & 255;
							int wy = data.mipWaterY[mip][idx];
							if (wy > out.waterY) {
								out.waterY = wy;
							}
							if (wy >= 0) {
								c = data.mipWaterColor[mip][idx];
								wr += (c >> 16) & 255;
								wg += (c >> 8) & 255;
								wb += c & 255;
								++wcnt;
							}
							int sy = data.mipSecondY[mip][idx];
							if (sy > out.secondY) {
								out.secondY = sy;
							}
							++out.count;
						}
					}
				}
			}
		} else {
			// region covers whole chunks (or more); use per-chunk whole aggregates
			int cell = 16;
			int minX = x >> 4;
			int maxX = (x + size - 1) >> 4;
			int minZ = z >> 4;
			int maxZ = (z + size - 1) >> 4;
			for (int cz = minZ; cz <= maxZ; ++cz) {
				for (int cx = minX; cx <= maxX; ++cx) {
					LodChunkData data = store.get(key(cx, cz));
					if (data == null) {
						continue;
					}
					int idx = 0; // mip level 4 is a single aggregate per chunk
					int h = data.mipHeight[4][idx];
					if (h > out.height) {
						out.height = h;
					}
					int c = data.mipColor[4][idx];
					cr += (c >> 16) & 255;
					cg += (c >> 8) & 255;
					cb += c & 255;
					c = data.mipSideColor[4][idx];
					sr += (c >> 16) & 255;
					sg += (c >> 8) & 255;
					sb += c & 255;
					int wy = data.mipWaterY[4][idx];
					if (wy > out.waterY) {
						out.waterY = wy;
					}
					if (wy >= 0) {
						c = data.mipWaterColor[4][idx];
						wr += (c >> 16) & 255;
						wg += (c >> 8) & 255;
						wb += c & 255;
						++wcnt;
					}
					int sy = data.mipSecondY[4][idx];
					if (sy > out.secondY) {
						out.secondY = sy;
					}
					out.count += cell * cell;
				}
			}
		}

		if (out.count > 0) {
			out.color = ((int) (cr / out.count) << 16) | ((int) (cg / out.count) << 8) | (int) (cb / out.count);
			out.sideColor = ((int) (sr / out.count) << 16) | ((int) (sg / out.count) << 8) | (int) (sb / out.count);
			out.waterColor = wcnt > 0
					? ((int) (wr / wcnt) << 16) | ((int) (wg / wcnt) << 8) | (int) (wb / wcnt)
					: 0x3F76E4;
		} else {
			out.color = 0;
			out.sideColor = 0;
			out.waterColor = 0x3F76E4;
		}
		if (out.height == Integer.MIN_VALUE) {
			out.height = 0;
		}
	}

	/**
	 * Runs budgeted import/generation work. Called once per frame with the
	 * CPU Load derived budget.
	 */
	public void update(long budgetNanos, Minecraft mc) {
		long deadline = System.nanoTime() + budgetNanos;
		World world = mc.theWorld;
		if (world == null) {
			if (!store.isEmpty()) {
				reset();
			}
			return;
		}

		long seed = mc.isSingleplayer() ? world.getSeed() : 0x5EED5EEDL;
		if (seed != lastWorldSeed) {
			lastWorldSeed = seed;
			reset();
		}

		DistantHorizonsConfig cfg = mc.gameSettings.distantHorizonsConfig;

		// 1. dirty chunks first: real terrain changed under an existing record
		while (!dirtyChunkList.isEmpty() && System.nanoTime() < deadline) {
			long key = dirtyChunkList.remove(0);
			dirtyChunks.remove(key);
			int cx = (int) (key >> 32);
			int cz = (int) key;
			if (world.getChunkProvider().chunkExists(cx, cz)) {
				Chunk chunk = world.getChunkFromChunkCoords(cx, cz);
				LodChunkData data = store.get(key);
				if (data == null) {
					data = new LodChunkData(cx, cz);
					store.put(key, data);
				}
				LodColumnSampler.sampleChunk(world, chunk, data, cfg);
				++dataRevision;
				++statImportedTotal;
			}
		}

		// 2. expanding ring scan: import real chunks, generate missing ones
		int camChunkX = (int) Math.floor(mc.getRenderViewEntity() != null ? mc.getRenderViewEntity().posX / 16.0 : 0.0);
		int camChunkZ = (int) Math.floor(mc.getRenderViewEntity() != null ? mc.getRenderViewEntity().posZ / 16.0 : 0.0);
		if (camChunkX != scanCenterX || camChunkZ != scanCenterZ) {
			scanCenterX = camChunkX;
			scanCenterZ = camChunkZ;
			// restart near the player when they travel; keep the phase
			scanRing = 1;
			scanRingIndex = 0;
		}

		int lodRadiusChunks = cfg.lodChunkRenderDistanceRadius;
		if (cfg.generationMaxChunkRadius > 0 && cfg.generationMaxChunkRadius < lodRadiusChunks) {
			// generation bounds only limit generation, not import; the scan
			// still walks the render area
		}
		int maxRing = lodRadiusChunks + 2;
		boolean canGenerate = cfg.enableDistantGeneration
				&& cfg.distantGeneratorMode != DistantHorizonsConfig.MODE_PRE_EXISTING_ONLY;
		int genBound = cfg.generationMaxChunkRadius > 0 ? cfg.generationMaxChunkRadius : Integer.MAX_VALUE;

		int processed = 0;
		while (System.nanoTime() < deadline) {
			if (scanRing > maxRing) {
				scanRing = 1;
				scanRingIndex = 0;
				if (cfg.distantGeneratorPlan == DistantHorizonsConfig.PLAN_SURFACE_THEN_CHUNKS
						&& scanPhase == LodNoiseGenerator.PHASE_SURFACE && canGenerate) {
					// the surface sweep completed; start the chunk-detail sweep
					scanPhase = LodNoiseGenerator.PHASE_FEATURES;
				} else {
					scanPhase = LodNoiseGenerator.PHASE_SURFACE;
				}
			}

			int side = scanRing * 2;
			int perimeter = side * 4;
			int pos = scanRingIndex;
			int dx, dz;
			if (pos < side) {
				dx = -scanRing + pos;
				dz = -scanRing;
			} else if (pos < side * 2) {
				dx = scanRing;
				dz = -scanRing + (pos - side);
			} else if (pos < side * 3) {
				dx = scanRing - (pos - side * 2);
				dz = scanRing;
			} else {
				dx = -scanRing;
				dz = scanRing - (pos - side * 3);
			}
			++scanRingIndex;
			if (scanRingIndex >= perimeter) {
				scanRingIndex = 0;
				++scanRing;
			}

			int cx = camChunkX + dx;
			int cz = camChunkZ + dz;
			long key = key(cx, cz);
			LodChunkData existing = store.get(key);
			boolean exists = world.getChunkProvider().chunkExists(cx, cz);

			if (exists) {
				if (existing == null || existing.source != 0) {
					Chunk chunk = world.getChunkFromChunkCoords(cx, cz);
					LodChunkData data = existing != null ? existing : new LodChunkData(cx, cz);
					LodColumnSampler.sampleChunk(world, chunk, data, cfg);
					if (existing == null) {
						store.put(key, data);
					}
					++dataRevision;
					++statImportedTotal;
				}
			} else if (canGenerate && existing == null && Math.abs(dx) <= genBound && Math.abs(dz) <= genBound) {
				boolean surfaceOnly = cfg.distantGeneratorMode == DistantHorizonsConfig.MODE_SURFACE
						|| cfg.distantGeneratorPlan == DistantHorizonsConfig.PLAN_SURFACE;
				int phase;
				if (cfg.distantGeneratorPlan == DistantHorizonsConfig.PLAN_CHUNKS) {
					phase = LodNoiseGenerator.PHASE_FEATURES;
				} else if (surfaceOnly) {
					phase = LodNoiseGenerator.PHASE_SURFACE;
				} else {
					phase = scanPhase;
				}
				LodChunkData data = new LodChunkData(cx, cz);
				LodNoiseGenerator.generateChunk(seed, cx, cz, data, cfg, phase);
				store.put(key, data);
				++dataRevision;
				++statGeneratedTotal;
			} else if (canGenerate && existing != null && existing.source == 1
					&& scanPhase == LodNoiseGenerator.PHASE_FEATURES
					&& cfg.distantGeneratorPlan == DistantHorizonsConfig.PLAN_SURFACE_THEN_CHUNKS
					&& Math.abs(dx) <= genBound && Math.abs(dz) <= genBound) {
				LodNoiseGenerator.generateChunk(seed, cx, cz, existing, cfg, LodNoiseGenerator.PHASE_FEATURES);
				++dataRevision;
				++statGeneratedTotal;
			}

			if (++processed > 4096) {
				break;
			}
		}

		statStored = store.size();
		statDirty = dirtyChunkList.size();
		statScanBacklog = processed;
	}

	/** Estimated chunk count the distant generator still wants around the player. */
	public int estimatePendingGeneration(Minecraft mc) {
		if (mc.theWorld == null || mc.getRenderViewEntity() == null) {
			return 0;
		}
		DistantHorizonsConfig cfg = mc.gameSettings.distantHorizonsConfig;
		if (!cfg.enableDistantGeneration
				|| cfg.distantGeneratorMode == DistantHorizonsConfig.MODE_PRE_EXISTING_ONLY) {
			return 0;
		}
		int r = cfg.lodChunkRenderDistanceRadius;
		if (cfg.generationMaxChunkRadius > 0 && cfg.generationMaxChunkRadius < r) {
			r = cfg.generationMaxChunkRadius;
		}
		int camChunkX = (int) Math.floor(mc.getRenderViewEntity().posX / 16.0);
		int camChunkZ = (int) Math.floor(mc.getRenderViewEntity().posZ / 16.0);
		int pending = 0;
		// sparse probe: a 4 chunk stride sample of the area, scaled back up
		int probed = 0;
		for (int dz = -r; dz <= r; dz += 4) {
			for (int dx = -r; dx <= r; dx += 4) {
				++probed;
				if (store.get(key(camChunkX + dx, camChunkZ + dz)) == null) {
					++pending;
				}
			}
		}
		long total = (2L * r + 1L) * (2L * r + 1L);
		return probed > 0 ? (int) ((long) pending * total / probed) : 0;
	}

	public int getStoredChunkCount() {
		return store.size();
	}

	private static long key(int x, int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
	}
}
