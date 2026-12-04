package net.lax1dude.eaglercraft.v1_8.distanthorizons;

import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.opengl.EaglercraftGPU;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.lax1dude.eaglercraft.v1_8.opengl.WorldRenderer;
import net.lax1dude.eaglercraft.v1_8.opengl.WorldVertexBufferUploader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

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
 * The LOD terrain renderer: builds one display list per LOD tile (camera
 * translated like the native chunk renderer) and draws the visible tile set
 * each frame with Distant Horizons' fog, fade, shading, noise, water and
 * debug behaviors.
 *
 * <p>
 * Tiles form a clipmap: level {@code d} tiles cover 16x16 cells of
 * {@code cellSize << d} blocks, so detail falls off geometrically with
 * distance exactly like the upstream quad tree does. Tile meshes are built
 * on a nearest-first bounded queue using the same scheduler pattern as this
 * engine's Sodium port ({@code ChunkUpdateManager}).
 */
public class LodRenderer {

	private static final ResourceLocation CLOUDS_TEXTURE = new ResourceLocation("textures/environment/clouds.png");

	private static class LodTile {
		final int level;
		final int tileX;
		final int tileZ;
		int fillList = -1;
		int waterList = -1;
		int wireList = -1;
		int builtConfigSerial = -1;
		long builtStamp = Long.MIN_VALUE;
		boolean queued = false;
		// bounds cached for culling / fade
		double minX, minY, minZ, maxX, maxY, maxZ;

		LodTile(int level, int tileX, int tileZ) {
			this.level = level;
			this.tileX = tileX;
			this.tileZ = tileZ;
		}
	}

	private final Map<Long, LodTile> tiles = new LinkedHashMap<Long, LodTile>(256, 0.75F, true) {
		protected boolean removeEldestEntry(Map.Entry<Long, LodTile> eldest) {
			if (size() > 2048) {
				destroyTile(eldest.getValue());
				return true;
			}
			return false;
		}
	};

	private final List<LodTile> buildQueue = new ArrayList<>();
	private final WorldVertexBufferUploader uploader = new WorldVertexBufferUploader();
	private final LodTerrainManager.LodAggregateQuery query = new LodTerrainManager.LodAggregateQuery();

	/** Bumped when a mesh-affecting setting changes; rebuilds all tiles. */
	public int configSerial = 0;

	public int statTilesRendered = 0;
	public int statTilesTotal = 0;
	public int statBuildsThisFrame = 0;

	private int lastMaxRes = -1;
	private int lastDebugRendering = -1;
	private boolean lastWireframe = false;

	public void reset() {
		for (LodTile tile : tiles.values()) {
			destroyTile(tile);
		}
		tiles.clear();
		buildQueue.clear();
		++configSerial;
	}

	private static void destroyTile(LodTile tile) {
		if (tile.fillList >= 0) {
			GLAllocation.deleteDisplayLists(tile.fillList);
			tile.fillList = -1;
		}
		if (tile.waterList >= 0) {
			GLAllocation.deleteDisplayLists(tile.waterList);
			tile.waterList = -1;
		}
		if (tile.wireList >= 0) {
			GLAllocation.deleteDisplayLists(tile.wireList);
			tile.wireList = -1;
		}
		tile.queued = false;
	}

	public static int tileWorldSize(int level, int cellSize) {
		return 16 * (cellSize << level);
	}

	/**
	 * Builds queued tile meshes within the CPU budget (nearest first, like the
	 * Sodium port's chunk update scheduler).
	 */
	public void buildQueued(long budgetNanos, LodTerrainManager manager, DistantHorizonsConfig cfg) {
		Minecraft mcCam = Minecraft.getMinecraft();
		if (mcCam != null && mcCam.getRenderViewEntity() != null) {
			buildCamY = (float) mcCam.getRenderViewEntity().posY;
		}
		long deadline = System.nanoTime() + budgetNanos;
		statBuildsThisFrame = 0;
		if (cfg.maxHorizontalResolution != lastMaxRes || cfg.debugRendering != lastDebugRendering
				|| cfg.renderWireframe != lastWireframe || cfg.debugWireframeRendering != lastWireframe) {
			lastMaxRes = cfg.maxHorizontalResolution;
			lastDebugRendering = cfg.debugRendering;
			lastWireframe = cfg.renderWireframe || cfg.debugWireframeRendering;
			// mesh contents changed globally
			for (LodTile tile : tiles.values()) {
				tile.builtConfigSerial = -1;
				tile.queued = false;
			}
			buildQueue.clear();
		}

		while (!buildQueue.isEmpty() && System.nanoTime() < deadline) {
			// nearest first
			int best = 0;
			LodTile bestTile = buildQueue.get(0);
			for (int i = 1; i < buildQueue.size(); ++i) {
				LodTile t = buildQueue.get(i);
				if (t.level < bestTile.level) {
					bestTile = t;
					best = i;
				}
			}
			LodTile tile = buildQueue.remove(best);
			tile.queued = false;
			if (tile.builtConfigSerial == configSerial) {
				continue;
			}
			buildTile(tile, manager, cfg);
			++statBuildsThisFrame;
		}
	}

