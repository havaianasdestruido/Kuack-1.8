package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.GL_ONE;
import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.GL_ONE_MINUS_SRC_ALPHA;
import static net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums.GL_SRC_ALPHA;

import java.util.Comparator;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.HString;
import net.lax1dude.eaglercraft.v1_8.opengl.EaglercraftGPU;
import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.lax1dude.eaglercraft.v1_8.opengl.WorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;

/**
 * In-world waypoint renderer (beacon beams, floating icons and billboard
 * name/distance plates), called right before first-person hand rendering in
 * {@code EntityRenderer.renderWorldPass} or after deferred resolve in
 * {@code EntityRenderer.eaglercraftShaders} when deferred shaders are active.
 */
public final class WaypointWorldRenderer {

	private final Minecraft mc;
	private final MinimapConfig cfg;
	private final float[] claimedX = new float[64];
	private final float[] claimedY = new float[64];
	private int claimedCount;

	/** Waypoint currently looked at within the configured visibility cone (or null). */
	public WaypointStore.WaypointEntry lookTarget;

	public WaypointWorldRenderer(Minecraft mc, MinimapConfig cfg) {
		this.mc = mc;
		this.cfg = cfg;
	}

	/**
	 * Updates the looked-at waypoint using horizontal/vertical visibility angles.
	 * Called during the client tick (cheap, no GL).
	 */
	public void updateLookTarget(List<WaypointStore.WaypointEntry> waypoints, double px, double py, double pz,
			float yawDeg, float pitchDeg) {
		lookTarget = null;
		if (!cfg.ingameWaypoints || waypoints == null || waypoints.isEmpty()) {
			return;
		}
		double bestScore = Double.MAX_VALUE;
		double yawRad = yawDeg * Math.PI / 180.0D;
		double pitchRad = pitchDeg * Math.PI / 180.0D;
		double fx = -Math.sin(yawRad) * Math.cos(pitchRad);
		double fy = -Math.sin(pitchRad);
		double fz = Math.cos(yawRad) * Math.cos(pitchRad);
		double maxH = cfg.distanceAngleH > 0 ? cfg.distanceAngleH : 180.0D;
		double maxV = cfg.distanceAngleV > 0 ? cfg.distanceAngleV : 180.0D;

		for (int i = 0; i < waypoints.size(); ++i) {
			WaypointStore.WaypointEntry e = waypoints.get(i);
			if (!e.wp.isActive() && !e.wp.destination) {
				continue;
			}
			if (cfg.waypointsMaxDistance > 0 && e.distSq > (double) cfg.waypointsMaxDistance * cfg.waypointsMaxDistance) {
				continue;
			}
			double dx = e.effX - px;
			double dy = (e.effY + 1.0D) - (py + 1.6D);
			double dz = e.effZ - pz;
			double horiz = Math.sqrt(dx * dx + dz * dz);
			double hAng = Math.abs(MinimapMath.wrapAngle180(
					(float) (Math.atan2(-dx, dz) * 180.0D / Math.PI) - yawDeg));
			double vAng = Math.abs(Math.atan2(dy, Math.max(1.0E-4D, horiz)) * 180.0D / Math.PI
					- (-pitchDeg));
			double dot = dx * fx + dy * fy + dz * fz;
			if (dot <= 0.0D && horiz > 3.0D) {
				continue;
			}
			if (hAng <= maxH && vAng <= maxV + 15.0D) {
				double score = hAng * 2.0D + vAng + Math.sqrt(e.distSq) * 0.01D;
				if (score < bestScore) {
					bestScore = score;
					lookTarget = e;
				}
			}
		}
	}

	public static String formatDistance(double dist, MinimapConfig cfg) {
		int prec = MinimapMath.clamp(cfg.waypointDistancePrecision, 0, 2);
		if (cfg.autoConvertKm > 0 && dist >= cfg.autoConvertKm) {
			double km = dist / 1000.0D;
			return fmtDec(km, prec) + " km";
		}
		if (dist < 10.0D && prec > 0) {
			return fmtDec(dist, prec) + "m";
		}
		return String.valueOf((int) Math.round(dist)) + "m";
	}

	private static String fmtDec(double v, int prec) {
		if (prec <= 0) {
			return String.valueOf((int) Math.round(v));
		}
		return HString.format(prec == 1 ? "%.1f" : "%.2f", Double.valueOf(v));
	}

