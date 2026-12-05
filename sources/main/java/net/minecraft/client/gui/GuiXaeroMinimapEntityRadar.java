package net.minecraft.client.gui;

import java.util.Arrays;

import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The "Entity Radar Settings" submenu of the Xaero's Minimap config screen,
 * ported from the mod's own radar page: Show Entities, Show Hostile Entities,
 * Show Passive Entities, Show Items, Show Other Players, Entity Radar Range and
 * Show Entity Radar Icons.
 */
public class GuiXaeroMinimapEntityRadar extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final XaeroMinimapConfig cfg;

	private static final int ID_SHOW_ENTITIES = 1;
	private static final int ID_HOSTILE = 2;
	private static final int ID_PASSIVE = 3;
	private static final int ID_ITEMS = 4;
	private static final int ID_PLAYERS = 5;
	private static final int ID_RANGE = 6;
	private static final int ID_ICONS = 7;
	private static final int ID_RESET = 50;
	private static final int ID_DONE = 200;

	private String hoveredTooltip = null;

	public GuiXaeroMinimapEntityRadar(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
		this.cfg = Minecraft.getMinecraft().gameSettings.xaeroMinimapConfig;
	}

	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 155;
		int y = 40;
		this.buttonList.add(new GuiButton(ID_SHOW_ENTITIES, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_HOSTILE, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_PASSIVE, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_ITEMS, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_PLAYERS, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiXaeroMinimapSlider(ID_RANGE, x, y, 310,
				I18n.format("xaerominimap.option.entityRadarRange"), 16.0F, 128.0F, 14,
				GuiXaeroMinimapSlider.FMT_BLOCKS, (float) cfg.entityRadarRange));
		y += 22;
		this.buttonList.add(new GuiButton(ID_ICONS, x, y, 310, 20, ""));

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
			case ID_SHOW_ENTITIES:
				btn.displayString = row("xaerominimap.option.showEntities", cfg.showEntities);
				break;
			case ID_HOSTILE:
				btn.displayString = row("xaerominimap.option.showHostileEntities", cfg.showHostileEntities);
				break;
			case ID_PASSIVE:
				btn.displayString = row("xaerominimap.option.showPassiveEntities", cfg.showPassiveEntities);
				break;
			case ID_ITEMS:
				btn.displayString = row("xaerominimap.option.showItems", cfg.showItems);
				break;
			case ID_PLAYERS:
				btn.displayString = row("xaerominimap.option.showPlayers", cfg.showPlayers);
				break;
			case ID_ICONS:
				btn.displayString = row("xaerominimap.option.entityIcons", cfg.entityIcons);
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
		case ID_SHOW_ENTITIES:
			cfg.showEntities = !cfg.showEntities;
			break;
		case ID_HOSTILE:
			cfg.showHostileEntities = !cfg.showHostileEntities;
			break;
		case ID_PASSIVE:
			cfg.showPassiveEntities = !cfg.showPassiveEntities;
			break;
		case ID_ITEMS:
			cfg.showItems = !cfg.showItems;
			break;
		case ID_PLAYERS:
			cfg.showPlayers = !cfg.showPlayers;
			break;
		case ID_ICONS:
			cfg.entityIcons = !cfg.entityIcons;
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
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.entityRadarTitle"), this.width / 2, 14,
				16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);

		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.id == ID_RANGE && btn instanceof GuiXaeroMinimapSlider) {
				cfg.entityRadarRange = ((GuiXaeroMinimapSlider) btn).getIntValue();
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
		case ID_SHOW_ENTITIES:
			return I18n.format("xaerominimap.tooltip.showEntities");
		case ID_HOSTILE:
			return I18n.format("xaerominimap.tooltip.showHostileEntities");
		case ID_PASSIVE:
			return I18n.format("xaerominimap.tooltip.showPassiveEntities");
		case ID_ITEMS:
			return I18n.format("xaerominimap.tooltip.showItems");
		case ID_PLAYERS:
			return I18n.format("xaerominimap.tooltip.showPlayers");
		case ID_RANGE:
			return I18n.format("xaerominimap.tooltip.entityRadarRange");
		case ID_ICONS:
			return I18n.format("xaerominimap.tooltip.entityIcons");
		default:
			return null;
		}
	}
}
