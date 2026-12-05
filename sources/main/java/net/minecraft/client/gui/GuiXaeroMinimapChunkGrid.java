package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The "Chunk Grid" submenu of the Xaero's Minimap config screen, ported from
 * the mod's Chunk Grid settings tab: the grid master switch, Eyeline mode and
 * the colour / opacity / scale of the grid lines.
 */
public class GuiXaeroMinimapChunkGrid extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final XaeroMinimapConfig cfg;

	private static final int ID_GRID = 1;
	private static final int ID_EYELINE = 2;
	private static final int ID_COLOR = 3;
	private static final int ID_OPACITY = 4;
	private static final int ID_SCALE = 5;
	private static final int ID_DONE = 200;

	private String hoveredTooltip = null;

	public GuiXaeroMinimapChunkGrid(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
		this.cfg = Minecraft.getMinecraft().gameSettings.xaeroMinimapConfig;
	}

	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 155;
		int y = 44;
		this.buttonList.add(new GuiButton(ID_GRID, x, y, 310, 20, ""));
		y += 26;
		this.buttonList.add(new GuiButton(ID_EYELINE, x, y, 310, 20, ""));
		y += 26;
		this.buttonList.add(new GuiButton(ID_COLOR, x, y, 310, 20, ""));
		y += 26;
		this.buttonList.add(new GuiXaeroMinimapSlider(ID_OPACITY, x, y, 310,
				I18n.format("xaerominimap.option.gridOpacity"), 10.0F, 100.0F, 18, GuiXaeroMinimapSlider.FMT_PERCENT,
				(float) cfg.chunkGridOpacity));
		y += 26;
		this.buttonList.add(new GuiXaeroMinimapSlider(ID_SCALE, x, y, 310,
				I18n.format("xaerominimap.option.gridScale"), 25.0F, 100.0F, 15, GuiXaeroMinimapSlider.FMT_PERCENT,
				(float) cfg.chunkGridScale));
		this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 - 100, this.height - 27, 200, 20,
				I18n.format("gui.done")));
		updateButtons();
	}

	private void updateButtons() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			switch (btn.id) {
			case ID_GRID:
				btn.displayString = I18n.format("xaerominimap.option.chunkGrid") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.chunkGrid);
				break;
			case ID_EYELINE:
				btn.displayString = I18n.format("xaerominimap.option.chunkGridEyeline") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.chunkGridEyeline);
				break;
			case ID_COLOR:
				btn.displayString = I18n.format("xaerominimap.option.gridColor") + ": "
						+ colorLabel(cfg.chunkGridColor);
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

	private static String colorLabel(int idx) {
		String[] keys = new String[] { "xaerominimap.value.gridColor.black", "xaerominimap.value.gridColor.white",
				"xaerominimap.value.gridColor.yellow", "xaerominimap.value.gridColor.red",
				"xaerominimap.value.gridColor.blue", "xaerominimap.value.gridColor.green" };
		return I18n.format(idx >= 0 && idx < keys.length ? keys[idx] : keys[0]);
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_GRID:
			cfg.chunkGrid = !cfg.chunkGrid;
			break;
		case ID_EYELINE:
			cfg.chunkGridEyeline = !cfg.chunkGridEyeline;
			break;
		case ID_COLOR:
			cfg.chunkGridColor = (cfg.chunkGridColor + 1) % 6;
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
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.chunkGridTitle"), this.width / 2, 14, 16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);

		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn instanceof GuiXaeroMinimapSlider) {
				int v = (int) Math.round(((GuiXaeroMinimapSlider) btn).value);
				if (btn.id == ID_OPACITY) {
					cfg.chunkGridOpacity = v;
				} else if (btn.id == ID_SCALE) {
					cfg.chunkGridScale = v;
				}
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
		case ID_GRID:
			return I18n.format("xaerominimap.tooltip.chunkGrid");
		case ID_EYELINE:
			return I18n.format("xaerominimap.tooltip.chunkGridEyeline");
		case ID_COLOR:
			return I18n.format("xaerominimap.tooltip.gridColor");
		case ID_OPACITY:
			return I18n.format("xaerominimap.tooltip.gridOpacity");
		case ID_SCALE:
			return I18n.format("xaerominimap.tooltip.gridScale");
		default:
			return null;
		}
	}
}
