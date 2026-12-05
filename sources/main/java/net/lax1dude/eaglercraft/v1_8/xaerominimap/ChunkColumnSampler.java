package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/**
 * Allocation-free (steady-state) column sampler for surface and cave minimap
 * tiles.
 *
 * <p>
 * Reads {@link ExtendedBlockStorage} arrays directly instead of constructing
 * {@code BlockPos} objects per block. A single reusable 18x18 biome grid around
 * the chunk provides exact vanilla 3x3 biome color blending without neighbor
 * lookups inside the 16x16 column loop.
 */
public final class ChunkColumnSampler {

	private final BlockColorTable colors;
	private MinimapConfig cfg;

	private final BiomeGenBase[] biomeGrid = new BiomeGenBase[18 * 18];
	private final BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();

	public ChunkColumnSampler(BlockColorTable colors, MinimapConfig cfg) {
		this.colors = colors;
		this.cfg = cfg;
	}

	public void setConfig(MinimapConfig cfg) {
		this.cfg = cfg;
	}

	public static boolean isChunkLoaded(WorldClient world, int cx, int cz) {
		if (world == null || world.getChunkProvider() == null) {
			return false;
		}
		Chunk c = world.getChunkProvider().provideChunk(cx, cz);
		return c != null && !(c instanceof EmptyChunk) && c.isLoaded();
	}

	public static Chunk getLoadedChunk(WorldClient world, int cx, int cz) {
		if (world == null || world.getChunkProvider() == null) {
			return null;
		}
		Chunk c = world.getChunkProvider().provideChunk(cx, cz);
		return c != null && !(c instanceof EmptyChunk) && c.isLoaded() ? c : null;
	}

	private static BiomeGenBase biomeFromId(int id) {
		BiomeGenBase b = BiomeGenBase.getBiome(id & 255);
		return b == null ? BiomeGenBase.plains : b;
	}

	/** Fills the 18x18 biome neighborhood around chunk (cx, cz). */
	private void loadBiomeNeighborhood(WorldClient world, int cx, int cz) {
		for (int oz = -1; oz <= 1; ++oz) {
			for (int ox = -1; ox <= 1; ++ox) {
				Chunk nc = getLoadedChunk(world, cx + ox, cz + oz);
				byte[] arr = nc != null ? nc.getBiomeArray() : null;
				int baseX = ox * 16;
				int baseZ = oz * 16;
				int minX = Math.max(-1, baseX);
				int maxX = Math.min(16, baseX + 15);
				int minZ = Math.max(-1, baseZ);
				int maxZ = Math.min(16, baseZ + 15);
				for (int bz = minZ; bz <= maxZ; ++bz) {
					int row = (bz + 1) * 18;
					int srcRow = (bz & 15) << 4;
					for (int bx = minX; bx <= maxX; ++bx) {
						biomeGrid[row + bx + 1] = arr != null ? biomeFromId(arr[srcRow | (bx & 15)])
								: BiomeGenBase.plains;
					}
				}
			}
		}
	}

	private int tintFor(int tintKind, int lx, int lz, int wx, int y, int wz) {
		if (tintKind == BlockColorTable.TINT_NONE) {
			return 0xFFFFFF;
		}
		mutablePos.func_181079_c(wx, y, wz);
		int centerIdx = (lz + 1) * 18 + (lx + 1);
		if (!cfg.biomeBlending) {
			BiomeGenBase b = biomeGrid[centerIdx];
			if (tintKind == BlockColorTable.TINT_GRASS) {
				return b.getGrassColorAtPos(mutablePos);
			}
			if (tintKind == BlockColorTable.TINT_FOLIAGE) {
				return b.getFoliageColorAtPos(mutablePos);
			}
			return b.waterColorMultiplier;
		}
		// Exact 3x3 average used by BiomeColorHelper.func_180285_a.
		int r = 0, g = 0, bl = 0;
		for (int dz = -1; dz <= 1; ++dz) {
			int row = centerIdx + dz * 18;
			for (int dx = -1; dx <= 1; ++dx) {
				BiomeGenBase b = biomeGrid[row + dx];
				mutablePos.func_181079_c(wx + dx, y, wz + dz);
				int c;
				if (tintKind == BlockColorTable.TINT_GRASS) {
					c = b.getGrassColorAtPos(mutablePos);
				} else if (tintKind == BlockColorTable.TINT_FOLIAGE) {
					c = b.getFoliageColorAtPos(mutablePos);
				} else {
					c = b.waterColorMultiplier;
				}
				r += (c >> 16) & 0xFF;
				g += (c >> 8) & 0xFF;
				bl += c & 0xFF;
			}
		}
		mutablePos.func_181079_c(wx, y, wz);
		return ((r / 9 & 0xFF) << 16) | ((g / 9 & 0xFF) << 8) | (bl / 9 & 0xFF);
	}

