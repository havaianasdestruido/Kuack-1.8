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
 * The port's "distant generator": synthesizes plausible LOD terrain for
 * chunks the player has never loaded, so the extended landscape exists
 * everywhere, exactly like the upstream mod's Distant Generator Plan modes.
 *
 * <p>
 * Generation is phased to mirror the plan names on the main config screen:
 * "Surface Then Chunks" first paints the bare surface for every queued chunk
 * and only then refines it with chunk-level detail (trees, surface noise),
 * "Surface" stops after the surface phase, "Chunks" writes full detail in one
 * pass, and "Pre-Existing Chunks Only" never synthesizes anything. The
 * upstream {@code distantGeneratorMode} (PRE_EXISTING_ONLY / SURFACE /
 * FEATURES / INTERNAL_SERVER) selects the same source/detail ladder on the
 * World Generator tab.
 *
 * <p>
 * The terrain is value-noise based and deterministic per world seed (single
 * worlds use their real seed; multiplayer uses a per-world constant since the
 * seed is not available to the client), so it is a plausible extension of the
 * landscape rather than a reproduction of unexplored real terrain.
 */
public class LodNoiseGenerator {

	/** Surface phase: bare terrain heights and base colors. */
	public static final int PHASE_SURFACE = 0;
	/** Chunks phase: feature detail on top of the surface. */
	public static final int PHASE_FEATURES = 1;

	public static void generateChunk(long seed, int chunkX, int chunkZ, LodChunkData data, DistantHorizonsConfig cfg,
			int phase) {
		int baseX = chunkX << 4;
		int baseZ = chunkZ << 4;
		int seaLevel = 63;

		if (phase == PHASE_SURFACE || data.source == 0) {
			for (int z = 0; z < 16; ++z) {
				for (int x = 0; x < 16; ++x) {
					int idx = (z << 4) | x;
					int wx = baseX + x;
					int wz = baseZ + z;
					int h = terrainHeight(seed, wx, wz);
					data.height[idx] = (short) h;
					data.secondY[idx] = -1;
					data.secondColor[idx] = 0;
					if (h < seaLevel) {
						// water column: floor color plus a water surface
						int floor = terrainColor(seed, wx, wz, h, true);
						data.color[idx] = floor;
						data.sideColor[idx] = floor;
						data.waterY[idx] = (short) seaLevel;
						data.waterColor[idx] = waterColor(seed, wx, wz);
					} else {
						int color = terrainColor(seed, wx, wz, h, false);
						data.color[idx] = color;
						data.sideColor[idx] = sideColorFor(seed, wx, wz, h, color);
						data.waterY[idx] = -1;
					}
				}
			}
			data.source = 1;
		}

		if (phase == PHASE_FEATURES && data.source != 0) {
			// "Chunks" refinement: scatter tree clusters and surface detail
			// jitter, like the mod's chunk-detail pass over a generated surface
			for (int z = 0; z < 16; ++z) {
				for (int x = 0; x < 16; ++x) {
					int idx = (z << 4) | x;
					int wx = baseX + x;
					int wz = baseZ + z;
					if (data.waterY[idx] >= 0) {
						continue;
					}
					int h = data.height[idx];
					int tree = treeDensityAt(seed, wx, wz);
					if (tree > 0 && h >= seaLevel && h < 86) {
						data.height[idx] = (short) (h + 3 + (tree & 3));
						// dark forest green
						int r = 44 + (tree & 7);
						int g = 92 + (tree & 15);
						int b = 36 + (tree & 7);
						data.color[idx] = (r << 16) | (g << 8) | b;
						data.sideColor[idx] = 0x5B4526;
					} else {
						// subtle surface jitter so big flat regions do not look painted
						int jitter = hash2d(wx, wz, seed ^ 0x51AB) & 7;
						int color = data.color[idx];
						int r = clamp255(((color >> 16) & 255) + jitter - 3);
						int g = clamp255(((color >> 8) & 255) + jitter - 3);
						int b = clamp255((color & 255) + jitter - 3);
						data.color[idx] = (r << 16) | (g << 8) | b;
					}
				}
			}
			data.source = 2;
		}

		data.rebuildMips();
	}

	private static int terrainHeight(long seed, int x, int z) {
		float continental = fbm(seed ^ 0x1234, x * 0.0012f, z * 0.0012f, 3);
		float hills = fbm(seed ^ 0x4321, x * 0.008f, z * 0.008f, 4);
		float detail = fbm(seed ^ 0x99AA, x * 0.05f, z * 0.05f, 2);
		float mountainMask = fbm(seed ^ 0x77BB, x * 0.0006f, z * 0.0006f, 2);
		float mountain = mountainMask > 0.18f ? (mountainMask - 0.18f) * 220.0f : 0.0f;
		float h = 64.0f + continental * 34.0f + hills * 10.0f + detail * 3.0f + mountain;
		if (h < 1.0f) {
			h = 1.0f;
		} else if (h > 248.0f) {
			h = 248.0f;
		}
		return (int) h;
	}

