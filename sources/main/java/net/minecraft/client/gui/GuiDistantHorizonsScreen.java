package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.analytics.GoogleAnalytics;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.DistantHorizonsSettings;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.EnumChatFormatting;

/**
 * Distant Horizons (DH) configuration screen.
 *
 * <p>This is the top-level DH menu, modelled on the actual mod's classic config
 * GUI: a title, a set of category buttons that each open a submenu, and a Done
 * button. It follows the same patterns as {@link GuiVideoSettings} and
 * {@link GuiPerformancePresets}, stays TeaVM-compatible (no threads, no
 * reflection), and persists every value through
 * {@link GameSettings#writeOptions()} / {@link GameSettings#loadOptions(byte[])}.
 */
public class GuiDistantHorizonsScreen extends GuiScreen {

	private static final int BTN_QUALITY = 1;
	private static final int BTN_PERFORMANCE = 2;
	private static final int BTN_FOG = 3;
	private static final int BTN_WORLD_GEN = 4;
	private static final int BTN_DONE = 200;

	private final GuiScreen parentGuiScreen;
	private final GameSettings guiGameSettings;
	private final DistantHorizonsSettings dh;

	public GuiDistantHorizonsScreen(GuiScreen parentScreenIn, GameSettings gameSettingsIn) {
		this.parentGuiScreen = parentScreenIn;
		this.guiGameSettings = gameSettingsIn;
		this.dh = gameSettingsIn.distantHorizons;
	}

	@Override
	public void initGui() {
		this.screenTitle = I18n.format("distantHorizons.title");
		this.buttonList.clear();

		int cx = this.width / 2 - 100;
		int cy = 60;
		int step = 26;

		this.buttonList.add(new GuiButton(BTN_QUALITY, cx, cy, 200, 20,
				I18n.format("distantHorizons.category.quality")));
		this.buttonList.add(new GuiButton(BTN_PERFORMANCE, cx, cy + step, 200, 20,
				I18n.format("distantHorizons.category.performance")));
		this.buttonList.add(new GuiButton(BTN_FOG, cx, cy + step * 2, 200, 20,
				I18n.format("distantHorizons.category.fog")));
		this.buttonList.add(new GuiButton(BTN_WORLD_GEN, cx, cy + step * 3, 200, 20,
				I18n.format("distantHorizons.category.worldGen")));

		this.buttonList.add(new GuiButton(BTN_DONE, this.width / 2 - 100, this.height - 27,
				I18n.format("gui.done")));
	}

	@Override
	protected void actionPerformed(GuiButton parGuiButton) {
		if (!parGuiButton.enabled) {
			return;
		}
		if (parGuiButton.id == BTN_DONE) {
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(this.parentGuiScreen);
		} else if (parGuiButton.id == BTN_QUALITY) {
			GoogleAnalytics.logEvent("open_distant_horizons", "category", "quality");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiDistantHorizonsQualityScreen(this, this.guiGameSettings));
		} else if (parGuiButton.id == BTN_PERFORMANCE) {
			GoogleAnalytics.logEvent("open_distant_horizons", "category", "performance");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiDistantHorizonsPerformanceScreen(this, this.guiGameSettings));
		} else if (parGuiButton.id == BTN_FOG) {
			GoogleAnalytics.logEvent("open_distant_horizons", "category", "fog");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiDistantHorizonsFogScreen(this, this.guiGameSettings));
		} else if (parGuiButton.id == BTN_WORLD_GEN) {
			GoogleAnalytics.logEvent("open_distant_horizons", "category", "worldGen");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiDistantHorizonsWorldGenScreen(this, this.guiGameSettings));
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, this.screenTitle, this.width / 2, 15, 16777215);

		String enabled = EnumChatFormatting.GREEN + I18n.format("options.on")
				+ EnumChatFormatting.GRAY + " / " + EnumChatFormatting.RED + I18n.format("options.off");
		String state = I18n.format("distantHorizons.enabled", new Object[] {
				this.dh.enableRendering ? I18n.format("options.on") : I18n.format("options.off") });
		this.drawCenteredString(this.fontRendererObj, state, this.width / 2, 36, 10526880);

		int boxLeft = this.width / 2 - 110;
		int boxRight = this.width / 2 + 110;
		int boxTop = 48;
		int boxBottom = this.height - 42;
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
