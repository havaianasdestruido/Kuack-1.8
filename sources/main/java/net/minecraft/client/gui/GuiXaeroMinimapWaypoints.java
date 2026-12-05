package net.minecraft.client.gui;

import java.util.Arrays;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.HString;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapAPI;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapWaypointList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;

/**
 * The "Waypoints" submenu of the Xaero's Minimap config screen: the waypoint
 * display toggles, the colour and dot size of new waypoints, the death waypoint
 * option, and the waypoint list of the world currently open.
 *
 * <p>
 * Per-row actions follow the mod's waypoint editor: left click cycles the
 * waypoint's colour, shift + left click deletes it. The list is paged rather
 * than scrolled because 1.8 screens do not scroll, matching how the Distant
 * Horizons advanced screen pages its rows.
 */
public class GuiXaeroMinimapWaypoints extends GuiScreen {

	private static final int ROWS_PER_PAGE = 6;

	private final GuiScreen parentGuiScreen;
	private final XaeroMinimapConfig cfg;

	private static final int ID_SHOW_WAYPOINTS = 1;
	private static final int ID_SHOW_NAMES = 2;
	private static final int ID_SHOW_DISTANCES = 3;
	private static final int ID_SHOW_COORDS = 4;
	private static final int ID_DOT_SIZE = 5;
	private static final int ID_COLOR = 6;
	private static final int ID_DEATH_WAYPOINT = 7;
	private static final int ID_ADD_HERE = 8;

	private static final int ID_RESET = 50;
	private static final int ID_PREV = 100;
	private static final int ID_NEXT = 101;
	private static final int ID_WAYPOINT_BASE = 200;
	private static final int ID_DONE = 300;

	private int page = 0;
	private int newWaypointColor = 3;
	private String hoveredTooltip = null;
	private boolean shiftDown = false;

	public GuiXaeroMinimapWaypoints(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
		this.cfg = Minecraft.getMinecraft().gameSettings.xaeroMinimapConfig;
	}

	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 155;
		int y = 28;
		this.buttonList.add(new GuiButton(ID_SHOW_WAYPOINTS, x, y, 152, 20, ""));
		this.buttonList.add(new GuiButton(ID_SHOW_NAMES, x + 158, y, 152, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_SHOW_DISTANCES, x, y, 152, 20, ""));
		this.buttonList.add(new GuiButton(ID_SHOW_COORDS, x + 158, y, 152, 20, ""));
		y += 22;
		this.buttonList.add(new GuiXaeroMinimapSlider(ID_DOT_SIZE, x, y, 152,
				I18n.format("xaerominimap.option.waypointDotSize"), 1.0F, 5.0F, 4, GuiXaeroMinimapSlider.FMT_INT,
				(float) cfg.waypointDotSize));
		this.buttonList.add(new GuiButton(ID_COLOR, x + 158, y, 152, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_DEATH_WAYPOINT, x, y, 152, 20, ""));
		this.buttonList.add(new GuiButton(ID_ADD_HERE, x + 158, y, 152, 20,
				I18n.format("xaerominimap.waypoints.addHere")));

		XaeroMinimapAPI.loadWaypointsForCurrentWorld(this.mc);
		List<XaeroMinimapWaypointList.Waypoint> list = currentWaypoints();
		int pages = Math.max(1, (list.size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
		if (page >= pages) {
			page = pages - 1;
		}
		if (page < 0) {
			page = 0;
		}
		int start = page * ROWS_PER_PAGE;
		for (int i = 0; i < ROWS_PER_PAGE && start + i < list.size(); ++i) {
			XaeroMinimapWaypointList.Waypoint w = list.get(start + i);
			this.buttonList.add(new GuiButton(ID_WAYPOINT_BASE + i, x, 128 + i * 22, 310, 20, waypointLine(w)));
		}

		this.buttonList.add(new GuiButton(ID_PREV, this.width / 2 - 155, this.height - 52, 40, 20, "<"));
		this.buttonList.add(new GuiButton(ID_NEXT, this.width / 2 - 110, this.height - 52, 40, 20, ">"));
		this.buttonList.add(new GuiButton(ID_RESET, this.width / 2 - 60, this.height - 52, 100, 20,
				I18n.format("xaerominimap.gui.reset")));
		this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 + 45, this.height - 52, 110, 20,
				I18n.format("gui.done")));

