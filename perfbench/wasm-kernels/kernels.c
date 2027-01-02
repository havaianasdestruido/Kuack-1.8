/*
 * Kuack-1.8 wave-3 WASM pilot kernels (Frente 2). Freestanding wasm32, no libc.
 *
 * Each kernel is a faithful batch extraction of a hot pure-arithmetic core in the
 * Java game code; the JS twin in kernels.js implements the identical operations
 * in the identical order (Math.fround wherever Java/C use float32), so the
 * equivalence harness can demand bit-exact results, not a tolerance.
 *
 * Boundary contract (all kernels): one JS->WASM call per batch, inputs/outputs
 * are typed arrays copied into/out of linear memory by the caller. There are no
 * per-element calls and no JS callbacks. Pointers are byte offsets into the
 * exported memory; the caller owns allocation (start at __heap_base).
 *
 * Kernel 1: ao_batch
 *   Origin: net.minecraft.client.renderer.BlockModelRenderer
 *     AmbientOcclusionFace.updateVertexBrightness (the arithmetic tail, after
 *     the block-access gathers) + getAoBrightness + getVertexBrightness.
 *   The gathers (getBlockState/getMixedBrightnessForBlock/isTranslucent) stay
 *   in Java/JS: they are virtual dispatch over chunk state and cannot cross a
 *   typed-array boundary faithfully. What crosses is the per-face math:
 *     inF  stride 25 float32: f,f1,f2,f3,f4,f5,f6,f7,f8 (AO light values of
 *          the 4 side neighbours, 4 corners, centre), then weights f13..f28
 *          (quad-bounds products, only read when weighted != 0)
 *     inI  stride 10 int32:   i,j,k,l,i1,j1,k1,l1,i3 (mixed brightness of the
 *          same 9 positions), then weighted flag (boundsFlags.get(1) &&
 *          EnumNeighborInfo.field_178289_i in the original)
 *     outF stride 4 float32:  vertexColorMultiplier in g,h,i,j slot order
 *          (VertexTranslations.field_178191_g/_200_h/_201_i/_198_j; the caller
 *          scatters to the real vertex indices)
 *     outI stride 4 int32:    vertexBrightness, same slot order
 *
 * Kernel 2: aabb_batch
 *   Origin: net.minecraft.util.AxisAlignedBB.calculateX/Y/ZOffset folded in
 *     net.minecraft.entity.Entity.moveEntity order: all colliders clamp Y,
 *     box offsets by the clamped Y, all colliders clamp X, box offsets, then Z.
 *   in   stride 9 + 6*m float64 per sweep: entity box (minX,minY,minZ,maxX,
 *        maxY,maxZ), delta (x,y,z), then m collider boxes (6 float64 each,
 *        same layout). m is uniform per batch (pad with a far-away box).
 *   out  stride 3 float64: clamped delta (x,y,z), in moveEntity's x/y/z vars.
 *   Gathering the collider list (World.getCollidingBoundingBoxes) stays out:
 *   it is allocation/chunk traversal, not arithmetic (HOTSPOTS item 0/5).
 *
 * Kernel 3: gamma_batch
 *   Origin: net.minecraft.client.renderer.texture.MipmapGammaBlend.blend
 *     (both branches) + encodeBlend/encodeComponent, tables from
 *     GeneratedGammaTables. Tables are caller-supplied and resident: gamma
 *     float32[256], threshBlend float64[257], bucketBlend int16[513],
 *     threshComp float64[257], bucketComp int16[513]. On the TeaVM/JS runtime
 *     the component tables ARE the blend tables (GeneratedGammaTables
 *     ACTIVE_THRESH_COMP selection); the caller passes them accordingly.
 *   in   stride 4 int32: four ARGB texels; out stride 1 int32: blended ARGB.
 *   gammaCorrect is per batch, matching TextureUtil.generateMipmapData,
 *   where the flag is a property of the sprite, not of the texel.
 */

typedef unsigned int u32;
typedef int i32;
typedef short i16;

/* ---- shared helpers ---------------------------------------------------- */

/* Java (int)floatCast: truncates toward zero, NaN -> 0. C leaves NaN cast
 * undefined, so guard explicitly to match the Java semantics. Callers keep
 * |x| far below INT_MAX (brightness bytes x bounded weights). */
static i32 java_int_cast(float x) {
	if (x != x) {
		return 0;
	}
	return (i32)x;
}

/* ---- kernel 1: AO face ------------------------------------------------- */

static i32 get_ao_brightness(i32 p1, i32 p2, i32 p3, i32 p4) {
	if (p1 == 0) {
		p1 = p4;
	}
	if (p2 == 0) {
		p2 = p4;
	}
	if (p3 == 0) {
		p3 = p4;
	}
	return (p1 + p2 + p3 + p4) >> 2 & 16711935;
}

