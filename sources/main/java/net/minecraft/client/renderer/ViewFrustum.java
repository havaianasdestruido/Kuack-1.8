package net.minecraft.client.renderer;

import net.minecraft.client.renderer.chunk.IRenderChunkFactory;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**+
 * This portion of EaglercraftX contains deobfuscated Minecraft 1.8 source code.
 * 
 * Minecraft 1.8.8 bytecode is (c) 2015 Mojang AB. "Do not distribute!"
 * Mod Coder Pack v9.18 deobfuscation configs are (c) Copyright by the MCP Team
 * 
 * EaglercraftX 1.8 patch files (c) 2022-2024 lax1dude, ayunami2000. All Rights Reserved.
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
public class ViewFrustum {
	protected final RenderGlobal renderGlobal;
	protected final World world;
	protected int countChunksY;
	protected int countChunksX;
	protected int countChunksZ;
	public RenderChunk[] renderChunks;
	
	// Distant Horizons LOD integration
	protected RenderChunk[][] lodRenderChunks; // [lodLevel][slotIndex]
	protected int[] lodCountChunksX;
	protected int[] lodCountChunksZ;

	public ViewFrustum(World worldIn, int renderDistanceChunks, RenderGlobal parRenderGlobal,
			IRenderChunkFactory renderChunkFactory, int[] lodDistances) {
		this.renderGlobal = parRenderGlobal;
		this.world = worldIn;
		this.setCountChunksXYZ(renderDistanceChunks, lodDistances);
		this.createRenderChunks(renderChunkFactory, lodDistances);
	}

	protected void createRenderChunks(IRenderChunkFactory renderChunkFactory, int[] lodDistances) {
		int i = this.countChunksX * this.countChunksY * this.countChunksZ;
		this.renderChunks = new RenderChunk[i];
		int j = 0;

		for (int k = 0; k < this.countChunksX; ++k) {
			for (int l = 0; l < this.countChunksY; ++l) {
				for (int i1 = 0; i1 < this.countChunksZ; ++i1) {
					int j1 = (i1 * this.countChunksY + l) * this.countChunksX + k;
					BlockPos blockpos = new BlockPos(k * 16, l * 16, i1 * 16);
					this.renderChunks[j1] = renderChunkFactory.makeRenderChunk(this.world, this.renderGlobal, blockpos,
							j++);
				}
			}
		}

		// Distant Horizons LOD integration - create LOD render chunks
		if (lodDistances != null && lodDistances.length > 0) {
			this.lodCountChunksX = new int[lodDistances.length];
			this.lodCountChunksZ = new int[lodDistances.length];
			
			for (int lod = 0; lod < lodDistances.length; lod++) {
				int lodI = lodDistances[lod] * 2 + 1;
				this.lodCountChunksX[lod] = lodI;
				this.lodCountChunksZ[lod] = lodI;
				int lodSize = lodI * this.countChunksY * lodI;
				this.lodRenderChunks[lod] = new RenderChunk[lodSize];
				int lodJ = 0;

				for (int k = 0; k < lodI; ++k) {
					for (int l = 0; l < this.countChunksY; ++l) {
						for (int i1 = 0; i1 < lodI; ++i1) {
							int j1 = (i1 * this.countChunksY + l) * lodI + k;
							// Distant Horizons LOD chunks use scaled coordinates
							int lodScale = lodDistances[lod] / renderDistanceChunks;
							BlockPos blockpos = new BlockPos(k * 16 * lodScale, l * 16, i1 * 16 * lodScale);
							this.lodRenderChunks[lod][j1] = renderChunkFactory.makeRenderChunk(this.world, this.renderGlobal, blockpos,
									lodJ++);
						}
					}
				}
			}
		}
	}

	public void deleteGlResources() {
		for (int i = 0; i < this.renderChunks.length; ++i) {
			renderChunks[i].deleteGlResources();
		}

	}

	protected void setCountChunksXYZ(int renderDistanceChunks, int[] lodDistances) {
		int i = renderDistanceChunks * 2 + 1;
		this.countChunksX = i;
		this.countChunksY = 16;
		this.countChunksZ = i;
		
		// Distant Horizons LOD integration - allocate slots for each LOD level
		if (lodDistances != null && lodDistances.length > 0) {
			this.lodRenderChunks = new RenderChunk[lodDistances.length][];
			for (int lod = 0; lod < lodDistances.length; lod++) {
				int lodI = lodDistances[lod] * 2 + 1;
				int lodSize = lodI * this.countChunksY * lodI;
				this.lodRenderChunks[lod] = new RenderChunk[lodSize];
			}
		}
	}

	public void updateChunkPositions(double viewEntityX, double viewEntityZ) {
		int i = MathHelper.floor_double(viewEntityX) - 8;
		int j = MathHelper.floor_double(viewEntityZ) - 8;
		int k = this.countChunksX * 16;

		for (int l = 0; l < this.countChunksX; ++l) {
			int i1 = this.func_178157_a(i, k, l);

			for (int j1 = 0; j1 < this.countChunksZ; ++j1) {
				int k1 = this.func_178157_a(j, k, j1);

				for (int l1 = 0; l1 < this.countChunksY; ++l1) {
					int i2 = l1 * 16;
					RenderChunk renderchunk = this.renderChunks[(j1 * this.countChunksY + l1) * this.countChunksX + l];
					BlockPos blockpos = renderchunk.getPosition();
					// Only allocate a position for a slot whose coordinates actually changed.
					if (blockpos == null || blockpos.getX() != i1 || blockpos.getY() != i2
							|| blockpos.getZ() != k1) {
						renderchunk.setPosition(new BlockPos(i1, i2, k1));
					}
				}
			}
		}

	}

