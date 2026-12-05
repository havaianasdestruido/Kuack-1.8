package net.lax1dude.eaglercraft.v1_8.xaerominimap;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.IAnimals;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

/**
 * Entity radar scanner for Xaero's Minimap.
 *
 * <p>
 * Reuses a fixed pool of {@link RadarBlip} instances so per-frame scans never
 * allocate. Per-category counts honor the upstream "Entity Amount" limit, and
 * entities are classified into Players, Friendly Mobs, Hostile Mobs, Tamed,
 * Items and Other.
 */
public final class EntityRadar {

	public static final int POOL_SIZE = 1024;

	public static final class RadarBlip {
		public Entity entity;
		public double x;
		public double y;
		public double z;
		public int category;
		public int rgb;
		public int secondaryRGB;
		public float alpha;
		public ResourceLocation headTexture;
		public String name;
		public boolean overFrame;
	}

	private final RadarBlip[] pool = new RadarBlip[POOL_SIZE];
	private final int[] categoryCounts = new int[MinimapConfig.CAT_COUNT];
	private int blipCount = 0;

	public EntityRadar() {
		for (int i = 0; i < POOL_SIZE; ++i) {
			pool[i] = new RadarBlip();
		}
	}

	public int getBlipCount() {
		return blipCount;
	}

	public RadarBlip getBlip(int i) {
		return pool[i];
	}

	public static int classify(Entity e, boolean includeItemFrames) {
		if (e instanceof EntityPlayer) {
			return MinimapConfig.CAT_PLAYERS;
		}
		if (e instanceof EntityTameable && ((EntityTameable) e).isTamed()) {
			return MinimapConfig.CAT_TAMED;
		}
		if (e instanceof EntityHorse && ((EntityHorse) e).isTame()) {
			return MinimapConfig.CAT_TAMED;
		}
		if (e instanceof IMob) {
			return MinimapConfig.CAT_HOSTILE;
		}
		if (e instanceof IAnimals || e instanceof EntityLiving) {
			return MinimapConfig.CAT_FRIENDLY;
		}
		if (e instanceof EntityItem) {
			return MinimapConfig.CAT_ITEMS;
		}
		if (e instanceof EntityItemFrame && !includeItemFrames) {
			return -1;
		}
		return MinimapConfig.CAT_OTHER;
	}

