package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.analytics.GoogleAnalytics;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.DistantHorizonsSettings;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.EnumChatFormatting;

/**
 * Distant Horizons world-generator submenu.
 *
 * <p>Mirrors the actual mod's world-generator category: the generator plan
 * (overworld / nether / end), the chunk-generator mode, and the world-gen
 * progress toggle. In EaglercraftX the client always runs with seed {@code 0L},
 * so LOD geometry is sourced from loaded chunks rather than a client-side
 * generator; these values select which dimension's data is used when building
 * LODs.
 */
public class GuiDistantHorizonsWorldGenScreen extends GuiScreen {

	private static final int BTN_DONE = 200;
	private static final int BTN_GEN_PLAN = 30;
	private static final int BTN_GEN_MODE = 31;
	private static final int BTN_SHOW_PROGRESS = 32;

	private final GuiScreen parentGuiScreen;
	private final GameSettings guiGameSettings;
	private final DistantHorizonsSettings dh;

	public GuiDistantHorizonsWorldGenScreen(GuiScreen parentScreenIn, GameSettings gameSettingsIn) {
		this.parentGuiScreen = parentScreenIn;
		this.guiGameSettings = gameSettingsIn;
		this.dh = gameSettingsIn.distantHorizons;
	}

	@Override
	public void initGui() {
		this.screenTitle = I18n.format("distantHorizons.title.worldGen");
		this.buttonList.clear();

		int cx = this.width / 2 - 150;
		int cy = 60;
		int step = 26;
		int w = 300;

		this.buttonList.add(new GuiOptionButton(BTN_GEN_PLAN, cx, cy, w, 20,
				I18n.format("distantHorizons.worldGen.generatorPlan") + ": "
						+ EnumChatFormatting.GRAY + genPlanLabel()));
		this.buttonList.add(new GuiOptionButton(BTN_GEN_MODE, cx, cy + step, w, 20,
				I18n.format("distantHorizons.worldGen.chunkGeneratorMode") + ": "
						+ EnumChatFormatting.GRAY + genModeLabel()));
		this.buttonList.add(new GuiOptionButton(BTN_SHOW_PROGRESS, cx, cy + step * 2, w, 20,
				toggleLabel("distantHorizons.worldGen.showProgress", this.dh.showWorldGenProgress)));

		this.buttonList.add(new GuiButton(BTN_DONE, this.width / 2 - 100, this.height - 27,
				I18n.format("gui.done")));
	}

	private String toggleLabel(String key, boolean value) {
		return I18n.format(key) + ": "
				+ EnumChatFormatting.GRAY + (value ? I18n.format("options.on") : I18n.format("options.off"));
	}

	private String genPlanLabel() {
		switch (this.dh.generatorPlan) {
			case 0: return I18n.format("distantHorizons.worldGen.plan.overworld");
			case 1: return I18n.format("distantHorizons.worldGen.plan.nether");
			default: return I18n.format("distantHorizons.worldGen.plan.end");
		}
	}

	private String genModeLabel() {
		switch (this.dh.chunkGeneratorMode) {
			case 0: return I18n.format("distantHorizons.worldGen.mode.dataDriven");
			case 1: return I18n.format("distantHorizons.worldGen.mode.generation");
			default: return I18n.format("distantHorizons.worldGen.mode.custom");
		}
	}

	@Override
	protected void actionPerformed(GuiButton parGuiButton) {
		if (!parGuiButton.enabled) {
			return;
		}
		if (parGuiButton.id == BTN_DONE) {
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(this.parentGuiScreen);
		} else if (parGuiButton.id == BTN_GEN_PLAN) {
			this.dh.generatorPlan = (this.dh.generatorPlan + 1) % 3;
			GoogleAnalytics.logEvent("cycle_distant_horizons_worldgen", "generatorPlan",
					Integer.valueOf(this.dh.generatorPlan));
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == BTN_GEN_MODE) {
			this.dh.chunkGeneratorMode = (this.dh.chunkGeneratorMode + 1) % 3;
			GoogleAnalytics.logEvent("cycle_distant_horizons_worldgen", "chunkGeneratorMode",
					Integer.valueOf(this.dh.chunkGeneratorMode));
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == BTN_SHOW_PROGRESS) {
			this.dh.showWorldGenProgress = !this.dh.showWorldGenProgress;
			this.mc.gameSettings.saveOptions();
			this.initGui();
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, this.screenTitle, this.width / 2, 12, 16777215);

		int boxLeft = this.width / 2 - 155;
		int boxRight = this.width / 2 + 155;
		int boxTop = 144;
		int boxBottom = this.height - 34;
		if (boxBottom - boxTop >= 46) {
			this.drawRect(boxLeft, boxTop, boxRight, boxBottom, -1073741824);
			this.drawHorizontalLine(boxLeft, boxRight - 1, boxTop, -6250336);
			this.drawHorizontalLine(boxLeft, boxRight - 1, boxBottom - 1, -6250336);
			this.drawVerticalLine(boxLeft, boxTop, boxBottom - 1, -6250336);
			this.drawVerticalLine(boxRight - 1, boxTop, boxBottom - 1, -6250336);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

}
