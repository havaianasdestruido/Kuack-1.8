package net.lax1dude.eaglercraft.v1_8.entityculling;

import net.lax1dude.eaglercraft.v1_8.HString;
import net.lax1dude.eaglercraft.v1_8.opengl.ext.deferred.DeferredStateManager;
import net.lax1dude.eaglercraft.v1_8.opengl.ext.dynamiclights.DynamicLightsStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * Render-pass-scoped Entity Culling state.
 *
 * <p>Only {@code RenderGlobal.renderEntities} calls this class. Consequently
 * inventory previews, pickup particles, mob-spawner models, item frames in
 * GUIs, shadow maps and paraboloid passes keep their normal render behavior.</p>
 */
public final class EntityCulling {
	private final EntityCullingEngine engine = new EntityCullingEngine();
	private final WorldVoxelProvider provider = new WorldVoxelProvider();
	private EntityCullingConfig config;
	private Entity renderViewEntity;
	private double cameraX;
	private double cameraY;
	private double cameraZ;
	private boolean bypass = true;
	private boolean ready;
	private int entitiesCulled;
	private int tileEntitiesCulled;

	public void beginFrame(Minecraft minecraft, World world, Entity renderViewEntityIn) {
		config = minecraft.gameSettings.entityCullingConfig;
		config.normalize();
		renderViewEntity = renderViewEntityIn;
		Vec3 camera = ActiveRenderInfo.getPosition();
		cameraX = camera.xCoord;
		cameraY = camera.yCoord;
		cameraZ = camera.zCoord;
		provider.setWorld(world, config.treatLeavesAsOpaque);
		engine.beginFrame(System.nanoTime(), (long) (config.timeBudgetMs * 1000000.0F));
		entitiesCulled = 0;
		tileEntitiesCulled = 0;
		ready = true;
		bypass = !config.enabled || DynamicLightsStateManager.isInDynamicLightsPass()
				|| DeferredStateManager.isEnableShadowRender() || DeferredStateManager.isInParaboloidPass()
				|| (config.bypassThirdPerson && minecraft.gameSettings.thirdPersonView != 0)
				|| isSpectator(renderViewEntityIn) || isSpectator(minecraft.thePlayer)
				|| minecraft.getRenderManager().isDebugBoundingBox();
	}

	public boolean shouldCullEntity(Entity entity) {
		if (bypass || !ready || entity == null || entity == renderViewEntity) {
			return false;
		}
		if (config.skipMarkerArmorStands && entity instanceof EntityArmorStand
				&& ((EntityArmorStand) entity).func_181026_s()) {
			return false;
		}
		try {
			AxisAlignedBB box = entity.getEntityBoundingBox();
			boolean visible = query(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
			if (!visible) {
				++entitiesCulled;
			}
			return !visible;
		} catch (RuntimeException ex) {
			return false;
		}
	}

	public boolean shouldCullTileEntity(TileEntity tileEntity) {
		if (bypass || !ready || !config.cullBlockEntities || tileEntity == null
				|| tileEntity instanceof TileEntityBeacon) {
			return false;
		}
		try {
			BlockPos pos = tileEntity.getPos();
			int x = pos.getX();
			int y = pos.getY();
			int z = pos.getZ();
			boolean visible = query(x, y, z, x + 1.0D, y + 1.0D, z + 1.0D);
			if (!visible) {
				++tileEntitiesCulled;
			}
			return !visible;
		} catch (RuntimeException ex) {
			return false;
		}
	}

	private boolean query(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		return engine.isAABBVisible(minX, minY, minZ, maxX, maxY, maxZ, cameraX, cameraY, cameraZ,
				config.tracingDistance, config.hitboxLimit, System.nanoTime(), provider);
	}

	public boolean isNametagPassthroughEnabled() {
		return config != null && config.renderNametagsThroughWalls;
	}

	public String getDebugInfo() {
		if (!ready) {
			return "";
		}
		String stats = I18n.format("entityculling.debug.stats",
				Integer.valueOf(entitiesCulled + tileEntitiesCulled), Integer.valueOf(engine.getQueries()),
				Integer.valueOf(engine.getDeferred()), HString.format("%.2f", Float.valueOf(config.timeBudgetMs)));
		return I18n.format("entityculling.debug.title") + ": " + stats;
	}

	public int getEntitiesCulled() {
		return entitiesCulled;
	}

	public int getTileEntitiesCulled() {
		return tileEntitiesCulled;
	}

	private static boolean isSpectator(Entity entity) {
		return entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator();
	}
}
