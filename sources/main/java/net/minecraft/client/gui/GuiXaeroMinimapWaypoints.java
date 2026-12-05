package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapWaypoints;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The "Waypoints" submenu of the Xaero's Minimap config screen, ported from
 * the upstream waypoint settings: the minimap/world visibility switches, the
 * waypoint scale and the render-distance limit, plus the two waypoint manager
 * pages (create/remove waypoints and pick their colour) that the upstream
 * world map normally provides.
 */
public class GuiXaeroMinimapWaypoints extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final XaeroMinimapConfig cfg;

	private static final int ID_ENABLE = 1;
	private static final int ID_ON_MINIMAP = 2;
	private static final int ID_COORDS = 3;
	private static final int ID_IN_WORLD = 4;
	private static final int ID_SCALE = 5;
	private static final int ID_LIMIT = 6;
	private static final int ID_DISTANCE = 7;
	private static final int ID_DEBUG = 8;

	private static final int ID_CREATE = 50;
	private static final int ID_MANAGE = 51;
	private static final int ID_DONE = 200;

	private String hoveredTooltip = null;

	public GuiXaeroMinimapWaypoints(GuiScreen parentScreenIn) {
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
		this.buttonList.add(new GuiButton(ID_ON_MINIMAP, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_COORDS, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_IN_WORLD, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiXaeroMinimapSlider(ID_SCALE, x, y, 310,
				I18n.format("xaerominimap.option.waypointScale"), 25.0F, 100.0F, 75,
				GuiXaeroMinimapSlider.FMT_PERCENT, (float) cfg.waypointScale));
		y += step;
		this.buttonList.add(new GuiButton(ID_LIMIT, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiXaeroMinimapSlider(ID_DISTANCE, x, y, 310,
				I18n.format("xaerominimap.option.waypointRenderDistance"), 16.0F, 4096.0F, 64,
				GuiXaeroMinimapSlider.FMT_BLOCKS, (float) cfg.waypointRenderDistance));
		y += step;
		this.buttonList.add(new GuiButton(ID_DEBUG, x, y, 310, 20, ""));

		this.buttonList.add(new GuiButton(ID_CREATE, this.width / 2 - 155, this.height - 50, 150, 20,
				I18n.format("xaerominimap.gui.createWaypoint")));
		this.buttonList.add(new GuiButton(ID_MANAGE, this.width / 2 + 5, this.height - 50, 150, 20,
				I18n.format("xaerominimap.gui.manageWaypoints")));
		this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 - 100, this.height - 26, 200, 20,
				I18n.format("gui.done")));
		updateButtons();
	}

	private void updateButtons() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			switch (btn.id) {
			case ID_ENABLE:
				btn.displayString = I18n.format("xaerominimap.option.enableWaypoints") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.enableWaypoints);
				break;
			case ID_ON_MINIMAP:
				btn.displayString = I18n.format("xaerominimap.option.showWaypointsOnMinimap") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.showWaypointsOnMinimap);
				break;
			case ID_COORDS:
				btn.displayString = I18n.format("xaerominimap.option.showWaypointCoordinatesOnMinimap") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.showWaypointCoordsOnMinimap);
				break;
			case ID_IN_WORLD:
				btn.displayString = I18n.format("xaerominimap.option.showWaypointsInWorld") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.showWaypointsInWorld);
				break;
			case ID_LIMIT:
				btn.displayString = I18n.format("xaerominimap.option.limitWaypointRenderDistance") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.limitWaypointRenderDistance);
				break;
			case ID_DEBUG:
				btn.displayString = I18n.format("xaerominimap.option.debugWaypointsMode") + ": "
						+ GuiXaeroMinimap.valueBool(cfg.debugWaypointsMode);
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
		case ID_ENABLE:
			cfg.enableWaypoints = !cfg.enableWaypoints;
			break;
		case ID_ON_MINIMAP:
			cfg.showWaypointsOnMinimap = !cfg.showWaypointsOnMinimap;
			break;
		case ID_COORDS:
			cfg.showWaypointCoordsOnMinimap = !cfg.showWaypointCoordsOnMinimap;
			break;
		case ID_IN_WORLD:
			cfg.showWaypointsInWorld = !cfg.showWaypointsInWorld;
			break;
		case ID_LIMIT:
			cfg.limitWaypointRenderDistance = !cfg.limitWaypointRenderDistance;
			break;
		case ID_DEBUG:
			cfg.debugWaypointsMode = !cfg.debugWaypointsMode;
			break;
		case ID_CREATE:
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapWaypointEditor(this, false, -1));
			return;
		case ID_MANAGE:
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapWaypointList(this));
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
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.waypointsTitle"), this.width / 2, 8, 16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);

		// live slider values
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn instanceof GuiXaeroMinimapSlider) {
				int v = (int) Math.round(((GuiXaeroMinimapSlider) btn).value);
				if (btn.id == ID_SCALE) {
					cfg.waypointScale = v;
				} else if (btn.id == ID_DISTANCE) {
					cfg.waypointRenderDistance = v;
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
		case ID_ENABLE:
			return I18n.format("xaerominimap.tooltip.enableWaypoints");
		case ID_ON_MINIMAP:
			return I18n.format("xaerominimap.tooltip.showWaypointsOnMinimap");
		case ID_COORDS:
			return I18n.format("xaerominimap.tooltip.showWaypointCoordinatesOnMinimap");
		case ID_IN_WORLD:
			return I18n.format("xaerominimap.tooltip.showWaypointsInWorld", Integer.valueOf(XaeroMinimapWaypoints.count()));
		case ID_SCALE:
			return I18n.format("xaerominimap.tooltip.waypointScale");
		case ID_LIMIT:
			return I18n.format("xaerominimap.tooltip.limitWaypointRenderDistance");
		case ID_DISTANCE:
			return I18n.format("xaerominimap.tooltip.waypointRenderDistance");
		case ID_DEBUG:
			return I18n.format("xaerominimap.tooltip.debugWaypointsMode");
		case ID_CREATE:
			return I18n.format("xaerominimap.tooltip.createWaypoint");
		case ID_MANAGE:
			return I18n.format("xaerominimap.tooltip.manageWaypoints");
		default:
			return null;
		}
	}
}
