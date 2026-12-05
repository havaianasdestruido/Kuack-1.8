package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.HString;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.EnumChatFormatting;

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
 * Small drawing helpers shared by the minimap HUD and the config screens.
 *
 * <p>
 * Everything here draws through {@link Gui}'s own primitives so it lands in the
 * same batching path as the rest of the vanilla HUD - no new OpenGL state, no
 * blending mode the overlay framebuffer does not already handle.
 */
public final class XaeroMinimapRenderer {

	private XaeroMinimapRenderer() {
	}

	/** One GUI pixel of the vanilla font, used to lay out the HUD. */
	public static final int LINE_HEIGHT = 10;

	/**
	 * Where the minimap sits on screen. Returns {x, y} in GUI pixels for a map
	 * of {@code size} pixels, honouring the configured corner and leaving room
	 * for the vanilla HUD elements in the same corner.
	 */
	public static int[] computePosition(XaeroMinimapConfig cfg, ScaledResolution scaled) {
		int size = cfg.getClampedSize();
		int margin = 4;
		int x;
		int y;
		switch (cfg.position) {
		case XaeroMinimapConfig.POS_TOP_RIGHT:
			x = scaled.getScaledWidth() - size - margin;
			y = margin;
			break;
		case XaeroMinimapConfig.POS_BOTTOM_LEFT:
			x = margin;
			// leave the hotbar and the chat alone
			y = scaled.getScaledHeight() - size - 46;
			break;
		case XaeroMinimapConfig.POS_BOTTOM_RIGHT:
			x = scaled.getScaledWidth() - size - margin;
			y = scaled.getScaledHeight() - size - 46;
			break;
		case XaeroMinimapConfig.POS_TOP_LEFT:
		default:
			x = margin;
			// the vanilla top-left row is the fps/coords HUD in this client
			y = margin;
			break;
		}
		if (y < margin) {
			y = margin;
		}
		return new int[] { x, y };
	}

