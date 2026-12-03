package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.analytics.GoogleAnalytics;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.DistantHorizonsSettings;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.EnumChatFormatting;

/**
 * Distant Horizons performance / threading submenu.
 *
 * <p>Mirrors the actual mod's thread preset screen: preset buttons
 * (Minimal / Low / Balanced / Aggressive / Whole CPU / Custom) plus a slider
 * for the LOD build work budget. TeaVM has no real threads, so the thread
 * values configure the LOD builder's per-frame work budget instead of spawning
 * threads.
 */
public class GuiDistantHorizonsPerformanceScreen extends GuiScreen {

	private static final int BTN_PRESET_BASE = 10;
	private static final int BTN_DONE = 200;
	private static final int SLIDER_THREADS = 40;

	private final GuiScreen parentGuiScreen;
	private final GameSettings guiGameSettings;
	private final DistantHorizonsSettings dh;
	private final GuiButton[] presetButtons = new GuiButton[DistantHorizonsSettings.EDhApiThreadPreset.values().length];

	public GuiDistantHorizonsPerformanceScreen(GuiScreen parentScreenIn, GameSettings gameSettingsIn) {
		this.parentGuiScreen = parentScreenIn;
		this.guiGameSettings = gameSettingsIn;
		this.dh = gameSettingsIn.distantHorizons;
	}

	@Override
	public void initGui() {
		this.screenTitle = I18n.format("distantHorizons.title.performance");
		this.buttonList.clear();

		int startY = 44;
		int rowStep = 24;
		DistantHorizonsSettings.EDhApiThreadPreset[] presets = DistantHorizonsSettings.EDhApiThreadPreset.values();
		for (int i = 0; i < presets.length; ++i) {
			int x = this.width / 2 - 155 + (i % 2) * 160;
			int y = startY + (i >> 1) * rowStep;
			int w = 150;
			if (i == presets.length - 1 && (presets.length % 2) == 1) {
				x = this.width / 2 - 100;
				w = 200;
			}
			GuiButton btn = new GuiButton(BTN_PRESET_BASE + i, x, y, w, 20, "");
			this.presetButtons[i] = btn;
			this.buttonList.add(btn);
		}

		this.updatePresetButtons();

		// LOD distance slider.
		this.buttonList.add(new GuiOptionButton(SLIDER_THREADS, this.width / 2 - 150, startY + rowStep * 3 + 10,
				300, 20,
				I18n.format("distantHorizons.perf.lodDistance", this.dh.lodChunkRenderDistanceRadius)));

		this.buttonList.add(new GuiButton(BTN_DONE, this.width / 2 - 100, this.height - 27,
				I18n.format("gui.done")));
	}

	private void updatePresetButtons() {
		DistantHorizonsSettings.EDhApiThreadPreset[] presets = DistantHorizonsSettings.EDhApiThreadPreset.values();
		DistantHorizonsSettings.EDhApiThreadPreset active = this.dh.threadPreset;
		for (int i = 0; i < presets.length; ++i) {
			if (this.presetButtons[i] != null) {
				String label = DistantHorizonsSettings.threadPresetDisplayName(presets[i]);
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
			DistantHorizonsSettings.EDhApiThreadPreset[] presets = DistantHorizonsSettings.EDhApiThreadPreset.values();
			DistantHorizonsSettings.EDhApiThreadPreset preset = presets[idx];
			GoogleAnalytics.logEvent("apply_distant_horizons_performance", "preset", preset.name());
			this.dh.applyThreadPreset(preset, Runtime.getRuntime().availableProcessors());
			this.mc.gameSettings.saveOptions();
			this.updatePresetButtons();
		} else if (parGuiButton.id == SLIDER_THREADS) {
			// Cycle the LOD distance through common values.
			int[] steps = { 8, 16, 24, 32, 48, 64, 96, 128 };
			int cur = this.dh.lodChunkRenderDistanceRadius;
			int next = cur;
			for (int i = 0; i < steps.length; ++i) {
				if (steps[i] == cur) {
					next = steps[(i + 1) % steps.length];
					break;
				}
			}
			this.dh.lodChunkRenderDistanceRadius = next;
			this.dh.qualityPreset = DistantHorizonsSettings.EDhApiQualityPreset.CUSTOM;
			this.mc.gameSettings.saveOptions();
			this.initGui();
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, this.screenTitle, this.width / 2, 12, 16777215);

		String current = I18n.format("distantHorizons.performance.current",
				DistantHorizonsSettings.threadPresetDisplayName(this.dh.threadPreset));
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