static i32 get_vertex_brightness(i32 p1, i32 p2, i32 p3, i32 p4, float w1, float w2, float w3, float w4) {
	i32 i = java_int_cast((float)(p1 >> 16 & 255) * w1 + (float)(p2 >> 16 & 255) * w2 +
	                      (float)(p3 >> 16 & 255) * w3 + (float)(p4 >> 16 & 255) * w4) & 255;
	i32 j = java_int_cast((float)(p1 & 255) * w1 + (float)(p2 & 255) * w2 + (float)(p3 & 255) * w3 +
	                      (float)(p4 & 255) * w4) & 255;
	return i << 16 | j;
}

__attribute__((visibility("default"))) void ao_batch(const float *inF, const i32 *inI, float *outF, i32 *outI,
                                                     i32 n) {
	for (i32 idx = 0; idx < n; ++idx) {
		const float *a = inF + idx * 25;
		const i32 *b = inI + idx * 10;
		float f = a[0], f1 = a[1], f2 = a[2], f3 = a[3];
		float f4 = a[4], f5 = a[5], f6 = a[6], f7 = a[7], f8 = a[8];
		i32 i = b[0], j = b[1], k = b[2], l = b[3];
		i32 i1 = b[4], j1 = b[5], k1 = b[6], l1 = b[7], i3 = b[8];
		/* Corner averages, exact Java expression order. */
		float c0 = (f3 + f + f5 + f8) * 0.25F;
		float c1 = (f2 + f + f4 + f8) * 0.25F;
		float c2 = (f2 + f1 + f6 + f8) * 0.25F;
		float c3 = (f3 + f1 + f7 + f8) * 0.25F;
		i32 i2 = get_ao_brightness(l, i, j1, i3);
		i32 j2 = get_ao_brightness(k, i, i1, i3);
		i32 k2 = get_ao_brightness(k, j, k1, i3);
		i32 l2 = get_ao_brightness(l, j, l1, i3);
		float *oF = outF + idx * 4;
		i32 *oI = outI + idx * 4;
		if (b[9] != 0) {
			const float *w = a + 9; /* f13..f28 */
			oF[0] = c0 * w[0] + c1 * w[1] + c2 * w[2] + c3 * w[3];
			oF[1] = c0 * w[4] + c1 * w[5] + c2 * w[6] + c3 * w[7];
			oF[2] = c0 * w[8] + c1 * w[9] + c2 * w[10] + c3 * w[11];
			oF[3] = c0 * w[12] + c1 * w[13] + c2 * w[14] + c3 * w[15];
			oI[0] = get_vertex_brightness(i2, j2, k2, l2, w[0], w[1], w[2], w[3]);
			oI[1] = get_vertex_brightness(i2, j2, k2, l2, w[4], w[5], w[6], w[7]);
			oI[2] = get_vertex_brightness(i2, j2, k2, l2, w[8], w[9], w[10], w[11]);
			oI[3] = get_vertex_brightness(i2, j2, k2, l2, w[12], w[13], w[14], w[15]);
		} else {
			oF[0] = c0;
			oF[1] = c1;
			oF[2] = c2;
			oF[3] = c3;
			oI[0] = i2;
			oI[1] = j2;
			oI[2] = k2;
			oI[3] = l2;
		}
	}
}

/* ---- kernel 2: AABB sweep ---------------------------------------------- */
/* this = collider box c[6], other = entity box e[6]; verbatim comparisons. */

static double calc_x_offset(const double *c, const double *e, double offsetX) {
	if (e[4] > c[1] && e[1] < c[4] && e[5] > c[2] && e[2] < c[5]) {
		if (offsetX > 0.0 && e[3] <= c[0]) {
			double d1 = c[0] - e[3];
			if (d1 < offsetX) {
				offsetX = d1;
			}
		} else if (offsetX < 0.0 && e[0] >= c[3]) {
			double d0 = c[3] - e[0];
			if (d0 > offsetX) {
				offsetX = d0;
			}
		}
	}
	return offsetX;
}

static double calc_y_offset(const double *c, const double *e, double offsetY) {
	if (e[3] > c[0] && e[0] < c[3] && e[5] > c[2] && e[2] < c[5]) {
		if (offsetY > 0.0 && e[4] <= c[1]) {
			double d1 = c[1] - e[4];
			if (d1 < offsetY) {
				offsetY = d1;
			}
		} else if (offsetY < 0.0 && e[1] >= c[4]) {
			double d0 = c[4] - e[1];
			if (d0 > offsetY) {
				offsetY = d0;
			}
		}
	}
	return offsetY;
}

static double calc_z_offset(const double *c, const double *e, double offsetZ) {
	if (e[3] > c[0] && e[0] < c[3] && e[4] > c[1] && e[1] < c[4]) {
		if (offsetZ > 0.0 && e[5] <= c[2]) {
			double d1 = c[2] - e[5];
			if (d1 < offsetZ) {
				offsetZ = d1;
			}
		} else if (offsetZ < 0.0 && e[2] >= c[5]) {
			double d0 = c[5] - e[2];
			if (d0 > offsetZ) {
				offsetZ = d0;
			}
		}
	}
	return offsetZ;
}