	public void scan(Minecraft mc, MinimapConfig cfg, float partialTicks, boolean playerListHeld) {
		blipCount = 0;
		if (mc == null || mc.theWorld == null || mc.thePlayer == null || !cfg.radarEnabled) {
			return;
		}
		EntityPlayerSP viewer = mc.thePlayer;
		double vx = viewer.prevPosX + (viewer.posX - viewer.prevPosX) * partialTicks;
		double vy = viewer.prevPosY + (viewer.posY - viewer.prevPosY) * partialTicks;
		double vz = viewer.prevPosZ + (viewer.posZ - viewer.prevPosZ) * partialTicks;
		double hLimit = cfg.entityHeightLimit > 0 ? cfg.entityHeightLimit : 256.0D;
		double viewDistSq = (double) (mc.gameSettings.renderDistanceChunks * 16)
				* (double) (mc.gameSettings.renderDistanceChunks * 16);
		int perCatLimit = MinimapMath.clamp(cfg.entityAmount, 1, POOL_SIZE / MinimapConfig.CAT_COUNT);
		for (int i = 0; i < categoryCounts.length; ++i) {
			categoryCounts[i] = 0;
		}

		List<Entity> entities = mc.theWorld.loadedEntityList;
		for (int i = 0; i < entities.size(); ++i) {
			Entity e = entities.get(i);
			if (e == null || e == viewer || e.isDead || e.isRiding() && e.ridingEntity == viewer) {
				continue;
			}
			if (cfg.hideInvisibleEntities && e.isInvisibleToPlayer(viewer)) {
				continue;
			}
			int cat = classify(e, cfg.radarItemFrames);
			if (cat < 0) {
				continue;
			}
			MinimapConfig.RadarCategory rc = cfg.radar[cat];
			if (!rc.enabled || categoryCounts[cat] >= perCatLimit || blipCount >= POOL_SIZE) {
				continue;
			}
			double ex = e.prevPosX + (e.posX - e.prevPosX) * partialTicks;
			double ey = e.prevPosY + (e.posY - e.prevPosY) * partialTicks;
			double ez = e.prevPosZ + (e.posZ - e.prevPosZ) * partialTicks;
			double dy = ey - vy;
			if (Math.abs(dy) > hLimit) {
				continue;
			}
			double dx = ex - vx;
			double dz = ez - vz;
			double distSq = dx * dx + dz * dz;
			if (distSq > viewDistSq) {
				continue;
			}

			float alpha = 1.0F;
			double below = -dy;
			if (below > cfg.startFadingAt) {
				if (!cfg.entityDepth) {
					continue;
				}
				double fadeSpan = Math.max(8.0D, hLimit - cfg.startFadingAt);
				float t = (float) ((below - cfg.startFadingAt) / fadeSpan);
				alpha = MinimapMath.clampF(1.0F - t * 0.8F, 0.2F, 1.0F);
			}

			RadarBlip b = pool[blipCount++];
			++categoryCounts[cat];
			b.entity = e;
			b.x = ex;
			b.y = ey;
			b.z = ez;
			b.category = cat;
			b.alpha = alpha;
			int colorIdx = rc.color;
			if (cat == MinimapConfig.CAT_HOSTILE && isTamedHostile(e)) {
				colorIdx = cfg.radar[MinimapConfig.CAT_TAMED].untamedColor;
			}
			int baseRGB = MinimapConfig.WAYPOINT_COLOR_RGB[colorIdx & 15];
			b.secondaryRGB = baseRGB;
			if (e instanceof EntityLiving) {
				int eggId = EntityList.getEntityID(e);
				EntityList.EntityEggInfo egg = EntityList.entityEggs.get(Integer.valueOf(eggId));
				if (egg != null) {
					if (rc.icons > 0 && (rc.icons == 2 || playerListHeld)) {
						b.rgb = egg.primaryColor & 0xFFFFFF;
						b.secondaryRGB = egg.secondaryColor & 0xFFFFFF;
					} else {
						b.rgb = baseRGB;
					}
				} else {
					b.rgb = baseRGB;
				}
			} else {
				b.rgb = baseRGB;
			}

			b.headTexture = null;
			if (cat == MinimapConfig.CAT_PLAYERS && e instanceof AbstractClientPlayer
					&& (rc.icons == 2 || (rc.icons == 1 && playerListHeld))) {
				AbstractClientPlayer acp = (AbstractClientPlayer) e;
				if (acp.hasSkin()) {
					b.headTexture = acp.getLocationSkin();
				}
			}

			boolean wantName = cfg.alwaysEntityNametags || rc.names == 2 || (rc.names == 1 && playerListHeld);
			if (wantName) {
				b.name = resolveName(e, cat);
			} else {
				b.name = null;
			}
			b.overFrame = cfg.renderOverFrame == MinimapConfig.OVER_ALWAYS
					|| (cfg.renderOverFrame == MinimapConfig.OVER_LIST && playerListHeld);
		}
	}

	private static boolean isTamedHostile(Entity e) {
		return e instanceof EntityTameable && ((EntityTameable) e).isTamed();
	}

	private static String resolveName(Entity e, int cat) {
		try {
			if (e instanceof EntityPlayer) {
				return ((EntityPlayer) e).getDisplayName().getFormattedText();
			}
			if (e.hasCustomName()) {
				return e.getCustomNameTag();
			}
			if (e instanceof EntityItem) {
				net.minecraft.item.ItemStack st = ((EntityItem) e).getEntityItem();
				if (st != null) {
					return st.stackSize > 1 ? st.getDisplayName() + " x" + st.stackSize : st.getDisplayName();
				}
			}
			String key = EntityList.getEntityString(e);
			if (key != null) {
				String t = I18n.format("entity." + key + ".name");
				if (!t.equals("entity." + key + ".name")) {
					return t;
				}
			}
			return e.getName();
		} catch (RuntimeException ex) {
			return null;
		}
	}
}
