package net.lax1dude.eaglercraft.v1_8.distanthorizons;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.HString;
import net.lax1dude.eaglercraft.v1_8.log4j.LogManager;
import net.lax1dude.eaglercraft.v1_8.log4j.Logger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.BlockPos;
import net.minecraft.util.ChatComponentText;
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
 * Entry points the native engine calls to run the Distant Horizons port:
 * per-frame work, the render pass, the generation progress overlay, the F3
 * debug lines and the debug key bindings. Everything is driven from the
 * existing render/tick loops - no threads, so this stays TeaVM compatible.
 */
public class DistantHorizonsAPI {

	private static final Logger LOGGER = LogManager.getLogger();

	public static final LodTerrainManager terrain = new LodTerrainManager();
	public static final LodRenderer renderer = new LodRenderer();

	private static long overlayLastTime = 0L;
	private static int overlayGeneratedAtStart = 0;
	private static boolean worldAttached = false;

	/** Clears all LOD state (world unload / world change). */
	public static void resetWorld() {
		terrain.reset();
		renderer.reset();
		worldAttached = false;
		overlayLastTime = 0L;
	}

	/** Marks the LOD record of a changed block's chunk for re-import. */
	public static void onBlockChanged(BlockPos pos) {
		if (!worldAttached) {
			return;
		}
		terrain.markChunkDirty(pos.getX() >> 4, pos.getZ() >> 4);
	}

	/**
	 * Per-frame budgeted work: imports, distant generation and tile mesh
	 * builds, paced by the CPU Load preset.
	 */
	public static void tick(Minecraft mc) {
		if (mc == null || mc.theWorld == null || mc.gameSettings == null) {
			if (worldAttached) {
				resetWorld();
			}
			return;
		}
		if (!worldAttached) {
			worldAttached = true;
			overlayLastTime = System.currentTimeMillis();
			overlayGeneratedAtStart = terrain.statGeneratedTotal;
		}
		DistantHorizonsConfig cfg = mc.gameSettings.distantHorizonsConfig;
		long budget = cfg.getCpuBudgetNanos();
		terrain.update(budget / 2, mc);
		if (mc.getRenderViewEntity() != null) {
			renderer.checkStaleNearTiles(mc, terrain, cfg, mc.getRenderViewEntity().posX, mc.getRenderViewEntity().posZ,
					terrain.dataRevision);
		}
		renderer.buildQueued(budget / 2, terrain, cfg);
		handleGenerationProgress(mc, cfg);
	}

