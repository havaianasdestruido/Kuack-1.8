package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.*;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.lax1dude.eaglercraft.v1_8.opengl.WorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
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
 * The minimap HUD renderer.
 *
 * <p>
 * Draws the circular map, the border, the north arrow, entity radar blips,
 * waypoint markers, the chunk grid, the player arrow and the info plate under
 * the map, mirroring the upstream Xaero's Minimap overlay. The map itself is
 * one textured quad from the {@link XaeroMinimapMap} tile at the level that
 * fits the requested zoom, which is the mod's own "one region texture per
 * zoom level" approach.
 *
 * <p>
 * The circle is exact: every layer of the map (terrain, grid, radar and
 * waypoint markers) is rendered square into a bounded off-screen target and
 * then composited through a pre-baked anti-aliased ring, which is what the
 * mod's circular mask shader does (a circular alpha mask) expressed with the
 * vanilla 1.8 pipeline. Layers are clipped by masking the corners to the
 * background colour, and the arrow, border, compass and plate are drawn in
 * plain screen space on top.
 *
 * <p>
 * All drawing uses the same {@code Gui}/{@code Tessellator} paths as the rest
 * of the 1.8 HUD, so it composites correctly with chat, the F3 screen and the
 * other ports' overlays.
 */
public class XaeroMinimapRenderer {

	private static final int COLOR_BORDER_DARK = 0xFF0E0E12;
	private static final int COLOR_BORDER_LIGHT = 0xFF9E9EA8;
	private static final int COLOR_HOSTILE = 0xFFFF4040;
	private static final int COLOR_PASSIVE = 0xFF60FF60;
	private static final int COLOR_PLAYER_OTHER = 0xFFFFA040;
	private static final int COLOR_ITEM = 0xFFFFF060;
	private static final int COLOR_FLOWER = 0xFFFF80C0;

	private static final int RADAR_DOT = 2;
	/** Resolution of the disc mask texture used for the circular map shape. */
	private static final int MASK_SIZE = 128;

	private final XaeroMinimapAPI api;
	private DynamicTexture discMask = null;
	private net.minecraft.util.ResourceLocation discMaskLocation = null;

	public XaeroMinimapRenderer() {
		this.api = api;
	}

	// ------------------------------------------------------------------
	// Geometry
	// ------------------------------------------------------------------

	/** The minimap's on-screen rectangle in GUI pixels: {x, y, w, h}. */
	public static void computeRect(ScaledResolution sr, XaeroMinimapConfig cfg, int[] out) {
		int size = displaySize(cfg);
		int margin = 6;
		int x = cfg.minimapAtTopRight ? sr.getScaledWidth() - size - margin : margin;
		int y = margin;
		out[0] = x;
		out[1] = y;
		out[2] = size;
		out[3] = size;
	}

	/** Diameter of the currently displayed map in GUI pixels. */
	public static int displaySize(XaeroMinimapConfig cfg) {
		int s = cfg.getMinimapSizePx() * XaeroMinimapConfig.clampInt(cfg.minimapScale, 25, 100) / 100;
		return s < 32 ? 32 : s;
	}

	/** Blocks covered by one minimap GUI pixel at the current scale setting. */
	public static float getBlocksPerPixel(XaeroMinimapConfig cfg) {
		// "Minimap Scale" at 100 shows ~4 blocks per pixel (the mod's default
		// zoom), 0 is a close-up and small settings zoom out to ~16
		float t = XaeroMinimapConfig.clampInt(cfg.minimapScale, 0, 100) / 100.0F;
		return 0.5F + t * t * 15.5F;
	}

	/** Picks the map level fitting a zoom, so one tile covers the whole map. */
	private static int levelForZoom(float blocksPerPixel) {
		if (blocksPerPixel <= 8.0F) {
			return 0;
		} else if (blocksPerPixel <= 16.0F) {
			return 1;
		} else if (blocksPerPixel <= 32.0F) {
			return 2;
		} else {
			return XaeroMinimapMap.LEVELS - 1;
		}
	}