	public void render(List<WaypointStore.WaypointEntry> waypoints, Entity viewEntity, float partialTicks) {
		if (!cfg.ingameWaypoints || waypoints == null || waypoints.isEmpty() || viewEntity == null) {
			return;
		}
		double camX = TileEntityRendererDispatcher.staticPlayerX;
		double camY = TileEntityRendererDispatcher.staticPlayerY;
		double camZ = TileEntityRendererDispatcher.staticPlayerZ;
		double px = viewEntity.lastTickPosX + (viewEntity.posX - viewEntity.lastTickPosX) * partialTicks;
		double pz = viewEntity.lastTickPosZ + (viewEntity.posZ - viewEntity.lastTickPosZ) * partialTicks;
		float yaw = viewEntity.rotationYaw;
		float pitch = viewEntity.rotationPitch;
		boolean sneaking = viewEntity.isSneaking();

		// Camera basis in world space for approximate screen-space de-cluttering.
		double yawRad = yaw * Math.PI / 180.0D;
		double pitchRad = pitch * Math.PI / 180.0D;
		double fx = -Math.sin(yawRad) * Math.cos(pitchRad);
		double fy = -Math.sin(pitchRad);
		double fz = Math.cos(yawRad) * Math.cos(pitchRad);
		double rx = -Math.cos(yawRad);
		double rz = -Math.sin(yawRad);
		double ux = -Math.sin(yawRad) * Math.sin(pitchRad);
		double uy = Math.cos(pitchRad);
		double uz = Math.cos(yawRad) * Math.sin(pitchRad);

		// Sort nearest-first on a shallow copy of references (bounded by waypoint cap).
		WaypointStore.WaypointEntry[] ordered = waypoints.toArray(new WaypointStore.WaypointEntry[waypoints.size()]);
		java.util.Arrays.sort(ordered, new Comparator<WaypointStore.WaypointEntry>() {
			@Override
			public int compare(WaypointStore.WaypointEntry a, WaypointStore.WaypointEntry b) {
				return a.distSq < b.distSq ? -1 : (a.distSq > b.distSq ? 1 : 0);
			}
		});

		mc.mcProfiler.startSection("xaeroWaypoints");
		claimedCount = 0;
		float baseOpacity = MinimapMath.clampF(cfg.waypointOpacityIngame / 100.0F, 0.1F, 1.0F);
		boolean extPipeline = GlStateManager.isExtensionPipeline();
		if (extPipeline) {
			GlStateManager.disableExtensionPipeline();
		}

		RenderManager rm = mc.getRenderManager();
		float viewY = rm.playerViewY;
		float viewX = rm.playerViewX;

		for (int i = 0; i < ordered.length; ++i) {
			WaypointStore.WaypointEntry e = ordered[i];
			Waypoint w = e.wp;
			if (!w.isActive() && !w.destination) {
				continue;
			}
			double dist = Math.sqrt(e.distSq);
			if (dist < cfg.waypointsMinDistance) {
				continue;
			}
			if (cfg.waypointsMaxDistance > 0) {
				double maxD = cfg.waypointsMaxDistance;
				if (cfg.dimensionScaledMaxDistance && e.crossDim) {
					maxD *= 8.0D;
				}
				if (dist > maxD) {
					continue;
				}
			}

			double wx = e.effX - px;
			double wy = (e.effY + 1.0D) - (viewEntity.lastTickPosY
					+ (viewEntity.posY - viewEntity.lastTickPosY) * partialTicks + 1.62D);
			double wz = e.effZ - pz;
			double zCam = wx * fx + wy * fy + wz * fz;
			if (zCam <= 0.25D) {
				continue;
			}
			float sxNorm = (float) ((wx * rx + wz * rz) / zCam);
			float syNorm = (float) ((wx * ux + wy * uy + wz * uz) / zCam);
			if (Math.abs(sxNorm) > 2.5F || Math.abs(syNorm) > 2.5F) {
				continue;
			}
			boolean crowded = false;
			for (int c = 0; c < claimedCount; ++c) {
				if (Math.abs(claimedX[c] - sxNorm) < 0.14F && Math.abs(claimedY[c] - syNorm) < 0.08F) {
					crowded = true;
					break;
				}
			}
			if (!crowded && claimedCount < claimedX.length) {
				claimedX[claimedCount] = sxNorm;
				claimedY[claimedCount] = syNorm;
				++claimedCount;
			}
			boolean showPlate = !crowded || cfg.multipleWaypointInfo == MinimapConfig.MULTI_ALWAYS
					|| (cfg.multipleWaypointInfo == MinimapConfig.MULTI_SNEAK && sneaking) || w.destination
					|| e == lookTarget;

			float opacity = baseOpacity * (e.crossDim ? 0.65F : 1.0F);
			int rgb = w.getRGB();
			double relX = e.effX - camX;
			double relY = e.effY - camY;
			double relZ = e.effZ - camZ;

			// Beacon beam from waypoint Y upward (depth-tested against terrain).
			drawBeam(relX, relY, relZ, viewY, rgb, opacity * 0.28F);

			if (showPlate) {
				boolean looked = e == lookTarget || w.destination;
				boolean showDist = cfg.alwaysShowDistance || cfg.showDistance == MinimapConfig.DIST_ALL
						|| (cfg.showDistance == MinimapConfig.DIST_LOOKING && looked);
				String name = (e.crossDim ? "~" : "") + w.name;
				String distStr = showDist ? formatDistance(dist, cfg) : null;
				drawWaypointPlate(relX, relY + 1.4D, relZ, viewY, viewX, dist, rgb, opacity, name, distStr,
						w.isDeathpoint());
			} else {
				drawSmallMarker(relX, relY + 1.2D, relZ, viewY, viewX, dist, rgb, opacity);
			}
		}

		GlStateManager.depthMask(true);
		GlStateManager.enableDepth();
		GlStateManager.enableCull();
		GlStateManager.disableBlend();
		GlStateManager.enableTexture2D();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		if (extPipeline) {
			GlStateManager.enableExtensionPipeline();
		}
		mc.mcProfiler.endSection();
	}

