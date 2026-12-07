package net.minecraft.client.renderer.entityculling;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/**
 * Native Entity Culling for Kuack-1.8, ported from the algorithm in
 * tr7zw/EntityCulling (https://github.com/tr7zw/EntityCulling) to run
 * synchronously on the render thread.
 *
 * <p>EaglercraftX 1.8 is single-threaded and compiled to JavaScript via TeaVM, so
 * the upstream mod's background-worker design (which offloads the ray-march to a
 * separate thread and reads back results on a later frame) cannot be used
 * directly. Instead the occlusion test runs inline in the main render pass: for
 * every entity / tile entity that already passed the frustum test, a short voxel
 * ray-march from the camera to the object is performed. If an opaque block lies
 * strictly between the camera and the object on every sampled point of its
 * bounding box, the object is hidden and its (expensive) model/GL render is
 * skipped.
 *
 * <p>This is a pure rendering optimisation. It never changes simulation,
 * collision, or networking behaviour, and it does not affect shadow / paraboloid
 * render passes (those are culled by the light's line of sight, not the camera's,
 * so they are left untouched).
 */
public final class EntityCulling {

    public static final EntityCulling instance = new EntityCulling();

    /** Re-evaluate an entity's occlusion state at most this many world ticks apart. */
    public static final int ENTITY_CULL_INTERVAL = 4;
    /** Re-evaluate a tile entity's occlusion state at most this many world ticks apart. */
    public static final int TILE_CULL_INTERVAL = 4;
    /** Objects closer than this (squared) to the camera are always rendered. */
    public static final double MIN_VISIBLE_DISTANCE_SQ = 4.0D; // 2 blocks

    // Debug counters, reset every main render pass via beginFrame().
    public int renderedEntities = 0;
    public int skippedEntities = 0;
    public int renderedBlockEntities = 0;
    public int skippedBlockEntities = 0;

    private final WorldOcclusion worldOcclusion = new WorldOcclusion();

    private EntityCulling() {
    }

    /** Reset the per-frame debug counters. Called at the start of the main render pass. */
    public void beginFrame() {
        this.renderedEntities = 0;
        this.skippedEntities = 0;
        this.renderedBlockEntities = 0;
        this.skippedBlockEntities = 0;
    }

    public boolean isEntityCullingEnabled() {
        GameSettings gs = Minecraft.getMinecraft().gameSettings;
        return gs != null && gs.entityCulling;
    }

    public boolean isBlockEntityCullingEnabled() {
        GameSettings gs = Minecraft.getMinecraft().gameSettings;
        return gs != null && gs.entityCulling && gs.entityCullingBlockEntities;
    }

    /**
     * @return {@code true} if the given entity should be skipped this frame.
     */
    public boolean isEntityHidden(Entity entity, double camX, double camY, double camZ, World world, float partialTicks) {
        if (!isEntityCullingEnabled() || entity == null || world == null) {
            return false;
        }
        // Never cull the entity the player is looking through (first/third person).
        if (entity == Minecraft.getMinecraft().getRenderViewEntity()) {
            return false;
        }

        double ex = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * (double) partialTicks;
        double ey = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * (double) partialTicks;
        double ez = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * (double) partialTicks;
        double ddx = ex - camX;
        double ddy = ey - camY;
        double ddz = ez - camZ;
        if (ddx * ddx + ddy * ddy + ddz * ddz < MIN_VISIBLE_DISTANCE_SQ) {
            ++this.renderedEntities; // essentially touching the camera -> never hidden
            return false;
        }

        long now = world.getTotalWorldTime();
        if (now - entity.cullCheckTick >= ENTITY_CULL_INTERVAL || now < entity.cullCheckTick) {
            entity.culled = computeEntityHidden(entity, camX, camY, camZ, world);
            entity.cullCheckTick = now;
        }
        if (entity.culled) {
            ++this.skippedEntities;
            return true;
        }
        ++this.renderedEntities;
        return false;
    }