		updateButtons();
	}

	private List<XaeroMinimapWaypointList.Waypoint> currentWaypoints() {
		int dim = this.mc.theWorld != null ? this.mc.theWorld.provider.getDimensionId() : 0;
		return XaeroMinimapAPI.waypoints.forDimension(dim);
	}

	private static String waypointLine(XaeroMinimapWaypointList.Waypoint w) {
		return w.name + " (" + w.x + ", " + w.y + ", " + w.z + ")";
	}

	private void updateButtons() {
		int count = currentWaypoints().size();
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			switch (btn.id) {
			case ID_SHOW_WAYPOINTS:
				btn.displayString = row("xaerominimap.option.showWaypoints", cfg.showWaypoints);
				break;
			case ID_SHOW_NAMES:
				btn.displayString = row("xaerominimap.option.showWaypointNames", cfg.showWaypointNames);
				break;
			case ID_SHOW_DISTANCES:
				btn.displayString = row("xaerominimap.option.showWaypointDistances", cfg.showWaypointDistances);
				break;
			case ID_SHOW_COORDS:
				btn.displayString = row("xaerominimap.option.showWaypointCoordinates", cfg.showWaypointCoordinates);
				break;
			case ID_DEATH_WAYPOINT:
				btn.displayString = row("xaerominimap.option.deathWaypoint", cfg.deathWaypoint);
				break;
			case ID_COLOR:
				btn.displayString = I18n.format("xaerominimap.option.waypointColor") + ": "
						+ I18n.format(colorNameKey(newWaypointColor));
				break;
			case ID_PREV:
				btn.enabled = page > 0;
				break;
			case ID_NEXT:
				btn.enabled = (page + 1) * ROWS_PER_PAGE < count;
				break;
			default:
				break;
			}
			if (btn.id >= ID_WAYPOINT_BASE && btn.id < ID_WAYPOINT_BASE + ROWS_PER_PAGE) {
				int w = this.fontRendererObj.getStringWidth(btn.displayString);
				if (w > btn.width - 6) {
					btn.fontScale = Math.max(0.6F, (float) (btn.width - 6) / (float) w);
				}
			}
		}
	}

	private static String row(String key, boolean value) {
		return I18n.format(key) + ": " + GuiXaeroMinimap.valueBool(value);
	}

	private static String colorNameKey(int color) {
		switch (color) {
		case 0:
			return "xaerominimap.color.white";
		case 1:
			return "xaerominimap.color.black";
		case 2:
			return "xaerominimap.color.red";
		case 4:
			return "xaerominimap.color.blue";
		case 5:
			return "xaerominimap.color.yellow";
		case 6:
			return "xaerominimap.color.cyan";
		case 7:
			return "xaerominimap.color.magenta";
		case 8:
			return "xaerominimap.color.orange";
		case 9:
			return "xaerominimap.color.purple";
		case 10:
			return "xaerominimap.color.pink";
		case 11:
			return "xaerominimap.color.lime";
		case 12:
			return "xaerominimap.color.teal";
		case 13:
			return "xaerominimap.color.brown";
		case 14:
			return "xaerominimap.color.gray";
		case 15:
			return "xaerominimap.color.darkGray";
		case 3:
		default:
			return "xaerominimap.color.green";
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_SHOW_WAYPOINTS:
			cfg.showWaypoints = !cfg.showWaypoints;
			break;
		case ID_SHOW_NAMES:
			cfg.showWaypointNames = !cfg.showWaypointNames;
			break;
		case ID_SHOW_DISTANCES:
			cfg.showWaypointDistances = !cfg.showWaypointDistances;
			break;
		case ID_SHOW_COORDS:
			cfg.showWaypointCoordinates = !cfg.showWaypointCoordinates;
			break;
		case ID_DEATH_WAYPOINT:
			cfg.deathWaypoint = !cfg.deathWaypoint;
			break;
		case ID_COLOR:
			newWaypointColor = (newWaypointColor + 1) % XaeroMinimapWaypointList.COLOR_COUNT;
			break;
		case ID_ADD_HERE:
			if (this.mc.thePlayer != null && this.mc.theWorld != null) {
				String name = HString.format("Waypoint %d", Integer.valueOf(XaeroMinimapAPI.waypoints.size() + 1));
				XaeroMinimapAPI.addWaypoint(this.mc, name, MathHelper.floor_double(this.mc.thePlayer.posX),
						MathHelper.floor_double(this.mc.thePlayer.posY),
						MathHelper.floor_double(this.mc.thePlayer.posZ), newWaypointColor,
						this.mc.theWorld.provider.getDimensionId());
				initGui();
			}
			return;
		case ID_PREV:
			--page;
			initGui();
			return;
		case ID_NEXT:
			++page;
			initGui();
			return;
		case ID_RESET:
			cfg.resetToDefaults();
			break;
		case ID_DONE:
			this.mc.gameSettings.saveOptions();
			XaeroMinimapAPI.saveWaypoints(this.mc);
			this.mc.displayGuiScreen(this.parentGuiScreen);
			return;
		default:
			break;
		}
		if (button.id >= ID_WAYPOINT_BASE && button.id < ID_WAYPOINT_BASE + ROWS_PER_PAGE) {
			int idx = page * ROWS_PER_PAGE + (button.id - ID_WAYPOINT_BASE);
			List<XaeroMinimapWaypointList.Waypoint> list = currentWaypoints();
			if (idx < list.size()) {
				if (shiftDown) {
					// remove from the backing list, not from the filtered copy
					removeWaypoint(list.get(idx));
				} else {
					XaeroMinimapWaypointList.Waypoint w = list.get(idx);
					w.color = (w.color + 1) % XaeroMinimapWaypointList.COLOR_COUNT;
				}
				XaeroMinimapAPI.saveWaypoints(this.mc);
				initGui();
				return;
			}
		}
		updateButtons();
	}

	private void removeWaypoint(XaeroMinimapWaypointList.Waypoint target) {
		List<XaeroMinimapWaypointList.Waypoint> all = XaeroMinimapAPI.waypoints.getWaypoints();
		for (int i = 0; i < all.size(); ++i) {
			if (all.get(i) == target) {
				XaeroMinimapAPI.waypoints.remove(i);
				return;
			}
		}
	}

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
		shiftDown = isShiftKeyDown();
		super.mouseClicked(mouseX, mouseY, mouseButton);
		shiftDown = false;
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj,
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.waypointsTitle"), this.width / 2, 8,
				16777215);

		// live slider values
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.id == ID_DOT_SIZE && btn instanceof GuiXaeroMinimapSlider) {
				cfg.waypointDotSize = ((GuiXaeroMinimapSlider) btn).getIntValue();
			}
		}

		List<XaeroMinimapWaypointList.Waypoint> list = currentWaypoints();
		if (list.isEmpty()) {
			this.drawCenteredString(this.fontRendererObj,
					EnumChatFormatting.GRAY + I18n.format("xaerominimap.waypoints.empty"), this.width / 2, 146,
					0xAAAAAA);
		} else {
			String pageInfo = (page + 1) + "/" + Math.max(1, (list.size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
			this.drawString(this.fontRendererObj, pageInfo, this.width / 2 + 120, this.height - 46, 0xAAAAAA);
			this.drawCenteredString(this.fontRendererObj,
					EnumChatFormatting.DARK_GRAY + I18n.format("xaerominimap.waypoints.hint"), this.width / 2,
					this.height - 66, 0x777777);
		}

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
			this.drawHoveringText(Arrays.asList(this.hoveredTooltip), mouseX, mouseY);
		}
	}

	private String tooltipFor(int id) {
		if (id >= ID_WAYPOINT_BASE && id < ID_WAYPOINT_BASE + ROWS_PER_PAGE) {
			return I18n.format("xaerominimap.tooltip.waypointRow");
		}
		switch (id) {
		case ID_SHOW_WAYPOINTS:
			return I18n.format("xaerominimap.tooltip.showWaypoints");
		case ID_SHOW_NAMES:
			return I18n.format("xaerominimap.tooltip.showWaypointNames");
		case ID_SHOW_DISTANCES:
			return I18n.format("xaerominimap.tooltip.showWaypointDistances");
		case ID_SHOW_COORDS:
			return I18n.format("xaerominimap.tooltip.showWaypointCoordinates");
		case ID_DOT_SIZE:
			return I18n.format("xaerominimap.tooltip.waypointDotSize");
		case ID_COLOR:
			return I18n.format("xaerominimap.tooltip.waypointColor");
		case ID_DEATH_WAYPOINT:
			return I18n.format("xaerominimap.tooltip.deathWaypoint");
		case ID_ADD_HERE:
			return I18n.format("xaerominimap.tooltip.addHere");
		default:
			return null;
		}
	}
}
