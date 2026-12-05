package net.minecraft.client.gui;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The "Entity Radar Settings" submenu of the Xaero's Minimap config screen,
 * ported from the upstream submenu: the radar master switch plus the hostile
 * texture, dangerous-mob flames, cave-mode, flower and item toggles.
 */
public class GuiXaeroMinimapEntityRadar extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final XaeroMinimapConfig cfg;

	private static final int ID_RADAR = 1;
	private static final int ID_HOSTILE_RED = 2;
	private static final int ID_FLAMES = 3;
	private static final int ID_CAVE = 4;
	private static final int ID_FLOWERS = 5;
	private static final int ID_ITEMS = 6;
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
		this.buttonList.add(new GuiButton(ID_RADAR, x, y, 310, 20, ""));
		y += 24;
		this.buttonList.add(new GuiButton(ID_HOSTILE_RED, x, y, 310, 20, ""));
		y += 24;
		this.buttonList.add(new GuiButton(ID_FLAMES, x, y, 310, 20, ""));
		y += 24;
		this.buttonList.add(new GuiButton(ID_CAVE, x, y, 310, 20, ""));
		y += 24;
		this.buttonList.add(new GuiButton(ID_FLOWERS, x, y, 310, 20, ""));
		y += 24;
		this.buttonList.add(new GuiButton(ID_ITEMS, x, y, 310, 20, ""));
		this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 - 100, this.height - 27, 200, 20,
				I18n.format("gui.done")));
		updateButtons();
	}

	private void updateButtons() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			switch (btn.id) {
			case ID_RADAR:
				btn.displayString = I18n.format("xaerominimap.option.entityRadar") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.entityRadar);
				break;
			case ID_HOSTILE_RED:
				btn.displayString = I18n.format("xaerominimap.option.hostileMobsRedTextures") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.hostileMobsRedTextures);
				break;
			case ID_FLAMES:
				btn.displayString = I18n.format("xaerominimap.option.showFlamesOnDangerousMobs") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.showFlamesOnDangerousMobs);
				break;
			case ID_CAVE:
				btn.displayString = I18n.format("xaerominimap.option.entityRadarInCaveMode") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.entityRadarInCaveMode);
				break;
			case ID_FLOWERS:
				btn.displayString = I18n.format("xaerominimap.option.showFlowers") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.entityRadarShowFlowers);
				break;
			case ID_ITEMS:
				btn.displayString = I18n.format("xaerominimap.option.showItems") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.entityRadarShowItems);
				break;
			default:
				break;
			}
			btn.enabled = true;
			int textWidth = this.fontRendererObj.getStringWidth(btn.displayString == null ? "" : btn.displayString);
			btn.fontScale = textWidth > btn.width - 6 ? Math.max(0.6F, (float) (btn.width - 6) / textWidth) : 1.0F;
		}
		// the sub-options are meaningless with the radar off, but stay clickable
		// so a user can pre-configure them; they just dim their value
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_RADAR:
			cfg.entityRadar = !cfg.entityRadar;
			break;
		case ID_HOSTILE_RED:
			cfg.hostileMobsRedTextures = !cfg.hostileMobsRedTextures;
			break;
		case ID_FLAMES:
			cfg.showFlamesOnDangerousMobs = !cfg.showFlamesOnDangerousMobs;
			break;
		case ID_CAVE:
			cfg.entityRadarInCaveMode = !cfg.entityRadarInCaveMode;
			break;
		case ID_FLOWERS:
			cfg.entityRadarShowFlowers = !cfg.entityRadarShowFlowers;
			break;
		case ID_ITEMS:
			cfg.entityRadarShowItems = !cfg.entityRadarShowItems;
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
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.entityRadarTitle"), this.width / 2, 12,
				16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);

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
		case ID_RADAR:
			return I18n.format("xaerominimap.tooltip.entityRadar");
		case ID_HOSTILE_RED:
			return I18n.format("xaerominimap.tooltip.hostileMobsRedTextures");
		case ID_FLAMES:
			return I18n.format("xaerominimap.tooltip.showFlamesOnDangerousMobs");
		case ID_CAVE:
			return I18n.format("xaerominimap.tooltip.entityRadarInCaveMode");
		case ID_FLOWERS:
			return I18n.format("xaerominimap.tooltip.showFlowers");
		case ID_ITEMS:
			return I18n.format("xaerominimap.tooltip.showItems");
		default:
			return null;
		}
	}
}