	// Distant Horizons LOD integration: update LOD chunk positions
	public void updateLODChunkPositions(double viewEntityX, double viewEntityZ, int lod) {
		if (this.lodRenderChunks == null || lod >= this.lodRenderChunks.length) {
			return;
		}
		int lodI = this.lodCountChunksX[lod];
		int i = MathHelper.floor_double(viewEntityX) - 8;
		int j = MathHelper.floor_double(viewEntityZ) - 8;
		int k = lodI * 16;

		for (int l = 0; l < lodI; ++l) {
			int i1 = this.func_178157_a(i, k, l);

			for (int j1 = 0; j1 < this.lodCountChunksZ[lod]; ++j1) {
				int k1 = this.func_178157_a(j, k, j1);

				for (int l1 = 0; l1 < this.countChunksY; ++l1) {
					int i2 = l1 * 16;
					int lodIndex = (j1 * this.countChunksY + l1) * lodI + l;
					if (lodIndex >= this.lodRenderChunks[lod].length) {
						continue;
					}
					RenderChunk renderchunk = this.lodRenderChunks[lod][lodIndex];
					BlockPos blockpos = renderchunk.getPosition();
					// Only allocate a position for a slot whose coordinates actually changed.
					if (blockpos == null || blockpos.getX() != i1 || blockpos.getY() != i2
							|| blockpos.getZ() != k1) {
						renderchunk.setPosition(new BlockPos(i1, i2, k1));
					}
				}
			}
		}
	}

	// Distant Horizons LOD integration: get LOD render chunk
	protected RenderChunk getRenderChunkLOD(BlockPos pos, int lod) {
		if (this.lodRenderChunks == null || lod >= this.lodRenderChunks.length) {
			return null;
		}
		int i = MathHelper.bucketInt(pos.getX(), 16);
		int j = MathHelper.bucketInt(pos.getY(), 16);
		int k = MathHelper.bucketInt(pos.getZ(), 16);
		if (j >= 0 && j < this.countChunksY) {
			int lodI = this.lodCountChunksX[lod];
			i = i % lodI;
			if (i < 0) {
				i += lodI;
			}

			k = k % this.lodCountChunksZ[lod];
			if (k < 0) {
				k += this.lodCountChunksZ[lod];
			}

			int l = (k * this.countChunksY + j) * lodI + i;
			if (l >= 0 && l < this.lodRenderChunks[lod].length) {
				return this.lodRenderChunks[lod][l];
			} else {
				return null;
			}
		} else {
			return null;
		}
	}

	private int func_178157_a(int parInt1, int parInt2, int parInt3) {
		int i = parInt3 * 16;
		int j = i - parInt1 + parInt2 / 2;
		if (j < 0) {
			j -= parInt2 - 1;
		}

		return i - j / parInt2 * parInt2;
	}

	public void markBlocksForUpdate(int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
		int i = MathHelper.bucketInt(fromX, 16);
		int j = MathHelper.bucketInt(fromY, 16);
		int k = MathHelper.bucketInt(fromZ, 16);
		int l = MathHelper.bucketInt(toX, 16);
		int i1 = MathHelper.bucketInt(toY, 16);
		int j1 = MathHelper.bucketInt(toZ, 16);

		for (int k1 = i; k1 <= l; ++k1) {
			int l1 = k1 % this.countChunksX;
			if (l1 < 0) {
				l1 += this.countChunksX;
			}

			for (int i2 = j; i2 <= i1; ++i2) {
				int j2 = i2 % this.countChunksY;
				if (j2 < 0) {
					j2 += this.countChunksY;
				}

				for (int k2 = k; k2 <= j1; ++k2) {
					int l2 = k2 % this.countChunksZ;
					if (l2 < 0) {
						l2 += this.countChunksZ;
					}

					int i3 = (l2 * this.countChunksY + j2) * this.countChunksX + l1;
					RenderChunk renderchunk = this.renderChunks[i3];
					renderchunk.setNeedsUpdate(true);
				}
			}
		}

	}

	protected RenderChunk getRenderChunk(BlockPos pos) {
		int i = MathHelper.bucketInt(pos.getX(), 16);
		int j = MathHelper.bucketInt(pos.getY(), 16);
		int k = MathHelper.bucketInt(pos.getZ(), 16);
		if (j >= 0 && j < this.countChunksY) {
			i = i % this.countChunksX;
			if (i < 0) {
				i += this.countChunksX;
			}

			k = k % this.countChunksZ;
			if (k < 0) {
				k += this.countChunksZ;
			}

			int l = (k * this.countChunksY + j) * this.countChunksX + i;
			return this.renderChunks[l];
		} else {
			return null;
		}
	}
}
