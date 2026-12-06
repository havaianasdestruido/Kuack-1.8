package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.List;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.minecraft.EaglerTextureAtlasSprite;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockCarpet;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockSnow;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.block.BlockStainedGlassPane;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.ColorizerFoliage;

/**
 * Resolves block states to minimap base colors and column-sampling flags.
 *
 * <p>
 * In {@link MinimapConfig#COLOR_ACCURATE Accurate} mode the top-face quad UVs
 * of the baked block model are matched back to their exact atlas sprite
 * (falling back to general quads for crossed plants and to
 * {@link BlockModelShapes#getTexture(IBlockState)} for fluids / tile-entity
 * blocks), and non-transparent sprite pixels are averaged. In
 * {@link MinimapConfig#COLOR_VANILLA Vanilla} mode {@code Block.getMapColor} is
 * used, optionally tinted with biome colors.
 *
 * <p>
 * Results are cached by {@link Block#getStateId(IBlockState)} (which fits in 16
 * bits for 1.8's {@code id + (meta << 12)}) and invalidated whenever resources
 * reload or color-affecting settings change.
 */
public final class BlockColorTable {

	private static final int TABLE_SIZE = 65536;

	public static final int TINT_NONE = 0;
	public static final int TINT_GRASS = 1;
	public static final int TINT_FOLIAGE = 2;
	public static final int TINT_WATER = 3;

	/** Block is ignored when scanning the surface (air, invisible effects, disabled plants). */
	public static final int F_SKIP = 1;
	/** Translucent cover: ground underneath is sampled too and blended (water, ice, glass). */
	public static final int F_TRANSLUCENT = 1 << 1;
	/** Liquid water or lava. */
	public static final int F_LIQUID = 1 << 2;
	/** Water specifically (used for water depth shading). */
	public static final int F_WATER = 1 << 3;
	/** Foliage/leaves (used for subtle texture shading). */
	public static final int F_FOLIAGE = 1 << 4;
	/** Carpet/snow-layer/lilypad/bottom-slab: lowers effective map height by 1 when enabled. */
	public static final int F_SHORT = 1 << 5;

	private final int[] baseRGB = new int[TABLE_SIZE];
	private final byte[] tintKind = new byte[TABLE_SIZE];
	private final short[] flags = new short[TABLE_SIZE];
	private final boolean[] computed = new boolean[TABLE_SIZE];

	private MinimapConfig cfg;
	private int configSignature = Integer.MIN_VALUE;
	private int generation = 0;

	public BlockColorTable(MinimapConfig cfg) {
		this.cfg = cfg;
	}

	/** Drops all cached sprite averages (resource reload, F3+T, or color-mode change). */
	public void invalidate() {
		java.util.Arrays.fill(computed, false);
		++generation;
		configSignature = Integer.MIN_VALUE;
	}

	public int getGeneration() {
		return generation;
	}

	public int signature(MinimapConfig config) {
		int h = config.blockColors * 31 + (config.displayRedstone ? 1 : 0);
		h = h * 31 + (config.showFlowers ? 1 : 0);
		h = h * 31 + (config.blockTransparency ? 1 : 0);
		h = h * 31 + (config.displayStainedGlass ? 1 : 0);
		h = h * 31 + (config.adjustHeightShortBlocks ? 1 : 0);
		h = h * 31 + (config.biomeBlending ? 1 : 0);
		return h;
	}

	private void ensureConfig() {
		int sig = signature(cfg);
		if (sig != configSignature) {
			java.util.Arrays.fill(computed, false);
			configSignature = sig;
		}
	}

	public int getBaseRGB(IBlockState state) {
		ensureConfig();
		int sid = Block.getStateId(state) & 0xFFFF;
		if (!computed[sid]) {
			compute(sid, state);
		}
		return baseRGB[sid];
	}

	public int getFlags(IBlockState state) {
		ensureConfig();
		int sid = Block.getStateId(state) & 0xFFFF;
		if (!computed[sid]) {
			compute(sid, state);
		}
		return flags[sid];
	}

	public int getTintKind(IBlockState state) {
		ensureConfig();
		int sid = Block.getStateId(state) & 0xFFFF;
		if (!computed[sid]) {
			compute(sid, state);
		}
		return tintKind[sid];
	}

