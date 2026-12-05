package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.EaglerZLIB;
import net.lax1dude.eaglercraft.v1_8.internal.vfs2.VFile2;
import net.minecraft.client.multiplayer.WorldClient;

/**
 * Bounded, single-threaded minimap tile cache and sampler scheduler.
 *
 * <p>
 * Follows the same TeaVM constraints as {@code LodTerrainManager}: no worker
 * threads, strict LRU caps, a deduplicated dirty queue fed by
 * {@code RenderGlobal} block/chunk updates, and a center-out ring scan around
 * the player bounded by {@code System.nanoTime()} each client tick.
 *
 * <p>
 * Optional map persistence stores 8x8-chunk surface regions as GZIP-compressed
 * files under {@code minimap/mapdata/<world>/<dimension>/r.<rx>.<rz>.gz} in the
 * Eaglercraft VFS, debounced to at most one region write per 1.5 seconds.
 */
public final class MinimapTileCache {

	public static final int MAX_SURFACE_TILES = 1024;
	public static final int MAX_CAVE_TILES = 256;
	public static final int MAX_DIRTY_QUEUE = 512;
	public static final int MAX_REGION_BUFFERS = 16;
	public static final int MAX_PROBED_REGIONS = 256;
	public static final long STALE_TILE_MS = 45000L;
	public static final long REGION_SAVE_INTERVAL_MS = 1500L;
	private static final int REGION_MAGIC = 0x584D4D32; // "XMM2"

	private final ChunkColumnSampler sampler;
	private final MinimapConfig cfg;

	private String worldKey = "none";
	private String dimToken = "overworld";
	private int currentRescanSig = 0;
	private boolean sessionActive = false;