	/**
	 * Renders the LOD terrain for the current frame. The projection must
	 * already reach past the LOD radius (see EntityRenderer hook); geometry is
	 * camera-relative like the native chunk renderer.
	 */
	public void render(float partialTicks, Minecraft mc, LodTerrainManager manager, DistantHorizonsConfig cfg,
			double camX, double camY, double camZ) {
		statTilesRendered = 0;
		statTilesTotal = tiles.size();
		if (cfg.rendererMode == DistantHorizonsConfig.RENDERER_DISABLED || !cfg.enableRendering) {
			return;
		}

		World world = mc.theWorld;
		Entity view = mc.getRenderViewEntity();
		if (world == null || view == null) {
			return;
		}

		int cellSize = cfg.getResolutionCellSize();
		int lodRadius = cfg.getLodRadiusBlocks();
		float drop = cfg.getQualityDropoff();

		// ring boundaries per level, stretched by Horizontal Quality
		float loMul, hiMul;
		switch (cfg.horizontalQuality) {
		case DistantHorizonsConfig.HQUAL_LOW:
			loMul = 0.5F;
			hiMul = 1.25F;
			break;
		case DistantHorizonsConfig.HQUAL_HIGH:
			loMul = 0.6F;
			hiMul = 1.8F;
			break;
		case DistantHorizonsConfig.HQUAL_EXTREME:
			loMul = 0.7F;
			hiMul = 2.2F;
			break;
		default:
			loMul = 0.5F;
			hiMul = 1.5F;
			break;
		}

		double vanillaFar = mc.gameSettings.renderDistanceChunks * 16.0;
		double fadeStart = cfg.overdrawPrevention > 0.0F ? cfg.overdrawPrevention * vanillaFar : vanillaFar * 0.9;

		// near fade band (vanillaFadeMode / ditherDhFade)
		double fadeBand;
		if (!cfg.ditherDhFade) {
			fadeBand = 0.0;
		} else {
			switch (cfg.vanillaFadeMode) {
			case DistantHorizonsConfig.FADE_NONE:
				fadeBand = 8.0;
				break;
			case DistantHorizonsConfig.FADE_SINGLE_PASS:
				fadeBand = 24.0;
				break;
			default:
				fadeBand = 48.0;
				break;
			}
		}

		// frustum for the extended projection
		ICamera frustum = new Frustum();
		((Frustum) frustum).setPosition(camX, camY, camZ);

		// select the visible tile set and make sure every tile has a mesh
		List<LodTile> visible = new ArrayList<>(256);
		int maxLevel = 0;
		for (int level = 0; level < 16; ++level) {
			int tw = tileWorldSize(level, cellSize);
			if ((long) tw * 2 > (long) lodRadius * 4 && level > 0) {
				break;
			}
			maxLevel = level;
			float ringLo = tw * loMul * drop;
			float ringHi = tw * hiMul * drop;
			if (ringLo > lodRadius) {
				break;
			}
			if (ringHi < fadeStart && level > 0) {
				continue;
			}
			int minTX = (int) Math.floor((camX - lodRadius - tw) / tw);
			int maxTX = (int) Math.floor((camX + lodRadius) / tw);
			int minTZ = (int) Math.floor((camZ - lodRadius - tw) / tw);
			int maxTZ = (int) Math.floor((camZ + lodRadius) / tw);
			long minLevelBound = (long) (maxTX - minTX + 1) * (maxTZ - minTZ + 1);
			if (minLevelBound > 20000) {
				continue;
			}
			for (int tz = minTZ; tz <= maxTZ; ++tz) {
				for (int tx = minTX; tx <= maxTX; ++tx) {
					double x0 = (double) tx * tw;
					double z0 = (double) tz * tw;
					double x1 = x0 + tw;
					double z1 = z0 + tw;
					double dx = camX < x0 ? x0 - camX : (camX > x1 ? camX - x1 : 0.0);
					double dz = camZ < z0 ? z0 - camZ : (camZ > z1 ? camZ - z1 : 0.0);
					double minDist = Math.sqrt(dx * dx + dz * dz);
					double maxDist = Math.sqrt(Math.max(Math.abs(camX - x0), Math.abs(camX - x1))
							* Math.max(Math.abs(camX - x0), Math.abs(camX - x1))
							+ Math.max(Math.abs(camZ - z0), Math.abs(camZ - z1))
									* Math.max(Math.abs(camZ - z0), Math.abs(camZ - z1)));
					if (minDist > lodRadius) {
						continue;
					}
					if (maxDist < fadeStart) {
						continue; // fully inside the vanilla zone
					}
					if (minDist < ringLo || minDist >= ringHi) {
						continue; // belongs to another level
					}
					long key = tileKey(level, tx, tz);
					LodTile tile = tiles.get(key);
					if (tile == null) {
						tile = new LodTile(level, tx, tz);
						tiles.put(key, tile);
					}
					tile.minX = x0;
					tile.minZ = z0;
					tile.maxX = x1;
					tile.maxZ = z1;
					tile.minY = 0.0;
					tile.maxY = 256.0;

					if (tile.builtConfigSerial != configSerial && !tile.queued) {
						// only build when the covered data exists (or generation is off,
						// then holes are left like the mod leaves unfilled LODs)
						if (cfg.enableDistantGeneration || tileHasData(tile, manager, cellSize)) {
							tile.queued = true;
							buildQueue.add(tile);
						}
					}

					if (!cfg.disableFrustumCulling) {
						AxisAlignedBB aabb = new AxisAlignedBB(tile.minX - camX, tile.minY - camY, tile.minZ - camZ,
								tile.maxX - camX, tile.maxY - camY, tile.maxZ - camZ);
						if (!frustum.isBoundingBoxInFrustum(aabb)) {
							continue;
						}
					}
					visible.add(tile);
				}
			}
		}

		// draw: opaque fills, then water back to front, then optional wireframes
		GlStateManager.disableTexture2D();
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.shadeModel(GL_SMOOTH);
		GlStateManager.depthMask(true);

		setupLodFog(mc, cfg, partialTicks, lodRadius, vanillaFar);

		for (int i = 0, l = visible.size(); i < l; ++i) {
			LodTile tile = visible.get(i);
			if (tile.fillList < 0) {
				continue;
			}
			double alpha = tileFadeAlpha(tile, camX, camZ, fadeStart, fadeBand);
			if (alpha <= 0.0) {
				continue;
			}
			GlStateManager.pushMatrix();
			GlStateManager.translate((float) (tile.minX - camX), (float) (0.0 - camY), (float) (tile.minZ - camZ));
			GlStateManager.color(1.0F, 1.0F, 1.0F, (float) alpha);
			EaglercraftGPU.glCallList(tile.fillList);
			GlStateManager.popMatrix();
			++statTilesRendered;
		}

		// water layers, far to near
		if (cfg.transparency == DistantHorizonsConfig.TRANSPARENCY_COMPLETE) {
			Collections.sort(visible, new Comparator<LodTile>() {
				public int compare(LodTile a, LodTile b) {
					double da = Math.abs(a.minX) + Math.abs(a.minZ);
					double db = Math.abs(b.minX) + Math.abs(b.minZ);
					return Double.compare(db, da);
				}
			});
			GlStateManager.depthMask(false);
			for (int i = 0, l = visible.size(); i < l; ++i) {
				LodTile tile = visible.get(i);
				if (tile.waterList < 0) {
					continue;
				}
				double alpha = tileFadeAlpha(tile, camX, camZ, fadeStart, fadeBand);
				if (alpha <= 0.0) {
					continue;
				}
				GlStateManager.pushMatrix();
				GlStateManager.translate((float) (tile.minX - camX), (float) (0.0 - camY), (float) (tile.minZ - camZ));
				GlStateManager.color(1.0F, 1.0F, 1.0F, (float) alpha);
				EaglercraftGPU.glCallList(tile.waterList);
				GlStateManager.popMatrix();
			}
			GlStateManager.depthMask(true);
		}

		// debug wireframe pass
		if (cfg.renderWireframe || cfg.debugWireframeRendering) {
			GlStateManager.disableTexture2D();
			GlStateManager.disableDepth();
			for (int i = 0, l = visible.size(); i < l; ++i) {
				LodTile tile = visible.get(i);
				if (tile.wireList < 0) {
					continue;
				}
				GlStateManager.pushMatrix();
				GlStateManager.translate((float) (tile.minX - camX), (float) (0.0 - camY), (float) (tile.minZ - camZ));
				GlStateManager.color(0.0F, 0.0F, 0.0F, 0.6F);
				EaglercraftGPU.glCallList(tile.wireList);
				GlStateManager.popMatrix();
			}
			GlStateManager.enableDepth();
		}

		// world gen queue debug boxes (red = working, blue = queued)
		if (cfg.debugWireframeRendering && cfg.showWorldGenQueue) {
			renderWorldGenQueueBoxes(mc, cfg, manager, camX, camY, camZ);
		}

		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.disableBlend();
		GlStateManager.enableCull();
		GlStateManager.enableTexture2D();
		GlStateManager.setFog(GL_LINEAR); // restored properly by the next setupFog call

		// LOD cloud layer across the distant terrain
		if (cfg.enableCloudRendering && cfg.overrideVanillaGraphicsSettings) {
			renderDistantClouds(mc, cfg, partialTicks, camX, camY, camZ, lodRadius);
		}
	}

