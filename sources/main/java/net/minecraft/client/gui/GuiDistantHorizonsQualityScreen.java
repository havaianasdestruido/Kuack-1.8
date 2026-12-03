package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.analytics.GoogleAnalytics;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.DistantHorizonsSettings;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.EnumChatFormatting;

/**
 * Distant Horizons quality settings submenu.
 *
 * <p>Mirrors the actual mod's quality preset screen: a row of preset buttons
 * (Minimum / Low / Medium / High / Extreme / Custom) plus toggles for the
 * quality fields the presets control. Picking a preset applies its values and
 * re-saves options; toggling a field individually moves the preset to Custom.
 */
public class GuiDistantHorizonsQualityScreen extends GuiScreen {

	private static final int BTN_PRESET_BASE = 10;
	private static final int BTN_DONE = 200;

	private final GuiScreen parentGuiScreen;
	private final GameSettings guiGameSettings;
	private final DistantHorizonsSettings dh;
	private final GuiButton[] presetButtons = new GuiButton[DistantHorizonsSettings.EDhApiQualityPreset.values().length];

	public GuiDistantHorizonsQualityScreen(GuiScreen parentScreenIn, GameSettings gameSettingsIn) {
		this.parentGuiScreen = parentScreenIn;
		this.guiGameSettings = gameSettingsIn;
		this.dh = gameSettingsIn.distantHorizons;
	}

	@Override
	public void initGui() {
		this.screenTitle = I18n.format("distantHorizons.title.quality");
		this.buttonList.clear();

		int startY = 44;
		int rowStep = 24;
		DistantHorizonsSettings.EDhApiQualityPreset[] presets = DistantHorizonsSettings.EDhApiQualityPreset.values();
		for (int i = 0; i < presets.length; ++i) {
			int x = this.width / 2 - 155 + (i % 2) * 160;
			int y = startY + (i >> 1) * rowStep;
			int w = 150;
			GuiButton btn = new GuiButton(BTN_PRESET_BASE + i, x, y, w, 20, "");
			this.presetButtons[i] = btn;
			this.buttonList.add(btn);
		}

		this.updatePresetButtons();

		// Individual quality toggles below the preset row.
		int ty = startY + ((presets.length + 1) >> 1) * rowStep + 8;
		this.buttonList.add(new GuiOptionButton(30, this.width / 2 - 155, ty, 150, 20,
				toggleLabel("distantHorizons.quality.ssao", this.dh.enableSsao)));
		this.buttonList.add(new GuiOptionButton(31, this.width / 2 + 5, ty, 150, 20,
				toggleLabel("distantHorizons.quality.antiAliasing", this.dh.enableAntiAliasing)));
		this.buttonList.add(new GuiOptionButton(32, this.width / 2 - 155, ty + 24, 150, 20,
				toggleLabel("distantHorizons.quality.caveCulling", this.dh.enableCaveCulling)));
		this.buttonList.add(new GuiOptionButton(33, this.width / 2 + 5, ty + 24, 150, 20,
				toggleLabel("distantHorizons.quality.ditherFade", this.dh.ditherDhFade)));
		this.buttonList.add(new GuiOptionButton(34, this.width / 2 - 155, ty + 48, 150, 20,
				toggleLabel("distantHorizons.quality.cloudRendering", this.dh.enableCloudRendering)));
		this.buttonList.add(new GuiOptionButton(35, this.width / 2 + 5, ty + 48, 150, 20,
				toggleLabel("distantHorizons.quality.multiLayerClouds", this.dh.enableMultiLayerClouds)));

		this.buttonList.add(new GuiButton(BTN_DONE, this.width / 2 - 100, this.height - 27,
				I18n.format("gui.done")));
	}

	private String toggleLabel(String key, boolean value) {
		return I18n.format(key) + ": "
				+ EnumChatFormatting.GRAY + (value ? I18n.format("options.on") : I18n.format("options.off"));
	}

	private void updatePresetButtons() {
		DistantHorizonsSettings.EDhApiQualityPreset[] presets = DistantHorizonsSettings.EDhApiQualityPreset.values();
		DistantHorizonsSettings.EDhApiQualityPreset active = this.dh.qualityPreset;
		for (int i = 0; i < presets.length; ++i) {
			if (this.presetButtons[i] != null) {
				String label = DistantHorizonsSettings.qualityPresetDisplayName(presets[i]);
				if (presets[i] == active) {
					this.presetButtons[i].displayString = EnumChatFormatting.GREEN + "> " + label + " <";
				} else {
					this.presetButtons[i].displayString = label;
				}
			}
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
		} else if (parGuiButton.id >= BTN_PRESET_BASE
				&& parGuiButton.id < BTN_PRESET_BASE + this.presetButtons.length) {
			int idx = parGuiButton.id - BTN_PRESET_BASE;
			DistantHorizonsSettings.EDhApiQualityPreset[] presets = DistantHorizonsSettings.EDhApiQualityPreset.values();
			DistantHorizonsSettings.EDhApiQualityPreset preset = presets[idx];
			GoogleAnalytics.logEvent("apply_distant_horizons_quality", "preset", preset.name());
			this.dh.applyQualityPreset(preset);
			this.mc.gameSettings.saveOptions();
			this.updatePresetButtons();
			this.initGui(); // refresh toggle labels
		} else if (parGuiButton.id == 30) {
			this.dh.enableSsao = !this.dh.enableSsao;
			this.dh.qualityPreset = DistantHorizonsSettings.EDhApiQualityPreset.CUSTOM;
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == 31) {
			this.dh.enableAntiAliasing = !this.dh.enableAntiAliasing;
			this.dh.qualityPreset = DistantHorizonsSettings.EDhApiQualityPreset.CUSTOM;
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == 32) {
			this.dh.enableCaveCulling = !this.dh.enableCaveCulling;
			this.dh.qualityPreset = DistantHorizonsSettings.EDhApiQualityPreset.CUSTOM;
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == 33) {
			this.dh.ditherDhFade = !this.dh.ditherDhFade;
			this.dh.qualityPreset = DistantHorizonsSettings.EDhApiQualityPreset.CUSTOM;
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == 34) {
			this.dh.enableCloudRendering = !this.dh.enableCloudRendering;
			this.dh.qualityPreset = DistantHorizonsSettings.EDhApiQualityPreset.CUSTOM;
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == 35) {
			this.dh.enableMultiLayerClouds = !this.dh.enableMultiLayerClouds;
			this.dh.qualityPreset = DistantHorizonsSettings.EDhApiQualityPreset.CUSTOM;
			this.mc.gameSettings.saveOptions();
			this.initGui();
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, this.screenTitle, this.width / 2, 12, 16777215);

		String current = I18n.format("distantHorizons.quality.current",
				DistantHorizonsSettings.qualityPresetDisplayName(this.dh.qualityPreset));
		this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + current, this.width / 2, 26,
				10526880);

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