	private static void drawBeam(double x, double y, double z, float viewY, int rgb, float alpha) {
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.enableDepth();
		GlStateManager.depthMask(false);
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
		float r = ((rgb >> 16) & 0xFF) / 255.0F;
		float g = ((rgb >> 8) & 0xFF) / 255.0F;
		float b = (rgb & 0xFF) / 255.0F;
		// Billboarded vertical strip facing the camera around Y.
		double rad = -viewY * Math.PI / 180.0D;
		double ox = Math.cos(rad) * 0.22D;
		double oz = Math.sin(rad) * 0.22D;
		double topY = Math.min(256.0D, y + 48.0D);
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(7, DefaultVertexFormats.POSITION_COLOR);
		wr.pos(x - ox, y - 1.0D, z - oz).color(r, g, b, alpha).endVertex();
		wr.pos(x + ox, y - 1.0D, z + oz).color(r, g, b, alpha).endVertex();
		wr.pos(x + ox, topY, z + oz).color(r, g, b, 0.0F).endVertex();
		wr.pos(x - ox, topY, z - oz).color(r, g, b, 0.0F).endVertex();
		t.draw();
		GlStateManager.enableTexture2D();
	}

	private float plateScale(double dist) {
		float s = 0.026666668F * (cfg.waypointsScale / 250.0F);
		if (dist < 10.0D) {
			s *= MinimapMath.clampF(cfg.waypointsCloseScale / 100.0F, 0.25F, 4.0F) * (0.5F + (float) (dist / 20.0D));
		} else {
			double grow = 1.0D + (dist - 10.0D) * 0.06D;
			double maxGrow = cfg.waypointsClampDepth > 0 ? 1.0D + cfg.waypointsClampDepth * 0.08D : 6.0D;
			s *= (float) Math.min(grow, maxGrow);
		}
		return Math.max(0.008F, s);
	}