	private static int terrainColor(long seed, int x, int z, int height, boolean underwater) {
		float moisture = fbm(seed ^ 0x5EED, x * 0.003f, z * 0.003f, 3);
		if (underwater) {
			if (height >= 57) {
				return 0xDBD3A0; // sandy shallows
			}
			return 0x847E77; // gravel floor
		}
		if (height >= 96) {
			return 0xF0F6FF; // snow caps
		}
		if (height >= 84) {
			return 0x7F7F7F; // stone slopes
		}
		if (moisture < -0.22f) {
			return 0xDBD3A0; // desert sand
		}
		// grass with moisture driven hue variance
		int r = 96 + (int) (moisture * 24.0f);
		int g = 168 + (int) (moisture * 20.0f);
		int b = 76 + (int) (moisture * 18.0f);
		if (moisture > 0.25f) {
			// wetter regions lean blue-green like swamp grass
			g += 10;
			b += 22;
		}
		return (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
	}

	private static int sideColorFor(long seed, int x, int z, int height, int topColor) {
		if (height >= 96) {
			return topColor;
		}
		if (height >= 84) {
			return 0x6E6E6E;
		}
		float moisture = fbm(seed ^ 0x5EED, x * 0.003f, z * 0.003f, 3);
		if (moisture < -0.22f) {
			return 0xC9BE8C;
		}
		return 0x866043; // dirt sides under grass
	}

	private static int waterColor(long seed, int x, int z) {
		float moisture = fbm(seed ^ 0x5EED, x * 0.003f, z * 0.003f, 3);
		int r = 48 + (int) (moisture * 10.0f);
		int g = 102 + (int) (moisture * 12.0f);
		int b = 202 + (int) (moisture * 16.0f);
		return (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
	}

	/** Cluster density for the feature pass: 0 = no tree, else 1 .. 15. */
	private static int treeDensityAt(long seed, int x, int z) {
		// clustered on an 8 block lattice so trees grow in groups
		int cellX = x >> 3;
		int cellZ = z >> 3;
		int h = hash2d(cellX, cellZ, seed ^ 0x7EE5);
		if ((h & 255) >= 42) {
			return 0;
		}
		float moisture = fbm(seed ^ 0x5EED, x * 0.003f, z * 0.003f, 3);
		if (moisture < -0.15f) {
			return 0; // deserts stay bare
		}
		// density falls off away from the cluster center
		int cx = (cellX << 3) + (h >> 8 & 7);
		int cz = (cellZ << 3) + (h >> 11 & 7);
		int dist = Math.abs(x - cx) + Math.abs(z - cz);
		if (dist > 4) {
			return 0;
		}
		return 15 - dist * 3 + (h >> 16 & 3);
	}

	// ------------------------------------------------------------------
	// Value noise
	// ------------------------------------------------------------------

	private static float fbm(long seed, float x, float z, int octaves) {
		float sum = 0.0f;
		float amp = 1.0f;
		float total = 0.0f;
		for (int i = 0; i < octaves; ++i) {
			sum += valueNoise(seed + i * 1013L, x, z) * amp;
			total += amp;
			amp *= 0.5f;
			x *= 2.03f;
			z *= 2.03f;
		}
		return total > 0.0f ? sum / total : 0.0f;
	}

	private static float valueNoise(long seed, float x, float z) {
		int x0 = (int) Math.floor(x);
		int z0 = (int) Math.floor(z);
		float fx = x - x0;
		float fz = z - z0;
		float sx = fx * fx * (3.0f - 2.0f * fx);
		float sz = fz * fz * (3.0f - 2.0f * fz);
		float v00 = lattice(seed, x0, z0);
		float v10 = lattice(seed, x0 + 1, z0);
		float v01 = lattice(seed, x0, z0 + 1);
		float v11 = lattice(seed, x0 + 1, z0 + 1);
		float a = v00 + (v10 - v00) * sx;
		float b = v01 + (v11 - v01) * sx;
		return a + (b - a) * sz;
	}

	private static float lattice(long seed, int x, int z) {
		return (hash2d(x, z, seed) & 0xFFFF) / 32768.0f - 1.0f;
	}

	private static int hash2d(int x, int z, long seed) {
		long h = seed;
		h ^= (long) x * 0x9E3779B97F4A7C15L;
		h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
		h ^= (long) z * 0xC2B2AE3D27D4EB4FL;
		h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
		h ^= h >>> 31;
		return (int) h;
	}

	private static int clamp255(int v) {
		return v < 0 ? 0 : (v > 255 ? 255 : v);
	}
}