	private void compute(int sid, IBlockState state) {
		computed[sid] = true;
		Block block = state.getBlock();
		Material mat = block.getMaterial();
		int fl = 0;
		int tint = TINT_NONE;
		int fixedTint = 0xFFFFFF;

		if (block == Blocks.air || block == Blocks.barrier || mat == Material.air || block.getRenderType() == 0
				|| block == Blocks.fire || block == Blocks.portal || block == Blocks.end_portal
				|| block == Blocks.torch || block == Blocks.lever || block == Blocks.stone_button
				|| block == Blocks.wooden_button || block == Blocks.tripwire_hook || block == Blocks.tripwire
				|| block == Blocks.standing_sign || block == Blocks.wall_sign || block == Blocks.wall_banner
				|| block == Blocks.standing_banner || block == Blocks.heavy_weighted_pressure_plate
				|| block == Blocks.light_weighted_pressure_plate || block == Blocks.stone_pressure_plate
				|| block == Blocks.wooden_pressure_plate) {
			fl |= F_SKIP;
		}
		if (block instanceof BlockBush && !cfg.showFlowers) {
			fl |= F_SKIP;
		}
		if (!cfg.displayRedstone && (block == Blocks.redstone_wire || block == Blocks.redstone_torch
				|| block == Blocks.unlit_redstone_torch || block == Blocks.powered_repeater
				|| block == Blocks.unpowered_repeater || block == Blocks.powered_comparator
				|| block == Blocks.unpowered_comparator)) {
			fl |= F_SKIP;
		}

		boolean water = mat == Material.water;
		boolean lava = mat == Material.lava;
		if (water || lava) {
			fl |= F_LIQUID | F_TRANSLUCENT;
			if (water) {
				fl |= F_WATER;
				tint = TINT_WATER;
			}
		} else if (mat == Material.ice || mat == Material.packedIce) {
			if (cfg.blockTransparency && mat == Material.ice) {
				fl |= F_TRANSLUCENT;
			}
		} else if (mat == Material.glass) {
			if (block instanceof BlockStainedGlass || block instanceof BlockStainedGlassPane) {
				if (cfg.displayStainedGlass && cfg.blockTransparency) {
					fl |= F_TRANSLUCENT;
				} else if (!cfg.displayStainedGlass) {
					// Render as clear glass rather than its dye color.
					fl |= F_TRANSLUCENT;
				}
			}
		}

		if (block == Blocks.grass || block == Blocks.tallgrass || block == Blocks.double_plant) {
			if (block != Blocks.double_plant || isGrassDoublePlant(state)) {
				tint = TINT_GRASS;
			}
		} else if (block == Blocks.leaves) {
			fl |= F_FOLIAGE;
			int v = block.getMetaFromState(state) & 3;
			if (v == 1) {
				fixedTint = ColorizerFoliage.getFoliageColorPine();
			} else if (v == 2) {
				fixedTint = ColorizerFoliage.getFoliageColorBirch();
			} else {
				tint = TINT_FOLIAGE;
			}
		} else if (block == Blocks.leaves2) {
			fl |= F_FOLIAGE;
			tint = TINT_FOLIAGE;
		} else if (block == Blocks.vine) {
			tint = TINT_FOLIAGE;
		} else if (block instanceof BlockLilyPad) {
			fixedTint = 2129968; // BlockLilyPad.colorMultiplier constant (0x208030)
		} else if (block == Blocks.redstone_wire || block == Blocks.melon_stem || block == Blocks.pumpkin_stem) {
			fixedTint = block.getRenderColor(state);
		}

		if (cfg.adjustHeightShortBlocks && isShortBlock(block, state)) {
			fl |= F_SHORT;
		}

		if (!cfg.blockTransparency && (fl & F_TRANSLUCENT) != 0 && (fl & F_LIQUID) == 0) {
			fl &= ~F_TRANSLUCENT;
		}

		int rgb;
		if (cfg.blockColors == MinimapConfig.COLOR_VANILLA) {
			rgb = block.getMapColor(state).func_151643_b(2);
			if (!cfg.biomesVanilla) {
				tint = TINT_NONE;
				if (block == Blocks.grass || block == Blocks.leaves || block == Blocks.leaves2) {
					fixedTint = 0xFFFFFF;
				}
			} else if (block == Blocks.grass || block == Blocks.leaves || block == Blocks.leaves2) {
				// MapColor.grassColor / foliageColor are already green approximations;
				// blend biome tint softly instead of double-saturating.
				fixedTint = 0xFFFFFF;
			}
		} else {
			rgb = averageTopSpriteColor(state, block);
			if (rgb == 0) {
				rgb = block.getMapColor(state).func_151643_b(2);
			}
		}
		if (!cfg.displayStainedGlass
				&& (block instanceof BlockStainedGlass || block instanceof BlockStainedGlassPane)) {
			rgb = 0xDDEEFF;
		}
		if (fixedTint != 0xFFFFFF) {
			rgb = MinimapMath.mulRGB(rgb, fixedTint);
		}

		this.baseRGB[sid] = rgb;
		this.tintKind[sid] = (byte) tint;
		this.flags[sid] = (short) fl;
	}

	private static boolean isGrassDoublePlant(IBlockState state) {
		// BlockDoublePlant VARIANT metadata: 2 = double tallgrass, 3 = large fern.
		int meta = state.getBlock().getMetaFromState(state) & 7;
		return meta == 2 || meta == 3;
	}

