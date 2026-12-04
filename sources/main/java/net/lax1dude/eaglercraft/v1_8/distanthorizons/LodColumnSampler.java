package net.lax1dude.eaglercraft.v1_8.distanthorizons;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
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
 * Captures LOD column data (height, surface colors, water, overhangs) from a
 * real loaded chunk. This is the port's equivalent of the upstream mod
 * "importing" pre-existing chunks into its LOD database.
 *
 * <p>
 * Colors come from the block's color multiplier (biome tints for grass,
 * leaves and water) multiplied into a small base-color table for the common
 * surface blocks, matching how LOD colors are derived in the mod. Optional
 * biome blending averages tint samples around each column (the upstream
 * {@code lodBiomeBlending} setting).
 */
public class LodColumnSampler {

	private static final BlockPos.MutableBlockPos TMP_POS = new BlockPos.MutableBlockPos();

	public static void sampleChunk(World world, Chunk chunk, LodChunkData data, DistantHorizonsConfig cfg) {
		int baseX = chunk.xPosition << 4;
		int baseZ = chunk.zPosition << 4;
		int blend = cfg.lodBiomeBlending;
		boolean ignoreNonColliding = cfg.blocksToIgnore == DistantHorizonsConfig.BLOCKS_NON_COLLIDING;
		boolean wantOverhangs = cfg.verticalQuality >= DistantHorizonsConfig.VQUAL_HIGH;
		int seaLevel = 63;

		for (int z = 0; z < 16; ++z) {
			for (int x = 0; x < 16; ++x) {
				int idx = (z << 4) | x;
				int wx = baseX + x;
				int wz = baseZ + z;

				int top = chunk.getHeightValue(x, z);
				int filled = chunk.getTopFilledSegment() + 15;
				if (filled > top) {
					top = filled;
				}
				if (top > 255) {
					top = 255;
				}

				int tintRed = 0, tintGreen = 0, tintBlue = 0, tintCount = 0;
				int surfaceY = -1;
				IBlockState surfaceState = null;
				int ignoredTint = 0xFFFFFF;
				boolean hadIgnored = false;

				for (int y = top; y >= 0; --y) {
					IBlockState state = chunk.getBlockStateFaster(TMP_POS.func_181079_c(wx, y, wz));
					Block block = state.getBlock();
					if (block == Blocks.air) {
						continue;
					}
					if (ignoreNonColliding && !block.getMaterial().blocksMovement()) {
						// tall grass, flowers, torches etc. do not count for the
						// LOD's height, but may tint the surface below (tintWithAvoidedBlocks)
						if (cfg.tintWithAvoidedBlocks) {
							ignoredTint = block.colorMultiplier(world, TMP_POS.func_181079_c(wx, y, wz), 0);
							hadIgnored = true;
						}
						continue;
					}
					surfaceY = y;
					surfaceState = state;
					break;
				}

				if (surfaceState == null) {
					// fully empty column
					data.height[idx] = 0;
					data.color[idx] = 0x7CBD6B;
					data.sideColor[idx] = 0x866043;
					data.waterY[idx] = -1;
					data.secondY[idx] = -1;
					continue;
				}

				// surface color with optional biome blending (sampled as a
				// cross + corners at distance 'blend' blocks)
				Block surfaceBlock = surfaceState.getBlock();
				boolean tinted = isTintedBlock(surfaceBlock);
				if (blend > 0 && tinted) {
					int step = blend * 4;
					if (step < 1) {
						step = 1;
					}
					for (int dz = -1; dz <= 1; ++dz) {
						for (int dx = -1; dx <= 1; ++dx) {
							int sx = wx + dx * step;
							int sz = wz + dz * step;
							int tint = sampleTintAt(world, sx, sz, surfaceBlock);
							tintRed += (tint >> 16) & 255;
							tintGreen += (tint >> 8) & 255;
							tintBlue += tint & 255;
							++tintCount;
						}
					}
				} else {
					int tint = surfaceBlock.colorMultiplier(world, TMP_POS.func_181079_c(wx, surfaceY, wz), 0);
					tintRed += (tint >> 16) & 255;
					tintGreen += (tint >> 8) & 255;
					tintBlue += tint & 255;
					tintCount = 1;
				}

				int tr = tintRed / tintCount;
				int tg = tintGreen / tintCount;
				int tb = tintBlue / tintCount;
				int base = baseColorFor(surfaceBlock);
				int color = mulColor(base, tr, tg, tb);

				if (hadIgnored && cfg.tintWithAvoidedBlocks) {
					// the avoided block tints the surface below it
					int ir = (ignoredTint >> 16) & 255;
					int ig = (ignoredTint >> 8) & 255;
					int ib = ignoredTint & 255;
					int r = (((color >> 16) & 255) + ir) >> 1;
					int g = (((color >> 8) & 255) + ig) >> 1;
					int b = ((color & 255) + ib) >> 1;
					color = (r << 16) | (g << 8) | b;
				}

				data.height[idx] = (short) surfaceY;
				data.color[idx] = color;

				// grass block sides per grassSideRendering
				if (surfaceBlock == Blocks.grass) {
					switch (cfg.grassSideRendering) {
					case DistantHorizonsConfig.GRASS_SIDE_AS_GRASS:
						data.sideColor[idx] = color;
						break;
					case DistantHorizonsConfig.GRASS_SIDE_AS_DIRT:
						data.sideColor[idx] = 0x866043;
						break;
					default: // FADE_TO_DIRT
						data.sideColor[idx] = blendColor(color, 0x866043, 0.5F);
						break;
					}
				} else {
					data.sideColor[idx] = color;
				}

				// water surface
				if (surfaceY < seaLevel) {
					boolean water = false;
					int wy = seaLevel;
					IBlockState above = chunk.getBlockStateFaster(TMP_POS.func_181079_c(wx, surfaceY + 1, wz));
					if (above.getBlock().getMaterial() == Material.water) {
						water = true;
						while (wy > surfaceY + 1
								&& chunk.getBlockStateFaster(TMP_POS.func_181079_c(wx, wy, wz)).getBlock()
										.getMaterial() != Material.water) {
							--wy;
						}
					}
					if (water) {
						data.waterY[idx] = (short) wy;
						int wcol = Blocks.water.colorMultiplier(world, TMP_POS.func_181079_c(wx, wy, wz), 0);
						data.waterColor[idx] = wcol;
					} else {
						data.waterY[idx] = -1;
					}
				} else {
					data.waterY[idx] = -1;
				}

				// overhang shelf (vertical quality above HEIGHT_MAP)
				data.secondY[idx] = -1;
				data.secondColor[idx] = 0;
				if (wantOverhangs) {
					int gap = 0;
					for (int y = surfaceY - 1; y >= 0; --y) {
						IBlockState state = chunk.getBlockStateFaster(TMP_POS.func_181079_c(wx, y, wz));
						Block block = state.getBlock();
						if (block == Blocks.air) {
							++gap;
							continue;
						}
						if (gap >= 8 && block.getMaterial().blocksMovement()) {
							// found a lower shelf with a real gap above it
							int y2 = y;
							if (!cfg.enableCaveCulling || y2 >= cfg.caveCullingHeight) {
								int col = baseColorFor(block);
								int tint = block.colorMultiplier(world, TMP_POS.func_181079_c(wx, y2, wz), 0);
								data.secondY[idx] = (short) y2;
								data.secondColor[idx] = mulColor(col, (tint >> 16) & 255, (tint >> 8) & 255,
										tint & 255);
							}
							break;
						}
						gap = 0;
					}
				}
			}
		}

		data.source = 0;
		data.rebuildMips();
	}

