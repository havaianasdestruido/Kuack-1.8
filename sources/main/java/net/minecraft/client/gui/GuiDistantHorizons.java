package net.minecraft.client.gui;

import java.io.IOException;

import net.lax1dude.eaglercraft.v1_8.DistantHorizonsSettings;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.EnumChatFormatting;

/** Native settings screens for the engine's Distant Horizons-style terrain extension. */
public class GuiDistantHorizons extends GuiScreen {
	private static final int PAGE_MAIN = -1;
	private static final int PAGE_GENERAL = 0;
	private static final int PAGE_GRAPHICS = 1;
	private static final int PAGE_QUALITY = 2;
	private static final int PAGE_ADVANCED = 3;
	private static final int PAGE_MULTIPLAYER = 4;
	private static final int[] PAGES = { PAGE_GENERAL, PAGE_GRAPHICS, PAGE_QUALITY, PAGE_ADVANCED, PAGE_MULTIPLAYER };
	private static final String[] PAGE_KEYS = { "general", "graphics", "quality", "advanced", "multiplayer" };

	private final GuiScreen parentScreen;
	private final GameSettings settings;
	private int page = PAGE_MAIN;

	public GuiDistantHorizons(GuiScreen parentScreen, GameSettings settings) {
		this.parentScreen = parentScreen;
		this.settings = settings;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		if (this.page == PAGE_MAIN) {
			for (int i = 0; i < DistantHorizonsSettings.PRESET_COUNT; ++i) {
				int x = this.width / 2 - 155 + (i % 2) * 160;
				int y = 46 + (i / 2) * 24;
				if (i == DistantHorizonsSettings.PRESET_COUNT - 1) {
					x = this.width / 2 - 75;
				}
				this.buttonList.add(new GuiButton(10 + i, x, y, 150, 20, ""));
			}
			for (int i = 0; i < PAGES.length; ++i) {
				int x = this.width / 2 - 155 + (i % 2) * 160;
				int y = 128 + (i / 2) * 24;
				if (i == PAGES.length - 1) {
					x = this.width / 2 - 75;
				}
				this.buttonList.add(new GuiButton(30 + i, x, y, 150, 20,
						I18n.format("options.distantHorizons.category." + PAGE_KEYS[i])));
			}
			this.buttonList.add(new GuiButton(200, this.width / 2 - 100, this.height - 28, 200, 20,
					I18n.format("gui.done")));
		} else {
			if (this.page == PAGE_GENERAL || this.page == PAGE_GRAPHICS) {
				this.buttonList.add(new GuiButton(100, this.width / 2 - 155, 58, 310, 20, ""));
				this.buttonList.add(new GuiButton(110, this.width / 2 - 155, 84, 150, 20, "-"));
				this.buttonList.add(new GuiButton(111, this.width / 2 + 5, 84, 150, 20, "+"));
			}
			if (this.page == PAGE_QUALITY) {
				this.buttonList.add(new GuiButton(120, this.width / 2 - 155, 58, 310, 20, ""));
			}
			if (this.page == PAGE_MULTIPLAYER) {
				this.buttonList.add(new GuiButton(140, this.width / 2 - 155, 58, 310, 20, ""));
			}
			if (this.page == PAGE_ADVANCED) {
				this.buttonList.add(new GuiButton(130, this.width / 2 - 155, 58, 310, 20,
						I18n.format("options.distantHorizons.rebuild")));
			}
			this.buttonList.add(new GuiButton(190, this.width / 2 - 100, this.height - 28, 95, 20,
					I18n.format("gui.back")));
			this.buttonList.add(new GuiButton(200, this.width / 2 + 5, this.height - 28, 95, 20,
					I18n.format("gui.done")));
		}
		this.updateButtonLabels();
	}

	private void updateButtonLabels() {
		for (int i = 0; i < DistantHorizonsSettings.PRESET_COUNT; ++i) {
			GuiButton button = this.findButton(10 + i);
			if (button != null) {
				String name = I18n.format("options.distantHorizons.preset." + DistantHorizonsSettings.getPresetKey(i));
				button.displayString = i == this.settings.distantHorizonsPreset
						? EnumChatFormatting.GREEN + "> " + name + " <" : name;
			}
		}
		GuiButton enable = this.findButton(100);
		if (enable != null) {
			enable.displayString = I18n.format("options.distantHorizons.enabled") + ": "
					+ I18n.format(this.settings.distantHorizonsEnabled ? "options.on" : "options.off");
		}
		GuiButton quality = this.findButton(120);
		if (quality != null) {
			quality.displayString = I18n.format("options.distantHorizons.buildBudget", Integer.valueOf(this.settings.distantHorizonsBuildBudget));
		}
		GuiButton multiplayer = this.findButton(140);
		if (multiplayer != null) {
			multiplayer.displayString = I18n.format("options.distantHorizons.multiplayer") + ": "
					+ I18n.format(this.settings.distantHorizonsMultiplayer ? "options.on" : "options.off");
		}
	}