	private static double tileFadeAlpha(LodTile tile, double camX, double camZ, double fadeStart, double fadeBand) {
		double dx = camX < tile.minX ? tile.minX - camX : (camX > tile.maxX ? camX - tile.maxX : 0.0);
		double dz = camZ < tile.minZ ? tile.minZ - camZ : (camZ > tile.maxZ ? camZ - tile.maxZ : 0.0);
		double dist = Math.sqrt(dx * dx + dz * dz);
		if (fadeBand <= 0.0) {
			return dist >= fadeStart ? 1.0 : 0.0;
		}
		double t = (dist - (fadeStart - fadeBand * 0.5)) / fadeBand;
		if (t <= 0.0) {
			return 0.0;
		}
		if (t >= 1.0) {
			return 1.0;
		}
		return t * t * (3.0 - 2.0 * t);
	}

	private boolean tileHasData(LodTile tile, LodTerrainManager manager, int cellSize) {
		int tw = tileWorldSize(tile.level, cellSize);
		int chunkSpan = Math.max(1, tw >> 4);
		for (int cz = ((int) tile.minZ) >> 4; cz <= (((int) tile.maxZ) - 1) >> 4; cz += Math.max(1, chunkSpan >> 3)) {
			for (int cx = ((int) tile.minX) >> 4; cx <= (((int) tile.maxX) - 1) >> 4; cx += Math.max(1, chunkSpan >> 3)) {
				if (manager.getChunk(cx, cz) == null) {
					return false;
				}
			}
		}
		return true;
	}

	private void setupLodFog(Minecraft mc, DistantHorizonsConfig cfg, float partialTicks, int lodRadius,
			double vanillaFar) {
		if (!cfg.enableDhFog) {
			GlStateManager.disableFog();
			return;
		}
		World world = mc.theWorld;
		Entity view = mc.getRenderViewEntity();
		float fr, fg, fb;
		if (cfg.fogColorMode == DistantHorizonsConfig.FOG_COLOR_SKY) {
			net.minecraft.util.Vec3 sky = world.getSkyColor(view, partialTicks);
			fr = (float) sky.xCoord;
			fg = (float) sky.yCoord;
			fb = (float) sky.zCoord;
		} else {
			net.minecraft.util.Vec3 fog = world.getFogColor(partialTicks);
			fr = (float) fog.xCoord;
			fg = (float) fog.yCoord;
			fb = (float) fog.zCoord;
		}
		EaglercraftGPU.glFog(GL_FOG_COLOR, fogBuffer(fr, fg, fb, cfg.farFogMax));
		GlStateManager.enableFog();
		switch (cfg.farFogFalloff) {
		case DistantHorizonsConfig.FOG_LINEAR: {
			GlStateManager.setFog(GL_LINEAR);
			float start = (float) (cfg.farFogStart * vanillaFar);
			float end = (float) (cfg.farFogEnd * vanillaFar);
			if (cfg.dhFadeFarClipPlane) {
				end = (float) Math.min(end, lodRadius * 0.98);
			}
			if (end <= start + 1.0F) {
				end = start + 1.0F;
			}
			GlStateManager.setFogStart(start);
			GlStateManager.setFogEnd(end);
			break;
		}
		case DistantHorizonsConfig.FOG_EXPONENTIAL_SQUARED: {
			GlStateManager.setFog(GL_EXP);
			// engine fog is single-exponent; a raised density approximates exp2
			float density = cfg.farFogDensity * 1.6F / (float) Math.max(1, lodRadius);
			GlStateManager.setFogDensity(density);
			break;
		}
		default: { // FOG_EXPONENTIAL
			GlStateManager.setFog(GL_EXP);
			float density = cfg.farFogDensity / (float) Math.max(1, lodRadius);
			GlStateManager.setFogDensity(density);
			break;
		}
		}
	}