	/**
	 * Draws a small circle by rasterising filled pixel columns - the 1.8 GUI has
	 * no shape primitive, and a texture would cost an extra atlas slot for
	 * something two directions wide.
	 */
	public static void drawDot(Gui gui, int cx, int cy, int diameter, int color) {
		int r = diameter / 2;
		if (r <= 0) {
			Gui.drawRect(cx, cy, cx + 1, cy + 1, color);
			return;
		}
		for (int dy = -r; dy <= r; ++dy) {
			int half = (int) Math.sqrt((double) (r * r - dy * dy));
			Gui.drawRect(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
		}
	}

	/** Draws a hollow square marker, used for waypoints. */
	public static void drawMarker(Gui gui, int cx, int cy, int size, int color) {
		int h = size / 2;
		Gui.drawRect(cx - h, cy - h, cx + h + 1, cy + h + 1, color | 0xFF000000);
		Gui.drawRect(cx - h + 1, cy - h + 1, cx + h, cy + h, 0xFF101010);
	}

	/** Arrow pointing in a direction, used for other players and the player. */
	public static void drawArrow(Gui gui, int cx, int cy, double angleRad, int size, int color) {
		int tipX = cx + (int) Math.round(Math.sin(angleRad) * size);
		int tipY = cy - (int) Math.round(Math.cos(angleRad) * size);
		int leftX = cx + (int) Math.round(Math.sin(angleRad + 2.4D) * size * 0.8D);
		int leftY = cy - (int) Math.round(Math.cos(angleRad + 2.4D) * size * 0.8D);
		int rightX = cx + (int) Math.round(Math.sin(angleRad - 2.4D) * size * 0.8D);
		int rightY = cy - (int) Math.round(Math.cos(angleRad - 2.4D) * size * 0.8D);
		drawTriangle(gui, tipX, tipY, leftX, leftY, rightX, rightY, color);
		drawTriangle(gui, tipX, tipY, rightX, rightY, leftX, leftY, color);
	}

	/** Filled triangle drawn as horizontal spans, order independent. */
	private static void drawTriangle(Gui gui, int x1, int y1, int x2, int y2, int x3, int y3, int color) {
		int minY = Math.min(y1, Math.min(y2, y3));
		int maxY = Math.max(y1, Math.max(y2, y3));
		for (int y = minY; y <= maxY; ++y) {
			int xa = Integer.MAX_VALUE;
			int xb = Integer.MIN_VALUE;
			int[] xs = new int[] { x1, x2, x3 };
			int[] ys = new int[] { y1, y2, y3 };
			for (int i = 0; i < 3; ++i) {
				int j = (i + 1) % 3;
				if (ys[i] == ys[j]) {
					if (y == ys[i]) {
						xa = Math.min(xa, Math.min(xs[i], xs[j]));
						xb = Math.max(xb, Math.max(xs[i], xs[j]));
					}
				} else {
					float t = (float) (y - ys[i]) / (float) (ys[j] - ys[i]);
					if (t >= 0.0F && t <= 1.0F) {
						int x = Math.round(xs[i] + (xs[j] - xs[i]) * t);
						xa = Math.min(xa, x);
						xb = Math.max(xb, x);
					}
				}
			}
			if (xa <= xb) {
				Gui.drawRect(xa, y, xb + 1, y + 1, color);
			}
		}
	}

	/** Compass label around the map edge, drawn only when the config asks for it. */
	public static void drawCompass(Gui gui, FontRenderer fr, int x, int y, int size) {
		int cx = x + size / 2;
		int cy = y + size / 2;
		int half = size / 2 - 5;
		int color = 0xFFF0F0F0;
		gui.drawCenteredString(fr, "N", cx, cy - half - 3, color);
		gui.drawCenteredString(fr, "S", cx, cy + half - 3, color);
		gui.drawString(fr, "W", cx - half - 4, cy - 4, color);
		gui.drawString(fr, "E", cx + half + 1, cy - 4, color);
	}

	/** Formats a coordinate pair the way the mod's minimap label does. */
	public static String coordsLabel(double x, double y, double z) {
		return HString.format("%d, %d, %d", Integer.valueOf((int) Math.floor(x)), Integer.valueOf((int) Math.floor(y)),
				Integer.valueOf((int) Math.floor(z)));
	}

	/** A short distance string ("48 m") matching the waypoint label style. */
	public static String distanceLabel(double blocks) {
		return HString.format("%dm", Integer.valueOf((int) Math.round(blocks)));
	}

	/** The "Distant Horizons" style F3 header block for the minimap. */
	public static void appendF3Info(List<String> out, Minecraft mc, XaeroMinimapConfig cfg) {
		if (!cfg.showF3Info || mc == null || mc.theWorld == null) {
			return;
		}
		out.add("");
		out.add(EnumChatFormatting.AQUA + "Xaero's Minimap");
		out.add(HString.format("Minimap: %s, %d px, zoom %s, %s", cfg.enabled ? "ON" : "OFF",
				Integer.valueOf(cfg.getClampedSize()), zoomLabel(cfg.zoom), cfg.isCircular() ? "Circle" : "Square"));
		out.add(HString.format("Map: %d cached chunks, %d cells last sample",
				Integer.valueOf(XaeroMinimapAPI.mapData.getCachedChunkCount()),
				Integer.valueOf(XaeroMinimapAPI.lastSampleCount)));
		if (cfg.showUpdateTime) {
			out.add(HString.format("Map rebuild: %d ms ago, took %d ms", Long.valueOf(XaeroMinimapAPI.lastUpdateAgeMs),
					Long.valueOf(XaeroMinimapAPI.lastSampleTimeMs)));
		}
		out.add(HString.format("Waypoints: %d total, %d here", Integer.valueOf(XaeroMinimapAPI.waypoints.size()),
				Integer.valueOf(XaeroMinimapAPI.waypoints.forDimension(mc.theWorld.provider.getDimensionId()).size())));
	}

	public static String zoomLabel(int zoom) {
		switch (zoom) {
		case XaeroMinimapConfig.ZOOM_HALF:
			return "0.5x";
		case XaeroMinimapConfig.ZOOM_DOUBLE:
			return "2x";
		default:
			return "1x";
		}
	}
}
