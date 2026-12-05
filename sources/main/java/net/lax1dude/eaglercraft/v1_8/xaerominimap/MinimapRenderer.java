package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.GL_LINEAR;
import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.GL_NEAREST;
import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.GL_ONE;
import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.GL_ONE_MINUS_SRC_ALPHA;
import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.GL_SRC_ALPHA;
import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.GL_TEXTURE_2D;
import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.GL_TEXTURE_MAG_FILTER;
import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.GL_TEXTURE_MIN_FILTER;

import java.util.Calendar;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.opengl.EaglercraftGPU;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.lax1dude.eaglercraft.v1_8.opengl.WorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;

/**
 * HUD renderer for the built-in Xaero's Minimap port.
 *
 * <p>
 * Called once per rendered frame from {@code EntityRenderer} immediately after
 * the throttled HUD framebuffer blit (alongside the {@code hudPlayer} model), so
 * map rotation and radar stay smooth even when performance presets throttle the
 * rest of the HUD to 75-200 ms.
 *
 * <p>
 * The map texture is composed on the CPU in two allocation-free passes:
 * <ol>
 * <li>A bounded (&le; 228 x 228) world-space window is filled from cached chunk
 * tiles with water-depth blending, day/night + block lighting, light overlay,
 * chunk grid and slime chunks.</li>
 * <li>A fixed-point 16.16 rotation samples that window into the 128x128
 * {@link DynamicTexture} (square or circle) while applying directional terrain
 * slope shading.</li>
 * </ol>
 */
public final class MinimapRenderer {

	public static final int TEX_SIZE = 128;
	private static final int HALF_TEX = TEX_SIZE >> 1;
	private static final int MAX_WIN = 228;
	private static final int MAX_GRID_SIDE = 41;

	private final Minecraft mc;
	private final MinimapConfig cfg;

	private DynamicTexture mapTexture;
	private ResourceLocation mapLocation;
	private boolean lastBlur = false;
	private boolean blurInitialized = false;

	// Reusable world-window buffers
	private final int[] winRGB = new int[MAX_WIN * MAX_WIN];
	private final short[] winHeight = new short[MAX_WIN * MAX_WIN];
	private int winSize;
	private int winStep;
	private int winMinX;
	private int winMinZ;

	// Pre-fetched chunk tile grid for the window (no hash lookups in inner loops)
	private final MinimapChunkTile[] tileGrid = new MinimapChunkTile[MAX_GRID_SIDE * MAX_GRID_SIDE];
	private int gridMinCX;
	private int gridMinCZ;
	private int gridSide;

	// Circle row bounds [minX, maxX] inclusive
	private final int[] circleMinX = new int[TEX_SIZE];
	private final int[] circleMaxX = new int[TEX_SIZE];

	// Slope brightness lookup for height deltas -6..+6 (index delta + 6)
	private static final int[] SLOPE_3D = new int[] { 176, 186, 196, 206, 218, 232, 244, 256, 268, 280, 292, 304, 316 };
	private static final int[] SLOPE_2D = new int[] { 228, 232, 236, 240, 244, 250, 256, 256, 262, 268, 274, 280, 286 };
	private static final int[] SLOPE_LEGACY = new int[] { 200, 208, 216, 224, 232, 244, 256, 256, 264, 272, 280, 288, 296 };

	// 8 compass-neighbor offsets for screen-relative NW sun when the map rotates
	private static final int[] SUN_DX = new int[] { -1, 0, 1, 1, 1, 0, -1, -1 };
	private static final int[] SUN_DZ = new int[] { -1, -1, -1, 0, 1, 1, 1, 0 };

	/** Last frame's transform, exposed for radar/waypoint projection and edit-mode hover. */
	public double lastCamX;
	public double lastCamZ;
	public float lastBpp = 1.0F;
	public float lastCos = -1.0F;
	public float lastSin = 0.0F;
	public boolean lastRotating;
	public boolean lastCircle;
	public boolean lastCave;
	public final MinimapLayout.Result lastLayout = new MinimapLayout.Result();

	public MinimapRenderer(Minecraft mc, MinimapConfig cfg) {
		this.mc = mc;
		this.cfg = cfg;
		for (int y = 0; y < TEX_SIZE; ++y) {
			int dy = y - HALF_TEX;
			if (y == HALF_TEX) {
				dy = 0;
			}
			int r2 = HALF_TEX * HALF_TEX - dy * dy;
			int span = (int) Math.sqrt(Math.max(0, r2));
			circleMinX[y] = Math.max(0, HALF_TEX - span);
			circleMaxX[y] = Math.min(TEX_SIZE - 1, HALF_TEX + span - 1);
		}
	}

	public void dispose() {
		if (mapLocation != null && mc != null && mc.getTextureManager() != null) {
			mc.getTextureManager().deleteTexture(mapLocation);
		}
		mapLocation = null;
		mapTexture = null;
		blurInitialized = false;
	}

	/** Blocks per screen texture pixel for the current zoom/mode. */
	public float computeBlocksPerPixel(boolean enlarged, boolean cave) {
		float mul = enlarged ? cfg.getEnlargedZoomMultiplier() : cfg.getZoomMultiplier();
		if (cave) {
			mul *= cfg.getCaveZoomMultiplier();
		}
		if (mul <= 0.01F) {
			mul = 1.0F;
		}
		return 1.0F / mul;
	}

	/** Chunk radius around the camera that must be sampled to fill the view. */
	public int requiredChunkRadius(boolean enlarged, boolean cave) {
		float bpp = computeBlocksPerPixel(enlarged, cave);
		int blocks = (int) Math.ceil(HALF_TEX * bpp * 1.45F) + 4;
		return MinimapMath.clamp((blocks >> 4) + 1, 3, 24);
	}

