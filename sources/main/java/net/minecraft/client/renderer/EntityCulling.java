package net.minecraft.client.renderer;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/**
 * Lightweight, platform-independent entity occlusion culling. Unlike GPU occlusion
 * queries this works on both WebGL and desktop renderers. Results are cached briefly
 * and invalidated when either the camera or entity moves appreciably.
 */
public final class EntityCulling {
	private static final Map<Entity, Visibility> visibility = new WeakHashMap<Entity, Visibility>();
	private static final int CACHE_TICKS = 5;

	private EntityCulling() {
	}

	/** Returns true if a block completely occludes the entity from the viewer. */
	public static synchronized boolean isOccluded(Entity entity, Entity viewer) {
		if (entity == null || viewer == null || entity == viewer || entity.isDead || entity.worldObj != viewer.worldObj
				|| entity.ignoreFrustumCheck || entity.worldObj == null) {
			return false;
		}
		long tick = entity.worldObj.getTotalWorldTime();
		Visibility cached = visibility.get(entity);
		double ex = entity.posX, ey = entity.posY + entity.height * 0.5D, ez = entity.posZ;
		double vx = viewer.posX, vy = viewer.posY + viewer.getEyeHeight(), vz = viewer.posZ;
		if (cached != null && tick - cached.tick >= 0L && tick - cached.tick < CACHE_TICKS
				&& cached.matches(ex, ey, ez, vx, vy, vz)) {
			return cached.occluded;
		}
		// Probe the center and upper torso; an entity is hidden only when both rays hit
		// blocks, avoiding false positives around edges and for tall entities.
		Vec3 start = new Vec3(vx, vy, vz);
		AxisAlignedBB box = entity.getEntityBoundingBox();
		double x = (box.minX + box.maxX) * 0.5D;
		double z = (box.minZ + box.maxZ) * 0.5D;
		boolean center = blocked(entity, start, new Vec3(x, (box.minY + box.maxY) * 0.5D, z));
		boolean upper = blocked(entity, start, new Vec3(x, box.minY + (box.maxY - box.minY) * 0.8D, z));
		boolean result = center && upper;
		visibility.put(entity, new Visibility(tick, ex, ey, ez, vx, vy, vz, result));
		return result;
	}

	private static boolean blocked(Entity entity, Vec3 from, Vec3 to) {
		MovingObjectPosition hit = entity.worldObj.rayTraceBlocks(from, to, false, true, false);
		return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
	}

	private static final class Visibility {
		final long tick;
		final double ex, ey, ez, vx, vy, vz;
		final boolean occluded;
		Visibility(long tick, double ex, double ey, double ez, double vx, double vy, double vz, boolean occluded) {
			this.tick = tick; this.ex = ex; this.ey = ey; this.ez = ez;
			this.vx = vx; this.vy = vy; this.vz = vz; this.occluded = occluded;
		}
		boolean matches(double x, double y, double z, double cx, double cy, double cz) {
			return Math.abs(ex-x) < 0.25D && Math.abs(ey-y) < 0.25D && Math.abs(ez-z) < 0.25D
					&& Math.abs(vx-cx) < 0.25D && Math.abs(vy-cy) < 0.25D && Math.abs(vz-cz) < 0.25D;
		}
	}
}