	private static boolean isShortBlock(Block block, IBlockState state) {
		if (block instanceof BlockCarpet || block instanceof BlockLilyPad || block instanceof BlockSnow) {
			return true;
		}
		if (block instanceof BlockSlab && !((BlockSlab) block).isDouble()) {
			return true;
		}
		if (block == Blocks.snow_layer || block == Blocks.redstone_wire || block == Blocks.activator_rail
				|| block == Blocks.detector_rail || block == Blocks.golden_rail || block == Blocks.rail) {
			return true;
		}
		return false;
	}

	private static int averageTopSpriteColor(IBlockState state, Block block) {
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.getBlockRendererDispatcher() == null) {
			return 0;
		}
		BlockModelShapes shapes = mc.getBlockRendererDispatcher().getBlockModelShapes();
		TextureMap texMap = mc.getTextureMapBlocks();
		EaglerTextureAtlasSprite sprite = null;
		try {
			IBakedModel model = shapes.getModelForState(state);
			if (model != null && texMap != null) {
				List<BakedQuad> up = model.getFaceQuads(EnumFacing.UP);
				if (up != null && !up.isEmpty()) {
					// Prefer the highest UP quad (e.g. full-block top over inner rims).
					BakedQuad best = up.get(0);
					float bestY = -Float.MAX_VALUE;
					for (int i = 0; i < up.size(); ++i) {
						BakedQuad q = up.get(i);
						int[] vd = q.getVertexData();
						int stride = vd.length / 4;
						float y = Float.intBitsToFloat(vd[1]);
						if (y >= bestY) {
							bestY = y;
							best = q;
						}
						if (stride < 6) {
							break;
						}
					}
					sprite = findSpriteForQuad(texMap, best);
				}
				if (sprite == null) {
					List<BakedQuad> general = model.getGeneralQuads();
					if (general != null && !general.isEmpty()) {
						sprite = findSpriteForQuad(texMap, general.get(0));
					}
				}
			}
			if (sprite == null) {
				sprite = shapes.getTexture(state);
			}
		} catch (RuntimeException ignored) {
			sprite = null;
		}
		if (sprite == null || sprite.getFrameCount() == 0) {
			return 0;
		}
		int[][] frames = sprite.getFrameTextureData(0);
		if (frames == null || frames.length == 0 || frames[0] == null || frames[0].length == 0) {
			return 0;
		}
		int[] pixels = frames[0];
		long r = 0, g = 0, b = 0;
		int count = 0;
		for (int i = 0; i < pixels.length; ++i) {
			int abgr = pixels[i];
			int a = (abgr >>> 24);
			if (a >= 128) {
				// ABGR -> R, G, B
				r += (abgr & 0xFF);
				g += ((abgr >>> 8) & 0xFF);
				b += ((abgr >>> 16) & 0xFF);
				++count;
			}
		}
		if (count == 0) {
			// Fully/mostly transparent sprite (clear glass): average RGB of all pixels.
			for (int i = 0; i < pixels.length; ++i) {
				int abgr = pixels[i];
				r += (abgr & 0xFF);
				g += ((abgr >>> 8) & 0xFF);
				b += ((abgr >>> 16) & 0xFF);
			}
			count = pixels.length;
		}
		return (int) (((r / count) & 0xFF) << 16 | ((g / count) & 0xFF) << 8 | ((b / count) & 0xFF));
	}

	private static EaglerTextureAtlasSprite findSpriteForQuad(TextureMap texMap, BakedQuad quad) {
		if (quad == null) {
			return null;
		}
		int[] vd = quad.getVertexData();
		int stride = vd.length / 4;
		if (stride < 6) {
			return null;
		}
		float u = 0.0F, v = 0.0F;
		for (int i = 0; i < 4; ++i) {
			u += Float.intBitsToFloat(vd[i * stride + 4]);
			v += Float.intBitsToFloat(vd[i * stride + 5]);
		}
		u *= 0.25F;
		v *= 0.25F;
		if (Float.isNaN(u) || Float.isNaN(v)) {
			return null;
		}
		Map<String, EaglerTextureAtlasSprite> sprites = texMap.getUploadedSprites();
		EaglerTextureAtlasSprite best = null;
		float bestArea = Float.MAX_VALUE;
		for (EaglerTextureAtlasSprite s : sprites.values()) {
			if (u >= s.getMinU() - 1.0E-4F && u <= s.getMaxU() + 1.0E-4F && v >= s.getMinV() - 1.0E-4F
					&& v <= s.getMaxV() + 1.0E-4F) {
				// Prefer the tightest containing sprite (sub-frames vs whole atlas).
				float area = (s.getMaxU() - s.getMinU()) * (s.getMaxV() - s.getMinV());
				if (area < bestArea) {
					bestArea = area;
					best = s;
				}
			}
		}
		return best;
	}
}