	private final LinkedHashMap<Long, MinimapChunkTile> surfaceTiles = new LinkedHashMap<Long, MinimapChunkTile>(
			256, 0.75F, true) {

		private static final long serialVersionUID = 1L;
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, MinimapChunkTile> eldest) {
			return size() > MAX_SURFACE_TILES;
		}
	};

	private final LinkedHashMap<Long, MinimapChunkTile> caveTiles = new LinkedHashMap<Long, MinimapChunkTile>(
			64, 0.75F, true) {

		private static final long serialVersionUID = 1L;
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, MinimapChunkTile> eldest) {
			return size() > MAX_CAVE_TILES;
		}
	};

	private final LinkedHashSet<Long> dirtyChunks = new LinkedHashSet<>();

	private static final class RegionBuffer {
		final int rx;
		final int rz;
		final MinimapChunkTile[] slots = new MinimapChunkTile[64];
		long presentMask;
		boolean dirty;
		boolean fileLoaded;

		RegionBuffer(int rx, int rz) {
			this.rx = rx;
			this.rz = rz;
		}
	}

	private final LinkedHashMap<Long, RegionBuffer> regions = new LinkedHashMap<Long, RegionBuffer>(16, 0.75F, true) {

		private static final long serialVersionUID = 1L;
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, RegionBuffer> eldest) {
			if (size() > MAX_REGION_BUFFERS) {
				RegionBuffer rb = eldest.getValue();
				if (rb.dirty && sessionActive && cfg.persistMapData) {
					saveRegion(rb);
				}
				return true;
			}
			return false;
		}
	};

	private final LinkedHashSet<Long> missingRegionFiles = new LinkedHashSet<>();
	private long lastRegionSaveMs = 0L;

	// Center-out ring scan state
	private int lastPlayerCX = Integer.MIN_VALUE;
	private int lastPlayerCZ = Integer.MIN_VALUE;
	private int lastScanRadius = -1;
	private int scanCursor = 0;
	private int lastCaveBand = -1;

	// Telemetry for F3 / diagnostics
	public int sampledThisTick;
	public int totalSampled;

	public MinimapTileCache(ChunkColumnSampler sampler, MinimapConfig cfg) {
		this.sampler = sampler;
		this.cfg = cfg;
	}

	public void clearMemory() {
		surfaceTiles.clear();
		caveTiles.clear();
		dirtyChunks.clear();
		regions.clear();
		missingRegionFiles.clear();
		scanCursor = 0;
		lastPlayerCX = Integer.MIN_VALUE;
		lastPlayerCZ = Integer.MIN_VALUE;
		lastScanRadius = -1;
		lastCaveBand = -1;
	}

	/** Flushes pending region writes and detaches from the current world/dimension. */
	public void endSession(boolean persist) {
		if (sessionActive && persist && cfg.persistMapData) {
			for (RegionBuffer rb : regions.values()) {
				if (rb.dirty) {
					saveRegion(rb);
				}
			}
		}
		sessionActive = false;
		clearMemory();
	}

	private void beginSessionIfNeeded(WorldIdentity ident) {
		String wk = ident.worldKey;
		String dt = WorldIdentity.dimensionNameToken(ident.dimensionId);
		if (!sessionActive || !wk.equals(worldKey) || !dt.equals(dimToken)) {
			if (sessionActive) {
				endSession(true);
			}
			worldKey = wk;
			dimToken = dt;
			sessionActive = true;
			currentRescanSig = computeRescanSig();
		}
	}

	private int computeRescanSig() {
		return cfg.getRescanSignature() * 31 + samplerColorGeneration();
	}

	private int samplerColorGeneration() {
		return colorTableGeneration;
	}

	/** Updated by MinimapAPI when resources reload. */
	private int colorTableGeneration = 0;

	public void setColorGeneration(int gen) {
		this.colorTableGeneration = gen;
	}

	public MinimapChunkTile getSurfaceTile(int cx, int cz) {
		return surfaceTiles.get(MinimapMath.chunkKey(cx, cz));
	}

	/** Read-only lookup that does not disturb LRU order during inner pixel loops. */
	public MinimapChunkTile peekSurfaceTile(int cx, int cz) {
		return surfaceTiles.get(MinimapMath.chunkKey(cx, cz));
	}

	public MinimapChunkTile getCaveTile(int cx, int cz, int yBand) {
		return caveTiles.get(caveKey(cx, cz, yBand));
	}

	public static long caveKey(int cx, int cz, int yBand) {
		return ((long) (cx & 0x3FFFFF) << 28) | ((long) (cz & 0x3FFFFF) << 6) | (yBand & 0x3F);
	}

	/** Marks the chunk containing a block change (plus edge neighbors for slope normals). */
	public void onBlockChanged(int bx, int bz) {
		if (!sessionActive) {
			return;
		}
		int cx = bx >> 4;
		int cz = bz >> 4;
		enqueueDirty(cx, cz);
		int lx = bx & 15;
		int lz = bz & 15;
		if (lx == 0) {
			enqueueDirty(cx - 1, cz);
		} else if (lx == 15) {
			enqueueDirty(cx + 1, cz);
		}
		if (lz == 0) {
			enqueueDirty(cx, cz - 1);
		} else if (lz == 15) {
			enqueueDirty(cx, cz + 1);
		}
		if (lx == 0 && lz == 0) {
			enqueueDirty(cx - 1, cz - 1);
		} else if (lx == 0 && lz == 15) {
			enqueueDirty(cx - 1, cz + 1);
		} else if (lx == 15 && lz == 0) {
			enqueueDirty(cx + 1, cz - 1);
		} else if (lx == 15 && lz == 15) {
			enqueueDirty(cx + 1, cz + 1);
		}
	}

	/** Marks every chunk in an inclusive block-coordinate range dirty (chunk packets). */
	public void onBlockRangeChanged(int x1, int z1, int x2, int z2) {
		if (!sessionActive) {
			return;
		}
		int cx1 = x1 >> 4;
		int cz1 = z1 >> 4;
		int cx2 = x2 >> 4;
		int cz2 = z2 >> 4;
		int w = cx2 - cx1 + 1;
		int h = cz2 - cz1 + 1;
		if (w <= 0 || h <= 0) {
			return;
		}
		if ((long) w * (long) h > 64L) {
			// Large render reload: rescan the nearby view on the normal ring pass.
			scanCursor = 0;
			long now = System.currentTimeMillis();
			for (MinimapChunkTile t : surfaceTiles.values()) {
				t.sampledMs = now - STALE_TILE_MS - 1L;
			}
			return;
		}
		for (int cz = cz1; cz <= cz2; ++cz) {
			for (int cx = cx1; cx <= cx2; ++cx) {
				enqueueDirty(cx, cz);
			}
		}
	}

	public void onChunkUnloaded(int cx, int cz) {
		long key = MinimapMath.chunkKey(cx, cz);
		surfaceTiles.remove(key);
		dirtyChunks.remove(key);
		for (int band = 0; band < 64; ++band) {
			caveTiles.remove(caveKey(cx, cz, band));
		}
	}

	private void enqueueDirty(int cx, int cz) {
		long key = MinimapMath.chunkKey(cx, cz);
		if (dirtyChunks.size() >= MAX_DIRTY_QUEUE && !dirtyChunks.contains(key)) {
			Iterator<Long> it = dirtyChunks.iterator();
			if (it.hasNext()) {
				it.next();
				it.remove();
			}
		}
		dirtyChunks.add(key);
	}

	/**
	 * Runs one budgeted update pass around the player.
	 *
	 * @param radiusChunks number of chunks around the player needed by the renderer
	 */
	public void tick(WorldClient world, WorldIdentity ident, double px, double py, double pz, boolean caveActive,
			int radiusChunks, long budgetNanos) {
		if (world == null || "none".equals(ident.worldKey)) {
			return;
		}
		beginSessionIfNeeded(ident);
		sampledThisTick = 0;
		sampler.setConfig(cfg);

		int sig = computeRescanSig();
		if (sig != currentRescanSig) {
			currentRescanSig = sig;
			// Keep persisted far-away regions visible; loaded chunks rescan via dirty queue.
			for (MinimapChunkTile t : surfaceTiles.values()) {
				t.rescanSignature = 0;
			}
			caveTiles.clear();
			for (int dz = -radiusChunks - 1; dz <= radiusChunks + 1; ++dz) {
				for (int dx = -radiusChunks - 1; dx <= radiusChunks + 1; ++dx) {
					enqueueDirty(((int) Math.floor(px) >> 4) + dx, ((int) Math.floor(pz) >> 4) + dz);
				}
			}
		}

		long deadline = System.nanoTime() + budgetNanos;
		int pcx = (int) Math.floor(px) >> 4;
		int pcz = (int) Math.floor(pz) >> 4;
		int radius = MinimapMath.clamp(radiusChunks, 3, 24);
		int caveBand = MinimapMath.clamp(((int) Math.floor(py)) >> 2, 0, 63);

		// 1. Dirty chunks first (block edits and freshly received chunk packets).
		Iterator<Long> it = dirtyChunks.iterator();
		while (it.hasNext()) {
			if (sampledThisTick > 0 && System.nanoTime() >= deadline) {
				break;
			}
			long key = it.next();
			it.remove();
			int cx = (int) (key >> 32);
			int cz = (int) key;
			if (Math.abs(cx - pcx) > radius + 8 || Math.abs(cz - pcz) > radius + 8) {
				continue;
			}
			if (caveActive) {
				MinimapChunkTile ct = sampler.sampleCave(world, cx, cz, caveBand, currentRescanSig);
				if (ct != null) {
					caveTiles.put(caveKey(cx, cz, caveBand), ct);
					++sampledThisTick;
					++totalSampled;
				}
			} else {
				sampleAndStoreSurface(world, cx, cz);
			}
		}

		// 2. Center-out ring scan for missing/stale tiles in the current view.
		if (pcx != lastPlayerCX || pcz != lastPlayerCZ || radius != lastScanRadius || caveActive != (lastCaveBand >= 0)
				|| (caveActive && caveBand != lastCaveBand)) {
			scanCursor = 0;
			lastPlayerCX = pcx;
			lastPlayerCZ = pcz;
			lastScanRadius = radius;
			lastCaveBand = caveActive ? caveBand : -1;
		}
		int side = (radius << 1) + 1;
		int totalOffsets = side * side;
		int checked = 0;
		long nowMs = System.currentTimeMillis();
		while (checked < totalOffsets) {
			if (System.nanoTime() >= deadline) {
				break;
			}
			int idx = scanCursor % totalOffsets;
			++scanCursor;
			++checked;
			int dx = (idx % side) - radius;
			int dz = (idx / side) - radius;
			int cx = pcx + dx;
			int cz = pcz + dz;
			if (!ChunkColumnSampler.isChunkLoaded(world, cx, cz)) {
				continue;
			}
			if (caveActive) {
				MinimapChunkTile t = caveTiles.get(caveKey(cx, cz, caveBand));
				if (t == null || t.rescanSignature != currentRescanSig
						|| (nowMs - t.sampledMs > STALE_TILE_MS && Math.max(Math.abs(dx), Math.abs(dz)) <= 4)) {
					MinimapChunkTile nt = sampler.sampleCave(world, cx, cz, caveBand, currentRescanSig);
					if (nt != null) {
						caveTiles.put(caveKey(cx, cz, caveBand), nt);
						++sampledThisTick;
						++totalSampled;
					}
				}
			} else {
				MinimapChunkTile t = surfaceTiles.get(MinimapMath.chunkKey(cx, cz));
				if (t == null) {
					t = loadPersistedTile(cx, cz);
				}
				if (t == null || t.rescanSignature != currentRescanSig
						|| (nowMs - t.sampledMs > STALE_TILE_MS && Math.max(Math.abs(dx), Math.abs(dz)) <= 4)) {
					sampleAndStoreSurface(world, cx, cz);
				}
			}
		}

		// 3. Debounced region persistence (at most one region file per interval).
		if (cfg.persistMapData && nowMs - lastRegionSaveMs >= REGION_SAVE_INTERVAL_MS) {
			for (RegionBuffer rb : regions.values()) {
				if (rb.dirty) {
					saveRegion(rb);
					lastRegionSaveMs = nowMs;
					break;
				}
			}
		}
	}

	private void sampleAndStoreSurface(WorldClient world, int cx, int cz) {
		MinimapChunkTile nt = sampler.sampleSurface(world, cx, cz, currentRescanSig);
		if (nt != null) {
			surfaceTiles.put(MinimapMath.chunkKey(cx, cz), nt);
			if (cfg.persistMapData) {
				RegionBuffer rb = getOrCreateRegion(cx >> 3, cz >> 3);
				int slot = ((cz & 7) << 3) | (cx & 7);
				rb.slots[slot] = nt;
				rb.presentMask |= (1L << slot);
				rb.dirty = true;
			}
			++sampledThisTick;
			++totalSampled;
		}
	}

	// ------------------------------------------------------------------
	// VFS region persistence
	// ------------------------------------------------------------------

	private RegionBuffer getOrCreateRegion(int rx, int rz) {
		long key = MinimapMath.chunkKey(rx, rz);
		RegionBuffer rb = regions.get(key);
		if (rb == null) {
			rb = new RegionBuffer(rx, rz);
			regions.put(key, rb);
		}
		return rb;
	}

	private VFile2 regionFile(int rx, int rz) {
		return new VFile2("minimap", "mapdata", worldKey, dimToken, "r." + rx + "." + rz + ".gz");
	}

	private MinimapChunkTile loadPersistedTile(int cx, int cz) {
		if (!cfg.persistMapData || !sessionActive) {
			return null;
		}
		int rx = cx >> 3;
		int rz = cz >> 3;
		long rkey = MinimapMath.chunkKey(rx, rz);
		if (missingRegionFiles.contains(rkey)) {
			return null;
		}
		RegionBuffer rb = regions.get(rkey);
		if (rb != null && rb.fileLoaded) {
			int slot = ((cz & 7) << 3) | (cx & 7);
			MinimapChunkTile t = rb.slots[slot];
			if (t != null) {
				surfaceTiles.put(MinimapMath.chunkKey(cx, cz), t);
			}
			return t;
		}
		if (rb == null) {
			rb = new RegionBuffer(rx, rz);
		}
		rb.fileLoaded = true;
		VFile2 file = regionFile(rx, rz);
		if (!file.exists()) {
			rememberMissingRegion(rkey);
			regions.put(rkey, rb);
			return null;
		}
		try {
			byte[] raw = file.getAllBytes();
			if (raw == null || raw.length == 0) {
				rememberMissingRegion(rkey);
				regions.put(rkey, rb);
				return null;
			}
			DataInputStream in = new DataInputStream(
					EaglerZLIB.newGZIPInputStream(new ByteArrayInputStream(raw)));
			if (in.readInt() != REGION_MAGIC) {
				in.close();
				regions.put(rkey, rb);
				return null;
			}
			int loadedCount = 0;
			for (int slot = 0; slot < 64; ++slot) {
				if (!in.readBoolean()) {
					continue;
				}
				int scx = in.readInt();
				int scz = in.readInt();
				long ms = in.readLong();
				int sig = in.readInt();
				MinimapChunkTile t = new MinimapChunkTile(scx, scz, -1);
				t.sampledMs = ms;
				t.rescanSignature = sig;
				for (int i = 0; i < 256; ++i) {
					int r = in.readUnsignedByte();
					int g = in.readUnsignedByte();
					int b = in.readUnsignedByte();
					t.topRGB[i] = (r << 16) | (g << 8) | b;
				}
				for (int i = 0; i < 256; ++i) {
					int r = in.readUnsignedByte();
					int g = in.readUnsignedByte();
					int b = in.readUnsignedByte();
					t.groundRGB[i] = (r << 16) | (g << 8) | b;
				}
				for (int i = 0; i < 256; ++i) {
					t.meta[i] = in.readInt();
				}
				rb.slots[slot] = t;
				rb.presentMask |= (1L << slot);
				++loadedCount;
			}
			in.close();
			rb.dirty = false;
			regions.put(rkey, rb);
			// Publish loaded slots into the LRU surface cache.
			for (int slot = 0; slot < 64; ++slot) {
				MinimapChunkTile t = rb.slots[slot];
				if (t != null) {
					surfaceTiles.put(MinimapMath.chunkKey(t.chunkX, t.chunkZ), t);
				}
			}
			if (loadedCount == 0) {
				rememberMissingRegion(rkey);
				return null;
			}
			return surfaceTiles.get(MinimapMath.chunkKey(cx, cz));
		} catch (IOException | RuntimeException ex) {
			rememberMissingRegion(rkey);
			regions.put(rkey, rb);
			return null;
		}
	}

	private void rememberMissingRegion(long rkey) {
		if (missingRegionFiles.size() >= MAX_PROBED_REGIONS) {
			Iterator<Long> it = missingRegionFiles.iterator();
			if (it.hasNext()) {
				it.next();
				it.remove();
			}
		}
		missingRegionFiles.add(rkey);
	}

	private void saveRegion(RegionBuffer rb) {
		rb.dirty = false;
		if (rb.presentMask == 0L) {
			return;
		}
		try {
			ByteArrayOutputStream bos = new ByteArrayOutputStream(16384);
			OutputStream gz = EaglerZLIB.newGZIPOutputStream(bos);
			DataOutputStream out = new DataOutputStream(gz);
			out.writeInt(REGION_MAGIC);
			for (int slot = 0; slot < 64; ++slot) {
				MinimapChunkTile t = rb.slots[slot];
				if (t == null || (rb.presentMask & (1L << slot)) == 0L) {
					out.writeBoolean(false);
					continue;
				}
				out.writeBoolean(true);
				out.writeInt(t.chunkX);
				out.writeInt(t.chunkZ);
				out.writeLong(t.sampledMs);
				out.writeInt(t.rescanSignature);
				for (int i = 0; i < 256; ++i) {
					writeRGB(out, t.topRGB[i]);
				}
				for (int i = 0; i < 256; ++i) {
					writeRGB(out, t.groundRGB[i]);
				}
				for (int i = 0; i < 256; ++i) {
					out.writeInt(t.meta[i]);
				}
			}
			out.flush();
			gz.close();
			regionFile(rb.rx, rb.rz).setAllBytes(bos.toByteArray());
		} catch (IOException | RuntimeException ignored) {
			// VFS quota / unavailable storage must never crash the render loop.
		}
	}

	private static void writeRGB(DataOutputStream out, int rgb) throws IOException {
		out.writeByte((rgb >>> 16) & 0xFF);
		out.writeByte((rgb >>> 8) & 0xFF);
		out.writeByte(rgb & 0xFF);
	}

	/** Deletes all persisted map regions for the current world (Clear Map Cache action). */
	public int deletePersistedRegionsForCurrentWorld() {
		int deleted = 0;
		for (RegionBuffer rb : regions.values()) {
			if (regionFile(rb.rx, rb.rz).delete()) {
				++deleted;
			}
			rb.presentMask = 0L;
			java.util.Arrays.fill(rb.slots, null);
			rb.dirty = false;
		}
		try {
			VFile2 dir = new VFile2("minimap", "mapdata", worldKey);
			if (dir.exists()) {
				java.util.List<VFile2> files = dir.listFiles(true);
				for (int i = 0; i < files.size() && i < 1024; ++i) {
					VFile2 f = files.get(i);
					if (f.getName().endsWith(".gz") && f.delete()) {
						++deleted;
					}
				}
			}
		} catch (RuntimeException ignored) {
		}
		clearMemory();
		return deleted;
	}
}