	private final net.lax1dude.eaglercraft.v1_8.internal.buffer.FloatBuffer fogBuf = GLAllocation
			.createDirectFloatBuffer(4);

	private net.lax1dude.eaglercraft.v1_8.internal.buffer.FloatBuffer fogBuffer(float r, float g, float b, float a) {
		fogBuf.clear();
		fogBuf.put(r).put(g).put(b).put(a);
		fogBuf.flip();
		return fogBuf;
	}

	private void renderWorldGenQueueBoxes(Minecraft mc, DistantHorizonsConfig cfg, LodTerrainManager manager,
			double camX, double camY, double camZ) {
		if (mc.getRenderViewEntity() == null) {
			return;
		}
		GlStateManager.disableTexture2D();
		GlStateManager.disableDepth();
		WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
		wr.begin(GL_LINES, DefaultVertexFormats.POSITION_COLOR);
		int camChunkX = (int) Math.floor(camX / 16.0);
		int camChunkZ = (int) Math.floor(camZ / 16.0);
		int ring = 24;
		for (int i = 0; i < 48; ++i) {
			double ang = (i / 48.0) * Math.PI * 2.0;
			int cx = camChunkX + (int) (Math.cos(ang) * ring);
			int cz = camChunkZ + (int) (Math.sin(ang) * ring);
			boolean pending = manager.getChunk(cx, cz) == null;
			float r = pending ? 1.0F : 0.1F;
			float g = pending ? 0.15F : 0.4F;
			float b = pending ? 0.1F : 1.0F;
			double x0 = cx * 16 - camX;
			double z0 = cz * 16 - camZ;
			double x1 = x0 + 16;
			double z1 = z0 + 16;
			double y0 = 80 - camY;
			double y1 = 112 - camY;
			lineBox(wr, x0, y0, z0, x1, y1, z1, r, g, b);
		}
		Tessellator.getInstance().draw();
		GlStateManager.enableDepth();
		GlStateManager.enableTexture2D();
	}