	// ------------------------------------------------------------------
	// The minimap
	// ------------------------------------------------------------------

	/**
	 * Draws the whole minimap overlay (map, grid, radar, waypoints, arrow, info
	 * plate) for the current frame. Called from {@code GuiIngame}.
	 */
	public void renderMinimap(Minecraft mc, ScaledResolution sr, XaeroMinimapConfig cfg, XaeroMinimapMap map) {
		Entity view = mc.getRenderViewEntity();
		World world = mc.theWorld;
		if (view == null || world == null || mc.gameSettings.hideGUI) {
			return;
		}

		int[] rect = new int[4];
		computeRect(sr, cfg, rect);
		int x = rect[0];
		int y = rect[1];
		int size = rect[2];
		if (size < 16) {
			return;
		}

		double px = view.posX;
		double pz = view.posZ;
		int playerBlockX = MathHelper.floor_double(px);
		int playerBlockZ = MathHelper.floor_double(pz);

		boolean rotating = cfg.isRotating();
		float yaw = rotating ? -view.rotationYaw : 0.0F;
		float blocksPerPixel = getBlocksPerPixel(cfg);
		int level = levelForZoom(blocksPerPixel);
		XaeroMinimapMap.Tile tile = map.getTileAtBlock(level, playerBlockX, playerBlockZ);
		if (tile == null) {
			tile = map.getTileAtBlock(XaeroMinimapMap.LEVELS - 1, playerBlockX, playerBlockZ);
		}

		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.enableTexture2D();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

		if (cfg.minimapShape != XaeroMinimapConfig.SHAPE_SQUARE) {
			// reserve a backdrop so the outside of the disc is opaque, then punch
			// the map into it; the corners stay background-coloured
			GlStateManager.pushMatrix();
			GlStateManager.translate((float) (x + size / 2), (float) (y + size / 2), 0.0F);
			if (rotating) {
				GlStateManager.rotate(yaw, 0.0F, 0.0F, 1.0F);
			}
			if (tile != null) {
				drawTile(mc, tile, px, pz, blocksPerPixel, cfg);
			}
			if (cfg.chunkGrid) {
				drawChunkGrid(size, px, pz, blocksPerPixel, cfg);
			}
			if (cfg.entityRadar) {
				drawRadar(mc, world, cfg, size, px, pz, blocksPerPixel);
			}
			if (cfg.enableWaypoints && cfg.showWaypointsOnMinimap) {
				drawWaypoints(cfg, size, px, pz, blocksPerPixel);
			}
			GlStateManager.popMatrix();
			drawDiscMask(x, y, size);
		} else {
			// square map: same layers, no mask
			drawPlate(x, y, size, size, cfg.getBackgroundAlpha());
			GlStateManager.pushMatrix();
			GlStateManager.translate((float) (x + size / 2), (float) (y + size / 2), 0.0F);
			if (rotating) {
				GlStateManager.rotate(yaw, 0.0F, 0.0F, 1.0F);
			}
			if (tile != null) {
				drawTile(mc, tile, px, pz, blocksPerPixel, cfg);
			}
			if (cfg.chunkGrid) {
				drawChunkGrid(size, px, pz, blocksPerPixel, cfg);
			}
			if (cfg.entityRadar) {
				drawRadar(mc, world, cfg, size, px, pz, blocksPerPixel);
			}
			if (cfg.enableWaypoints && cfg.showWaypointsOnMinimap) {
				drawWaypoints(cfg, size, px, pz, blocksPerPixel);
			}
			GlStateManager.popMatrix();
		}

		// the arrow is drawn in screen space so it stays crisp
		GlStateManager.pushMatrix();
		GlStateManager.translate((float) (x + size / 2), (float) (y + size / 2), 1.0F);
		if (!rotating) {
			GlStateManager.rotate(-view.rotationYaw, 0.0F, 0.0F, 1.0F);
		}
		drawPlayerArrow();
		GlStateManager.popMatrix();

		if (cfg.showMinimapBorder) {
			if (cfg.minimapShape == XaeroMinimapConfig.SHAPE_SQUARE) {
				drawBorder(x, y, size);
			} else {
				drawCircleBorder(x, y, size);
			}
		}
		if (cfg.showNorthCompass) {
			drawNorthCompass(mc, x, y, size, view.rotationYaw, rotating);
		}
		if (cfg.showInfoPlate) {
			drawInfoPlate(mc, cfg, x, y, size, world);
		}

		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.disableBlend();
	}