	private int sampleTinted(ExtendedBlockStorage sec, int ly, int lx, int lz, int wx, int y, int wz,
			int[] outFlags) {
		IBlockState state = sec.get(lx, ly, lz);
		int rgb = colors.getBaseRGB(state);
		int tk = colors.getTintKind(state);
		if (tk != BlockColorTable.TINT_NONE) {
			rgb = MinimapMath.mulRGB(rgb, tintFor(tk, lx, lz, wx, y, wz));
		}
		outFlags[0] = colors.getFlags(state);
		return rgb;
	}

	private static int highestNonEmptyY(ExtendedBlockStorage[] sections) {
		for (int s = sections.length - 1; s >= 0; --s) {
			ExtendedBlockStorage sec = sections[s];
			if (sec != null && !sec.isEmpty()) {
				return (s << 4) | 15;
			}
		}
		return -1;
	}

	/** Samples a surface tile for chunk (cx, cz). Returns null if the chunk is not loaded. */
	public MinimapChunkTile sampleSurface(WorldClient world, int cx, int cz, int rescanSig) {
		Chunk chunk = getLoadedChunk(world, cx, cz);
		if (chunk == null) {
			return null;
		}
		loadBiomeNeighborhood(world, cx, cz);
		ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
		boolean hasNoSky = world.provider.getHasNoSky();
		int noSkyVal = Chunk.getNoSkyLightValue();
		MinimapChunkTile tile = new MinimapChunkTile(cx, cz, -1);
		tile.rescanSignature = rescanSig;
		tile.sampledMs = System.currentTimeMillis();

		int startY = highestNonEmptyY(sections);
		int baseX = cx << 4;
		int baseZ = cz << 4;
		int[] flOut = new int[1];

		for (int lz = 0; lz < 16; ++lz) {
			for (int lx = 0; lx < 16; ++lx) {
				int idx = (lz << 4) | lx;
				if (startY < 0) {
					// Loaded chunk with no blocks (void/End sky): no surface.
					tile.meta[idx] = 0;
					continue;
				}
				int wx = baseX + lx;
				int wz = baseZ + lz;
				int topY = -1;
				int topRGB = 0;
				int topFlags = 0;
				int groundY = -1;
				int groundRGB = 0;
				int waterDepth = 0;

				int y = startY;
				while (y >= 0) {
					ExtendedBlockStorage sec = sections[y >> 4];
					if (sec == null || sec.isEmpty()) {
						y = ((y >> 4) << 4) - 1;
						continue;
					}
					int ly = y & 15;
					IBlockState st = sec.get(lx, ly, lz);
					if (st.getBlock() == Blocks.air) {
						--y;
						continue;
					}
					int fl = colors.getFlags(st);
					if ((fl & BlockColorTable.F_SKIP) != 0) {
						--y;
						continue;
					}
					int rgb = sampleTinted(sec, ly, lx, lz, wx, y, wz, flOut);
					fl = flOut[0];
					if ((fl & BlockColorTable.F_SHORT) != 0) {
						--y;
					}
					if (topY < 0) {
						topY = y;
						topRGB = rgb;
						topFlags = fl;
						if ((fl & BlockColorTable.F_TRANSLUCENT) != 0) {
							if ((fl & BlockColorTable.F_WATER) != 0) {
								waterDepth = 1;
							}
							--y;
							continue;
						}
						groundY = y;
						groundRGB = rgb;
						break;
					} else {
						if ((fl & BlockColorTable.F_WATER) != 0) {
							if (waterDepth < 15) {
								++waterDepth;
							}
							--y;
							continue;
						}
						if ((fl & BlockColorTable.F_TRANSLUCENT) != 0) {
							// Ice/glass between water and ground: keep searching for solid ground.
							--y;
							continue;
						}
						groundY = y;
						groundRGB = rgb;
						break;
					}
				}

				if (topY < 0) {
					tile.meta[idx] = 0;
					continue;
				}
				if (groundY < 0) {
					groundY = 0;
					groundRGB = (topFlags & BlockColorTable.F_WATER) != 0 ? 0x0A1830 : 0x202020;
				}
				int lightY = topY + 1;
				int sky = hasNoSky ? noSkyVal : 15;
				int blk = 0;
				if (lightY < 256) {
					ExtendedBlockStorage lsec = sections[lightY >> 4];
					if (lsec != null) {
						sky = hasNoSky ? noSkyVal : lsec.getExtSkylightValue(lx, lightY & 15, lz);
						blk = lsec.getExtBlocklightValue(lx, lightY & 15, lz);
					}
				}
				int metaFlags = MinimapChunkTile.HAS_SURFACE | MinimapChunkTile.HAS_GROUND
						| ((topFlags & BlockColorTable.F_WATER) != 0 ? MinimapChunkTile.IS_WATER : 0);
				tile.topRGB[idx] = topRGB;
				tile.groundRGB[idx] = groundRGB;
				tile.meta[idx] = MinimapChunkTile.packMeta(topY, groundY, waterDepth, blk, sky, metaFlags);
			}
		}
		return tile;
	}

