package net.minecraft.client.gui;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.analytics.GoogleAnalytics;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The main "Xaero's Minimap" config screen, ported from the upstream mod's
 * settings menu: Enable Minimap, Minimap Position, Size, Opacity, Scale,
 * Rotation, the Coordinates submenu, the Entity Radar / Waypoints / Chunk Grid
 * submenus, Advanced Options and the Minimap Presets. Hovering a row shows its
 * tooltip like the mod's own config UI.
 */
public class GuiXaeroMinimap extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final XaeroMinimapConfig cfg;

	private static final int ID_ENABLE = 1;
	private static final int ID_POSITION = 2;
	private static final int ID_SIZE = 3;
	private static final int ID_OPACITY = 4;
	private static final int ID_SCALE = 5;
	private static final int ID_SHAPE = 6;
	private static final int ID_ROTATE = 7;
	private static final int ID_NORTH = 8;
	private static final int ID_COORDS = 9;

	private static final int ID_RADAR = 50;
	private static final int ID_WAYPOINTS = 51;
	private static final int ID_GRID = 52;
	private static final int ID_PRESETS = 53;
	private static final int ID_ADVANCED = 54;
	private static final int ID_DONE = 200;

	private String hoveredTooltip = null;

	public GuiXaeroMinimap(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
		this.cfg = Minecraft.getMinecraft().gameSettings.xaeroMinimapConfig;
	}

	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 155;
		int y = this.height < 300 ? 24 : 28;
		int step = this.height < 300 ? 19 : 21;

		this.buttonList.add(new GuiButton(ID_ENABLE, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_POSITION, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_SIZE, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiXaeroMinimapSlider(ID_OPACITY, x, y, 310,
				I18n.format("xaerominimap.option.minimapOpacity"), 10.0F, 100.0F, 90,
				GuiXaeroMinimapSlider.FMT_PERCENT, (float) cfg.minimapOpacity));
		y += step;
		this.buttonList.add(new GuiXaeroMinimapSlider(ID_SCALE, x, y, 310,
				I18n.format("xaerominimap.option.minimapScale"), 25.0F, 100.0F, 75,
				GuiXaeroMinimapSlider.FMT_PERCENT, (float) cfg.minimapScale));
		y += step;
		this.buttonList.add(new GuiButton(ID_SHAPE, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_ROTATE, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_NORTH, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_COORDS, x, y, 310, 20, ""));

		// submenus share two rows of three, above the Done row
		int row1 = this.height - 50;
		int row2 = this.height - 26;
		int w = 100;
		int gap = 5;
		int left = this.width / 2 - (w * 3 + gap * 2) / 2;
		this.buttonList.add(new GuiButton(ID_RADAR, left, row1, w, 20,
				I18n.format("xaerominimap.gui.entityRadar")));
		this.buttonList.add(new GuiButton(ID_WAYPOINTS, left + w + gap, row1, w, 20,
				I18n.format("xaerominimap.gui.waypoints")));
		this.buttonList.add(new GuiButton(ID_GRID, left + (w + gap) * 2, row1, w, 20,
				I18n.format("xaerominimap.gui.chunkGrid")));
		this.buttonList.add(new GuiButton(ID_PRESETS, left, row2, w, 20,
				I18n.format("xaerominimap.gui.presets")));
		this.buttonList.add(new GuiButton(ID_ADVANCED, left + w + gap, row2, w, 20,
				I18n.format("xaerominimap.gui.advanced")));
		this.buttonList.add(new GuiButton(ID_DONE, left + (w + gap) * 2, row2, w, 20,
				I18n.format("gui.done")));

		updateButtons();
	}

	private void updateButtons() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			switch (btn.id) {
			case ID_ENABLE:
				btn.displayString = I18n.format("xaerominimap.option.enableMinimap") + ": "
						+ valueBool(cfg.enableMinimap);
				break;
			case ID_POSITION:
				btn.displayString = I18n.format("xaerominimap.option.minimapPosition") + ": "
						+ I18n.format(cfg.minimapAtTopRight ? "xaerominimap.value.topRight"
								: "xaerominimap.value.topLeft");
				break;
			case ID_SIZE:
				btn.displayString = I18n.format("xaerominimap.option.minimapSize") + ": "
						+ GuiXaeroMinimapPresets.sizeLabel(cfg.minimapSize);
				break;
			case ID_SHAPE:
				btn.displayString = I18n.format("xaerominimap.option.minimapShape") + ": "
						+ I18n.format(cfg.minimapShape == XaeroMinimapConfig.SHAPE_SQUARE
								? "xaerominimap.value.square"
								: "xaerominimap.value.circle");
				break;
			case ID_ROTATE:
				btn.displayString = I18n.format("xaerominimap.option.rotateMinimap") + ": "
						+ valueBool(cfg.rotateMinimap);
				break;
			case ID_NORTH:
				btn.displayString = I18n.format("xaerominimap.option.keepNorthUp") + ": "
						+ valueBool(cfg.keepNorthUp);
				break;
			case ID_COORDS:
				btn.displayString = I18n.format("xaerominimap.option.coordinatesMode") + ": "
						+ GuiXaeroMinimapPresets.coordsLabel(cfg.coordinatesMode);
				break;
			default:
				break;
			}
		}
		fitButtonLabels();
	}

	/** Shrinks labels that would overflow their button (long translations). */
	private void fitButtonLabels() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn instanceof GuiXaeroMinimapSlider || btn.displayString == null
					|| btn.displayString.length() == 0) {
				continue;
			}
			int textWidth = this.fontRendererObj.getStringWidth(btn.displayString);
			if (textWidth > btn.width - 6) {
				float scale = (float) (btn.width - 6) / (float) textWidth;
				btn.fontScale = scale < 0.6F ? 0.6F : scale;
			} else {
				btn.fontScale = 1.0F;
			}
		}
	}

	public static String valueBool(boolean value) {
		return I18n.format(value ? "xaerominimap.value.on" : "xaerominimap.value.off");
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_ENABLE:
			cfg.enableMinimap = !cfg.enableMinimap;
			break;
		case ID_POSITION:
			cfg.minimapAtTopRight = !cfg.minimapAtTopRight;
			break;
		case ID_SIZE:
			cfg.minimapSize = (cfg.minimapSize + 1) % 3;
			break;
		case ID_SHAPE:
			cfg.minimapShape = (cfg.minimapShape + 1) % 2;
			break;
		case ID_ROTATE:
			cfg.rotateMinimap = !cfg.rotateMinimap;
			if (cfg.rotateMinimap) {
				cfg.keepNorthUp = false;
			}
			break;
		case ID_NORTH:
			cfg.keepNorthUp = !cfg.keepNorthUp;
			if (cfg.keepNorthUp) {
				cfg.rotateMinimap = false;
			}
			break;
		case ID_COORDS:
			cfg.coordinatesMode = (cfg.coordinatesMode + 1) % 3;
			break;
		case ID_RADAR:
			GoogleAnalytics.logEvent("open_xaero_minimap_entity_radar");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapEntityRadar(this));
			return;
		case ID_WAYPOINTS:
			GoogleAnalytics.logEvent("open_xaero_minimap_waypoints");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapWaypoints(this));
			return;
		case ID_GRID:
			GoogleAnalytics.logEvent("open_xaero_minimap_chunk_grid");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapChunkGrid(this));
			return;
		case ID_PRESETS:
			GoogleAnalytics.logEvent("open_xaero_minimap_presets");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapPresets(this));
			return;
		case ID_ADVANCED:
			GoogleAnalytics.logEvent("open_xaero_minimap_advanced");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapAdvanced(this));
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
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.title"), this.width / 2, 8, 16777215);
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
			drawTooltip(mouseX, mouseY, this.hoveredTooltip);
		}

		// sliders write straight through to the config
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn instanceof GuiXaeroMinimapSlider) {
				int v = (int) Math.round(((GuiXaeroMinimapSlider) btn).value);
				if (btn.id == ID_OPACITY) {
					cfg.minimapOpacity = v;
				} else if (btn.id == ID_SCALE) {
					cfg.minimapScale = v;
				}
			}
		}
	}

	private String tooltipFor(int id) {
		switch (id) {
		case ID_ENABLE:
			return I18n.format("xaerominimap.tooltip.enableMinimap");
		case ID_POSITION:
			return I18n.format("xaerominimap.tooltip.minimapPosition");
		case ID_SIZE:
			return I18n.format("xaerominimap.tooltip.minimapSize");
		case ID_OPACITY:
			return I18n.format("xaerominimap.tooltip.minimapOpacity");
		case ID_SCALE:
			return I18n.format("xaerominimap.tooltip.minimapScale");
		case ID_SHAPE:
			return I18n.format("xaerominimap.tooltip.minimapShape");
		case ID_ROTATE:
			return I18n.format("xaerominimap.tooltip.rotateMinimap");
		case ID_NORTH:
			return I18n.format("xaerominimap.tooltip.keepNorthUp");
		case ID_COORDS:
			return I18n.format("xaerominimap.tooltip.coordinatesMode");
		case ID_RADAR:
			return I18n.format("xaerominimap.tooltip.entityRadar");
		case ID_WAYPOINTS:
			return I18n.format("xaerominimap.tooltip.waypoints");
		case ID_GRID:
			return I18n.format("xaerominimap.tooltip.chunkGridMenu");
		case ID_PRESETS:
			return I18n.format("xaerominimap.tooltip.presets");
		case ID_ADVANCED:
			return I18n.format("xaerominimap.tooltip.advanced");
		default:
			return null;
		}
	}

	@SuppressWarnings("unchecked")
	private void drawTooltip(int mouseX, int mouseY, String text) {
		List<String> lines = this.fontRendererObj.listFormattedStringToWidth(text, 300);
		int w = 0;
		for (int i = 0; i < lines.size(); ++i) {
			int lw = this.fontRendererObj.getStringWidth(lines.get(i));
			if (lw > w) {
				w = lw;
			}
		}
		int x = mouseX + 12;
		int y = mouseY - 12;
		if (x + w + 8 > this.width) {
			x = this.width - w - 8;
		}
		if (y < 4) {
			y = 4;
		}
		int h = lines.size() * 10 + 8;
		drawRect(x - 3, y - 3, x + w + 3, y + h - 3, 0xF0100010);
		for (int i = 0; i < lines.size(); ++i) {
			this.drawString(this.fontRendererObj, lines.get(i), x, y + i * 10, 0xFFFFFF);
		}
	}
}