	private GuiButton findButton(int id) {
		for (int i = 0; i < this.buttonList.size(); ++i) {
			GuiButton button = (GuiButton) this.buttonList.get(i);
			if (button.id == id) {
				return button;
			}
		}
		return null;
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		if (button.id == 200) {
			this.settings.saveOptions();
			this.mc.displayGuiScreen(this.parentScreen);
			return;
		}
		if (button.id == 190) {
			this.page = PAGE_MAIN;
			this.initGui();
			return;
		}
		if (this.page == PAGE_MAIN) {
			if (button.id >= 10 && button.id < 10 + DistantHorizonsSettings.PRESET_COUNT) {
				DistantHorizonsSettings.applyPreset(this.settings, button.id - 10);
				this.refreshRenderer();
				this.settings.saveOptions();
				this.updateButtonLabels();
			} else if (button.id >= 30 && button.id < 30 + PAGES.length) {
				this.page = PAGES[button.id - 30];
				this.initGui();
			}
			return;
		}
		if (button.id == 100) {
			this.settings.distantHorizonsEnabled = !this.settings.distantHorizonsEnabled;
			if (this.settings.distantHorizonsEnabled && this.settings.distantHorizonsExtraDistance == 0) {
				this.settings.distantHorizonsExtraDistance = 8;
			}
			this.settings.distantHorizonsPreset = DistantHorizonsSettings.PRESET_CUSTOM;
			this.changedSetting();
		} else if (button.id == 110 || button.id == 111) {
			int adjustment = button.id == 110 ? -1 : 1;
			this.settings.distantHorizonsExtraDistance = Math.max(0,
					Math.min(16, this.settings.distantHorizonsExtraDistance + adjustment));
			this.settings.distantHorizonsEnabled = this.settings.distantHorizonsExtraDistance > 0;
			this.settings.distantHorizonsPreset = DistantHorizonsSettings.PRESET_CUSTOM;
			this.changedSetting();
		} else if (button.id == 120) {
			this.settings.distantHorizonsBuildBudget = this.settings.distantHorizonsBuildBudget >= 8 ? 1
					: this.settings.distantHorizonsBuildBudget + 1;
			this.settings.distantHorizonsPreset = DistantHorizonsSettings.PRESET_CUSTOM;
			this.changedSetting();
		} else if (button.id == 130) {
			this.refreshRenderer();
			this.settings.saveOptions();
		} else if (button.id == 140) {
			this.settings.distantHorizonsMultiplayer = !this.settings.distantHorizonsMultiplayer;
			this.settings.distantHorizonsPreset = DistantHorizonsSettings.PRESET_CUSTOM;
			this.changedSetting();
		}
	}

	private void changedSetting() {
		this.refreshRenderer();
		this.settings.saveOptions();
		this.updateButtonLabels();
	}

	private void refreshRenderer() {
		if (this.mc != null && this.mc.renderGlobal != null && this.mc.theWorld != null) {
			this.mc.renderGlobal.loadRenderers();
		}
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		String title = this.page == PAGE_MAIN ? I18n.format("options.distantHorizons.title")
				: I18n.format("options.distantHorizons.category." + PAGE_KEYS[this.page]);
		this.drawCenteredString(this.fontRendererObj, title, this.width / 2, 12, 16777215);
		if (this.page == PAGE_MAIN) {
			String status = I18n.format("options.distantHorizons.status",
					I18n.format("options.distantHorizons.preset." + DistantHorizonsSettings.getPresetKey(this.settings.distantHorizonsPreset)),
					Integer.valueOf(this.settings.distantHorizonsExtraDistance));
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + status, this.width / 2, 27, 10526880);
		} else if (this.page == PAGE_GENERAL || this.page == PAGE_GRAPHICS) {
			this.drawCenteredString(this.fontRendererObj,
					I18n.format("options.distantHorizons.distance", Integer.valueOf(this.settings.distantHorizonsExtraDistance)),
					this.width / 2, 111, 10526880);
			this.drawCenteredString(this.fontRendererObj,
					I18n.format("options.distantHorizons.distanceNote", Integer.valueOf(this.settings.renderDistanceChunks + this.settings.distantHorizonsExtraDistance)),
					this.width / 2, 125, 10526880);
		} else if (this.page == PAGE_QUALITY) {
			this.drawCenteredString(this.fontRendererObj,
					I18n.format("options.distantHorizons.qualityNote"), this.width / 2, 90, 10526880);
		} else if (this.page == PAGE_ADVANCED) {
			this.drawCenteredString(this.fontRendererObj,
					I18n.format("options.distantHorizons.advancedNote"), this.width / 2, 90, 10526880);
		} else if (this.page == PAGE_MULTIPLAYER) {
			this.drawCenteredString(this.fontRendererObj,
					I18n.format("options.distantHorizons.multiplayerNote"), this.width / 2, 90, 10526880);
		}
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
