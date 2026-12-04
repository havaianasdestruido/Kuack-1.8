package net.lax1dude.eaglercraft.v1_8.distanthorizons;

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
 * One LOD chunk record: 16x16 surface columns captured from a real chunk or
 * synthesized by the distant generator, plus a 4-level mip pyramid so coarse
 * LOD tiles can sample whole regions without walking every block column.
 *
 * <p>
 * Column layout (256 entries, index = (z &lt;&lt; 4) | (x &amp; 15)):
 * <ul>
 * <li>{@code height[i]} - Y of the top solid block of the column</li>
 * <li>{@code color[i]} - RGB of the column's surface</li>
 * <li>{@code sideColor[i]} - RGB of the column's side faces</li>
 * <li>{@code waterY[i]} - Y of the water surface, or -1 when there is none</li>
 * <li>{@code waterColor[i]} - RGB of the water surface</li>
 * <li>{@code secondY[i]} - Y of a lower overhang shelf, or -1 (vertical
 * quality above HEIGHT_MAP)</li>
 * </ul>
 */
public class LodChunkData {

	public static final int COLUMNS = 256;
	public static final int MIP_LEVELS = 5; // 16x16, 8x8, 4x4, 2x2, 1x1

	public final int chunkX;
	public final int chunkZ;

	/** 0 = imported from a loaded chunk, 1 = synthesized surface, 2 = synthesized with features. */
	public byte source;
	/** Bumped whenever the record's contents change. */
	public int version;

	public final short[] height;
	public final int[] color;
	public final int[] sideColor;
	public final short[] waterY;
	public final int[] waterColor;
	public final short[] secondY;
	public final int[] secondColor;

	// mip[k] aggregates 2^k x 2^k base columns; mip[4] is the whole chunk
	public final short[][] mipHeight = new short[MIP_LEVELS][];
	public final int[][] mipColor = new int[MIP_LEVELS][];
	public final int[][] mipSideColor = new int[MIP_LEVELS][];
	public final short[][] mipWaterY = new short[MIP_LEVELS][];
	public final int[][] mipWaterColor = new int[MIP_LEVELS][];
	public final short[][] mipSecondY = new short[MIP_LEVELS][];

	public LodChunkData(int chunkX, int chunkZ) {
		this.chunkX = chunkX;
		this.chunkZ = chunkZ;
		this.height = new short[COLUMNS];
		this.color = new int[COLUMNS];
		this.sideColor = new int[COLUMNS];
		this.waterY = new short[COLUMNS];
		this.waterColor = new int[COLUMNS];
		this.secondY = new short[COLUMNS];
		this.secondColor = new int[COLUMNS];
		for (int i = 0; i < COLUMNS; ++i) {
			this.waterY[i] = -1;
			this.secondY[i] = -1;
		}
		this.mipHeight[0] = this.height;
		this.mipColor[0] = this.color;
		this.mipSideColor[0] = this.sideColor;
		this.mipWaterY[0] = this.waterY;
		this.mipWaterColor[0] = this.waterColor;
		this.mipSecondY[0] = this.secondY;
		for (int k = 1; k < MIP_LEVELS; ++k) {
			int n = 16 >> k;
			int count = n * n;
			this.mipHeight[k] = new short[count];
			this.mipColor[k] = new int[count];
			this.mipSideColor[k] = new int[count];
			this.mipWaterY[k] = new short[count];
			this.mipWaterColor[k] = new int[count];
			this.mipSecondY[k] = new short[count];
		}
	}

	/** Rebuilds the mip pyramid from the base columns. */
	public void rebuildMips() {
		for (int k = 1; k < MIP_LEVELS; ++k) {
			int shift = k; // aggregate 2^k base columns per side
			int n = 16 >> k;
			short[] mh = this.mipHeight[k];
			int[] mc = this.mipColor[k];
			int[] ms = this.mipSideColor[k];
			short[] mw = this.mipWaterY[k];
			int[] mwc = this.mipWaterColor[k];
			short[] msecond = this.mipSecondY[k];
			for (int z = 0; z < n; ++z) {
				for (int x = 0; x < n; ++x) {
					int maxH = Integer.MIN_VALUE;
					int maxW = -1;
					int maxSecond = -1;
					long cr = 0, cg = 0, cb = 0;
					long sr = 0, sg = 0, sb = 0;
					long wr = 0, wg = 0, wb = 0;
					int cnt = 0;
					int wcnt = 0;
					for (int dz = 0; dz < (1 << shift); ++dz) {
						for (int dx = 0; dx < (1 << shift); ++dx) {
							int idx = (((z << shift) + dz) << 4) | ((x << shift) + dx);
							int h = this.height[idx];
							if (h > maxH) {
								maxH = h;
							}
							int c = this.color[idx];
							cr += (c >> 16) & 255;
							cg += (c >> 8) & 255;
							cb += c & 255;
							c = this.sideColor[idx];
							sr += (c >> 16) & 255;
							sg += (c >> 8) & 255;
							sb += c & 255;
							int wy = this.waterY[idx];
							if (wy > maxW) {
								maxW = wy;
							}
							if (wy >= 0) {
								c = this.waterColor[idx];
								wr += (c >> 16) & 255;
								wg += (c >> 8) & 255;
								wb += c & 255;
								++wcnt;
							}
							int sy = this.secondY[idx];
							if (sy > maxSecond) {
								maxSecond = sy;
							}
							++cnt;
						}
					}
					int i2 = z * n + x;
					mh[i2] = (short) maxH;
					mc[i2] = ((int) (cr / cnt) << 16) | ((int) (cg / cnt) << 8) | (int) (cb / cnt);
					ms[i2] = ((int) (sr / cnt) << 16) | ((int) (sg / cnt) << 8) | (int) (sb / cnt);
					mw[i2] = (short) maxW;
					mwc[i2] = wcnt > 0 ? ((int) (wr / wcnt) << 16) | ((int) (wg / wcnt) << 8) | (int) (wb / wcnt)
							: 0x3F76E4;
					msecond[i2] = (short) maxSecond;
				}
			}
		}
		++this.version;
	}

	/**
	 * Result of a region aggregation used by the LOD tile builder.
	 */
	public static class Aggregate {
		public int height;
		public int color;
		public int sideColor;
		public int waterY;
		public int waterColor;
		public int secondY;
		public int secondColor;
		public int count;
	}
}