	/**
	 * Samples a cave tile for the 4-block vertical band {@code yBand}
	 * (playerY &gt;&gt; 2). Shows the walkable air pocket nearest the player and
	 * the floor directly beneath it within {@code caveMapsDepth} blocks.
	 */
	public MinimapChunkTile sampleCave(WorldClient world, int cx, int cz, int yBand, int rescanSig) {
		Chunk chunk = getLoadedChunk(world, cx, cz);
		if (chunk == null) {
			return null;
		}
		loadBiomeNeighborhood(world, cx, cz);
		ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
		boolean hasNoSky = world.provider.getHasNoSky();
		int noSkyVal = Chunk.getNoSkyLightValue();
		MinimapChunkTile tile = new MinimapChunkTile(cx, cz, yBand);
		tile.rescanSignature = rescanSig;
		tile.sampledMs = System.currentTimeMillis();

		int refY = MinimapMath.clamp((yBand << 2) + 1, 1, 254);
		int maxY = Math.min(255, refY + 3);
		int minY = Math.max(1, refY - cfg.caveDepth);
		int baseX = cx << 4;
		int baseZ = cz << 4;
		int[] flOut = new int[1];

		for (int lz = 0; lz < 16; ++lz) {
			for (int lx = 0; lx < 16; ++lx) {
				int idx = (lz << 4) | lx;
				int wx = baseX + lx;
				int wz = baseZ + lz;
				int bestFloorY = -1;
				int bestAirY = -1;
				int bestDist = Integer.MAX_VALUE;
				int floorRGB = 0x2A2A2A;
				boolean floorWater = false;
				int waterDepth = 0;

				// Search walkable spaces from refY outward (closest head level first).
				for (int dy = 0; dy <= cfg.caveDepth + 3; ++dy) {
					int ay1 = refY + dy;
					int ay2 = refY - dy;
					if (ay1 > maxY) {
						ay1 = -1;
					}
					if (ay2 < minY) {
						ay2 = -1;
					}
					if (ay1 < 0 && ay2 < 0) {
						break;
					}
					for (int pass = 0; pass < 2; ++pass) {
						int ay = pass == 0 ? ay1 : ay2;
						if (ay < 0 || (pass == 1 && ay == ay1)) {
							continue;
						}
						ExtendedBlockStorage asec = sections[ay >> 4];
						if (asec == null) {
							// Empty section above build height is open air, not an underground cave.
							continue;
						}
						Block ab = asec.get(lx, ay & 15, lz).getBlock();
						if (ab.getMaterial().blocksMovement()) {
							continue;
						}
						// Find floor below this air pocket.
						int fy = ay - 1;
						IBlockState floorState = null;
						int wDepth = 0;
						while (fy >= 1) {
							ExtendedBlockStorage fsec = sections[fy >> 4];
							if (fsec == null) {
								fy = ((fy >> 4) << 4) - 1;
								continue;
							}
							IBlockState fst = fsec.get(lx, fy & 15, lz);
							Block fb = fst.getBlock();
							if (fb == Blocks.air) {
								--fy;
								continue;
							}
							int ffl = colors.getFlags(fst);
							if ((ffl & BlockColorTable.F_WATER) != 0) {
								if (wDepth < 15) {
									++wDepth;
								}
								--fy;
								continue;
							}
							if (!fb.getMaterial().blocksMovement() || (ffl & BlockColorTable.F_SKIP) != 0) {
								--fy;
								continue;
							}
							floorState = fst;
							break;
						}
						if (floorState != null) {
							int dist = Math.abs(ay - refY);
							if (dist < bestDist) {
								bestDist = dist;
								bestFloorY = fy;
								bestAirY = ay;
								waterDepth = wDepth;
								floorRGB = colors.getBaseRGB(floorState);
								int tk = colors.getTintKind(floorState);
								if (tk != BlockColorTable.TINT_NONE) {
									floorRGB = MinimapMath.mulRGB(floorRGB, tintFor(tk, lx, lz, wx, fy, wz));
								}
								floorWater = wDepth > 0 || (colors.getFlags(floorState) & BlockColorTable.F_WATER) != 0;
								break;
							}
						}
					}
				}

				if (bestAirY < 0) {
					// Solid rock in this band: sample rock color at refY for dark cave fill.
					ExtendedBlockStorage rsec = sections[refY >> 4];
					if (rsec != null) {
						floorRGB = sampleTinted(rsec, refY & 15, lx, lz, wx, refY, wz, flOut);
					}
					tile.topRGB[idx] = floorRGB;
					tile.groundRGB[idx] = floorRGB;
					tile.meta[idx] = MinimapChunkTile.packMeta(refY, refY, 0, 0, 0, MinimapChunkTile.IS_CAVE);
					continue;
				}

				int sky = hasNoSky ? noSkyVal : 15;
				int blk = 0;
				ExtendedBlockStorage lsec = sections[bestAirY >> 4];
				if (lsec != null) {
					sky = hasNoSky ? noSkyVal : lsec.getExtSkylightValue(lx, bestAirY & 15, lz);
					blk = lsec.getExtBlocklightValue(lx, bestAirY & 15, lz);
				}
				// Also consider block light at head level + 1 so torches light the corridor.
				if (bestAirY + 1 < 256) {
					ExtendedBlockStorage hsec = sections[(bestAirY + 1) >> 4];
					if (hsec != null) {
						blk = Math.max(blk, hsec.getExtBlocklightValue(lx, (bestAirY + 1) & 15, lz));
					}
				}
				int mflags = MinimapChunkTile.HAS_SURFACE | MinimapChunkTile.HAS_GROUND | MinimapChunkTile.IS_CAVE
						| (floorWater ? MinimapChunkTile.IS_WATER : 0);
				int topRGB = floorWater ? 0x2A55AA : floorRGB;
				tile.topRGB[idx] = topRGB;
				tile.groundRGB[idx] = floorRGB;
				tile.meta[idx] = MinimapChunkTile.packMeta(bestFloorY, bestFloorY, waterDepth, blk, sky, mflags);
			}
		}
		return tile;
	}

