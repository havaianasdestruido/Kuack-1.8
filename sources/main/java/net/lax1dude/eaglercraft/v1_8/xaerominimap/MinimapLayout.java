package net.lax1dude.eaglercraft.v1_8.xaerominimap;

/**
 * Pushbox-based minimap placement solver (same concept as Xaero's "Change
 * Position" / HUD collision pushboxes).
 *
 * <p>
 * Pure math: callers supply HUD obstacle rectangles (F3 columns, Eagler player
 * model overlay, boss bar, scoreboard, chat, hotbar/vitals, hudStats/hudWorld)
 * and the solver pushes the minimap out of them while keeping it on screen.
 */
public final class MinimapLayout {

	public static final int MAX_OBSTACLES = 16;

	public static final class Rect {
		public int x1;
		public int y1;
		public int x2;
		public int y2;

		public void set(int x1, int y1, int x2, int y2) {
			this.x1 = x1;
			this.y1 = y1;
			this.x2 = x2;
			this.y2 = y2;
		}
	}

	public static final class Result {
		public int x;
		public int y;
		public int size;
		public int infoHeight;
		public boolean infoAbove;
	}

	private MinimapLayout() {
	}

	public static boolean intersects(int ax1, int ay1, int ax2, int ay2, Rect b) {
		return ax1 < b.x2 && ax2 > b.x1 && ay1 < b.y2 && ay2 > b.y1;
	}

	/** Default Auto minimap size for the given scaled screen resolution. */
	public static int computeAutoSize(int screenW, int screenH) {
		int s = Math.min(Math.round(screenW * 0.34F), Math.round(screenH * 0.43F));
		return MinimapMath.clamp(s, 72, 180);
	}

	public static int computeEffectiveSize(MinimapConfig cfg, int screenW, int screenH, boolean enlarged) {
		int normal = cfg.minimapSize <= 0 ? computeAutoSize(screenW, screenH) : cfg.minimapSize;
		if (!enlarged) {
			return Math.min(normal, Math.max(40, screenH - 24));
		}
		if (cfg.centerEnlarged) {
			return Math.max(48, Math.min(screenW - 32, screenH - 48));
		}
		return Math.min(normal * 2, Math.max(48, Math.min(screenW, screenH) - 24));
	}

	/**
	 * Solves placement for the minimap box plus its info text block.
	 *
	 * @param obstacles array of obstacles; only the first {@code obstacleCount} are read
	 */
	public static void solve(MinimapConfig cfg, int screenW, int screenH, boolean enlarged, int infoHeight,
			Rect[] obstacles, int obstacleCount, Result out) {
		int size = computeEffectiveSize(cfg, screenW, screenH, enlarged);
		int totalH = size + infoHeight;
		if (totalH > screenH) {
			size = Math.max(32, screenH - infoHeight - 4);
			totalH = size + infoHeight;
		}
		if (size > screenW) {
			size = Math.max(32, screenW - 4);
		}
		out.size = size;
		out.infoHeight = infoHeight;
		out.infoAbove = cfg.waypointsBottom && !enlarged;

		if (enlarged && cfg.centerEnlarged) {
			out.x = (screenW - size) >> 1;
			out.y = (screenH - totalH) >> 1;
			if (out.y < 2) {
				out.y = 2;
			}
			return;
		}

		int margin = 4;
		int x;
		int y;
		int topSpace = out.infoAbove ? infoHeight : 0;
		int bottomSpace = out.infoAbove ? 0 : infoHeight;
		switch (cfg.positionPreset) {
		case MinimapConfig.POS_TOP_LEFT:
			x = margin;
			y = margin + topSpace;
			break;
		case MinimapConfig.POS_BOTTOM_RIGHT:
			x = screenW - size - margin;
			y = screenH - size - margin - bottomSpace;
			break;
		case MinimapConfig.POS_BOTTOM_LEFT:
			x = margin;
			y = screenH - size - margin - bottomSpace;
			break;
		case MinimapConfig.POS_CUSTOM:
			x = cfg.customX >= 0 ? cfg.customX : margin;
			y = cfg.customY >= 0 ? cfg.customY : margin + topSpace;
			break;
		case MinimapConfig.POS_TOP_RIGHT:
		default:
			x = screenW - size - margin;
			y = margin + topSpace;
			break;
		}

		int maxX = Math.max(0, screenW - size);
		int minY = topSpace;
		int maxY = Math.max(minY, screenH - size - bottomSpace);
		x = MinimapMath.clamp(x, 0, maxX);
		y = MinimapMath.clamp(y, minY, maxY);

		if (cfg.bossHealthPushBox == MinimapConfig.PUSH_OFF) {
			out.x = x;
			out.y = y;
			return;
		}

		// Resolve collisions iteratively; prefer vertical pushes in the corner's direction.
		for (int pass = 0; pass < 8; ++pass) {
			boolean moved = false;
			int boxTop = y - topSpace;
			int boxBottom = y + size + bottomSpace;
			for (int i = 0; i < obstacleCount; ++i) {
				Rect r = obstacles[i];
				if (r.x2 <= r.x1 || r.y2 <= r.y1) {
					continue;
				}
				if (!intersects(x, boxTop, x + size, boxBottom, r)) {
					continue;
				}
				int downY = r.y2 + 2 + topSpace;
				int upY = r.y1 - 2 - size - bottomSpace;
				int centerY = y + (size >> 1);
				int newX = x;
				int newY = y;
				if (centerY <= (screenH >> 1)) {
					if (downY <= maxY) {
						newY = downY;
					} else if (upY >= minY) {
						newY = upY;
					}
				} else {
					if (upY >= minY) {
						newY = upY;
					} else if (downY <= maxY) {
						newY = downY;
					}
				}
				if (newY == y) {
					// Try horizontal escape.
					int centerX = x + (size >> 1);
					int rightX = r.x2 + 2;
					int leftX = r.x1 - 2 - size;
					if (centerX <= (screenW >> 1) && rightX <= maxX) {
						newX = rightX;
					} else if (leftX >= 0) {
						newX = leftX;
					} else if (rightX <= maxX) {
						newX = rightX;
					}
				}
				if (newX != x || newY != y) {
					x = newX;
					y = newY;
					boxTop = y - topSpace;
					boxBottom = y + size + bottomSpace;
					moved = true;
				}
			}
			if (!moved) {
				break;
			}
		}

		out.x = MinimapMath.clamp(x, 0, maxX);
		out.y = MinimapMath.clamp(y, minY, maxY);
	}
}