__attribute__((visibility("default"))) void aabb_batch(const double *in, double *out, i32 n, i32 m) {
	i32 stride = 9 + 6 * m;
	for (i32 idx = 0; idx < n; ++idx) {
		const double *s = in + idx * stride;
		double e[6] = {s[0], s[1], s[2], s[3], s[4], s[5]};
		double x = s[6], y = s[7], z = s[8];
		const double *colliders = s + 9;
		for (i32 t = 0; t < m; ++t) {
			y = calc_y_offset(colliders + t * 6, e, y);
		}
		e[1] += y;
		e[4] += y;
		for (i32 t = 0; t < m; ++t) {
			x = calc_x_offset(colliders + t * 6, e, x);
		}
		e[0] += x;
		e[3] += x;
		for (i32 t = 0; t < m; ++t) {
			z = calc_z_offset(colliders + t * 6, e, z);
		}
		out[idx * 3 + 0] = x;
		out[idx * 3 + 1] = y;
		out[idx * 3 + 2] = z;
	}
}

/* ---- kernel 3: gamma blend --------------------------------------------- */

static i32 encode(double x, const double *thresh, const i16 *bucket) {
	if (x <= 0.0) {
		return 0;
	}
	if (x >= 1.0) {
		return 255;
	}
	i32 c = bucket[(i32)(__builtin_sqrt(x) * 512.0)];
	if (c >= 0) {
		return c;
	}
	i32 lo = -1 - c;
	return x >= thresh[lo + 1] ? lo + 1 : lo;
}

__attribute__((visibility("default"))) void gamma_batch(const i32 *in, i32 *out, i32 n, i32 gammaCorrect,
                                                        const float *gamma, const double *threshBlend,
                                                        const i16 *bucketBlend, const double *threshComp,
                                                        const i16 *bucketComp) {
	for (i32 idx = 0; idx < n; ++idx) {
		i32 p1 = in[idx * 4 + 0], p2 = in[idx * 4 + 1], p3 = in[idx * 4 + 2], p4 = in[idx * 4 + 3];
		if (gammaCorrect != 0) {
			float f = 0.0F, f1 = 0.0F, f2 = 0.0F, f3 = 0.0F;
			i32 a1 = (i32)((u32)p1 >> 24);
			if (a1 != 0) {
				f += gamma[a1];
				f1 += gamma[p1 >> 16 & 255];
				f2 += gamma[p1 >> 8 & 255];
				f3 += gamma[p1 & 255];
			}
			i32 a2 = (i32)((u32)p2 >> 24);
			if (a2 != 0) {
				f += gamma[a2];
				f1 += gamma[p2 >> 16 & 255];
				f2 += gamma[p2 >> 8 & 255];
				f3 += gamma[p2 & 255];
			}
			i32 a3 = (i32)((u32)p3 >> 24);
			if (a3 != 0) {
				f += gamma[a3];
				f1 += gamma[p3 >> 16 & 255];
				f2 += gamma[p3 >> 8 & 255];
				f3 += gamma[p3 & 255];
			}
			i32 a4 = (i32)((u32)p4 >> 24);
			if (a4 != 0) {
				f += gamma[a4];
				f1 += gamma[p4 >> 16 & 255];
				f2 += gamma[p4 >> 8 & 255];
				f3 += gamma[p4 & 255];
			}
			i32 i2 = encode((double)(f / 4.0F), threshBlend, bucketBlend);
			i32 j = encode((double)(f1 / 4.0F), threshBlend, bucketBlend);
			i32 k = encode((double)(f2 / 4.0F), threshBlend, bucketBlend);
			i32 l = encode((double)(f3 / 4.0F), threshBlend, bucketBlend);
			if (i2 < 96) {
				i2 = 0;
			}
			out[idx] = i2 << 24 | j << 16 | k << 8 | l;
		} else {
			i32 i1 = encode((double)(gamma[(u32)p1 >> 24] + gamma[(u32)p2 >> 24] + gamma[(u32)p3 >> 24] +
			                         gamma[(u32)p4 >> 24]) *
			                    0.25,
			                threshComp, bucketComp);
			i32 j1 = encode((double)(gamma[p1 >> 16 & 255] + gamma[p2 >> 16 & 255] + gamma[p3 >> 16 & 255] +
			                         gamma[p4 >> 16 & 255]) *
			                    0.25,
			                threshComp, bucketComp);
			i32 k1 = encode((double)(gamma[p1 >> 8 & 255] + gamma[p2 >> 8 & 255] + gamma[p3 >> 8 & 255] +
			                         gamma[p4 >> 8 & 255]) *
			                    0.25,
			                threshComp, bucketComp);
			i32 l1 = encode((double)(gamma[p1 & 255] + gamma[p2 & 255] + gamma[p3 & 255] + gamma[p4 & 255]) * 0.25,
			                threshComp, bucketComp);
			out[idx] = i1 << 24 | j1 << 16 | k1 << 8 | l1;
		}
	}
}
