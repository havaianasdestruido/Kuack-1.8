package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The "Advanced Options" submenu of the Xaero's Minimap config screen: cave
 * maps (the mod's caveMaps mode and cave depth), the info plate, the options
 * button placement and the debug/profiler switches, plus a Reset to the
 * upstream defaults.
 */
public class GuiXaeroMinimapAdvanced extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final XaeroMinimapConfig cfg;

	private static final int ID_CAVE_MAPS = 1;
	private static final int ID_CAVE_DEPTH = 2;
	private static final int ID_INFO_PLATE = 3;
	private static final int ID_OPTIONS_BUTTON = 4;
	private static final int ID_WEATHER = 5;
	private static final int ID_CUSTOM_COLORS = 6;
	private static final int ID_PLAYER_ARROW = 7;
	private static final int ID_F3 = 8;
	private static final int ID_PROFILING = 9;
	private static final int ID_DEBUG_KEYS = 10;
	private static final int ID_BORDER = 11;
	private static final int ID_COMPASS = 12;
	private static final int ID_BG_OPACITY = 13;
	private static final int ID_SHOW_Y = 14;
	private static final int ID_OW_COORDS = 15;
	private static final int ID_HIDE_PUSHED = 16;
	private static final int ID_RESET = 50;
	private static final int ID_PREV = 51;
	private static final int ID_NEXT = 52;
	private static final int ID_DONE = 200;

	/** Rows that fit above the footer on the shortest supported window. */
	private static final int ROWS_PER_PAGE = 8;

	/**
	 * The settings shown on this screen, in display order. Paged like the Distant
	 * Horizons screen so every row stays readable at 240px tall windows instead
	 * of running off the bottom.
	 */
	private static final int[] ROWS = new int[] {
		ID_CAVE_MAPS, ID_CAVE_DEPTH, ID_INFO_PLATE, ID_OPTIONS_BUTTON,
		ID_WEATHER, ID_CUSTOM_COLORS, ID_PLAYER_ARROW, ID_BORDER,
		ID_COMPASS, ID_BG_OPACITY, ID_SHOW_Y, ID_OW_COORDS,
		ID_HIDE_PUSHED, ID_F3, ID_PROFILING, ID_DEBUG_KEYS
	};

	private int page = 0;

	private String hoveredTooltip = null;

	public GuiXaeroMinimapAdvanced(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
		this.cfg = Minecraft.getMinecraft().gameSettings.xaeroMinimapConfig;
	}

	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 155;

		int pages = pageCount();
		if (page >= pages) {
			page = 0;
		}
		int start = page * ROWS_PER_PAGE;
		int y = this.height < 300 ? 24 : 28;
		int step = this.height < 300 ? 19 : 21;
		for (int i = 0; i < ROWS_PER_PAGE && start + i < ROWS.length; ++i) {
			int id = ROWS[start + i];
			if (id == ID_CAVE_DEPTH) {
				this.buttonList.add(new GuiXaeroMinimapSlider(id, x, y, 310,
						I18n.format("xaerominimap.option.caveDepth"), 0.0F, 255.0F, 51,
						GuiXaeroMinimapSlider.FMT_INT, (float) cfg.caveDepth));
			} else if (id == ID_BG_OPACITY) {
				this.buttonList.add(new GuiXaeroMinimapSlider(id, x, y, 310,
						I18n.format("xaerominimap.option.backgroundOpacity"), 0.0F, 100.0F, 90,
						GuiXaeroMinimapSlider.FMT_PERCENT, (float) cfg.backgroundOpacity));
			} else {
				this.buttonList.add(new GuiButton(id, x, y, 310, 20, ""));
			}
			y += step;
		}

		int footer = this.height - 27;
		this.buttonList.add(new GuiButton(ID_PREV, this.width / 2 - 155, footer, 40, 20, "<"));
		this.buttonList.add(new GuiButton(ID_NEXT, this.width / 2 - 110, footer, 40, 20, ">"));
		this.buttonList.add(new GuiButton(ID_RESET, this.width / 2 - 65, footer, 100, 20,
				I18n.format("xaerominimap.gui.reset")));
		this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 + 40, footer, 115, 20,
				I18n.format("gui.done")));

		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.id == ID_PREV) {
				btn.enabled = page > 0;
			} else if (btn.id == ID_NEXT) {
				btn.enabled = page + 1 < pages;
			}
		}

		updateButtons();
	}

	private int pageCount() {
		return (ROWS.length + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE;
	}

	private void updateButtons() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			switch (btn.id) {
			case ID_CAVE_MAPS:
				btn.displayString = I18n.format("xaerominimap.option.caveMaps") + ": "
						+ GuiXaeroMinimapPresets.caveModeLabel(cfg.caveMaps);
				break;
			case ID_INFO_PLATE:
				btn.displayString = I18n.format("xaerominimap.option.showInfoPlate") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.showInfoPlate);
				break;
			case ID_OPTIONS_BUTTON:
				btn.displayString = I18n.format("xaerominimap.option.showOptionsButton") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.showOptionsButton);
				break;
			case ID_WEATHER:
				btn.displayString = I18n.format("xaerominimap.option.enforceWeather") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.enforceWeather);
				break;
			case ID_CUSTOM_COLORS:
				btn.displayString = I18n.format("xaerominimap.option.customColors") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.customColors);
				break;
			case ID_PLAYER_ARROW:
				btn.displayString = I18n.format("xaerominimap.option.alwaysShowPlayerArrow") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.alwaysShowPlayerArrow);
				break;
			case ID_F3:
				btn.displayString = I18n.format("xaerominimap.option.showF3Info") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.showF3Info);
				break;
			case ID_PROFILING:
				btn.displayString = I18n.format("xaerominimap.option.debugProfiling") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.debugProfiling);
				break;
			case ID_DEBUG_KEYS:
				btn.displayString = I18n.format("xaerominimap.option.enableDebugKeybindings") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.enableDebugKeybindings);
				break;
			case ID_BORDER:
				btn.displayString = I18n.format("xaerominimap.option.showMinimapBorder") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.showMinimapBorder);
				break;
			case ID_COMPASS:
				btn.displayString = I18n.format("xaerominimap.option.showNorthCompass") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.showNorthCompass);
				break;
			case ID_SHOW_Y:
				btn.displayString = I18n.format("xaerominimap.option.showYCoordinate") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.showYCoordinate);
				break;
			case ID_OW_COORDS:
				btn.displayString = I18n.format("xaerominimap.option.showOverworldCoordsInNether") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.showOverworldCoordsInNether);
				break;
			case ID_HIDE_PUSHED:
				btn.displayString = I18n.format("xaerominimap.option.hideEntitiesInPushedOutAreas") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.hideEntitiesInPushedOutAreas);
				break;
			default:
				break;
			}
			if (btn instanceof GuiXaeroMinimapSlider) {
				continue;
			}
			int textWidth = this.fontRendererObj.getStringWidth(btn.displayString == null ? "" : btn.displayString);
			btn.fontScale = textWidth > btn.width - 6 ? Math.max(0.6F, (float) (btn.width - 6) / textWidth) : 1.0F;
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_CAVE_MAPS:
			cfg.caveMaps = (cfg.caveMaps + 1) % 5;
			break;
		case ID_INFO_PLATE:
			cfg.showInfoPlate = !cfg.showInfoPlate;
			break;
		case ID_OPTIONS_BUTTON:
			cfg.showOptionsButton = !cfg.showOptionsButton;
			break;
		case ID_WEATHER:
			cfg.enforceWeather = !cfg.enforceWeather;
			break;
		case ID_CUSTOM_COLORS:
			cfg.customColors = !cfg.customColors;
			break;
		case ID_PLAYER_ARROW:
			cfg.alwaysShowPlayerArrow = !cfg.alwaysShowPlayerArrow;
			break;
		case ID_F3:
			cfg.showF3Info = !cfg.showF3Info;
			break;
		case ID_PROFILING:
			cfg.debugProfiling = !cfg.debugProfiling;
			break;
		case ID_DEBUG_KEYS:
			cfg.enableDebugKeybindings = !cfg.enableDebugKeybindings;
			break;
		case ID_BORDER:
			cfg.showMinimapBorder = !cfg.showMinimapBorder;
			break;
		case ID_COMPASS:
			cfg.showNorthCompass = !cfg.showNorthCompass;
			break;
		case ID_SHOW_Y:
			cfg.showYCoordinate = !cfg.showYCoordinate;
			break;
		case ID_OW_COORDS:
			cfg.showOverworldCoordsInNether = !cfg.showOverworldCoordsInNether;
			break;
		case ID_HIDE_PUSHED:
			cfg.hideEntitiesInPushedOutAreas = !cfg.hideEntitiesInPushedOutAreas;
			break;
		case ID_PREV:
			if (page > 0) {
				--page;
			}
			initGui();
			return;
		case ID_NEXT:
			if (page + 1 < pageCount()) {
				++page;
			}
			initGui();
			return;
		case ID_RESET:
			cfg.resetToDefaults();
			initGui();
			return;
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
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.advancedTitle"), this.width / 2, 8, 16777215);
		this.drawString(this.fontRendererObj, (page + 1) + " / " + pageCount(),
				this.width / 2 + 130, this.height - 21, 0xFFAAAAAA);
		super.drawScreen(mouseX, mouseY, partialTicks);

		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn instanceof GuiXaeroMinimapSlider && btn.id == ID_CAVE_DEPTH) {
				cfg.caveDepth = (int) Math.round(((GuiXaeroMinimapSlider) btn).value);
			} else if (btn instanceof GuiXaeroMinimapSlider && btn.id == ID_BG_OPACITY) {
				cfg.backgroundOpacity = (int) Math.round(((GuiXaeroMinimapSlider) btn).value);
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
			GuiXaeroMinimapTooltip.draw(this, this.fontRendererObj, mouseX, mouseY, this.hoveredTooltip);
		}
	}

	private String tooltipFor(int id) {
		switch (id) {
		case ID_CAVE_MAPS:
			return I18n.format("xaerominimap.tooltip.caveMaps");
		case ID_CAVE_DEPTH:
			return I18n.format("xaerominimap.tooltip.caveDepth");
		case ID_INFO_PLATE:
			return I18n.format("xaerominimap.tooltip.showInfoPlate");
		case ID_OPTIONS_BUTTON:
			return I18n.format("xaerominimap.tooltip.showOptionsButton");
		case ID_WEATHER:
			return I18n.format("xaerominimap.tooltip.enforceWeather");
		case ID_CUSTOM_COLORS:
			return I18n.format("xaerominimap.tooltip.customColors");
		case ID_PLAYER_ARROW:
			return I18n.format("xaerominimap.tooltip.alwaysShowPlayerArrow");
		case ID_F3:
			return I18n.format("xaerominimap.tooltip.showF3Info");
		case ID_PROFILING:
			return I18n.format("xaerominimap.tooltip.debugProfiling");
		case ID_DEBUG_KEYS:
			return I18n.format("xaerominimap.tooltip.enableDebugKeybindings");
		case ID_BORDER:
			return I18n.format("xaerominimap.tooltip.showMinimapBorder");
		case ID_COMPASS:
			return I18n.format("xaerominimap.tooltip.showNorthCompass");
		case ID_BG_OPACITY:
			return I18n.format("xaerominimap.tooltip.backgroundOpacity");
		case ID_SHOW_Y:
			return I18n.format("xaerominimap.tooltip.showYCoordinate");
		case ID_OW_COORDS:
			return I18n.format("xaerominimap.tooltip.showOverworldCoordsInNether");
		case ID_HIDE_PUSHED:
			return I18n.format("xaerominimap.tooltip.hideEntitiesInPushedOutAreas");
		case ID_RESET:
			return I18n.format("xaerominimap.tooltip.reset");
		default:
			return null;
		}
	}
}