	private void beginBillboard(double x, double y, double z, float viewY, float viewX, float scale) {
		GlStateManager.pushMatrix();
		GlStateManager.translate((float) x, (float) y, (float) z);
		EaglercraftGPU.glNormal3f(0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(-viewY, 0.0F, 1.0F, 0.0F);
		GlStateManager.rotate(viewX, 1.0F, 0.0F, 0.0F);
		GlStateManager.scale(-scale, -scale, scale);
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		GlStateManager.enableDepth();
		GlStateManager.depthMask(false);
	}

	private void drawSmallMarker(double x, double y, double z, float viewY, float viewX, double dist, int rgb,
			float opacity) {
		beginBillboard(x, y, z, viewY, viewX, plateScale(dist));
		int a = (int) (opacity * 255.0F);
		drawUnitDiamond(0.0F, 0.0F, 4.0F, (a << 24) | 0x101010, (a << 24) | rgb);
		GlStateManager.popMatrix();
	}

	private void drawWaypointPlate(double x, double y, double z, float viewY, float viewX, double dist, int rgb,
			float opacity, String name, String distStr, boolean death) {
		float scale = plateScale(dist);
		beginBillboard(x, y, z, viewY, viewX, scale);
		FontRenderer fr = mc.fontRendererObj;
		int a = (int) (opacity * 255.0F);
		float nameS = MinimapMath.clampF(cfg.waypointsNameScale / 50.0F, 0.5F, 3.0F);
		float distS = MinimapMath.clampF(cfg.waypointsDistanceScale / 80.0F, 0.5F, 3.0F);

		int nameW = (int) Math.ceil(fr.getStringWidth(name) * nameS);
		int distW = distStr != null ? (int) Math.ceil(fr.getStringWidth(distStr) * distS) : 0;
		int boxW = Math.max(nameW, distW) + 6;
		boolean hasDist = distStr != null;
		float line1H = 9.0F * (cfg.waypointNameAboveDistance ? nameS : distS);
		float line2H = hasDist ? 9.0F * (cfg.waypointNameAboveDistance ? distS : nameS) + 1.0F : 0.0F;
		float boxH = line1H + line2H + 3.0F;
		float topY = 8.0F;

		// Icon above the plate (skull for deathpoints, diamond otherwise).
		drawUnitDiamond(0.0F, 0.0F, death ? 5.5F : 4.5F, (a << 24) | 0x101010,
				(a << 24) | (death ? 0xF0F0F0 : rgb));
		if (death) {
			drawQuad2D(-2.4F, -1.6F, -0.8F, 0.0F, (a << 24) | 0x181818);
			drawQuad2D(0.8F, -1.6F, 2.4F, 0.0F, (a << 24) | 0x181818);
		}

		// Plate background.
		drawQuad2D(-boxW * 0.5F, topY - 1.5F, boxW * 0.5F, topY + boxH, ((a * 2 / 5) << 24) | 0x000000);
		// Colored accent strip on top edge of plate.
		drawQuad2D(-boxW * 0.5F, topY - 1.5F, boxW * 0.5F, topY - 0.5F, (a << 24) | rgb);

		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
		int textColor = ((Math.max(a, 160)) << 24) | rgb;
		int whiteColor = ((Math.max(a, 180)) << 24) | 0xFFFFFF;

		String l1 = cfg.waypointNameAboveDistance || !hasDist ? name : distStr;
		float s1 = cfg.waypointNameAboveDistance || !hasDist ? nameS : distS;
		int c1 = cfg.waypointNameAboveDistance || !hasDist ? textColor : whiteColor;
		drawCenteredText(fr, l1, 0.0F, topY + 0.5F, s1, c1);
		if (hasDist) {
			String l2 = cfg.waypointNameAboveDistance ? distStr : name;
			float s2 = cfg.waypointNameAboveDistance ? distS : nameS;
			int c2 = cfg.waypointNameAboveDistance ? whiteColor : textColor;
			drawCenteredText(fr, l2, 0.0F, topY + 0.5F + line1H + 1.0F, s2, c2);
		}

		GlStateManager.popMatrix();
		GlStateManager.enableDepth();
	}

	private static void drawCenteredText(FontRenderer fr, String s, float cx, float y, float scale, int argb) {
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
		GlStateManager.pushMatrix();
		GlStateManager.translate(cx, y, 0.0F);
		GlStateManager.scale(scale, scale, 1.0F);
		int w = fr.getStringWidth(s);
		// Manual drop shadow so alpha is respected on the transparent world pass.
		fr.drawString(s, -w * 0.5F + 0.75F, 0.75F, (argb & 0xFF000000) | 0x101010, false);
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
		fr.drawString(s, -w * 0.5F, 0.0F, argb, false);
		GlStateManager.popMatrix();
	}

	private static void drawUnitDiamond(float cx, float cy, float r, int borderARGB, int fillARGB) {
		drawDiamond(cx, cy, r + 1.0F, borderARGB);
		drawDiamond(cx, cy, r, fillARGB);
	}

	private static void drawDiamond(float cx, float cy, float r, int argb) {
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
		MinimapRenderer.setColorARGB(argb);
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(6, DefaultVertexFormats.POSITION);
		wr.pos(cx, cy, 0.0D).endVertex();
		wr.pos(cx, cy - r, 0.0D).endVertex();
		wr.pos(cx + r, cy, 0.0D).endVertex();
		wr.pos(cx, cy + r, 0.0D).endVertex();
		wr.pos(cx - r, cy, 0.0D).endVertex();
		wr.pos(cx, cy - r, 0.0D).endVertex();
		t.draw();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.enableTexture2D();
	}

	private static void drawQuad2D(float x1, float y1, float x2, float y2, int argb) {
		GlStateManager.disableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
		MinimapRenderer.setColorARGB(argb);
		Tessellator t = Tessellator.getInstance();
		WorldRenderer wr = t.getWorldRenderer();
		wr.begin(7, DefaultVertexFormats.POSITION);
		wr.pos(x1, y2, 0.0D).endVertex();
		wr.pos(x2, y2, 0.0D).endVertex();
		wr.pos(x2, y1, 0.0D).endVertex();
		wr.pos(x1, y1, 0.0D).endVertex();
		t.draw();
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		GlStateManager.enableTexture2D();
	}
}
