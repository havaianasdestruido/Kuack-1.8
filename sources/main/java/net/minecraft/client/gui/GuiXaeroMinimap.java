package net.minecraft.client.gui;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.analytics.GoogleAnalytics;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapAPI;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The main "Xaero's Minimap" config screen. This is the port of the mod's
 * minimap settings page: Minimap ON/OFF, Position, Size, Zoom, Shape, Rotating
 * Minimap, Show Coordinates, Show Chunk Grid, Show Slime Chunks and Cave Mode,
 * with the Entity Radar, Waypoints, Settings and Debug submenus behind their
 * own buttons. Hovering a row shows its tooltip like the mod's config UI.
 *
 * <p>
 * The layout mirrors {@code GuiDistantHorizons} on purpose: the two ports are
 * configured the same way, so a player who learned one screen knows the other.
 */
public class GuiXaeroMinimap extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final XaeroMinimapConfig cfg;

	private static final int ID_ENABLED = 1;
	private static final int ID_POSITION = 2;
	private static final int ID_SIZE = 3;
	private static final int ID_ZOOM = 4;
	private static final int ID_SHAPE = 5;
	private static final int ID_ROTATING = 6;
	private static final int ID_COORDS = 7;
	private static final int ID_CHUNK_GRID = 8;
	private static final int ID_SLIME = 9;
	private static final int ID_CAVE_MODE = 10;

	private static final int ID_ENTITY_RADAR = 50;
	private static final int ID_WAYPOINTS = 51;
	private static final int ID_SETTINGS = 52;
	private static final int ID_DEBUG = 53;
	private static final int ID_ABOUT = 54;
	private static final int ID_RESET = 55;
	private static final int ID_DONE = 200;

	private String hoveredTooltip = null;

	public GuiXaeroMinimap(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
		this.cfg = Minecraft.getMinecraft().gameSettings.xaeroMinimapConfig;
	}

	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 155;
		int y = this.height < 260 ? 28 : 30;
		int step = this.height < 260 ? 20 : 22;

		this.buttonList.add(new GuiButton(ID_ENABLED, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_POSITION, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiXaeroMinimapSlider(ID_SIZE, x, y, 310,
				I18n.format("xaerominimap.option.size"), 48.0F, 240.0F, 24, GuiXaeroMinimapSlider.FMT_INT,
				(float) cfg.size));
		y += step;
		this.buttonList.add(new GuiButton(ID_ZOOM, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_SHAPE, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_ROTATING, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_COORDS, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_CHUNK_GRID, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_SLIME, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_CAVE_MODE, x, y, 310, 20, ""));

		// three submenu entries across one row, then Reset/About/Done
		int rowY = this.height - 52;
		this.buttonList.add(new GuiButton(ID_ENTITY_RADAR, this.width / 2 - 155, rowY, 100, 20,
				I18n.format("xaerominimap.gui.entityRadar")));
		this.buttonList.add(new GuiButton(ID_WAYPOINTS, this.width / 2 - 50, rowY, 100, 20,
				I18n.format("xaerominimap.gui.waypoints")));
		this.buttonList.add(new GuiButton(ID_SETTINGS, this.width / 2 + 55, rowY, 100, 20,
				I18n.format("xaerominimap.gui.settings")));
		// the second row holds four 75 wide buttons: Debug, About, Reset, Done
		int row2Y = this.height - 27;
		int bx = this.width / 2 - 155;
		this.buttonList.add(new GuiButton(ID_DEBUG, bx, row2Y, 75, 20, I18n.format("xaerominimap.gui.debug")));
		this.buttonList.add(new GuiButton(ID_ABOUT, bx + 79, row2Y, 75, 20,
				I18n.format("xaerominimap.gui.about")));
		this.buttonList.add(new GuiButton(ID_RESET, bx + 158, row2Y, 75, 20,
				I18n.format("xaerominimap.gui.reset")));
		this.buttonList.add(new GuiButton(ID_DONE, bx + 235, row2Y, 75, 20, I18n.format("gui.done")));

		updateButtons();
		fitButtonLabels();
	}

	/**
	 * Long labels in some languages would be clipped by the button texture, so
	 * shrink those few labels instead of cutting them off.
	 */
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

	private void updateButtons() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			switch (btn.id) {
			case ID_ENABLED:
				btn.displayString = I18n.format("xaerominimap.option.enabled") + ": " + valueBool(cfg.enabled);
				break;
			case ID_POSITION:
				btn.displayString = I18n.format("xaerominimap.option.position") + ": " + positionLabel(cfg.position);
				break;
			case ID_ZOOM:
				btn.displayString = I18n.format("xaerominimap.option.zoom") + ": "
						+ zoomLabel(cfg.zoom);
				break;
			case ID_SHAPE:
				btn.displayString = I18n.format("xaerominimap.option.shape") + ": "
						+ I18n.format(cfg.isCircular() ? "xaerominimap.value.circle" : "xaerominimap.value.square");
				break;
			case ID_ROTATING:
				btn.displayString = I18n.format("xaerominimap.option.rotating") + ": " + valueBool(cfg.rotating);
				break;
			case ID_COORDS:
				btn.displayString = I18n.format("xaerominimap.option.showCoordinates") + ": "
						+ valueBool(cfg.showCoordinates);
				break;
			case ID_CHUNK_GRID:
				btn.displayString = I18n.format("xaerominimap.option.showChunkGrid") + ": "
						+ valueBool(cfg.showChunkGrid);
				break;
			case ID_SLIME:
				btn.displayString = I18n.format("xaerominimap.option.showSlimeChunks") + ": "
						+ valueBool(cfg.showSlimeChunks);
				break;
			case ID_CAVE_MODE:
				btn.displayString = I18n.format("xaerominimap.option.caveMode") + ": " + valueBool(cfg.caveMode);
				break;
			default:
				break;
			}
		}
		fitButtonLabels();
	}

	public static String valueBool(boolean value) {
		return I18n.format(value ? "xaerominimap.value.on" : "xaerominimap.value.off");
	}

	public static String positionLabel(int position) {
		switch (position) {
		case XaeroMinimapConfig.POS_TOP_RIGHT:
			return I18n.format("xaerominimap.value.position.topRight");
		case XaeroMinimapConfig.POS_BOTTOM_LEFT:
			return I18n.format("xaerominimap.value.position.bottomLeft");
		case XaeroMinimapConfig.POS_BOTTOM_RIGHT:
			return I18n.format("xaerominimap.value.position.bottomRight");
		case XaeroMinimapConfig.POS_TOP_LEFT:
		default:
			return I18n.format("xaerominimap.value.position.topLeft");
		}
	}

	public static String zoomLabel(int zoom) {
		switch (zoom) {
		case XaeroMinimapConfig.ZOOM_HALF:
			return I18n.format("xaerominimap.value.zoom.half");
		case XaeroMinimapConfig.ZOOM_DOUBLE:
			return I18n.format("xaerominimap.value.zoom.double");
		case XaeroMinimapConfig.ZOOM_NORMAL:
		default:
			return I18n.format("xaerominimap.value.zoom.normal");
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_ENABLED:
			cfg.enabled = !cfg.enabled;
			if (!cfg.enabled) {
				XaeroMinimapAPI.releaseTexture(this.mc);
			}
			break;
		case ID_POSITION:
			cfg.position = (cfg.position + 1) % XaeroMinimapConfig.POS_COUNT;
			break;
		case ID_ZOOM:
			cfg.zoom = (cfg.zoom + 1) % 3;
			break;
		case ID_SHAPE:
			cfg.shape = cfg.isCircular() ? XaeroMinimapConfig.SHAPE_SQUARE : XaeroMinimapConfig.SHAPE_CIRCLE;
			break;
		case ID_ROTATING:
			cfg.rotating = !cfg.rotating;
			break;
		case ID_COORDS:
			cfg.showCoordinates = !cfg.showCoordinates;
			break;
		case ID_CHUNK_GRID:
			cfg.showChunkGrid = !cfg.showChunkGrid;
			break;
		case ID_SLIME:
			cfg.showSlimeChunks = !cfg.showSlimeChunks;
			break;
		case ID_CAVE_MODE:
			cfg.caveMode = !cfg.caveMode;
			break;
		case ID_ENTITY_RADAR:
			GoogleAnalytics.logEvent("open_xaero_minimap_entity_radar");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapEntityRadar(this));
			return;
		case ID_WAYPOINTS:
			GoogleAnalytics.logEvent("open_xaero_minimap_waypoints");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapWaypoints(this));
			return;
		case ID_SETTINGS:
			GoogleAnalytics.logEvent("open_xaero_minimap_settings");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapSettings(this));
			return;
		case ID_DEBUG:
			GoogleAnalytics.logEvent("open_xaero_minimap_debug");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapDebug(this));
			return;
		case ID_ABOUT:
			GoogleAnalytics.logEvent("open_xaero_minimap_about");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapAbout(this));
			return;
		case ID_RESET:
			cfg.resetToDefaults();
			XaeroMinimapAPI.releaseTexture(this.mc);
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
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.title"), this.width / 2, 10, 16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);

		// the size slider writes straight into the config
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.id == ID_SIZE && btn instanceof GuiXaeroMinimapSlider) {
				cfg.size = ((GuiXaeroMinimapSlider) btn).getIntValue();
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
			drawTooltip(mouseX, mouseY, this.hoveredTooltip);
		}
	}

	private String tooltipFor(int id) {
		switch (id) {
		case ID_ENABLED:
			return I18n.format("xaerominimap.tooltip.enabled");
		case ID_POSITION:
			return I18n.format("xaerominimap.tooltip.position");
		case ID_SIZE:
			return I18n.format("xaerominimap.tooltip.size");
		case ID_ZOOM:
			return I18n.format("xaerominimap.tooltip.zoom");
		case ID_SHAPE:
			return I18n.format("xaerominimap.tooltip.shape");
		case ID_ROTATING:
			return I18n.format("xaerominimap.tooltip.rotating");
		case ID_COORDS:
			return I18n.format("xaerominimap.tooltip.showCoordinates");
		case ID_CHUNK_GRID:
			return I18n.format("xaerominimap.tooltip.showChunkGrid");
		case ID_SLIME:
			return I18n.format("xaerominimap.tooltip.showSlimeChunks");
		case ID_CAVE_MODE:
			return I18n.format("xaerominimap.tooltip.caveMode");
		case ID_ENTITY_RADAR:
			return I18n.format("xaerominimap.tooltip.entityRadar");
		case ID_WAYPOINTS:
			return I18n.format("xaerominimap.tooltip.waypoints");
		case ID_SETTINGS:
			return I18n.format("xaerominimap.tooltip.settings");
		case ID_DEBUG:
			return I18n.format("xaerominimap.tooltip.debug");
		case ID_ABOUT:
			return I18n.format("xaerominimap.tooltip.about");
		case ID_RESET:
			return I18n.format("xaerominimap.tooltip.reset");
		default:
			return null;
		}
	}

	@SuppressWarnings("unchecked")
	protected void drawTooltip(int mouseX, int mouseY, String text) {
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