	/**
	 * Composes the 128x128 map texture and draws the complete minimap HUD at the
	 * solved layout position.
	 */
	public void render(MinimapTileCache cache, WorldClient world, WorldIdentity ident, MinimapLayout.Result layout,
			double camX, double camY, double camZ, float yaw, boolean enlarged, boolean cave,
			List<WaypointStore.WaypointEntry> waypoints, EntityRadar radar, WaypointStore.WaypointEntry lookTarget,
			FairPlayState fairPlay, int mouseX, int mouseY, boolean playerListHeld, long frameMs) {
		ensureTexture();
		if (mapTexture == null) {
			return;
		}
		lastLayout.x = layout.x;
		lastLayout.y = layout.y;
		lastLayout.size = layout.size;
		lastLayout.infoHeight = layout.infoHeight;
		lastLayout.infoAbove = layout.infoAbove;

		boolean rotating = !cfg.lockNorth || (enlarged && cfg.keepRotationEnlarged);
		float rotDeg = rotating ? yaw : 180.0F;
		float rotRad = (float) (rotDeg * Math.PI / 180.0D);
		float cosR = (float) Math.cos(rotRad);
		float sinR = (float) Math.sin(rotRad);
		float bpp = computeBlocksPerPixel(enlarged, cave);
		boolean circle = cfg.minimapShape == MinimapConfig.SHAPE_CIRCLE;

		lastCamX = camX;
		lastCamZ = camZ;
		lastBpp = bpp;
		lastCos = cosR;
		lastSin = sinR;
		lastRotating = rotating;
		lastCircle = circle;
		lastCave = cave;

		mc.mcProfiler.startSection("xaeroCompose");
		composeMap(cache, world, ident, camX, camY, camZ, rotDeg, cosR, sinR, bpp, circle, cave);
		mc.mcProfiler.endStartSection("xaeroDraw");

		int x = layout.x;
		int y = layout.y;
		int size = layout.size;
		int cx = x + (size >> 1);
		int cy = y + (size >> 1);
		int half = size >> 1;

		setupHudGL();

		// 1. Frame / background behind map
		drawFrameBack(x, y, size, circle);

		// 2. Map texture quad
		boolean blur = cfg.antiAliasing || size != TEX_SIZE;
		mc.getTextureManager().bindTexture(mapLocation);
		if (!blurInitialized || blur != lastBlur) {
			EaglercraftGPU.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, blur ? GL_LINEAR : GL_NEAREST);
			EaglercraftGPU.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, blur ? GL_LINEAR : GL_NEAREST);
			lastBlur = blur;
			blurInitialized = true;
		}
		float opacity = MinimapMath.clampF(cfg.opacity / 100.0F, 0.1F, 1.0F);
		if (enlarged && cfg.centerEnlarged) {
			opacity = Math.max(opacity, 0.9F);
		}
		GlStateManager.color(1.0F, 1.0F, 1.0F, opacity);
		enableAlphaBlend();
		drawTexturedQuad(x, y, size, size);

		// 3. On-map waypoints (under radar unless compass over waypoints)
		if (cfg.displayWaypoints && waypoints != null) {
			drawMapWaypoints(cx, cy, half, size, circle, waypoints, frameMs);
		}

		// 4. Entity radar
		if (radar != null && cfg.radarEnabled && !fairPlay.isRadarBlocked(cfg)) {
			drawRadar(cx, cy, half, size, circle, radar, playerListHeld);
		}

		// 5. Main player arrow / dot / crosshair
		drawMainEntity(cx, cy, yaw, rotating);

		// 6. Compass letters (on frame or inside map)
		if (cfg.compassLocation != MinimapConfig.COMPASS_OFF && !cfg.compassOverEverything) {
			drawCompass(cx, cy, half, size, rotating, false);
		}

		// 7. Frame border on top of map edges
		drawFrameBorder(x, y, size, circle);

		if (cfg.compassLocation != MinimapConfig.COMPASS_OFF && cfg.compassOverEverything) {
			drawCompass(cx, cy, half, size, rotating, true);
		}

		// 8. Info lines under (or above) the map
		if (layout.infoHeight > 0) {
			int infoY = layout.infoAbove ? y - layout.infoHeight : y + size + 2;
			drawInfoLines(world, ident, camX, camY, camZ, yaw, x, infoY, size, cave);
		}

		// 9. Hover hint badge ([Y]) when enabled and hovering the minimap in-game
		if (cfg.showOptionsButton && mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size
				&& mc.currentScreen == null) {
			setupHudGL();
			String hint = "[" + net.minecraft.client.settings.GameSettings
					.getKeyDisplayString(mc.gameSettings.keyBindXmSettings.getKeyCode()) + "]";
			FontRenderer fr = mc.fontRendererObj;
			int hw = fr.getStringWidth(hint);
			Gui.drawRect(x + size - hw - 4, y + size - 11, x + size, y + size, 0x80000000);
			setupHudGL();
			fr.drawStringWithShadow(hint, x + size - hw - 2, y + size - 9, 0xFFFFFF);
		}

		restoreHudGL();
		mc.mcProfiler.endSection();
	}

	private void ensureTexture() {
		if (mapTexture == null) {
			mapTexture = new DynamicTexture(TEX_SIZE, TEX_SIZE);
			mapLocation = mc.getTextureManager().getDynamicTextureLocation("xaerominimap/map", mapTexture);
		}
	}

	// ------------------------------------------------------------------
	// Pass A + B: CPU map composition
	// ------------------------------------------------------------------

	private void composeMap(MinimapTileCache cache, WorldClient world, WorldIdentity ident, double camX, double camY,
			double camZ, float rotDeg, float cosR, float sinR, float bpp, boolean circle, boolean cave) {
		float spanBlocks = TEX_SIZE * bpp * 1.45F + 4.0F;
		int step = Math.max(1, (int) Math.ceil(spanBlocks / (MAX_WIN - 8)));
		int size = MinimapMath.clamp((int) Math.ceil(spanBlocks / step) + 4, 8, MAX_WIN);
		if ((size & 1) != 0) {
			++size;
		}
		winStep = step;
		winSize = size;
		int halfSpan = (size >> 1) * step;
		winMinX = ((int) Math.floor(camX) - halfSpan);
		winMinZ = ((int) Math.floor(camZ) - halfSpan);

		gridMinCX = (winMinX >> 4) - 1;
		gridMinCZ = (winMinZ >> 4) - 1;
		int maxCX = ((winMinX + size * step) >> 4) + 1;
		int maxCZ = ((winMinZ + size * step) >> 4) + 1;
		gridSide = MinimapMath.clamp(Math.max(maxCX - gridMinCX + 1, maxCZ - gridMinCZ + 1), 1, MAX_GRID_SIDE);

		int yBand = MinimapMath.clamp(((int) Math.floor(camY)) >> 2, 0, 63);
		for (int gz = 0; gz < gridSide; ++gz) {
			for (int gx = 0; gx < gridSide; ++gx) {
				int cx = gridMinCX + gx;
				int cz = gridMinCZ + gz;
				tileGrid[gz * gridSide + gx] = cave ? cache.getCaveTile(cx, cz, yBand)
						: cache.getSurfaceTile(cx, cz);
			}
		}

		fillWindow(world, ident, cave);

		// Pass B: rotate window into DynamicTexture pixels with slope shading.
		int[] pixels = mapTexture.getTextureData();
		java.util.Arrays.fill(pixels, 0);

		double stepPerPixel = bpp / (double) step;
		int cosF = MinimapMath.toFixed((float) (cosR * stepPerPixel));
		int sinF = MinimapMath.toFixed((float) (sinR * stepPerPixel));
		double centerU = (camX - winMinX) / (double) step;
		double centerV = (camZ - winMinZ) / (double) step;
		int cuF = MinimapMath.toFixed((float) centerU);
		int cvF = MinimapMath.toFixed((float) centerV);

		int sunIdx = (((int) Math.round(MinimapMath.wrapDegrees(rotDeg - 180.0F - 45.0F) / 45.0F)) & 7);
		int sunDU = SUN_DX[sunIdx];
		int sunDV = SUN_DZ[sunIdx];
		int slopes = cfg.terrainSlopes;
		int[] slopeLut = slopes == MinimapConfig.SLOPES_2D ? SLOPE_2D
				: (slopes == MinimapConfig.SLOPES_LEGACY ? SLOPE_LEGACY : SLOPE_3D);

		for (int py = 0; py < TEX_SIZE; ++py) {
			int minX = circle ? circleMinX[py] : 0;
			int maxX = circle ? circleMaxX[py] : TEX_SIZE - 1;
			int sy = py - HALF_TEX;
			// Window coords: u = cu + (-sx*cos + sy*sin); v = cv + (-sx*sin - sy*cos)
			int negSX = HALF_TEX - minX;
			int fu = cuF + sy * sinF + negSX * cosF;
			int fv = cvF + negSX * sinF - sy * cosF;
			int outIdx = py * TEX_SIZE;
			for (int px = minX; px <= maxX; ++px) {
				int u = fu >> 16;
				int v = fv >> 16;
				fu -= cosF;
				fv -= sinF;
				if (u < 1 || v < 1 || u >= size - 1 || v >= size - 1) {
					pixels[outIdx + px] = MinimapMath.argbToAbgr(undiscoveredARGB());
					continue;
				}
				int wi = v * size + u;
				int rgb = winRGB[wi];
				if (slopes != MinimapConfig.SLOPES_OFF) {
					int h = winHeight[wi];
					int hn = winHeight[(v + sunDV) * size + (u + sunDU)];
					int dh = MinimapMath.clamp(h - hn, -6, 6);
					rgb = MinimapMath.shadeRGB(rgb, slopeLut[dh + 6]);
				}
				pixels[outIdx + px] = MinimapMath.argbToAbgr(0xFF000000 | rgb);
			}
		}
		mapTexture.updateDynamicTexture();
	}

	private int undiscoveredARGB() {
		int a = (cfg.undiscoveredOpacity * 255) / 100;
		return (a << 24) | 0x101014;
	}

	private void fillWindow(WorldClient world, WorldIdentity ident, boolean cave) {
		int size = winSize;
		int step = winStep;
		int skySub = world != null ? world.getSkylightSubtracted() : 0;
		boolean hasNoSky = world != null && world.provider.getHasNoSky();
		boolean lighting = cfg.lighting;
		boolean legible = cave && cfg.legibleCaveMaps;
		boolean grid = cfg.chunkGrid;
		boolean slime = cfg.slimeChunks && ident.seedKnown && ident.dimensionId == WorldIdentity.DIM_OVERWORLD && !cave;
		long seed = ident.seed;
		boolean oldRand = ident.oldRandom;
		boolean lightOverlay = cfg.lightOverlay;
		int loMin = cfg.lightOverlayMinLight;
		int loMax = cfg.lightOverlayMaxLight;
		int loType = cfg.lightOverlayType;
		int loRGB = MinimapConfig.WAYPOINT_COLOR_RGB[cfg.lightOverlayColor & 15];
		boolean transparency = cfg.blockTransparency;

		for (int v = 0; v < size; ++v) {
			int wz = winMinZ + v * step + (step >> 1);
			int czLocal = (wz >> 4) - gridMinCZ;
			int lz = wz & 15;
			int rowBase = v * size;
			for (int u = 0; u < size; ++u) {
				int wx = winMinX + u * step + (step >> 1);
				int cxLocal = (wx >> 4) - gridMinCX;
				int wi = rowBase + u;
				if (cxLocal < 0 || czLocal < 0 || cxLocal >= gridSide || czLocal >= gridSide) {
					winRGB[wi] = 0x101014;
					winHeight[wi] = 0;
					continue;
				}
				MinimapChunkTile tile = tileGrid[czLocal * gridSide + cxLocal];
				if (tile == null) {
					winRGB[wi] = 0x101014;
					winHeight[wi] = 0;
					continue;
				}
				int col = (lz << 4) | (wx & 15);
				int meta = tile.meta[col];
				if ((meta & MinimapChunkTile.HAS_SURFACE) == 0) {
					if (cave) {
						// Solid rock inside a cave band: dark stone fill.
						int rock = MinimapMath.shadeRGB(tile.topRGB[col], legible ? 110 : 72);
						winRGB[wi] = rock;
						winHeight[wi] = (short) MinimapChunkTile.topY(meta);
					} else {
						winRGB[wi] = 0x080810;
						winHeight[wi] = 0;
					}
					continue;
				}

				int topY = MinimapChunkTile.topY(meta);
				int groundY = MinimapChunkTile.groundY(meta);
				int top = tile.topRGB[col];
				int ground = tile.groundRGB[col];
				int rgb = top;
				int effH = topY;

				if (!cave && transparency && top != ground && (meta & MinimapChunkTile.HAS_GROUND) != 0) {
					if ((meta & MinimapChunkTile.IS_WATER) != 0) {
						int depth = Math.max(1, MinimapChunkTile.waterDepth(meta));
						int dY = Math.max(1, topY - groundY);
						int d = Math.max(depth, dY);
						// Shallow water shows bottom; deeper water blends toward darker blue.
						int groundMix = MinimapMath.clamp(220 - d * 26, 24, 200);
						int blended = MinimapMath.blendRGB(top, ground, groundMix);
						int deepen = MinimapMath.clamp(256 - d * 7, 170, 256);
						rgb = MinimapMath.shadeRGB(blended, deepen);
						effH = cfg.terrainDepth ? groundY + Math.min(2, d >> 2) : topY;
					} else {
						rgb = MinimapMath.blendRGB(top, ground, 110);
					}
				} else if (!cave && (meta & MinimapChunkTile.IS_WATER) != 0 && cfg.terrainDepth) {
					int d = Math.max(1, topY - groundY);
					rgb = MinimapMath.shadeRGB(rgb, MinimapMath.clamp(256 - d * 8, 160, 256));
					effH = groundY;
				}

				int blk = MinimapChunkTile.blockLight(meta);
				int rawSky = MinimapChunkTile.skyLight(meta);
				int sky = hasNoSky ? rawSky : Math.max(0, rawSky - skySub);
				int effLight = Math.max(blk, sky);

				if (lighting) {
					int bright;
					if (cave) {
						if (legible) {
							bright = 170 + effLight * 6;
							if ((meta & MinimapChunkTile.HAS_SURFACE) != 0) {
								bright = Math.max(bright, 196);
							}
						} else {
							bright = 64 + effLight * 13;
						}
					} else {
						bright = 88 + effLight * 11;
					}
					rgb = MinimapMath.shadeRGB(rgb, MinimapMath.clamp(bright, 48, 256));
				} else if (cave && (meta & MinimapChunkTile.HAS_SURFACE) == 0) {
					rgb = MinimapMath.shadeRGB(rgb, 90);
				}

				if (lightOverlay) {
					int lv;
					if (loType == MinimapConfig.LIGHT_BLOCK) {
						lv = blk;
					} else if (loType == MinimapConfig.LIGHT_SKY) {
						lv = sky;
					} else {
						lv = effLight;
					}
					if (lv >= loMin && lv <= loMax) {
						rgb = MinimapMath.blendRGB(rgb, loRGB, 150);
					}
				}

				if (slime) {
					if (MinimapMath.isSlimeChunk(seed, oldRand, wx >> 4, wz >> 4)) {
						rgb = MinimapMath.blendRGB(rgb, 0x55FF55, 76);
					}
				}
				if (grid && ((wx & 15) < cfg.chunkGridLineWidth * step || (wz & 15) < cfg.chunkGridLineWidth * step)) {
					if ((wx & 15) < step || (wz & 15) < step) {
						rgb = MinimapMath.blendRGB(rgb, 0xAA8844, 120);
					}
				}

				winRGB[wi] = rgb;
				winHeight[wi] = (short) MinimapMath.clamp(effH, 0, 255);
			}
		}
	}

	// ------------------------------------------------------------------
	// HUD drawing helpers
	// ------------------------------------------------------------------

	public static void setupHudGL() {
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.enableAlpha();
		GlStateManager.enableTexture2D();
		GlStateManager.disableCull();
		enableAlphaBlend();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	public static void enableAlphaBlend() {
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
	}

	public static void restoreHudGL() {
		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.enableCull();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		enableAlphaBlend();
	}

	private static void drawTexturedQuad(float x, float y, float w, float h) {
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(7, DefaultVertexFormats.POSITION_TEX);
		wr.pos(x, y + h, 0.0D).tex(0.0D, 1.0D).endVertex();
		wr.pos(x + w, y + h, 0.0D).tex(1.0D, 1.0D).endVertex();
		wr.pos(x + w, y, 0.0D).tex(1.0D, 0.0D).endVertex();
		wr.pos(x, y, 0.0D).tex(0.0D, 0.0D).endVertex();
		t.draw();
	}

	private void drawFrameBack(int x, int y, int size, boolean circle) {
		if (cfg.frameStyle == MinimapConfig.FRAME_OFF) {
			return;
		}
		int pad = cfg.frameStyle == MinimapConfig.FRAME_COLORED ? 3 : 2;
		int argb = frameBorderARGB(235);
		if (!circle) {
			drawColoredRect(x - pad, y - pad, x + size + pad, y + size + pad, argb);
		} else {
			drawFilledCircle(x + size * 0.5F, y + size * 0.5F, size * 0.5F + pad, argb);
		}
	}

	private void drawFrameBorder(int x, int y, int size, boolean circle) {
		if (cfg.frameStyle == MinimapConfig.FRAME_OFF) {
			return;
		}
		int thickness = cfg.frameStyle == MinimapConfig.FRAME_COLORED ? 3 : (cfg.frameStyle == MinimapConfig.FRAME_THIN ? 1 : 2);
		int argb = frameBorderARGB(255);
		if (!circle) {
			for (int i = 0; i < thickness; ++i) {
				int x1 = x - 1 - i, y1 = y - 1 - i, x2 = x + size + 1 + i, y2 = y + size + 1 + i;
				drawColoredRect(x1, y1, x2, y1 + 1, argb);
				drawColoredRect(x1, y2 - 1, x2, y2, argb);
				drawColoredRect(x1, y1, x1 + 1, y2, argb);
				drawColoredRect(x2 - 1, y1, x2, y2, argb);
			}
		} else {
			drawCircleRing(x + size * 0.5F, y + size * 0.5F, size * 0.5F + 0.5F, size * 0.5F + thickness + 0.5F, argb);
		}
	}

	private int frameBorderARGB(int alpha) {
		if (cfg.frameStyle == MinimapConfig.FRAME_COLORED || cfg.frameStyle == MinimapConfig.FRAME_THIN) {
			return (alpha << 24) | MinimapConfig.WAYPOINT_COLOR_RGB[cfg.frameColor & 15];
		}
		// Default Xaero frame: dark brown-black outer with subtle warm edge.
		return (alpha << 24) | 0x2B2118;
	}

	public static void drawColoredRect(float x1, float y1, float x2, float y2, int argb) {
		GlStateManager.disableTexture2D();
		enableAlphaBlend();
		setColorARGB(argb);
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(7, DefaultVertexFormats.POSITION);
		wr.pos(x1, y2, 0.0D).endVertex();
		wr.pos(x2, y2, 0.0D).endVertex();
		wr.pos(x2, y1, 0.0D).endVertex();
		wr.pos(x1, y1, 0.0D).endVertex();
		t.draw();
		GlStateManager.enableTexture2D();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	public static void setColorARGB(int argb) {
		GlStateManager.color(((argb >> 16) & 0xFF) / 255.0F, ((argb >> 8) & 0xFF) / 255.0F, (argb & 0xFF) / 255.0F,
				((argb >>> 24) & 0xFF) / 255.0F);
	}

	public static void drawFilledCircle(float cx, float cy, float r, int argb) {
		GlStateManager.disableTexture2D();
		enableAlphaBlend();
		setColorARGB(argb);
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(6, DefaultVertexFormats.POSITION); // GL_TRIANGLE_FAN
		wr.pos(cx, cy, 0.0D).endVertex();
		for (int i = 0; i <= 40; ++i) {
			double a = i * (Math.PI * 2.0D / 40.0D);
			wr.pos(cx + Math.cos(a) * r, cy + Math.sin(a) * r, 0.0D).endVertex();
		}
		t.draw();
		GlStateManager.enableTexture2D();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	public static void drawCircleRing(float cx, float cy, float rInner, float rOuter, int argb) {
		GlStateManager.disableTexture2D();
		enableAlphaBlend();
		setColorARGB(argb);
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(5, DefaultVertexFormats.POSITION); // GL_TRIANGLE_STRIP
		for (int i = 0; i <= 48; ++i) {
			double a = i * (Math.PI * 2.0D / 48.0D);
			double c = Math.cos(a), s = Math.sin(a);
			wr.pos(cx + c * rInner, cy + s * rInner, 0.0D).endVertex();
			wr.pos(cx + c * rOuter, cy + s * rOuter, 0.0D).endVertex();
		}
		t.draw();
		GlStateManager.enableTexture2D();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/** Projects world (wx, wz) into screen pixel offsets from map center. */
	public void projectToMap(double wx, double wz, int size, float[] out2) {
		float scale = (float) size / (float) TEX_SIZE;
		double tx = (wx - lastCamX) / lastBpp;
		double tz = (wz - lastCamZ) / lastBpp;
		float sx = (float) (-lastCos * tx - lastSin * tz);
		float sy = (float) (lastSin * tx - lastCos * tz);
		out2[0] = sx * scale;
		out2[1] = sy * scale;
	}

	public boolean isInsideMap(float ox, float oy, float half, boolean overFrame) {
		float lim = overFrame ? half + 14.0F : half - 1.5F;
		if (lastCircle) {
			if (!overFrame) {
				return ox * ox + oy * oy <= lim * lim;
			}
			float r = half + 10.0F;
			return ox * ox + oy * oy <= r * r;
		}
		return Math.abs(ox) <= lim && Math.abs(oy) <= lim;
	}

	private final float[] projTmp = new float[2];

	private void drawMapWaypoints(int cx, int cy, int half, int size, boolean circle,
			List<WaypointStore.WaypointEntry> waypoints, long frameMs) {
		float uiScale = cfg.uiScale > 0 ? Math.min(1.5F, cfg.getEffectiveUiScale(1)) : 1.0F;
		float wpScale = (cfg.onMapWpScale > 0 ? cfg.onMapWpScale / 100.0F : uiScale)
				* MinimapMath.clampF(size / 128.0F, 0.8F, 1.6F);
		int alpha = (MinimapMath.clamp(cfg.waypointOpacityMap, 10, 100) * 255) / 100;
		FontRenderer fr = mc.fontRendererObj;
		for (int i = 0; i < waypoints.size(); ++i) {
			WaypointStore.WaypointEntry e = waypoints.get(i);
			Waypoint w = e.wp;
			if (!w.isActive() && !w.destination) {
				continue;
			}
			projectToMap(e.effX, e.effZ, size, projTmp);
			float ox = projTmp[0];
			float oy = projTmp[1];
			if (!isInsideMap(ox, oy, half, false)) {
				continue;
			}
			float sx = cx + ox;
			float sy = cy + oy;
			int rgb = w.getRGB();
			if (e.crossDim) {
				rgb = MinimapMath.shadeRGB(rgb, 180);
			}
			float boxHalf = 4.0F * wpScale;
			if (w.isDeathpoint()) {
				drawSkullIcon(sx, sy, 4.5F * wpScale, (alpha << 24) | 0xE8E8E8);
			} else {
				// Xaero on-map waypoint: colored square with dark outline + initial letter.
				drawColoredRect(sx - boxHalf - 1.0F, sy - boxHalf - 1.0F, sx + boxHalf + 1.0F, sy + boxHalf + 1.0F,
						(alpha << 24) | 0x101010);
				drawColoredRect(sx - boxHalf, sy - boxHalf, sx + boxHalf, sy + boxHalf, (alpha << 24) | rgb);
			}
			if (!cfg.hideWpCoords && w.destination) {
				// Subtle pulse ring on destination waypoint.
				float pulse = 6.0F + (float) ((frameMs / 250) % 4);
				drawCircleRing(sx, sy, pulse * wpScale, (pulse + 1.0F) * wpScale, ((alpha >> 1) << 24) | rgb);
			}
			setupHudGL();
			String label = w.initial;
			if (label != null && !label.isEmpty()) {
				GlStateManager.pushMatrix();
				GlStateManager.translate(sx, sy - 3.5F * wpScale, 0.0F);
				float ls = MinimapMath.clampF(wpScale * 0.8F, 0.65F, 1.3F);
				GlStateManager.scale(ls, ls, 1.0F);
				int tw = fr.getStringWidth(label);
				fr.drawStringWithShadow(label, -tw * 0.5F, 0.0F, w.isDeathpoint() ? 0x222222 : 0xFFFFFF);
				GlStateManager.popMatrix();
			}
		}
	}

	private void drawSkullIcon(float sx, float sy, float r, int argb) {
		// Compact skull silhouette: rounded cranium + jaw + dark eyes.
		drawFilledCircle(sx, sy - r * 0.15F, r, argb);
		drawColoredRect(sx - r * 0.55F, sy + r * 0.2F, sx + r * 0.55F, sy + r * 0.85F, argb);
		int dark = ((argb >>> 24) << 24) | 0x181818;
		float er = Math.max(1.0F, r * 0.28F);
		drawColoredRect(sx - r * 0.55F, sy - r * 0.35F, sx - r * 0.55F + er, sy - r * 0.35F + er, dark);
		drawColoredRect(sx + r * 0.15F, sy - r * 0.35F, sx + r * 0.15F + er, sy - r * 0.35F + er, dark);
	}

	private void drawRadar(int cx, int cy, int half, int size, boolean circle, EntityRadar radar,
			boolean playerListHeld) {
		float mapScale = MinimapMath.clampF(size / 128.0F, 0.75F, 1.8F);
		FontRenderer fr = mc.fontRendererObj;
		int n = radar.getBlipCount();
		for (int i = 0; i < n; ++i) {
			EntityRadar.RadarBlip b = radar.getBlip(i);
			projectToMap(b.x, b.z, size, projTmp);
			float ox = projTmp[0];
			float oy = projTmp[1];
			boolean inside = isInsideMap(ox, oy, half, false);
			if (!inside && !(b.overFrame && isInsideMap(ox, oy, half, true))) {
				continue;
			}
			if (!inside && !lastCircle) {
				ox = MinimapMath.clampF(ox, -half, half);
				oy = MinimapMath.clampF(oy, -half, half);
			}
			float sx = cx + ox;
			float sy = cy + oy;
			int a = (int) (b.alpha * 255.0F);
			MinimapConfig.RadarCategory rc = cfg.radar[b.category];

			if (b.headTexture != null) {
				float hs = 4.0F * mapScale * (rc.iconScale / 100.0F);
				setupHudGL();
				mc.getTextureManager().bindTexture(b.headTexture);
				enableAlphaBlend();
				GlStateManager.color(1.0F, 1.0F, 1.0F, b.alpha);
				drawSkinHead(sx - hs, sy - hs, hs * 2.0F);
				setupHudGL();
			} else if (cfg.smoothDots || cfg.dotsStyle == 0) {
				float r = (1.6F + cfg.dotsSize * 0.65F) * mapScale * (rc.iconScale / 100.0F);
				drawFilledCircle(sx, sy, r + 1.0F, ((a * 3 / 4) << 24) | 0x000000);
				drawFilledCircle(sx, sy, r, (a << 24) | b.rgb);
				if (b.secondaryRGB != b.rgb && rc.icons > 0 && (rc.icons == 2 || playerListHeld)) {
					drawFilledCircle(sx, sy, r * 0.5F, (a << 24) | b.secondaryRGB);
				}
			} else {
				float r = (1.5F + cfg.dotsSize * 0.65F) * mapScale * (rc.iconScale / 100.0F);
				drawColoredRect(sx - r - 1, sy - r - 1, sx + r + 1, sy + r + 1, ((a * 3 / 4) << 24) | 0x000000);
				drawColoredRect(sx - r, sy - r, sx + r, sy + r, (a << 24) | b.rgb);
			}

			if (b.name != null && !b.name.isEmpty()) {
				setupHudGL();
				float ns = MinimapMath.clampF(0.75F * (rc.nameScale / 100.0F) * mapScale, 0.6F, 1.25F);
				String clean = net.minecraft.util.EnumChatFormatting.getTextWithoutFormattingCodes(b.name);
				if (clean == null) {
					clean = b.name;
				}
				int tw = fr.getStringWidth(clean);
				GlStateManager.pushMatrix();
				GlStateManager.translate(sx, sy + 5.0F * mapScale, 0.0F);
				GlStateManager.scale(ns, ns, 1.0F);
				fr.drawStringWithShadow(clean, -tw * 0.5F, 0.0F, ((a << 24) & 0xFF000000) | (b.rgb & 0xFFFFFF) | 0xFF000000);
				GlStateManager.popMatrix();
			}
		}
		setupHudGL();
	}

	private static void drawSkinHead(float x, float y, float s) {
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		// Face base layer (8,8)-(16,16) on 64x64 skin, then hat overlay (40,8)-(48,16).
		wr.begin(7, DefaultVertexFormats.POSITION_TEX);
		addUVQuad(wr, x, y, s, 8.0F / 64.0F, 8.0F / 64.0F, 16.0F / 64.0F, 16.0F / 64.0F);
		t.draw();
		wr.begin(7, DefaultVertexFormats.POSITION_TEX);
		addUVQuad(wr, x, y, s, 40.0F / 64.0F, 8.0F / 64.0F, 48.0F / 64.0F, 16.0F / 64.0F);
		t.draw();
	}

	private static void addUVQuad(WorldRenderer wr, float x, float y, float s, double u1, double v1, double u2,
			double v2) {
		wr.pos(x, y + s, 0.0D).tex(u1, v2).endVertex();
		wr.pos(x + s, y + s, 0.0D).tex(u2, v2).endVertex();
		wr.pos(x + s, y, 0.0D).tex(u2, v1).endVertex();
		wr.pos(x, y, 0.0D).tex(u1, v1).endVertex();
	}

	private void drawMainEntity(int cx, int cy, float yaw, boolean rotating) {
		int rgb = MinimapConfig.WAYPOINT_COLOR_RGB[cfg.arrowColor & 15];
		int a = (MinimapMath.clamp(cfg.arrowOpacity, 10, 100) * 255) / 100;
		float mapScale = MinimapMath.clampF(lastLayout.size / 128.0F, 0.75F, 1.8F);
		if (cfg.mainEntityAs == MinimapConfig.MAIN_DOT) {
			float r = (1.5F + cfg.mainEntityDotSize * 0.7F) * mapScale;
			drawFilledCircle(cx, cy, r + 1.0F, (a << 24) | 0x000000);
			drawFilledCircle(cx, cy, r, (a << 24) | rgb);
			return;
		}
		if (cfg.mainEntityAs == MinimapConfig.MAIN_CROSSHAIR) {
			float r = 5.0F * mapScale;
			drawColoredRect(cx - r, cy - 0.5F, cx + r, cy + 0.5F, (a << 24) | 0x000000);
			drawColoredRect(cx - 0.5F, cy - r, cx + 0.5F, cy + r, (a << 24) | 0x000000);
			drawColoredRect(cx - r + 1, cy - 0.25F, cx + r - 1, cy + 0.25F, (a << 24) | rgb);
			drawColoredRect(cx - 0.25F, cy - r + 1, cx + 0.25F, cy + r - 1, (a << 24) | rgb);
			return;
		}

		// Player arrow: points up on a rotating map, points toward yaw when north-locked.
		// When north-locked, forward=(-sin(yaw), cos(yaw)) in (X,Z) -> screen (x=+X, y=+Z):
		// screenDir = (-sin(yaw), cos(yaw)). At yaw=180 (north): (0, -1) = up. Good.
		double dx = rotating ? 0.0D : -Math.sin(yaw * Math.PI / 180.0D);
		double dy = rotating ? -1.0D : Math.cos(yaw * Math.PI / 180.0D);
		double px = -dy;
		double py = dx;
		float s = 5.5F * (cfg.arrowScale / 100.0F) * mapScale;
		// Tip + two back corners (classic Xaero chevron arrow).
		float tipX = (float) (cx + dx * s * 1.25F);
		float tipY = (float) (cy + dy * s * 1.25F);
		float b1X = (float) (cx - dx * s * 0.85F + px * s * 0.85F);
		float b1Y = (float) (cy - dy * s * 0.85F + py * s * 0.85F);
		float b2X = (float) (cx - dx * s * 0.85F - px * s * 0.85F);
		float b2Y = (float) (cy - dy * s * 0.85F - py * s * 0.85F);
		float midX = (float) (cx - dx * s * 0.35F);
		float midY = (float) (cy - dy * s * 0.35F);

		drawArrowPoly(tipX, tipY, b1X, b1Y, midX, midY, b2X, b2Y, 1.4F, (a << 24) | 0x000000);
		drawArrowPoly(tipX, tipY, b1X, b1Y, midX, midY, b2X, b2Y, 0.0F, (a << 24) | rgb);
	}

	private static void drawArrowPoly(float tx, float ty, float b1x, float b1y, float mx, float my, float b2x,
			float b2y, float grow, int argb) {
		if (grow > 0.0F) {
			float cx = (tx + b1x + b2x) / 3.0F;
			float cy = (ty + b1y + b2y) / 3.0F;
			tx += (tx - cx) * 0.18F;
			ty += (ty - cy) * 0.18F;
			b1x += (b1x - cx) * 0.18F;
			b1y += (b1y - cy) * 0.18F;
			b2x += (b2x - cx) * 0.18F;
			b2y += (b2y - cy) * 0.18F;
		}
		GlStateManager.disableTexture2D();
		enableAlphaBlend();
		setColorARGB(argb);
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(4, DefaultVertexFormats.POSITION); // GL_TRIANGLES: chevron = (tip,b1,mid) + (tip,mid,b2)
		wr.pos(tx, ty, 0.0D).endVertex();
		wr.pos(b1x, b1y, 0.0D).endVertex();
		wr.pos(mx, my, 0.0D).endVertex();
		wr.pos(tx, ty, 0.0D).endVertex();
		wr.pos(mx, my, 0.0D).endVertex();
		wr.pos(b2x, b2y, 0.0D).endVertex();
		t.draw();
		GlStateManager.enableTexture2D();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private void drawCompass(int cx, int cy, int half, int size, boolean rotating, boolean onTop) {
		FontRenderer fr = mc.fontRendererObj;
		float scale = cfg.compassScale > 0 ? MinimapMath.clampF(cfg.compassScale / 100.0F, 0.6F, 2.0F) : 1.0F;
		boolean onFrame = cfg.compassLocation == MinimapConfig.COMPASS_FRAME;
		float radius = onFrame ? half + 3.0F : half - 8.0F;
		String[] labels = new String[] { "N", "E", "S", "W" };
		int normalRGB = MinimapConfig.CHAT_COLOR_RGB[cfg.compassColor & 15];
		int northRGB = MinimapConfig.CHAT_COLOR_RGB[cfg.northCompassColor & 15];
		for (int d = 0; d < 4; ++d) {
			// World direction vectors: N=(0,-1), E=(1,0), S=(0,1), W=(-1,0) in (X,Z).
			float wx = d == 1 ? 1.0F : (d == 3 ? -1.0F : 0.0F);
			float wz = d == 0 ? -1.0F : (d == 2 ? 1.0F : 0.0F);
			float sx = -lastCos * wx - lastSin * wz;
			float sy = lastSin * wx - lastCos * wz;
			float px = cx + sx * radius;
			float py = cy + sy * radius;
			int rgb = d == 0 ? northRGB : normalRGB;
			setupHudGL();
			GlStateManager.pushMatrix();
			GlStateManager.translate(px, py, 0.0F);
			GlStateManager.scale(scale, scale, 1.0F);
			int tw = fr.getStringWidth(labels[d]);
			if (onFrame && cfg.frameStyle != MinimapConfig.FRAME_OFF) {
				// Small dark backing so letters read over bright terrain outside the frame.
				drawColoredRect(-tw * 0.5F - 1.5F, -1.0F, tw * 0.5F + 1.5F, 8.5F, 0x90000000);
				setupHudGL();
			}
			fr.drawStringWithShadow(labels[d], -tw * 0.5F, 0.0F, 0xFF000000 | rgb);
			GlStateManager.popMatrix();
		}
		setupHudGL();
	}

	private final String[] infoLineBuf = new String[16];

	/** Builds the enabled info lines and returns the count (used for layout height too). */
	public int buildInfoLines(WorldClient world, WorldIdentity ident, FairPlayState fairPlay, double camX, double camY,
			double camZ, float yaw, boolean cave, boolean manualCave, long realMs) {
		int n = 0;
		int bx = (int) Math.floor(camX);
		int by = (int) Math.floor(camY);
		int bz = (int) Math.floor(camZ);
		if (cfg.displayCoords) {
			infoLineBuf[n++] = "X: " + bx + " Y: " + by + " Z: " + bz;
		}
		if (cfg.showChunkCoords) {
			infoLineBuf[n++] = "Chunk: " + (bx >> 4) + " " + (bz >> 4) + " [" + (bx & 15) + ", " + (bz & 15) + "]";
		}
		if (cfg.showOverworldCoords && ident.dimensionId == WorldIdentity.DIM_NETHER) {
			infoLineBuf[n++] = I18n.format("minimap.gui.dimension.overworld") + ": " + (bx * 8) + " " + by + " " + (bz * 8);
		}
		if (cfg.displayBiome && world != null) {
			String biome = MinimapAPI.getBiomeDisplayName(world, bx, bz);
			infoLineBuf[n++] = biome;
		}
		if (cfg.displayLightLevel && world != null) {
			infoLineBuf[n++] = MinimapAPI.getInfoLightLine(world, bx, by, bz, cfg.lightLevelType);
		}
		if (cfg.showTime != 0 && world != null) {
			int mins = MinimapMath.worldTimeToMinutes(world.getWorldTime());
			infoLineBuf[n++] = MinimapMath.formatClock(mins, cfg.showTime == 2);
		}
		if (cfg.showRealTime != 0) {
			infoLineBuf[n++] = formatRealClock(realMs, cfg.showRealTime == 2);
		}
		if (cfg.showAngles) {
			float a = MinimapMath.wrapDegrees(yaw);
			infoLineBuf[n++] = HFormat1(a) + "\u00b0 " + cardinalForYaw(a);
		}
		if (cfg.showDimension) {
			infoLineBuf[n++] = I18n.format(WorldIdentity.dimensionTranslationKey(ident.dimensionId));
		}
		if (cfg.showCustomSubWorld && ident.selectedSubWorldId != null && !ident.selectedSubWorldId.isEmpty()) {
			infoLineBuf[n++] = I18n.format("gui.xaero_using_custom_subworld", ident.getEffectiveSubWorldDisplay());
		}
		if (cfg.showWeather && world != null && world.isRaining()) {
			infoLineBuf[n++] = I18n.format(world.isThundering() ? "gui.xaero_weather_thundering" : "gui.xaero_weather_raining");
		}
		if (cfg.showLightOverlayIndicator && cfg.lightOverlay) {
			infoLineBuf[n++] = I18n.format("gui.xaero_light_overlay_status");
		}
		if (cfg.showManualCaveIndicator && manualCave) {
			infoLineBuf[n++] = I18n.format("gui.xaero_manual_cave_mode");
		}
		return n;
	}

	private static String HFormat1(float f) {
		return net.lax1dude.eaglercraft.v1_8.HString.format("%.1f", Float.valueOf(f));
	}

	public static String cardinalForYaw(float yawDeg) {
		int idx = (int) Math.floor((MinimapMath.wrapDegrees(yawDeg) + 22.5F) / 45.0F) & 7;
		// yaw 180=N, 225=NE, 270/-90=E, 315=SE, 0=S, 45=SW, 90=W, 135=NW
		switch (idx) {
		case 0:
			return "S";
		case 1:
			return "SW";
		case 2:
			return "W";
		case 3:
			return "NW";
		case 4:
			return "N";
		case 5:
			return "NE";
		case 6:
			return "E";
		default:
			return "SE";
		}
	}

	private static long lastRealSec = Long.MIN_VALUE;
	private static boolean lastReal12;
	private static String lastRealStr = "";

	public static String formatRealClock(long epochMs, boolean twelveHour) {
		long sec = epochMs / 1000L;
		if (sec != lastRealSec || twelveHour != lastReal12) {
			Calendar cal = net.lax1dude.eaglercraft.v1_8.EagRuntime.getLocaleCalendar();
			cal.setTime(new java.util.Date(epochMs));
			int mins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
			lastRealStr = MinimapMath.formatClock(mins, twelveHour);
			lastRealSec = sec;
			lastReal12 = twelveHour;
		}
		return lastRealStr;
	}

	private void drawInfoLines(WorldClient world, WorldIdentity ident, double camX, double camY, double camZ, float yaw,
			int mapX, int infoY, int size, boolean cave) {
		int count = cachedInfoCount;
		if (count <= 0) {
			return;
		}
		FontRenderer fr = mc.fontRendererObj;
		float scale = MinimapMath.clampF(size / 128.0F, 0.8F, 1.35F);
		if (cfg.uiScale > 0) {
			scale *= MinimapMath.clampF(cfg.getEffectiveUiScale(1) * 0.75F, 0.8F, 1.5F);
		}
		int lineH = Math.round((fr.FONT_HEIGHT + 1) * scale);
		int textRGB = MinimapConfig.CHAT_COLOR_RGB[cfg.infoTextColor & 15];
		int bgA = cfg.infoBackground ? (cfg.infoBackgroundOpacity * 255) / 100 : 0;
		for (int i = 0; i < count; ++i) {
			String s = infoLineBuf[i];
			if (s == null || s.isEmpty()) {
				continue;
			}
			int tw = Math.round(fr.getStringWidth(s) * scale);
			float tx;
			if (cfg.infoTextAlign == MinimapConfig.ALIGN_LEFT) {
				tx = mapX;
			} else if (cfg.infoTextAlign == MinimapConfig.ALIGN_RIGHT) {
				tx = mapX + size - tw;
			} else {
				tx = mapX + (size - tw) * 0.5F;
			}
			float ty = infoY + i * lineH;
			if (bgA > 0) {
				drawColoredRect(tx - 1.0F, ty - 1.0F, tx + tw + 1.0F, ty + fr.FONT_HEIGHT * scale + 0.5F,
						(bgA << 24) | 0x000000);
			}
			setupHudGL();
			GlStateManager.pushMatrix();
			GlStateManager.translate(tx, ty, 0.0F);
			GlStateManager.scale(scale, scale, 1.0F);
			fr.drawStringWithShadow(s, 0.0F, 0.0F, 0xFF000000 | textRGB);
			GlStateManager.popMatrix();
		}
		setupHudGL();
	}

	private int cachedInfoCount = 0;

	public void setCachedInfoCount(int count) {
		this.cachedInfoCount = count;
	}

	public float getInfoLineHeightPx(int size) {
		float scale = MinimapMath.clampF(size / 128.0F, 0.8F, 1.35F);
		if (cfg.uiScale > 0) {
			scale *= MinimapMath.clampF(cfg.getEffectiveUiScale(1) * 0.75F, 0.8F, 1.5F);
		}
		return Math.round((mc.fontRendererObj.FONT_HEIGHT + 1) * scale);
	}
}