    /**
     * @return {@code true} if the given tile entity should be skipped this frame.
     */
    public boolean isTileEntityHidden(TileEntity te, double camX, double camY, double camZ, World world) {
        if (!isBlockEntityCullingEnabled() || te == null || world == null) {
            return false;
        }
        BlockPos p = te.getPos();
        if (p == null) {
            return false;
        }
        double cx = (double) p.getX() + 0.5D;
        double cy = (double) p.getY() + 0.5D;
        double cz = (double) p.getZ() + 0.5D;
        double ddx = cx - camX;
        double ddy = cy - camY;
        double ddz = cz - camZ;
        if (ddx * ddx + ddy * ddy + ddz * ddz < MIN_VISIBLE_DISTANCE_SQ) {
            ++this.renderedBlockEntities;
            return false;
        }

        long now = world.getTotalWorldTime();
        if (now - te.cullCheckTick >= TILE_CULL_INTERVAL || now < te.cullCheckTick) {
            te.culled = !isAABBVisible(world, camX, camY, camZ, (double) p.getX(), (double) p.getY(), (double) p.getZ(),
                    (double) p.getX() + 1.0D, (double) p.getY() + 1.0D, (double) p.getZ() + 1.0D);
            te.cullCheckTick = now;
        }
        if (te.culled) {
            ++this.skippedBlockEntities;
            return true;
        }
        ++this.renderedBlockEntities;
        return false;
    }

    /**
     * Returns {@code true} if any sampled point of the AABB is visible from the
     * camera. The centre is tested first; if it is occluded, the four corners of
     * the face of the box nearest the camera are tested (so an object that only
     * pokes out from behind a wall is still drawn).
     */
    public boolean isAABBVisible(World world, double ox, double oy, double oz, double minX, double minY, double minZ,
            double maxX, double maxY, double maxZ) {
        double cx = (minX + maxX) * 0.5D;
        double cy = (minY + maxY) * 0.5D;
        double cz = (minZ + maxZ) * 0.5D;
        this.worldOcclusion.world = world;
        if (CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, cx, cy, cz)) {
            return true;
        }

        double adx = Math.abs(ox - cx);
        double ady = Math.abs(oy - cy);
        double adz = Math.abs(oz - cz);
        if (adx >= ady && adx >= adz) {
            double fx = ox < cx ? minX : maxX;
            return CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, fx, minY, minZ)
                    || CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, fx, maxY, minZ)
                    || CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, fx, minY, maxZ)
                    || CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, fx, maxY, maxZ);
        } else if (ady >= adz) {
            double fy = oy < cy ? minY : maxY;
            return CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, minX, fy, minZ)
                    || CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, maxX, fy, minZ)
                    || CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, minX, fy, maxZ)
                    || CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, maxX, fy, maxZ);
        } else {
            double fz = oz < cz ? minZ : maxZ;
            return CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, minX, minY, fz)
                    || CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, maxX, minY, fz)
                    || CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, minX, maxY, fz)
                    || CullingRay.isVisible(this.worldOcclusion, ox, oy, oz, maxX, maxY, fz);
        }
    }

    private boolean computeEntityHidden(Entity entity, double camX, double camY, double camZ, World world) {
        AxisAlignedBB aabb = entity.getEntityBoundingBox();
        if (aabb == null) {
            return false;
        }
        return !isAABBVisible(world, camX, camY, camZ, aabb.minX, aabb.minY, aabb.minZ, aabb.maxX, aabb.maxY,
                aabb.maxZ);
    }

    public String getDebugString() {
        return "EntityCulling: E " + this.renderedEntities + "/" + (this.renderedEntities + this.skippedEntities)
                + " rendered (" + this.skippedEntities + " culled), B "
                + this.renderedBlockEntities + "/" + (this.renderedBlockEntities + this.skippedBlockEntities)
                + " rendered (" + this.skippedBlockEntities + " culled)" + (isEntityCullingEnabled() ? "" : " [OFF]");
    }

    /** Bridges a {@link World} to the testable {@link BlockOcclusion} interface. */
    private static final class WorldOcclusion implements BlockOcclusion {
        World world;
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        public boolean isOpaque(int x, int y, int z) {
            if (y < 0 || y >= 256) {
                return false; // above/below the world never blocks sight
            }
            IBlockState state = this.world.getBlockState(this.pos.func_181079_c(x, y, z));
            return state.getBlock().isOpaqueCube();
        }
    }

}