	private static int sampleTintAt(World world, int x, int z, Block surfaceBlock) {
		int y = world.getTopSolidOrLiquidBlock(TMP_POS.func_181079_c(x, 200, z)).getY();
		if (y < 1) {
			y = 64;
		}
		return surfaceBlock.colorMultiplier(world, TMP_POS.func_181079_c(x, y, z), 0);
	}

	private static boolean isTintedBlock(Block block) {
		return block == Blocks.grass || block == Blocks.leaves || block == Blocks.leaves2 || block == Blocks.water
				|| block == Blocks.flowing_water || block == Blocks.vine || block == Blocks.tallgrass
				|| block == Blocks.double_plant;
	}

	/** Base (untinted) color of the common surface blocks, by block identity. */
	public static int baseColorFor(Block block) {
		if (block == Blocks.grass) {
			return 0xFFFFFF; // fully tinted by the biome color multiplier
		}
		if (block == Blocks.dirt) {
			return 0x866043;
		}
		if (block == Blocks.stone || block == Blocks.cobblestone || block == Blocks.mossy_cobblestone
				|| block == Blocks.stone_stairs) {
			return 0x7F7F7F;
		}
		if (block == Blocks.sand || block == Blocks.sandstone) {
			return 0xDBD3A0;
		}
		if (block == Blocks.gravel) {
			return 0x847E77;
		}
		if (block == Blocks.log || block == Blocks.log2) {
			return 0x6B5430;
		}
		if (block == Blocks.planks || block == Blocks.wooden_slab || block == Blocks.double_wooden_slab) {
			return 0xB08B53;
		}
		if (block == Blocks.leaves || block == Blocks.leaves2) {
			return 0xFFFFFF; // fully tinted
		}
		if (block == Blocks.water || block == Blocks.flowing_water) {
			return 0xFFFFFF; // fully tinted
		}
		if (block == Blocks.snow || block == Blocks.snow_layer || block == Blocks.ice || block == Blocks.packed_ice) {
			return 0xE8F4FF;
		}
		if (block == Blocks.netherrack) {
			return 0x704C45;
		}
		if (block == Blocks.soul_sand) {
			return 0x5A463B;
		}
		if (block == Blocks.mycelium) {
			return 0x8A8AA8;
		}
		if (block == Blocks.clay) {
			return 0xA4A8AF;
		}
		if (block == Blocks.obsidian) {
			return 0x14121F;
		}
		if (block == Blocks.bedrock) {
			return 0x565656;
		}
		// fall back to the material color for everything else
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
		if (mat == Material.wood) {
			return 0x8A6F41;
		}
		if (mat == Material.cloth) {
			return 0xB0B0B0;
		}
		if (mat == Material.leaves) {
			return 0x4E8A3E;
		}
		if (mat == Material.plants || mat == Material.vine) {
			return 0x6FA854;
		}
		if (mat == Material.snow || mat == Material.craftedSnow) {
			return 0xF0F8FF;
		}
		if (mat == Material.ice || mat == Material.packedIce) {
			return 0xA0C0FF;
		}
		if (mat == Material.iron) {
			return 0xD8D8D8;
		}
		return 0x808080;
	}

	private static int mulColor(int base, int r, int g, int b) {
		int br = (base >> 16) & 255;
		int bg = (base >> 8) & 255;
		int bb = base & 255;
		return ((br * r / 255) << 16) | ((bg * g / 255) << 8) | (bb * b / 255);
	}

	private static int blendColor(int a, int b, float t) {
		int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
		int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
		int r = (int) (ar + (br - ar) * t);
		int g = (int) (ag + (bg - ag) * t);
		int bl = (int) (ab + (bb - ab) * t);
		return (r << 16) | (g << 8) | bl;
	}
}
