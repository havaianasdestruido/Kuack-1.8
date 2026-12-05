package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapWaypoints;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The waypoint list page of the Xaero's Minimap config: every stored waypoint
 * with its colour, type and coordinates, a row of "edit" buttons and the
 * per-page delete/toggle actions, mirroring the upstream world map's waypoint
 * manager list.
 */
public class GuiXaeroMinimapWaypointList extends GuiScreen {

	private final GuiScreen parentGuiScreen;

	private static final int ROWS_PER_PAGE = 6;
	private static final int ROW_H = 22;

	private static final int ID_EDIT_BASE = 100;
	private static final int ID_PREV = 1;
	private static final int ID_NEXT = 2;
	private static final int ID_DELETE_ALL = 3;
	private static final int ID_CREATE = 4;
	private static final int ID_DONE = 200;

	private int page = 0;
	private int pageCount = 1;

	public GuiXaeroMinimapWaypointList(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
	}

	private int pageCount() {
		int n = XaeroMinimapWaypoints.count();
		return n == 0 ? 1 : (n + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE;
	}

	public void initGui() {
		this.buttonList.clear();
		this.pageCount = pageCount();
		if (this.page >= this.pageCount) {
			this.page = this.pageCount - 1;
		}
		if (this.page < 0) {
			this.page = 0;
		}

		int startY = 40;
		int count = XaeroMinimapWaypoints.count();
		for (int i = 0; i < ROWS_PER_PAGE; ++i) {
			int idx = page * ROWS_PER_PAGE + i;
			if (idx >= count) {
				break;
			}
			this.buttonList.add(new GuiButton(ID_EDIT_BASE + i, this.width / 2 + 70, startY + i * ROW_H, 85, 20,
					I18n.format("xaerominimap.gui.editWaypoint")));
		}

		this.buttonList.add(new GuiButton(ID_PREV, this.width / 2 - 155, this.height - 52, 40, 20, "<"));
		this.buttonList.add(new GuiButton(ID_NEXT, this.width / 2 - 110, this.height - 52, 40, 20, ">"));
		this.buttonList.add(new GuiButton(ID_DELETE_ALL, this.width / 2 - 65, this.height - 52, 120, 20,
				I18n.format("xaerominimap.gui.deleteAllWaypoints")));
		this.buttonList.add(new GuiButton(ID_CREATE, this.width / 2 + 60, this.height - 52, 95, 20,
				I18n.format("xaerominimap.gui.createWaypoint")));
		this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 - 100, this.height - 27, 200, 20,
				I18n.format("gui.done")));
		this.buttonList.get(this.buttonList.size() - 1).enabled = true;

		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.id == ID_PREV) {
				btn.enabled = this.page > 0;
			} else if (btn.id == ID_NEXT) {
				btn.enabled = this.page < this.pageCount - 1;
			} else if (btn.id == ID_DELETE_ALL) {
				btn.enabled = count > 0;
			}
			int textWidth = this.fontRendererObj.getStringWidth(btn.displayString == null ? "" : btn.displayString);
			btn.fontScale = textWidth > btn.width - 4 ? Math.max(0.55F, (float) (btn.width - 4) / textWidth) : 1.0F;
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		if (button.id >= ID_EDIT_BASE && button.id < ID_EDIT_BASE + ROWS_PER_PAGE) {
			int idx = page * ROWS_PER_PAGE + (button.id - ID_EDIT_BASE);
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapWaypointEditor(this, true, idx));
			return;
		}
		switch (button.id) {
		case ID_PREV:
			--page;
			initGui();
			break;
		case ID_NEXT:
			++page;
			initGui();
			break;
		case ID_DELETE_ALL:
			XaeroMinimapWaypoints.clear();
			this.mc.gameSettings.saveOptions();
			initGui();
			break;
		case ID_CREATE:
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapWaypointEditor(this, false, -1));
			break;
		case ID_DONE:
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(this.parentGuiScreen);
			break;
		default:
			break;
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj,
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.waypointListTitle"), this.width / 2, 12,
				16777215);
		int count = XaeroMinimapWaypoints.count();
		this.drawCenteredString(this.fontRendererObj,
				EnumChatFormatting.GRAY + I18n.format("xaerominimap.gui.waypointCount", Integer.valueOf(count),
						Integer.valueOf(XaeroMinimapWaypoints.MAX_WAYPOINTS)),
				this.width / 2, 26, 0xA0A0A0);
		if (count == 0) {
			this.drawCenteredString(this.fontRendererObj,
					EnumChatFormatting.DARK_GRAY + I18n.format("xaerominimap.gui.noWaypoints"), this.width / 2,
					this.height / 2 - 10, 0x606060);
		}

		int startY = 40;
		for (int i = 0; i < ROWS_PER_PAGE; ++i) {
			int idx = page * ROWS_PER_PAGE + i;
			XaeroMinimapWaypoints.Waypoint wp = XaeroMinimapWaypoints.get(idx);
			if (wp == null) {
				break;
			}
			int rowY = startY + i * ROW_H;
			drawRect(this.width / 2 - 155, rowY, this.width / 2 + 160, rowY + 20, 0x60000000);
			// colour swatch
			drawRect(this.width / 2 - 152, rowY + 3, this.width / 2 - 138, rowY + 17, 0xFF000000 | wp.color());
			String name = wp.name;
			if (wp.type == 'D') {
				name = name + " (" + I18n.format("xaerominimap.value.type.deathpoint") + ")";
			} else if (wp.type == 'H') {
				name = name + " (" + I18n.format("xaerominimap.value.type.hidden") + ")";
			}
			this.drawString(this.fontRendererObj, EnumChatFormatting.WHITE + name, this.width / 2 - 132, rowY + 2,
					0xFFFFFF);
			this.drawString(this.fontRendererObj,
					EnumChatFormatting.GRAY + (wp.x + ", " + wp.y + ", " + wp.z), this.width / 2 - 132, rowY + 11,
					0xA0A0A0);
		}

		String pageInfo = (page + 1) + "/" + pageCount;
		this.drawString(this.fontRendererObj, pageInfo, this.width / 2 - 65, this.height - 46, 0xAAAAAA);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