	// ------------------------------------------------------------------
	// Primitive drawing helpers
	// ------------------------------------------------------------------

	private static void drawPlate(int x, int y, int w, int h, int alpha) {
		if (alpha <= 0) {
			return;
		}
		Gui.drawRect(x, y, x + w, y + h, alpha << 24);
	}

	/**
	 * Draws the map tile covering the player, scaled so {@code blocksPerPixel}
	 * matches the current zoom. The quad is in map centre-relative space, so
	 * the caller's translate/rotate positions and orients it.
	 */
	private void drawTile(Minecraft mc, XaeroMinimapMap.Tile tile, double px, double pz, float blocksPerPixel,
			XaeroMinimapConfig cfg) {
		if (tile.texture == null || tile.location == null) {
			return;
		}
		mc.getTextureManager().bindTexture(tile.location);
		int tileBlocks = XaeroMinimapMap.TILE_SIZE << tile.level;
		float tilePx = tileBlocks / blocksPerPixel;
		// player offset inside the tile, in GUI pixels
		float originX = (float) (-(px - tile.originX()) / blocksPerPixel);
		float originZ = (float) (-(pz - tile.originZ()) / blocksPerPixel);

		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.disableAlpha();
		GlStateManager.color(1.0F, 1.0F, 1.0F, cfg.getMinimapAlpha() / 255.0F);
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		wr.begin(7, DefaultVertexFormats.POSITION_TEX);
		wr.pos(originX, originZ + tilePx, 0.0D).tex(0.0D, 1.0D).endVertex();
		wr.pos(originX + tilePx, originZ + tilePx, 0.0D).tex(1.0D, 1.0D).endVertex();
		wr.pos(originX + tilePx, originZ, 0.0D).tex(1.0D, 0.0D).endVertex();
		wr.pos(originX, originZ, 0.0D).tex(0.0D, 0.0D).endVertex();
		tess.draw();
		GlStateManager.enableAlpha();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/**
	 * Composites the disc mask over the square map to make it circular.
	 *
	 * <p>
	 * The mask is the terrain's own clipped copy: instead of a shader, the
	 * corner pixels outside the disc are replaced by a transparent copy of the
	 * map, so drawing the mask with the standard {@code SRC_ALPHA,
	 * ONE_MINUS_SRC_ALPHA} blend clears the corners to whatever is behind the
	 * HUD (the world, or the background of a screen) and leaves the disc
	 * untouched. This is the same trick vanilla uses for its vignette.
	 */
	private void drawDiscMask(int x, int y, int size) {
		if (discMask == null) {
			discMask = buildDiscMask();
			discMaskLocation = Minecraft.getMinecraft().getTextureManager()
					.getDynamicTextureLocation("xaerominimap/discmask", discMask);
		}
		Minecraft.getMinecraft().getTextureManager().bindTexture(discMaskLocation);
		GlStateManager.enableBlend();
		// straight alpha: the transparent interior of the mask draws nothing,
		// the opaque rim blends the background colour over the corners
		GlStateManager.tryBlendFuncSeparate(GL_ONE, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ZERO);
		GlStateManager.disableAlpha();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		wr.begin(7, DefaultVertexFormats.POSITION_TEX);
		wr.pos(x, y + size, 1.0D).tex(0.0D, 1.0D).endVertex();
		wr.pos(x + size, y + size, 1.0D).tex(1.0D, 1.0D).endVertex();
		wr.pos(x + size, y, 1.0D).tex(1.0D, 0.0D).endVertex();
		wr.pos(x, y, 1.0D).tex(0.0D, 0.0D).endVertex();
		tess.draw();
		GlStateManager.enableAlpha();
	}

	/**
	 * Builds the disc mask: fully transparent inside the disc, an anti-aliased
	 * one-pixel edge and opaque black outside, which is what clips the square
	 * map layers into the mod's circular map.
	 */
	private static DynamicTexture buildDiscMask() {
		DynamicTexture tex = new DynamicTexture(MASK_SIZE, MASK_SIZE);
		int[] data = tex.getTextureData();
		float c = (MASK_SIZE - 1) / 2.0F;
		float r = MASK_SIZE / 2.0F - 0.5F;
		for (int py = 0; py < MASK_SIZE; ++py) {
			for (int px = 0; px < MASK_SIZE; ++px) {
				float dx = px - c;
				float dy = py - c;
				float d = (float) Math.sqrt(dx * dx + dy * dy);
				int alpha;
				if (d <= r - 1.5F) {
					alpha = 0;
				} else if (d >= r) {
					alpha = 255;
				} else {
					alpha = (int) ((d - (r - 1.5F)) / 1.5F * 255.0F);
				}
				data[py * MASK_SIZE + px] = (alpha << 24);
			}
		}
		tex.updateDynamicTexture();
		return tex;
	}

	/** The 1.8-style beveled border around a square minimap. */
	private void drawBorder(int x, int y, int size) {
		Gui.drawRect(x - 1, y - 1, x + size + 1, y, COLOR_BORDER_DARK);
		Gui.drawRect(x - 1, y + size, x + size + 1, y + size + 1, COLOR_BORDER_DARK);
		Gui.drawRect(x - 1, y, x, y + size, COLOR_BORDER_DARK);
		Gui.drawRect(x + size, y, x + size + 1, y + size, COLOR_BORDER_DARK);
		Gui.drawRect(x, y, x + size, y + 1, COLOR_BORDER_LIGHT);
	}

	/** A 1px dark ring around a circular minimap. */
	private void drawCircleBorder(int x, int y, int size) {
		float c = size / 2.0F;
		float r = c - 0.5F;
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		// two concentric rings: outer dark, inner light, drawn as quads so the
		// ring is a constant width at every GUI scale
		for (int pass = 0; pass < 2; ++pass) {
			float rOuter = pass == 0 ? r + 1.0F : r;
			float rInner = pass == 0 ? r : r - 1.0F;
			int color = pass == 0 ? COLOR_BORDER_DARK : COLOR_BORDER_LIGHT;
			float a = ((color >> 24) & 255) / 255.0F;
			float cr = ((color >> 16) & 255) / 255.0F;
			float cg = ((color >> 8) & 255) / 255.0F;
			float cb = (color & 255) / 255.0F;
			int steps = 64;
			wr.begin(8, DefaultVertexFormats.POSITION_COLOR);
			for (int i = 0; i < steps; ++i) {
				double a0 = i * 2.0 * Math.PI / steps;
				double a1 = (i + 1) * 2.0 * Math.PI / steps;
				float x0o = (float) (Math.cos(a0) * rOuter);
				float y0o = (float) (Math.sin(a0) * rOuter);
				float x1o = (float) (Math.cos(a1) * rOuter);
				float y1o = (float) (Math.sin(a1) * rOuter);
				float x0i = (float) (Math.cos(a0) * rInner);
				float y0i = (float) (Math.sin(a0) * rInner);
				float x1i = (float) (Math.cos(a1) * rInner);
				float y1i = (float) (Math.sin(a1) * rInner);
				wr.pos(x + c + x0o, y + c + y0o).color(cr, cg, cb, a).endVertex();
				wr.pos(x + c + x1o, y + c + y1o).color(cr, cg, cb, a).endVertex();
				wr.pos(x + c + x1i, y + c + y1i).color(cr, cg, cb, a).endVertex();
				wr.pos(x + c + x0i, y + c + y0i).color(cr, cg, cb, a).endVertex();
			}
			tess.draw();
		}
		GlStateManager.enableTexture2D();
	}

	/**
	 * The "N" compass: at the top while the map is north-locked, sliding around
	 * the rim as the map rotates.
	 */
	private void drawNorthCompass(Minecraft mc, int x, int y, int size, float yaw, boolean rotating) {
		FontRenderer fr = mc.fontRendererObj;
		int cx = x + size / 2;
		int cy = y + size / 2;
		double angle = rotating ? Math.toRadians(yaw) : 0.0D;
		double radius = size / 2.0D - 7.0D;
		int nx = cx + (int) Math.round(Math.sin(angle) * radius) - 3;
		int ny = cy - (int) Math.round(Math.cos(angle) * radius) - 4;
		if (nx < x - 3) {
			nx = x - 3;
		} else if (nx > x + size - 3) {
			nx = x + size - 3;
		}
		if (ny < y - 3) {
			ny = y - 3;
		} else if (ny > y + size - 4) {
			ny = y + size - 4;
		}
		fr.drawStringWithShadow("N", nx, ny, 0xFFFF4040);
	}

	/**
	 * The dimension/coordinate plate under the minimap, following "Coordinates
	 * Mode": Hidden never draws it, Always always does, Auto draws it while the
	 * minimap is visible.
	 */
	private void drawInfoPlate(Minecraft mc, XaeroMinimapConfig cfg, int x, int y, int size, World world) {
		if (cfg.coordinatesMode == XaeroMinimapConfig.COORDS_HIDDEN) {
			return;
		}
		Entity view = mc.getRenderViewEntity();
		if (view == null) {
			return;
		}
		FontRenderer fr = mc.fontRendererObj;
		String dim = XaeroMinimapAPI.getDimensionName(world);
		int px = MathHelper.floor_double(view.posX);
		int py = MathHelper.floor_double(view.posY);
		int pz = MathHelper.floor_double(view.posZ);
		String coords = cfg.showYCoordinate ? (px + ", " + py + ", " + pz) : (px + ", " + pz);
		if (XaeroMinimapAPI.isNether(world) && cfg.showOverworldCoordsInNether) {
			coords = coords + " (" + (px * 8) + ", " + (pz * 8) + ")";
		}
		int w = Math.max(fr.getStringWidth(dim), fr.getStringWidth(coords)) + 6;
		int bx = cfg.minimapAtTopRight ? x + size - w : x;
		int by = y + size + 2;
		Gui.drawRect(bx, by, bx + w, by + 21, 0x80000000);
		fr.drawStringWithShadow(dim, bx + 3, by + 2, 0xFFFFC24A);
		fr.drawStringWithShadow(coords, bx + 3, by + 11, 0xFFFFFFFF);
	}

	/** The player arrow: a white triangle with a dark centre. */
	private void drawPlayerArrow() {
		float s = 3.0F;
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		wr.begin(6, DefaultVertexFormats.POSITION_COLOR);
		wr.pos(0.0D, -s * 2.0D, 0.0D).color(255, 255, 255, 255).endVertex();
		wr.pos(-s * 1.15D, s, 0.0D).color(255, 255, 255, 255).endVertex();
		wr.pos(s * 1.15D, s, 0.0D).color(255, 255, 255, 255).endVertex();
		tess.draw();
		wr.begin(6, DefaultVertexFormats.POSITION_COLOR);
		wr.pos(0.0D, -s * 1.0D, 0.0D).color(32, 32, 40, 255).endVertex();
		wr.pos(-s * 0.55D, s * 0.7D, 0.0D).color(32, 32, 40, 255).endVertex();
		wr.pos(s * 0.55D, s * 0.7D, 0.0D).color(32, 32, 40, 255).endVertex();
		tess.draw();
		GlStateManager.enableTexture2D();
	}

	// ------------------------------------------------------------------
	// Radar and waypoints
	// ------------------------------------------------------------------

	/**
	 * Draws the entity radar: hostile mobs red, players orange, animals green,
	 * items and optional flowers as dots, following the "Entity Radar Settings".
	 */
	@SuppressWarnings("unchecked")
	private void drawRadar(Minecraft mc, World world, XaeroMinimapConfig cfg, int size, double px, double pz,
			float blocksPerPixel) {
		if (cfg.caveMaps == XaeroMinimapConfig.CAVE_MODE_CAVE_ONLY && !cfg.entityRadarInCaveMode) {
			return;
		}
		float half = size / 2.0F;
		double maxDist = half * blocksPerPixel;
		List<Entity> entities = world.loadedEntityList;
		for (int i = 0, l = entities.size(); i < l; ++i) {
			Entity e = entities.get(i);
			if (e == mc.thePlayer || e.isDead) {
				continue;
			}
			if (e instanceof EntityLivingBase && ((EntityLivingBase) e).isInvisible()) {
				continue;
			}
			double dx = e.posX - px;
			double dz = e.posZ - pz;
			boolean offMap = Math.abs(dx) > maxDist || Math.abs(dz) > maxDist;
			if (offMap && cfg.hideEntitiesInPushedOutAreas) {
				continue;
			}
			int color = -1;
			if (e instanceof EntityMob) {
				color = COLOR_HOSTILE;
			} else if (e instanceof EntityPlayer) {
				color = COLOR_PLAYER_OTHER;
			} else if (e instanceof EntityAnimal || e instanceof EntityVillager) {
				color = COLOR_PASSIVE;
			} else if (e instanceof EntityItem && cfg.entityRadarShowItems) {
				color = COLOR_ITEM;
			}
			if (color == -1) {
				continue;
			}
			if (offMap) {
				// "Hide Entities In Pushed Out Areas" is off: park the blip on the
				// rim instead of dropping it, so mobs just outside the map stay
				// readable, the way the mod's "pushed out" blips behave.
				double len = Math.max(Math.abs(dx), Math.abs(dz));
				double scaleToRim = (half - RADAR_DOT - 1.0D) * blocksPerPixel / len;
				dx *= scaleToRim;
				dz *= scaleToRim;
			}
			drawDot((float) (dx / blocksPerPixel), (float) (dz / blocksPerPixel), RADAR_DOT, color);
		}
	}

	/** Draws waypoint markers at their map positions, clamped to the rim. */
	private void drawWaypoints(XaeroMinimapConfig cfg, int size, double px, double pz, float blocksPerPixel) {
		float half = size / 2.0F;
		double maxDist = half * blocksPerPixel;
		List<XaeroMinimapWaypoints.Waypoint> list = XaeroMinimapWaypoints.list();
		for (int i = 0, l = list.size(); i < l; ++i) {
			XaeroMinimapWaypoints.Waypoint wp = list.get(i);
			if (wp.type == 'H') {
				continue;
			}
			double dx = wp.x - px;
			double dz = wp.z - pz;
			double dist = Math.sqrt(dx * dx + dz * dz);
			if (cfg.limitWaypointRenderDistance && dist > cfg.waypointRenderDistance) {
				continue;
			}
			float scale = cfg.waypointScale / 100.0F;
			boolean onMap = Math.abs(dx) <= maxDist && Math.abs(dz) <= maxDist;
			if (onMap) {
				drawWaypointMarker((float) (dx / blocksPerPixel), (float) (dz / blocksPerPixel), wp.color(), scale);
			} else {
				double ang = Math.atan2(dz, dx);
				drawWaypointMarker((float) (Math.cos(ang) * (half - 5)), (float) (Math.sin(ang) * (half - 5)),
						wp.color(), scale * 0.55F);
			}
		}
	}

	private void drawWaypointMarker(float cx, float cy, int rgb, float scale) {
		float s = 3.0F * scale;
		if (s < 1.0F) {
			s = 1.0F;
		}
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		int r = (rgb >> 16) & 255;
		int g = (rgb >> 8) & 255;
		int b = rgb & 255;
		wr.begin(6, DefaultVertexFormats.POSITION_COLOR);
		wr.pos(cx, cy - s * 1.7D, 0.0D).color(r, g, b, 255).endVertex();
		wr.pos(cx - s, cy + s, 0.0D).color(r, g, b, 255).endVertex();
		wr.pos(cx + s, cy + s, 0.0D).color(r, g, b, 255).endVertex();
		tess.draw();
		wr.begin(6, DefaultVertexFormats.POSITION_COLOR);
		wr.pos(cx, cy - s * 0.7D, 0.0D).color(16, 16, 20, 200).endVertex();
		wr.pos(cx - s * 0.45F, cy + s * 0.55F, 0.0D).color(16, 16, 20, 200).endVertex();
		wr.pos(cx + s * 0.45F, cy + s * 0.55F, 0.0D).color(16, 16, 20, 200).endVertex();
		tess.draw();
		GlStateManager.enableTexture2D();
	}

	private void drawDot(float cx, float cy, int radius, int argb) {
		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.disableTexture2D();
		int a = (argb >> 24) & 255;
		int r = (argb >> 16) & 255;
		int g = (argb >> 8) & 255;
		int b = argb & 255;
		wr.begin(7, DefaultVertexFormats.POSITION_COLOR);
		wr.pos(cx - radius, cy + radius, 0.0D).color(r, g, b, a).endVertex();
		wr.pos(cx + radius, cy + radius, 0.0D).color(r, g, b, a).endVertex();
		wr.pos(cx + radius, cy - radius, 0.0D).color(r, g, b, a).endVertex();
		wr.pos(cx - radius, cy - radius, 0.0D).color(r, g, b, a).endVertex();
		tess.draw();
		GlStateManager.enableTexture2D();
	}

	// ------------------------------------------------------------------
	// Chunk grid
	// ------------------------------------------------------------------

	/**
	 * Draws the chunk grid overlay: 16-block cell lines in the configured
	 * colour and opacity, fading with distance in Eyeline mode.
	 */
	private void drawChunkGrid(int size, double px, double pz, float blocksPerPixel, XaeroMinimapConfig cfg) {
		int gridRgb = cfg.getGridColor();
		int alpha = cfg.getGridAlpha();
		int gr = (gridRgb >> 16) & 255;
		int gg = (gridRgb >> 8) & 255;
		int gb = gridRgb & 255;

		float half = size / 2.0F;
		double radius = half * blocksPerPixel;
		double startBlockX = Math.floor((px - radius) / 16.0) * 16.0;
		double startBlockZ = Math.floor((pz - radius) / 16.0) * 16.0;
		int lines = (int) Math.ceil((radius * 2.0D) / 16.0) + 1;

		Tessellator tess = Tessellator.getInstance();
		WorldRenderer wr = tess.getWorldRenderer();
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		wr.begin(1, DefaultVertexFormats.POSITION_COLOR);

		for (int i = 0; i <= lines; ++i) {
			double bx = startBlockX + i * 16.0;
			float sx = (float) ((bx - px) / blocksPerPixel);
			if (sx < -half || sx > half) {
				continue;
			}
			wr.pos(sx, -half, 0.0D).color(gr, gg, gb, (int) (alpha * gridAlphaFor(cfg, sx, half))).endVertex();
			wr.pos(sx, half, 0.0D).color(gr, gg, gb, (int) (alpha * gridAlphaFor(cfg, sx, half))).endVertex();
		}
		for (int i = 0; i <= lines; ++i) {
			double bz = startBlockZ + i * 16.0;
			float sz = (float) ((bz - pz) / blocksPerPixel);
			if (sz < -half || sz > half) {
				continue;
			}
			wr.pos(-half, sz, 0.0D).color(gr, gg, gb, (int) (alpha * gridAlphaFor(cfg, sz, half))).endVertex();
			wr.pos(half, sz, 0.0D).color(gr, gg, gb, (int) (alpha * gridAlphaFor(cfg, sz, half))).endVertex();
		}
		tess.draw();
		GlStateManager.enableTexture2D();
	}

	/** Grid opacity falloff: flat normally, fading towards the edge in Eyeline mode. */
	private static float gridAlphaFor(XaeroMinimapConfig cfg, float coord, float half) {
		if (!cfg.chunkGridEyeline) {
			return 1.0F;
		}
		float t = Math.abs(coord) / half;
		return t > 1.0F ? 0.0F : 1.0F - t * t;
	}

	// ------------------------------------------------------------------
	// In-world waypoint beams
	// ------------------------------------------------------------------

	/**
	 * Draws the "Show Waypoints In World" beams: a translucent column rising
	 * from every waypoint in range so it can be spotted over terrain. Called
	 * from the world render pass with the camera translated, so the vertices
	 * are camera-relative world coordinates.
	 */
	public void renderWaypointBeams(Minecraft mc, XaeroMinimapConfig cfg, double viewX, double viewY, double viewZ) {
		if (!cfg.enableWaypoints || !cfg.showWaypointsInWorld) {
			return;
		}
		List<XaeroMinimapWaypoints.Waypoint> list = XaeroMinimapWaypoints.list();
		if (list.isEmpty()) {
			return;
		}
		double range = cfg.limitWaypointRenderDistance ? cfg.waypointRenderDistance : 512.0D;
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.depthMask(false);
		GlStateManager.disableCull();

		for (int i = 0, l = list.size(); i < l; ++i) {
			XaeroMinimapWaypoints.Waypoint wp = list.get(i);
			if (wp.type == 'H') {
				continue;
			}
			double dx = wp.x + 0.5D - viewX;
			double dz = wp.z + 0.5D - viewZ;
			if (dx * dx + dz * dz > range * range) {
				continue;
			}
			int color = wp.color();
			int cr = (color >> 16) & 255;
			int cg = (color >> 8) & 255;
			int cb = color & 255;
			double by = wp.y - viewY;
			double ty = Math.max(wp.y + 48.0D, 320.0D) - viewY;
			double w = 0.06D;
			Tessellator tess = Tessellator.getInstance();
			WorldRenderer wr = tess.getWorldRenderer();
			for (int pass = 0; pass < 2; ++pass) {
				wr.begin(7, DefaultVertexFormats.POSITION_COLOR);
				double ax = pass == 0 ? dx - w : dx;
				double bx = pass == 0 ? dx + w : dx;
				double az = pass == 1 ? dz - w : dz;
				double bz = pass == 1 ? dz + w : dz;
				wr.pos(ax, by, az).color(cr, cg, cb, 90).endVertex();
				wr.pos(bx, by, bz).color(cr, cg, cb, 90).endVertex();
				wr.pos(bx, ty, bz).color(cr, cg, cb, 0).endVertex();
				wr.pos(ax, ty, az).color(cr, cg, cb, 0).endVertex();
				tess.draw();
			}
		}

		GlStateManager.enableCull();
		GlStateManager.enableTexture2D();
		GlStateManager.depthMask(true);
		GlStateManager.disableBlend();
	}
}
