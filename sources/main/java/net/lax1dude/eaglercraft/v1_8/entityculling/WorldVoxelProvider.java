package net.lax1dude.eaglercraft.v1_8.entityculling;

import net.lax1dude.eaglercraft.v1_8.entityculling.OcclusionCulling.VoxelSource;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/**
 * Loaded-chunk-only voxel adapter for the native client world.
 *
 * <p>{@link World#getBlockState(BlockPos)} can ask the chunk provider to load or
 * generate a chunk. Occlusion queries must never do that, so existence is
 * checked first and a missing chunk is reported as unknown.</p>
 */
public final class WorldVoxelProvider implements VoxelSource {
	private World world;
	private boolean treatLeavesAsOpaque;
	private Chunk chunk;
	private int chunkX = Integer.MIN_VALUE;
	private int chunkZ = Integer.MIN_VALUE;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

	public void setWorld(World worldIn, boolean treatLeavesAsOpaqueIn) {
		if (world != worldIn || treatLeavesAsOpaque != treatLeavesAsOpaqueIn) {
			world = worldIn;
			treatLeavesAsOpaque = treatLeavesAsOpaqueIn;
			chunk = null;
			chunkX = Integer.MIN_VALUE;
			chunkZ = Integer.MIN_VALUE;
		}
	}

	@Override
	public int getVoxel(int x, int y, int z) {
		if (world == null || y < 0 || y >= 256) {
			return OcclusionCulling.UNKNOWN;
		}
		try {
			int cx = x >> 4;
			int cz = z >> 4;
			if (chunk == null || chunkX != cx || chunkZ != cz) {
				chunkX = cx;
				chunkZ = cz;
				if (!world.getChunkProvider().chunkExists(cx, cz)) {
					chunk = null;
					return OcclusionCulling.UNKNOWN;
				}
				chunk = world.getChunkFromChunkCoords(cx, cz);
				if (chunk == null) {
					return OcclusionCulling.UNKNOWN;
				}
			}
			pos.func_181079_c(x, y, z);
			IBlockState state = chunk.getBlockState(pos);
			Block block = state.getBlock();
			if (block == Blocks.air) {
				return OcclusionCulling.TRANSPARENT;
			}
			if (treatLeavesAsOpaque && (block == Blocks.leaves || block == Blocks.leaves2)) {
				return OcclusionCulling.OPAQUE;
			}
			return block.isOpaqueCube() ? OcclusionCulling.OPAQUE : OcclusionCulling.TRANSPARENT;
		} catch (RuntimeException ex) {
			chunk = null;
			return OcclusionCulling.UNKNOWN;
		}
	}
}
