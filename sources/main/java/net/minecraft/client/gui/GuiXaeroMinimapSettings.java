package net.minecraft.client.gui;

import java.util.Arrays;

import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The miscellaneous "Settings" page of the Xaero's Minimap config, ported from
 * the mod's own page: Show Compass, Show Border, Background Opacity, Map Update
 * Interval, Smooth Texture Filtering, Show Biome, Show The Minimap In The Pause
 * Menu Screens and Show The Minimap While The F3 Debug Screen Is Open.
 */
public class GuiXaeroMinimapSettings extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final XaeroMinimapConfig cfg;

	private static final int ID_COMPASS = 1;
	private static final int ID_BORDER = 2;
	private static final int ID_OPACITY = 3;
	private static final int ID_INTERVAL = 4;
	private static final int ID_SMOOTH = 5;
	private static final int ID_BIOME = 6;
	private static final int ID_IN_MENUS = 7;
	private static final int ID_DURING_DEBUG = 8;
	private static final int ID_RESET = 50;
	private static final int ID_DONE = 200;

	private String hoveredTooltip = null;

	public GuiXaeroMinimapSettings(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
		this.cfg = Minecraft.getMinecraft().gameSettings.xaeroMinimapConfig;
	}

	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 155;
		int y = 40;
		this.buttonList.add(new GuiButton(ID_COMPASS, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_BORDER, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiXaeroMinimapSlider(ID_OPACITY, x, y, 310,
				I18n.format("xaerominimap.option.backgroundOpacity"), 0.0F, 100.0F, 20,
				GuiXaeroMinimapSlider.FMT_PERCENT, (float) cfg.backgroundOpacity));
		y += 22;
		this.buttonList.add(new GuiXaeroMinimapSlider(ID_INTERVAL, x, y, 310,
				I18n.format("xaerominimap.option.updateInterval"), 50.0F, 2000.0F, 39,
				GuiXaeroMinimapSlider.FMT_MILLISECONDS, (float) cfg.updateInterval));
		y += 22;
		this.buttonList.add(new GuiButton(ID_SMOOTH, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_BIOME, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_IN_MENUS, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_DURING_DEBUG, x, y, 310, 20, ""));

		this.buttonList.add(new GuiButton(ID_RESET, this.width / 2 - 155, this.height - 27, 150, 20,
				I18n.format("xaerominimap.gui.reset")));
		this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 + 5, this.height - 27, 150, 20,
				I18n.format("gui.done")));
		updateButtons();
	}

	private void updateButtons() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			switch (btn.id) {
			case ID_COMPASS:
				btn.displayString = row("xaerominimap.option.showCompass", cfg.showCompass);
				break;
			case ID_BORDER:
				btn.displayString = row("xaerominimap.option.showBorder", cfg.showBorder);
				break;
			case ID_SMOOTH:
				btn.displayString = row("xaerominimap.option.smoothTextures", cfg.smoothTextures);
				break;
			case ID_BIOME:
				btn.displayString = row("xaerominimap.option.showBiome", cfg.showBiome);
				break;
			case ID_IN_MENUS:
				btn.displayString = row("xaerominimap.option.showInMenus", cfg.showInMenus);
				break;
			case ID_DURING_DEBUG:
				btn.displayString = row("xaerominimap.option.showDuringDebug", cfg.showDuringDebug);
				break;
			default:
				break;
			}
		}
	}

	private static String row(String key, boolean value) {
		return I18n.format(key) + ": " + GuiXaeroMinimap.valueBool(value);
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_COMPASS:
			cfg.showCompass = !cfg.showCompass;
			break;
		case ID_BORDER:
			cfg.showBorder = !cfg.showBorder;
			break;
		case ID_SMOOTH:
			cfg.smoothTextures = !cfg.smoothTextures;
			break;
		case ID_BIOME:
			cfg.showBiome = !cfg.showBiome;
			break;
		case ID_IN_MENUS:
			cfg.showInMenus = !cfg.showInMenus;
			break;
		case ID_DURING_DEBUG:
			cfg.showDuringDebug = !cfg.showDuringDebug;
			break;
		case ID_RESET:
			cfg.resetToDefaults();
			break;
		case ID_DONE:
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(this.parentGuiScreen);
			return;
		default:
			break;
		}
		updateButtons();
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj,
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.settingsTitle"), this.width / 2, 14,
				16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);

		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (!(btn instanceof GuiXaeroMinimapSlider)) {
				continue;
			}
			GuiXaeroMinimapSlider slider = (GuiXaeroMinimapSlider) btn;
			if (btn.id == ID_OPACITY) {
				cfg.backgroundOpacity = slider.getIntValue();
			} else if (btn.id == ID_INTERVAL) {
				cfg.updateInterval = slider.getIntValue();
			}
		}

		this.hoveredTooltip = null;
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.isMouseOver()) {
				this.hoveredTooltip = tooltipFor(btn.id);
				break;
			}
		}
		if (this.hoveredTooltip != null) {
			this.drawHoveringText(Arrays.asList(this.hoveredTooltip), mouseX, mouseY);
		}
	}

	private String tooltipFor(int id) {
		switch (id) {
		case ID_COMPASS:
			return I18n.format("xaerominimap.tooltip.showCompass");
		case ID_BORDER:
			return I18n.format("xaerominimap.tooltip.showBorder");
		case ID_OPACITY:
			return I18n.format("xaerominimap.tooltip.backgroundOpacity");
		case ID_INTERVAL:
			return I18n.format("xaerominimap.tooltip.updateInterval");
		case ID_SMOOTH:
			return I18n.format("xaerominimap.tooltip.smoothTextures");
		case ID_BIOME:
			return I18n.format("xaerominimap.tooltip.showBiome");
		case ID_IN_MENUS:
			return I18n.format("xaerominimap.tooltip.showInMenus");
		case ID_DURING_DEBUG:
			return I18n.format("xaerominimap.tooltip.showDuringDebug");
		default:
			return null;
		}
	}
}