	private static void handleGenerationProgress(Minecraft mc, DistantHorizonsConfig cfg) {
		if (cfg.showGenerationProgress == DistantHorizonsConfig.GEN_PROGRESS_DISABLED) {
			return;
		}
		long now = System.currentTimeMillis();
		long interval = (long) cfg.generationProgressDisplayIntervalInSeconds * 1000L;
		if (now - overlayLastTime < interval) {
			return;
		}
		int generated = terrain.statGeneratedTotal + terrain.statImportedTotal;
		int delta = generated - overlayGeneratedAtStart;
		float cps = delta * 1000.0F / (float) Math.max(1L, now - overlayLastTime);
		terrain.statChunksPerSecond = cps;
		overlayLastTime = now;
		overlayGeneratedAtStart = generated;
		int pending = terrain.estimatePendingGeneration(mc);
		String msg;
		if (cfg.generationProgressIncludeChunksPerSecond) {
			msg = HString.format("[Distant Horizons] Distant generation: %d chunks done, %d queued, %.1f chunks/sec",
					Integer.valueOf(generated), Integer.valueOf(pending), Float.valueOf(cps));
		} else {
			msg = HString.format("[Distant Horizons] Distant generation: %d chunks done, %d queued",
					Integer.valueOf(generated), Integer.valueOf(pending));
		}
		if (cfg.showGenerationProgress == DistantHorizonsConfig.GEN_PROGRESS_CHAT && mc.ingameGUI != null) {
			mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(EnumChatFormatting.AQUA + msg));
		} else if (cfg.showGenerationProgress == DistantHorizonsConfig.GEN_PROGRESS_LOG) {
			LOGGER.info(msg);
		}
	}

	/**
	 * The on-screen generation progress overlay (Show Generation Progress =
	 * OVERLAY), drawn with the HUD.
	 */
	public static void renderOverlay(Minecraft mc, ScaledResolution scaledResolution) {
		if (mc == null || mc.gameSettings == null || mc.theWorld == null) {
			return;
		}
		DistantHorizonsConfig cfg = mc.gameSettings.distantHorizonsConfig;
		if (cfg.showGenerationProgress != DistantHorizonsConfig.GEN_PROGRESS_OVERLAY) {
			return;
		}
		FontRenderer fr = mc.fontRendererObj;
		int pending = terrain.estimatePendingGeneration(mc);
		int done = terrain.statGeneratedTotal + terrain.statImportedTotal;
		int x = 2;
		int y = 2;
		Gui.drawRect(x - 1, y - 1, x + 230, y + 32, 0x60000000);
		fr.drawStringWithShadow("Distant Generation", x, y, 0x55FFFF);
		String line2 = HString.format("%d chunks done, %d queued", Integer.valueOf(done), Integer.valueOf(pending));
		if (cfg.generationProgressIncludeChunksPerSecond) {
			line2 = HString.format("%d chunks done, %d queued, %.1f c/s", Integer.valueOf(done),
					Integer.valueOf(pending), Float.valueOf(terrain.statChunksPerSecond));
		}
		fr.drawStringWithShadow(line2, x, y + 11, 0xFFFFFF);
		fr.drawStringWithShadow("Show Generation Progress: Overlay", x, y + 21, 0xAAAAAA);
	}

	/** The "Distant Horizons" section on the F3 debug screen. */
	public static void appendF3Info(List<String> out, Minecraft mc) {
		if (mc == null || mc.gameSettings == null) {
			return;
		}
		DistantHorizonsConfig cfg = mc.gameSettings.distantHorizonsConfig;
		if (!cfg.enableRendering) {
			return;
		}
		out.add("");
		out.add(EnumChatFormatting.AQUA + "Distant Horizons");
		if (cfg.showLevelStatus) {
			out.add(HString.format("LodTiles: %d rendered / %d built", Integer.valueOf(renderer.statTilesRendered),
					Integer.valueOf(renderer.statTilesTotal)));
		}
		if (cfg.showQueuedChunkUpdateCount) {
			out.add(HString.format("LodData: %d chunks (%d imported, %d generated), %d dirty",
					Integer.valueOf(terrain.getStoredChunkCount()), Integer.valueOf(terrain.statImportedTotal),
					Integer.valueOf(terrain.statGeneratedTotal), Integer.valueOf(terrain.statDirty)));
		}
		if (cfg.showPlayerPos && mc.getRenderViewEntity() != null) {
			out.add(HString.format("LodPos: %d, %d, %d",
					Integer.valueOf((int) Math.floor(mc.getRenderViewEntity().posX / 64.0) * 64),
					Integer.valueOf((int) Math.floor(mc.getRenderViewEntity().posY)),
					Integer.valueOf((int) Math.floor(mc.getRenderViewEntity().posZ / 64.0) * 64)));
		}
		if (cfg.showThreadPools) {
			out.add(HString.format("LodGen: %d builds/frame budget %d us", Integer.valueOf(renderer.statBuildsThisFrame),
					Long.valueOf(cfg.getCpuBudgetNanos() / 1000L)));
		}
	}

	/**
	 * Debug key bindings (Debug tab: "Enable Debug Keybindings"): F6 toggles
	 * LOD rendering, F8 cycles the debug rendering modes, exactly as the
	 * upstream debug settings describe.
	 */
	public static void handleDebugKeys(Minecraft mc) {
		if (mc == null || mc.gameSettings == null) {
			return;
		}
		DistantHorizonsConfig cfg = mc.gameSettings.distantHorizonsConfig;
		if (!cfg.enableDebugKeybindings) {
			return;
		}
		while (mc.gameSettings.keyBindDhToggle.isPressed()) {
			cfg.enableRendering = !cfg.enableRendering;
			if (mc.ingameGUI != null) {
				mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(EnumChatFormatting.AQUA
						+ "[Distant Horizons] LOD rendering: " + (cfg.enableRendering ? "enabled" : "disabled")));
			}
		}
		while (mc.gameSettings.keyBindDhDebug.isPressed()) {
			cfg.debugRendering = (cfg.debugRendering + 1) % 4;
			renderer.configSerial++; // rebuild tiles with the new debug colors
			if (mc.ingameGUI != null) {
				String[] names = { "OFF", "SHOW_DETAIL", "SHOW_BLOCK_MATERIAL", "SHOW_HEIGHT" };
				mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(
						EnumChatFormatting.AQUA + "[Distant Horizons] Debug rendering: " + names[cfg.debugRendering]));
			}
		}
	}

	/** Vanilla fog is suppressed while DH rendering manages the horizon fade. */
	public static boolean isVanillaFogSuppressed(Minecraft mc) {
		if (mc == null || mc.gameSettings == null || mc.theWorld == null) {
			return false;
		}
		DistantHorizonsConfig cfg = mc.gameSettings.distantHorizonsConfig;
		return cfg.enableRendering && cfg.overrideVanillaGraphicsSettings && !cfg.enableVanillaFog
				&& cfg.rendererMode != DistantHorizonsConfig.RENDERER_DISABLED;
	}

	/** When LOD-only debug mode is active the native terrain layers are skipped. */
	public static boolean isLodOnlyMode(Minecraft mc) {
		if (mc == null || mc.gameSettings == null) {
			return false;
		}
		DistantHorizonsConfig cfg = mc.gameSettings.distantHorizonsConfig;
		return cfg.enableRendering && cfg.lodOnlyMode && cfg.rendererMode != DistantHorizonsConfig.RENDERER_DISABLED;
	}

	/** True when the LOD pass should run this frame. */
	public static boolean shouldRender(Minecraft mc) {
		if (mc == null || mc.gameSettings == null || mc.theWorld == null) {
			return false;
		}
		DistantHorizonsConfig cfg = mc.gameSettings.distantHorizonsConfig;
		return cfg.enableRendering && cfg.rendererMode != DistantHorizonsConfig.RENDERER_DISABLED;
	}
}