	/**
	 * Automatic cave-mode test: player is under a continuous solid roof of at
	 * least {@code caveRoofSize} x {@code caveRoofSize} blocks (1x1, 3x3, ...)
	 * and either below sea level, in a sky-less/roofed dimension, or deep under
	 * an overhang/mountain.
	 */
	public static boolean shouldUseAutoCaveMode(WorldClient world, MinimapConfig cfg, double px, double py, double pz) {
		if (world == null || !cfg.autoCaveMode) {
			return false;
		}
		int bx = (int) Math.floor(px);
		int by = (int) Math.floor(py);
		int bz = (int) Math.floor(pz);
		if (by < 1 || by >= 254) {
			return false;
		}
		int size = cfg.caveRoofSize;
		if (size % 2 == 0) {
			--size;
		}
		if (size < 1) {
			size = 1;
		}
		int r = size >> 1;
		boolean hasNoSky = world.provider.getHasNoSky();
		int sea = 63; // client worlds do not sync sea level in 1.8.8 (matches DH)

		for (int dz = -r; dz <= r; ++dz) {
			for (int dx = -r; dx <= r; ++dx) {
				Chunk c = getLoadedChunk(world, (bx + dx) >> 4, (bz + dz) >> 4);
				if (c == null) {
					return false;
				}
				int lx = (bx + dx) & 15;
				int lz = (bz + dz) & 15;
				ExtendedBlockStorage[] secs = c.getBlockStorageArray();
				int roofY = -1;
				// Check head clearance first: standing inside 2 blocks of solid rock is not a cave.
				for (int hy = by; hy <= by + 1 && hy < 256; ++hy) {
					ExtendedBlockStorage hs = secs[hy >> 4];
					if (hs != null && hs.get(lx, hy & 15, lz).getBlock().isOpaqueCube()) {
						return false;
					}
				}
				for (int y = by + 2; y < 256; ++y) {
					ExtendedBlockStorage sec = secs[y >> 4];
					if (sec == null) {
						if (hasNoSky) {
							continue;
						}
						// Empty section under open sky: check if higher sections have blocks.
						boolean anyHigher = false;
						for (int s = (y >> 4) + 1; s < secs.length; ++s) {
							if (secs[s] != null && !secs[s].isEmpty()) {
								anyHigher = true;
								break;
							}
						}
						if (!anyHigher) {
							break;
						}
						y = ((y >> 4) << 4) + 15;
						continue;
					}
					Block b = sec.get(lx, y & 15, lz).getBlock();
					if (b.getLightOpacity() > 0 && b.getMaterial() != Material.water) {
						roofY = y;
					}
				}
				if (roofY < 0) {
					return false;
				}
				if (!hasNoSky && by >= sea && roofY - by < 6) {
					return false;
				}
			}
		}
		return true;
	}
}