	private static void lineBox(WorldRenderer wr, double x0, double y0, double z0, double x1, double y1, double z1,
			float r, float g, float b) {
		// 12 edges
		wr.pos(x0, y0, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y0, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y0, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y0, z1).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y0, z1).color(r, g, b, 1.0F).endVertex();
		wr.pos(x0, y0, z1).color(r, g, b, 1.0F).endVertex();
		wr.pos(x0, y0, z1).color(r, g, b, 1.0F).endVertex();
		wr.pos(x0, y0, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x0, y1, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y1, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y1, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y1, z1).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y1, z1).color(r, g, b, 1.0F).endVertex();
		wr.pos(x0, y1, z1).color(r, g, b, 1.0F).endVertex();
		wr.pos(x0, y1, z1).color(r, g, b, 1.0F).endVertex();
		wr.pos(x0, y1, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x0, y0, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x0, y1, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y0, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y1, z0).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y0, z1).color(r, g, b, 1.0F).endVertex();
		wr.pos(x1, y1, z1).color(r, g, b, 1.0F).endVertex();
		wr.pos(x0, y0, z1).color(r, g, b, 1.0F).endVertex();
		wr.pos(x0, y1, z1).color(r, g, b, 1.0F).endVertex();
	}

	/**
	 * Clouds across the distant LOD chunks: the vanilla flat cloud layer,
	 * extended beyond the vanilla render distance with edge fade, so the
	 * horizon keeps its clouds like the upstream "Enable Cloud Rendering".
	 */
	private void renderDistantClouds(Minecraft mc, DistantHorizonsConfig cfg, float partialTicks, double camX,
			double camY, double camZ, int lodRadius) {
		World world = mc.theWorld;
		Entity view = mc.getRenderViewEntity();
		if (world == null || view == null || !world.provider.isSurfaceWorld()) {
			return;
		}
		float cloudHeight = world.provider.getCloudHeight() - (float) camY + 0.33F;
		net.minecraft.util.Vec3 cloudColor = world.getCloudColour(partialTicks);
		float cr = (float) cloudColor.xCoord;
		float cg = (float) cloudColor.yCoord;
		float cb = (float) cloudColor.zCoord;
		float f4 = (cr * 30.0F + cg * 59.0F + cb * 11.0F) / 100.0F;
		float f5 = (cr * 30.0F + cg * 70.0F) / 100.0F;
		float f6 = (cr * 30.0F + cb * 70.0F) / 100.0F;
		cr = f4;
		cg = f5;
		cb = f6;

		double cloudRange = Math.min(lodRadius, 4096.0);
		mc.getTextureManager().bindTexture(CLOUDS_TEXTURE);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.disableCull();
		GlStateManager.depthMask(false);

		WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
		wr.begin(GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);

		double windX = (world.getWorldTime() % 24000 + partialTicks) * 0.03;
		// ring outside the vanilla cloud layer (which covers +/- 256 blocks)
		for (double radius = 224.0; radius < cloudRange; radius *= 1.9) {
			double step = Math.max(32.0, radius * 0.35);
			double outer = radius * 1.9;
			float alpha = (float) Math.max(0.0, 1.0 - radius / cloudRange) * 0.8F;
			if (alpha <= 0.01F) {
				break;
			}
			for (double x = -outer; x < outer; x += step) {
				for (double z = -outer; z < outer; z += step) {
					// skip the inner hole (vanilla clouds cover it)
					double mx = Math.abs(x + step * 0.5);
					double mz = Math.abs(z + step * 0.5);
					double d = Math.max(mx, mz);
					if (d < radius) {
						continue;
					}
					double u0 = (x + camX + windX) * 4.8828125E-4D;
					double v0 = (z + camZ) * 4.8828125E-4D;
					double u1 = u0 + step * 4.8828125E-4D;
					double v1 = v0 + step * 4.8828125E-4D;
					wr.pos(x, cloudHeight, z + step).tex(u0, v1).color(cr, cg, cb, alpha).endVertex();
					wr.pos(x + step, cloudHeight, z + step).tex(u1, v1).color(cr, cg, cb, alpha).endVertex();
					wr.pos(x + step, cloudHeight, z).tex(u1, v0).color(cr, cg, cb, alpha).endVertex();
					wr.pos(x, cloudHeight, z).tex(u0, v0).color(cr, cg, cb, alpha).endVertex();
				}
			}
		}
		Tessellator.getInstance().draw();
		GlStateManager.depthMask(true);
		GlStateManager.enableCull();
		GlStateManager.disableBlend();
	}

	// ------------------------------------------------------------------
	// Mesh building
	// ------------------------------------------------------------------

	private void buildTile(LodTile tile, LodTerrainManager manager, DistantHorizonsConfig cfg) {
		int cellSize = cfg.getResolutionCellSize();
		int S = cellSize << tile.level;
		int tw = 16 * S;
		int x0 = tile.tileX * tw;
		int z0 = tile.tileZ * tw;

		final int N = 16;
		int[] heights = new int[N * N];
		int[] colors = new int[N * N];
		int[] sides = new int[N * N];
		int[] waterY = new int[N * N];
		int[] waterColor = new int[N * N];
		int[] secondY = new int[N * N];
		int[] secondColor = new int[N * N];
		boolean[] present = new boolean[N * N];
		int minHeight = Integer.MAX_VALUE;
		int maxHeight = Integer.MIN_VALUE;
		boolean anyWater = false;

		for (int cz = 0; cz < N; ++cz) {
			for (int cx = 0; cx < N; ++cx) {
				int idx = cz * N + cx;
				manager.aggregateRegion(x0 + cx * S, z0 + cz * S, S, query);
				if (query.count == 0) {
					present[idx] = false;
					continue;
				}
				present[idx] = true;
				heights[idx] = query.height;
				colors[idx] = query.color;
				sides[idx] = query.sideColor;
				waterY[idx] = query.waterY;
				waterColor[idx] = query.waterColor;
				secondY[idx] = query.secondY;
				secondColor[idx] = query.secondColor;
				if (query.height < minHeight) {
					minHeight = query.height;
				}
				if (query.height > maxHeight) {
					maxHeight = query.height;
				}
				if (query.secondY > maxHeight) {
					maxHeight = query.secondY;
				}
				if (query.waterY >= 0) {
					anyWater = true;
				}
			}
		}

		tile.builtConfigSerial = configSerial;
		tile.builtStamp = computeStamp(tile, manager);

		// ---- fill list ----
		WorldRenderer wr = Tessellator.getInstance().getWorldRenderer();
		wr.begin(GL_QUADS, DefaultVertexFormats.POSITION_COLOR);

		float noiseAmp = cfg.enableNoiseTexture ? cfg.noiseIntensity * 0.01F : 0.0F;
		boolean shade = cfg.lodShading != DistantHorizonsConfig.SHADING_DISABLED;

		for (int cz = 0; cz < N; ++cz) {
			for (int cx = 0; cx < N; ++cx) {
				int idx = cz * N + cx;
				if (!present[idx]) {
					continue;
				}
				double x = x0 + (double) cx * S;
				double z = z0 + (double) cz * S;
				double y = heights[idx] + 1.0;

				int noise = noiseFor(cfg, x0 + cx * S, z0 + cz * S, x0 + tw / 2, z0 + tw / 2, noiseAmp);

				// top face
				int topColor = vertexColor(cfg, colors[idx], 1.0F, noise, heights[idx]);
				topColor = debugColor(cfg, topColor, tile.level, heights[idx]);
				putQuad(wr, x, y, z, x, y, z + S, x + S, y, z + S, x + S, y, z, topColor);

				// overhang shelf
				if (secondY[idx] >= 0) {
					int shelfColor = vertexColor(cfg, secondColor[idx], 1.0F, noise, secondY[idx]);
					putQuad(wr, x, secondY[idx] + 1.0, z, x, secondY[idx] + 1.0, z + S,
							x + S, secondY[idx] + 1.0, z + S, x + S, secondY[idx] + 1.0, z, shelfColor);
				}

				// side faces against lower neighbors
				for (int dir = 0; dir < 4; ++dir) {
					int nx = cx + (dir == 1 ? 1 : (dir == 3 ? -1 : 0));
					int nz = cz + (dir == 2 ? 1 : (dir == 0 ? -1 : 0));
					int neighborH;
					if (nx >= 0 && nx < N && nz >= 0 && nz < N && present[nz * N + nx]) {
						neighborH = heights[nz * N + nx];
					} else if (nx >= 0 && nx < N && nz >= 0 && nz < N) {
						continue;
					} else {
						manager.aggregateRegion((int) (x + (nx - cx) * S), (int) (z + (nz - cz) * S), S, query);
						if (query.count == 0) {
							continue;
						}
						neighborH = query.height;
					}
					if (neighborH >= heights[idx]) {
						continue;
					}
					float sideShade = shade ? (dir == 0 || dir == 2 ? 0.8F : 0.6F) : 1.0F;
					int sideColor = vertexColor(cfg, sides[idx], sideShade, noise, heights[idx]);
					double ya = neighborH + 1.0;
					double yb = heights[idx] + 1.0;
					if (dir == 0) { // -Z
						putQuad(wr, x, ya, z, x, yb, z, x + S, yb, z, x + S, ya, z, sideColor);
					} else if (dir == 1) { // +X
						putQuad(wr, x + S, ya, z, x + S, yb, z, x + S, yb, z + S, x + S, ya, z + S, sideColor);
					} else if (dir == 2) { // +Z
						putQuad(wr, x + S, ya, z + S, x + S, yb, z + S, x, yb, z + S, x, ya, z + S, sideColor);
					} else { // -X
						putQuad(wr, x, ya, z + S, x, yb, z + S, x, yb, z, x, ya, z, sideColor);
					}
				}
			}
		}

		// perimeter skirts hide the cracks between detail levels
		int skirtDepth = Math.min(64, Math.max(8, S));
		for (int i = 0; i < N; ++i) {
			// -X edge
			putSkirtCell(wr, cfg, noiseAmp, x0, z0, S, present, heights, sides, 0, i, skirtDepth, 3);
			// +X edge
			putSkirtCell(wr, cfg, noiseAmp, x0, z0, S, present, heights, sides, N - 1, i, skirtDepth, 1);
			// -Z edge
			putSkirtCell(wr, cfg, noiseAmp, x0, z0, S, present, heights, sides, i, 0, skirtDepth, 0);
			// +Z edge
			putSkirtCell(wr, cfg, noiseAmp, x0, z0, S, present, heights, sides, i, N - 1, skirtDepth, 2);
		}

		int fillList = tile.fillList >= 0 ? tile.fillList : GLAllocation.generateDisplayLists();
		tile.fillList = fillList;
		EaglercraftGPU.glNewList(fillList, GL_COMPILE);
		uploader.func_181679_a(wr);
		EaglercraftGPU.glEndList();

		// ---- water list ----
		if (anyWater && cfg.transparency != DistantHorizonsConfig.TRANSPARENCY_DISABLED) {
			wr.begin(GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
			for (int cz = 0; cz < N; ++cz) {
				for (int cx = 0; cx < N; ++cx) {
					int idx = cz * N + cx;
					if (!present[idx] || waterY[idx] < 0) {
						continue;
					}
					double x = x0 + (double) cx * S;
					double z = z0 + (double) cz * S;
					double y = waterY[idx] + 1.0 - 0.05;
					int wColor;
					if (cfg.transparency == DistantHorizonsConfig.TRANSPARENCY_FAKE) {
						wColor = vertexColor(cfg, darken(waterColor[idx], 0.75F), 0.9F, 0, waterY[idx]);
						putQuad(wr, x, y, z, x, y, z + S, x + S, y, z + S, x + S, y, z, wColor);
					} else {
						wColor = vertexColor(cfg, waterColor[idx], 1.0F, 0, waterY[idx]);
						int bakedA = (wColor >>> 24) & 255;
						int wColorA = (wColor & 0x00FFFFFF) | ((bakedA == 0 ? 200 : Math.min(200, bakedA)) << 24);
						putQuad(wr, x, y, z, x, y, z + S, x + S, y, z + S, x + S, y, z, wColorA);
					}
				}
			}
			int waterList = tile.waterList >= 0 ? tile.waterList : GLAllocation.generateDisplayLists();
			tile.waterList = waterList;
			EaglercraftGPU.glNewList(waterList, GL_COMPILE);
			uploader.func_181679_a(wr);
			EaglercraftGPU.glEndList();
		} else if (tile.waterList >= 0) {
			GLAllocation.deleteDisplayLists(tile.waterList);
			tile.waterList = -1;
		}

		// ---- wireframe list ----
		if (cfg.renderWireframe || cfg.debugWireframeRendering) {
			wr.begin(GL_LINES, DefaultVertexFormats.POSITION_COLOR);
			for (int cz = 0; cz <= N; ++cz) {
				for (int cx = 0; cx <= N; ++cx) {
					double x = x0 + (double) cx * S;
					double z = z0 + (double) cz * S;
					double y = (minHeight == Integer.MAX_VALUE ? 64 : minHeight) + 2.0;
					if (cx < N) {
						wr.pos(x, y, z).color(1, 1, 1, 1).endVertex();
						wr.pos(x + S, y, z).color(1, 1, 1, 1).endVertex();
					}
					if (cz < N) {
						wr.pos(x, y, z).color(1, 1, 1, 1).endVertex();
						wr.pos(x, y, z + S).color(1, 1, 1, 1).endVertex();
					}
				}
			}
			int wireList = tile.wireList >= 0 ? tile.wireList : GLAllocation.generateDisplayLists();
			tile.wireList = wireList;
			EaglercraftGPU.glNewList(wireList, GL_COMPILE);
			uploader.func_181679_a(wr);
			EaglercraftGPU.glEndList();
		} else if (tile.wireList >= 0) {
			GLAllocation.deleteDisplayLists(tile.wireList);
			tile.wireList = -1;
		}
	}

	/** One outward-facing skirt quad on a tile perimeter cell (dir: 0=-Z, 1=+X, 2=+Z, 3=-X). */
	private void putSkirtCell(WorldRenderer wr, DistantHorizonsConfig cfg, float noiseAmp, int x0, int z0, int S,
			boolean[] present, int[] heights, int[] sides, int cx, int cz, int skirtDepth, int dir) {
		int idx = cz * 16 + cx;
		if (!present[idx]) {
			return;
		}
		double x = x0 + (double) cx * S;
		double z = z0 + (double) cz * S;
		double yTop = heights[idx] + 1.0;
		double yBot = yTop - skirtDepth;
		int noise = noiseFor(cfg, x0 + cx * S, z0 + cz * S, x0, z0, noiseAmp);
		int color = vertexColor(cfg, darken(sides[idx], 0.65F), 1.0F, noise, heights[idx]);
		if (dir == 0) { // -Z
			putQuad(wr, x, yTop, z, x, yBot, z, x + S, yBot, z, x + S, yTop, z, color);
		} else if (dir == 1) { // +X
			putQuad(wr, x + S, yTop, z, x + S, yBot, z, x + S, yBot, z + S, x + S, yTop, z + S, color);
		} else if (dir == 2) { // +Z
			putQuad(wr, x, yTop, z + S, x, yBot, z + S, x + S, yBot, z + S, x + S, yTop, z + S, color);
		} else { // -X
			putQuad(wr, x, yTop, z, x, yBot, z, x, yBot, z + S, x, yTop, z + S, color);
		}
	}

	private static void putQuad(WorldRenderer wr, double x0, double y0, double z0, double x1, double y1, double z1,
			double x2, double y2, double z2, double x3, double y3, double z3, int rgba) {
		float r = ((rgba >> 16) & 255) / 255.0F;
		float g = ((rgba >> 8) & 255) / 255.0F;
		float b = (rgba & 255) / 255.0F;
		float a = ((rgba >>> 24) & 255) / 255.0F;
		if (a == 0.0F) {
			a = 1.0F;
		}
		wr.pos(x0, y0, z0).color(r, g, b, a).endVertex();
		wr.pos(x1, y1, z1).color(r, g, b, a).endVertex();
		wr.pos(x2, y2, z2).color(r, g, b, a).endVertex();
		wr.pos(x3, y3, z3).color(r, g, b, a).endVertex();
	}

	/** Per-cell noise jitter, fading out over noiseDropoff blocks. */
	private static int noiseFor(DistantHorizonsConfig cfg, int worldX, int worldZ, int tileCenterX, int tileCenterZ,
			float amp) {
		if (amp <= 0.0F) {
			return 0;
		}
		if (cfg.noiseDropoff > 0) {
			double dx = worldX - tileCenterX;
			double dz = worldZ - tileCenterZ;
			double dist = Math.sqrt(dx * dx + dz * dz);
			double fade = 1.0 - dist / (double) cfg.noiseDropoff;
			if (fade <= 0.0) {
				return 0;
			}
			amp = (float) (amp * fade);
		}
		int steps = (1 << cfg.noiseSteps) - 1;
		int h = hash(worldX, worldZ);
		float v = ((h >>> 8) & steps) / (float) Math.max(1, steps) - 0.5F;
		return (int) (v * 2.0F * amp * 255.0F);
	}

	/** Applies shading, noise jitter, brightness/saturation and haze pre-mix. */
	/** Camera Y for the camera-relative height fog directions (build time). */
	private static float buildCamY = 64.0F;

	/**
	 * Height fog thickness (0 .. 1) at a vertex, from the upstream heightFog
	 * settings. The height band spans heightFogStart .. heightFogEnd of the
	 * world's height; the far-fog combination is applied multiplicatively at
	 * draw time, so the mixMode's non-multiplicative forms approximate there.
	 */
	private static float heightFogAmount(DistantHorizonsConfig cfg, float y) {
		float h;
		switch (cfg.heightFogDirection) {
		case DistantHorizonsConfig.HFDIR_ABOVE_CAMERA:
			h = y - buildCamY;
			if (h <= 0.0F) {
				return 0.0F;
			}
			break;
		case DistantHorizonsConfig.HFDIR_BELOW_CAMERA:
			h = buildCamY - y;
			if (h <= 0.0F) {
				return 0.0F;
			}
			break;
		case DistantHorizonsConfig.HFDIR_ABOVE_AND_BELOW_CAMERA:
			h = Math.abs(y - buildCamY);
			break;
		case DistantHorizonsConfig.HFDIR_ABOVE_SET_HEIGHT:
			h = y - cfg.heightFogBaseHeight;
			if (h <= 0.0F) {
				return 0.0F;
			}
			break;
		case DistantHorizonsConfig.HFDIR_BELOW_SET_HEIGHT:
			h = cfg.heightFogBaseHeight - y;
			if (h <= 0.0F) {
				return 0.0F;
			}
			break;
		default: // HFDIR_ABOVE_AND_BELOW_SET_HEIGHT
			h = Math.abs(y - cfg.heightFogBaseHeight);
			break;
		}
		float span = 256.0F;
		float h0 = cfg.heightFogStart * span;
		float h1 = Math.max(h0 + 1.0F, cfg.heightFogEnd * span);
		float u = (h - h0) / (h1 - h0);
		if (u <= 0.0F) {
			return 0.0F;
		}
		if (u > 1.0F) {
			u = 1.0F;
		}
		float t;
		float e = u * cfg.heightFogDensity * 0.1F;
		switch (cfg.heightFogFalloff) {
		case DistantHorizonsConfig.FOG_LINEAR:
			t = u;
			break;
		case DistantHorizonsConfig.FOG_EXPONENTIAL_SQUARED:
			t = 1.0F - (float) Math.exp(-(double) (e * e));
			break;
		default: // FOG_EXPONENTIAL
			t = 1.0F - (float) Math.exp(-(double) e);
			break;
		}
		float hf = cfg.heightFogMin + (cfg.heightFogMax - cfg.heightFogMin) * t;
		return hf < 0.0F ? 0.0F : (hf > 1.0F ? 1.0F : hf);
	}

	private static int vertexColor(DistantHorizonsConfig cfg, int rgb, float shade, int noise, int height) {
		float r = ((rgb >> 16) & 255);
		float g = ((rgb >> 8) & 255);
		float b = (rgb & 255);

		if (shade != 1.0F) {
			r *= shade;
			g *= shade;
			b *= shade;
		}

		if (noise != 0) {
			r += noise;
			g += noise;
			b += noise;
		}

		// saturation
		float sat = cfg.saturationMultiplier;
		if (sat != 1.0F) {
			float lum = 0.299F * r + 0.587F * g + 0.114F * b;
			r = lum + (r - lum) * sat;
			g = lum + (g - lum) * sat;
			b = lum + (b - lum) * sat;
		}

		// brightness
		float bright = cfg.brightnessMultiplier;
		if (bright != 1.0F) {
			r *= bright;
			g *= bright;
			b *= bright;
		}

		// farFogMin pre-mixes a permanent haze into the terrain
		if (cfg.farFogMin > 0.0F) {
			float t = cfg.farFogMin * 0.85F;
			r = r + (158.0F - r) * t;
			g = g + (182.0F - g) * t;
			b = b + (200.0F - b) * t;
		}

		int ri = (int) r;
		int gi = (int) g;
		int bi = (int) b;
		ri = ri < 0 ? 0 : (ri > 255 ? 255 : ri);
		gi = gi < 0 ? 0 : (gi > 255 ? 255 : gi);
		bi = bi < 0 ? 0 : (bi > 255 ? 255 : bi);

		// Height fog: baked per-quad so flat faces below/above the base height
		// haze over; the far-fog distance fade multiplies it at draw time (the
		// fixed-function approximation documented in the README).
		int alphaByte = 0;
		if (cfg.enableDhFog && cfg.heightFogDensity > 0.0F) {
			float hf = heightFogAmount(cfg, (float) height);
			if (hf > 0.0F) {
				alphaByte = (int) ((1.0F - hf) * 255.0F);
				if (alphaByte < 1) {
					alphaByte = 1;
				}
			}
		}
		return (alphaByte << 24) | (ri << 16) | (gi << 8) | bi;
	}

	private static int debugColor(DistantHorizonsConfig cfg, int base, int level, int height) {
		switch (cfg.debugRendering) {
		case DistantHorizonsConfig.DEBUG_RENDER_SHOW_DETAIL: {
			int[] palette = { 0xFF4444, 0xFF8844, 0xFFCC44, 0x88FF44, 0x44FF88, 0x44CCFF, 0x4488FF, 0x8844FF };
			return palette[level & 7];
		}
		case DistantHorizonsConfig.DEBUG_RENDER_SHOW_BLOCK_MATERIAL: {
			// rough categories from the color itself
			int r = (base >> 16) & 255, g = (base >> 8) & 255, b = base & 255;
			if (b > r + 30 && b > g + 10) {
				return 0x3366FF; // water-ish
			}
			if (g > r + 15 && g > b + 15) {
				return 0x33CC33; // grass/leaves
			}
			if (r > 180 && g > 160 && b > 110) {
				return 0xE0C060; // sand
			}
			return 0x999999;
		}
		case DistantHorizonsConfig.DEBUG_RENDER_SHOW_HEIGHT: {
			float t = height / 248.0F;
			int r = (int) (t * 255.0F);
			int b = (int) ((1.0F - t) * 255.0F);
			return (r << 16) | (32 << 8) | b;
		}
		default:
			return base;
		}
	}

	private static int darken(int rgb, float f) {
		int r = (int) (((rgb >> 16) & 255) * f);
		int g = (int) (((rgb >> 8) & 255) * f);
		int b = (int) ((rgb & 255) * f);
		return (r << 16) | (g << 8) | b;
	}

	private static int hash(int x, int z) {
		int h = x * 341873128 ^ z * 1328979875;
		h = (h ^ (h >>> 13)) * 1274126177;
		return h ^ (h >>> 16);
	}

	private static long tileKey(int level, int tileX, int tileZ) {
		return ((long) level << 42) | ((long) (tileX & 0x1FFFFF) << 21) | (long) (tileZ & 0x1FFFFF);
	}

	/** Rebuild stamp: combined versions of the chunk records a tile covers. */
	private long computeStamp(LodTile tile, LodTerrainManager manager) {
		int cellSize = 4;
		long stamp = configSerial * 31L + tile.level;
		int chunkStep = Math.max(1, ((int) (tile.maxX - tile.minX)) >> 7);
		for (int cz = ((int) tile.minZ) >> 4; cz <= (((int) tile.maxZ) - 1) >> 4; cz += chunkStep) {
			for (int cx = ((int) tile.minX) >> 4; cx <= (((int) tile.maxX) - 1) >> 4; cx += chunkStep) {
				LodChunkData data = manager.getChunk(cx, cz);
				stamp = stamp * 31L + (data != null ? data.version + 1 : 0);
			}
		}
		return stamp;
	}

	/**
	 * Marks near tiles stale when their underlying chunk data changed so the
	 * LOD surface follows block edits and freshly generated data.
	 */
	public void checkStaleNearTiles(Minecraft mc, LodTerrainManager manager, DistantHorizonsConfig cfg,
			double camX, double camZ, int dataRevision) {
		for (LodTile tile : tiles.values()) {
			double dx = camX < tile.minX ? tile.minX - camX : (camX > tile.maxX ? camX - tile.maxX : 0.0);
			double dz = camZ < tile.minZ ? tile.minZ - camZ : (camZ > tile.maxZ ? camZ - tile.maxZ : 0.0);
			if (dx * dx + dz * dz > 512.0 * 512.0) {
				continue;
			}
			long stamp = computeStamp(tile, manager);
			if (tile.builtStamp != Long.MIN_VALUE && tile.builtStamp != stamp) {
				tile.builtConfigSerial = -1;
				if (!tile.queued) {
					tile.queued = true;
					buildQueue.add(tile);
				}
			}
		}
	}
}
