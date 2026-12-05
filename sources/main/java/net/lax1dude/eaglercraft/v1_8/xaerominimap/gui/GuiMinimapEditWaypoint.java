package net.lax1dude.eaglercraft.v1_8.xaerominimap.gui;


import net.lax1dude.eaglercraft.v1_8.internal.KeyboardConstants;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapAPI;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapConfig;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.Waypoint;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.WaypointStore;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.WorldIdentity;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;

/**
 * Add / Edit Waypoint screen (bound to {@code B} by default, also opened from
 * the waypoint manager).
 */
public class GuiMinimapEditWaypoint extends GuiMinimapScreen implements GuiYesNoCallback {

	private static final int ID_SAVE = 1;
	private static final int ID_CANCEL = 2;
	private static final int ID_DELETE = 3;
	private static final int ID_ENABLED = 4;
	private static final int ID_GLOBAL = 5;
	private static final int ID_TEMP = 6;
	private static final int ID_DEST = 7;
	private static final int ID_COLOR_BASE = 20;
	private static final int CONFIRM_DELETE = 100;

	private final WaypointStore.WaypointEntry editing;
	private final WaypointStore.Scope originalScope;
	private final String originalSetKey;

	private GuiTextField nameField;
	private GuiTextField initialField;
	private GuiTextField xField;
	private GuiTextField yField;
	private GuiTextField zField;
	private GuiTextField[] fields;
	private int focusIndex = 0;
	private boolean initialManual = false;

	private int color;
	private boolean enabled;
	private boolean global;
	private boolean temporary;
	private boolean destination;
	private GuiButton saveButton;

	private int colorGridX;
	private int colorGridY;

	public GuiMinimapEditWaypoint(GuiScreen parent, WaypointStore.WaypointEntry editing, boolean quickMode) {
		super(parent);
		this.editing = editing;
		WaypointStore.Scope cur = MinimapAPI.currentScope(false);
		if (editing != null) {
			this.originalScope = new WaypointStore.Scope(editing.sourceDim, editing.subWorldId, editing.global);
			this.originalSetKey = editing.setKey;
			Waypoint w = editing.wp;
			this.color = w.color & 15;
			this.enabled = !w.disabled;
			this.global = w.global;
			this.temporary = w.temporary;
			this.destination = w.destination;
			this.initialManual = true;
		} else {
			this.originalScope = cur;
			this.originalSetKey = MinimapAPI.waypoints.getCurrentSetKey(cur);
			this.color = MinimapAPI.nextAutoColor(cur);
			this.enabled = true;
			this.global = false;
			this.temporary = quickMode;
			this.destination = false;
			this.initialManual = false;
		}
	}

	@Override
	public void initGui() {
		super.initGui();
		int cx = this.width / 2;
		int y = 34;

		this.nameField = new GuiTextField(0, this.fontRendererObj, cx - 110, y, 178, 20);
		this.nameField.setMaxStringLength(64);
		this.initialField = new GuiTextField(1, this.fontRendererObj, cx + 74, y, 36, 20);
		this.initialField.setMaxStringLength(2);

		int fw = 70;
		this.xField = new GuiTextField(2, this.fontRendererObj, cx - 110, y + 36, fw, 20);
		this.yField = new GuiTextField(3, this.fontRendererObj, cx - fw / 2, y + 36, fw, 20);
		this.zField = new GuiTextField(4, this.fontRendererObj, cx + 110 - fw, y + 36, fw, 20);
		this.xField.setMaxStringLength(9);
		this.yField.setMaxStringLength(5);
		this.zField.setMaxStringLength(9);
		this.fields = new GuiTextField[] { this.nameField, this.initialField, this.xField, this.yField, this.zField };

		if (this.editing != null) {
			Waypoint w = this.editing.wp;
			this.nameField.setText(w.name);
			this.initialField.setText(w.initial);
			this.xField.setText(String.valueOf(w.x));
			this.yField.setText(w.y < 0 ? "~" : String.valueOf(w.y));
			this.zField.setText(String.valueOf(w.z));
		} else {
			int px = 0, py = 64, pz = 0;
			if (this.mc.thePlayer != null) {
				px = MathHelper.floor_double(this.mc.thePlayer.posX);
				py = MathHelper.floor_double(this.mc.thePlayer.posY);
				pz = MathHelper.floor_double(this.mc.thePlayer.posZ);
			}
			String defName = I18n.format("gui.xaero_new_waypoint");
			this.nameField.setText(defName);
			this.initialField.setText(Waypoint.deriveInitial(defName));
			this.xField.setText(String.valueOf(px));
			this.yField.setText(String.valueOf(py));
			this.zField.setText(String.valueOf(pz));
		}
		setFocus(0);

		// Color grid: 8 columns x 2 rows of 20x14 swatch buttons
		this.colorGridX = cx - 104;
		this.colorGridY = y + 70;
		for (int i = 0; i < 16; ++i) {
			int col = i & 7;
			int row = i >> 3;
			this.buttonList.add(new ColorSwatchButton(ID_COLOR_BASE + i, this.colorGridX + col * 26,
					this.colorGridY + row * 18, 24, 16, i));
		}

		int ty = this.colorGridY + 40;
		int bw = 106;
		this.buttonList.add(new GuiButton(ID_ENABLED, cx - 110, ty, bw, 20, ""));
		this.buttonList.add(new GuiButton(ID_GLOBAL, cx + 4, ty, bw, 20, ""));
		this.buttonList.add(new GuiButton(ID_TEMP, cx - 110, ty + 24, bw, 20, ""));
		this.buttonList.add(new GuiButton(ID_DEST, cx + 4, ty + 24, bw, 20, ""));

		int by = Math.min(this.height - 26, ty + 52);
		this.saveButton = new GuiButton(ID_SAVE, cx - 110, by, this.editing != null ? 70 : 106, 20,
				I18n.format("gui.xaero_category_confirm"));
		this.buttonList.add(this.saveButton);
		if (this.editing != null) {
			this.buttonList.add(new GuiButton(ID_DELETE, cx - 36, by, 72, 20, I18n.format("gui.xaero_delete")));
			this.buttonList.add(new GuiButton(ID_CANCEL, cx + 40, by, 70, 20,
					I18n.format("gui.xaero_category_settings_cancel")));
		} else {
			this.buttonList.add(new GuiButton(ID_CANCEL, cx + 4, by, 106, 20,
					I18n.format("gui.xaero_category_settings_cancel")));
		}
		refreshToggleLabels();
	}

	private void setFocus(int idx) {
		this.focusIndex = ((idx % this.fields.length) + this.fields.length) % this.fields.length;
		for (int i = 0; i < this.fields.length; ++i) {
			this.fields[i].setFocused(i == this.focusIndex);
		}
	}

	private void refreshToggleLabels() {
		for (int i = 0; i < this.buttonList.size(); ++i) {
			GuiButton b = (GuiButton) this.buttonList.get(i);
			switch (b.id) {
			case ID_ENABLED:
				b.displayString = (this.enabled ? EnumChatFormatting.GREEN : EnumChatFormatting.RED)
						+ I18n.format(this.enabled ? "options.on" : "gui.xaero_disabled");
				break;
			case ID_GLOBAL:
				b.displayString = I18n.format(this.global ? "gui.xaero_waypoints_global" : "gui.xaero_waypoints_local");
				break;
			case ID_TEMP:
				b.displayString = I18n.format("gui.xaero_temporary2") + ": " + MinimapGuiUtil.formatBool(this.temporary);
				break;
			case ID_DEST:
				b.displayString = I18n.format("gui.xaero_destination") + ": "
						+ MinimapGuiUtil.formatBool(this.destination);
				break;
			default:
				break;
			}
			if (b.id >= ID_ENABLED && b.id <= ID_DEST) {
				fitButton(b);
			}
		}
	}

	private static Integer parseCoord(String s, boolean allowUnknownY, int min, int max) {
		if (s == null) {
			return null;
		}
		String t = s.trim();
		if (allowUnknownY && (t.equals("~") || t.isEmpty())) {
			return Integer.valueOf(-1);
		}
		try {
			int v = Integer.parseInt(t);
			return v < min || v > max ? null : Integer.valueOf(v);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private void save() {
		String name = this.nameField.getText().trim();
		Integer x = parseCoord(this.xField.getText(), false, -30000000, 30000000);
		Integer y = parseCoord(this.yField.getText(), true, -1024, 4096);
		Integer z = parseCoord(this.zField.getText(), false, -30000000, 30000000);
		if (name.isEmpty() || x == null || y == null || z == null) {
			return;
		}
		String initial = this.initialField.getText().trim();
		if (initial.isEmpty()) {
			initial = Waypoint.deriveInitial(name);
		}
		if (initial.length() > 2) {
			initial = initial.substring(0, 2);
		}

		WaypointStore store = MinimapAPI.waypoints;
		WaypointStore.Scope targetScope = this.global ? MinimapAPI.currentScope(true) : this.originalScope;
		String setKey = this.global ? store.getCurrentSetKey(targetScope) : this.originalSetKey;

		Waypoint w = this.editing != null ? this.editing.wp : new Waypoint(name, initial, x.intValue(), y.intValue(),
				z.intValue(), this.color);
		if (this.editing != null && this.global != this.editing.global) {
			store.removeAnywhere(w);
			Waypoint moved = w.copy();
			applyFields(moved, name, initial, x.intValue(), y.intValue(), z.intValue());
			store.addWaypoint(targetScope, setKey, moved, false);
		} else {
			applyFields(w, name, initial, x.intValue(), y.intValue(), z.intValue());
			if (this.editing == null) {
				store.addWaypoint(targetScope, setKey, w, true);
				if (MinimapAPI.config.waypointsBottom) {
					WaypointStore.WaypointSet set = store.getSet(targetScope, setKey, true);
					set.waypoints.remove(w);
					set.waypoints.add(w);
				}
			}
		}
		MinimapAPI.markWaypointsDirty();
		MinimapAPI.saveWaypointsNow();
		if (this.editing == null) {
			MinimapAPI.printAction(this.mc, I18n.format("minimap.gui.waypointAdded") + ": " + name);
		}
		this.mc.displayGuiScreen(this.parentScreen);
	}

	private void applyFields(Waypoint w, String name, String initial, int x, int y, int z) {
		w.name = name;
		w.initial = initial;
		w.x = x;
		w.y = y;
		w.z = z;
		w.color = this.color & 15;
		w.disabled = !this.enabled;
		w.global = this.global;
		w.temporary = this.temporary;
		w.destination = this.destination;
		if (!w.isDeathpoint()) {
			w.dimensionId = targetDimension();
		}
	}

	private int targetDimension() {
		if (this.editing != null && !this.global) {
			return this.editing.sourceDim;
		}
		return MinimapAPI.identity.dimensionId;
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		if (button.id == ID_SAVE) {
			save();
			return;
		}
		if (button.id == ID_CANCEL) {
			this.mc.displayGuiScreen(this.parentScreen);
			return;
		}
		if (button.id == ID_DELETE) {
			this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("minimap.gui.deleteWpConfirm"),
					this.editing != null ? this.editing.wp.name : "", CONFIRM_DELETE));
			return;
		}
		if (button.id == ID_ENABLED) {
			this.enabled = !this.enabled;
		} else if (button.id == ID_GLOBAL) {
			this.global = !this.global;
		} else if (button.id == ID_TEMP) {
			this.temporary = !this.temporary;
		} else if (button.id == ID_DEST) {
			this.destination = !this.destination;
		} else if (button.id >= ID_COLOR_BASE && button.id < ID_COLOR_BASE + 16) {
			this.color = button.id - ID_COLOR_BASE;
		}
		refreshToggleLabels();
	}

	@Override
	public void confirmClicked(boolean result, int id) {
		if (result && id == CONFIRM_DELETE && this.editing != null) {
			MinimapAPI.waypoints.removeAnywhere(this.editing.wp);
			MinimapAPI.markWaypointsDirty();
			MinimapAPI.saveWaypointsNow();
			this.mc.displayGuiScreen(this.parentScreen);
			return;
		}
		this.mc.displayGuiScreen(this);
	}

	@Override
	public void updateScreen() {
		for (int i = 0; i < this.fields.length; ++i) {
			this.fields[i].updateCursorCounter();
		}
		boolean valid = !this.nameField.getText().trim().isEmpty()
				&& parseCoord(this.xField.getText(), false, -30000000, 30000000) != null
				&& parseCoord(this.yField.getText(), true, -1024, 4096) != null
				&& parseCoord(this.zField.getText(), false, -30000000, 30000000) != null;
		this.saveButton.enabled = valid;
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) {
		if (keyCode == KeyboardConstants.KEY_ESCAPE) {
			this.mc.displayGuiScreen(this.parentScreen);
			return;
		}
		if (keyCode == KeyboardConstants.KEY_TAB) {
			setFocus(this.focusIndex + (GuiScreen.isShiftKeyDown() ? -1 : 1));
			return;
		}
		if ((keyCode == KeyboardConstants.KEY_RETURN || keyCode == KeyboardConstants.KEY_NUMPADENTER)
				&& this.saveButton.enabled) {
			save();
			return;
		}
		GuiTextField f = this.fields[this.focusIndex];
		if (f.textboxKeyTyped(typedChar, keyCode)) {
			if (f == this.initialField) {
				this.initialManual = !this.initialField.getText().isEmpty();
			} else if (f == this.nameField && !this.initialManual) {
				this.initialField.setText(Waypoint.deriveInitial(this.nameField.getText()));
			}
		}
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		for (int i = 0; i < this.fields.length; ++i) {
			GuiTextField f = this.fields[i];
			boolean was = f.isFocused();
			f.mouseClicked(mouseX, mouseY, mouseButton);
			if (f.isFocused()) {
				this.focusIndex = i;
				if (!was && i == 0 && this.editing == null) {
					f.setSelectionPos(0);
					f.setCursorPositionEnd();
				}
			}
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawPanelBackground();
		int cx = this.width / 2;
		String title = I18n.format(this.editing != null ? "gui.xaero_edit_waypoint" : "gui.xaero_new_waypoint");
		drawCenteredString(this.fontRendererObj, EnumChatFormatting.WHITE + title, cx, 10, 0xFFFFFF);

		drawString(this.fontRendererObj, I18n.format("gui.xaero_waypoint_name"), cx - 110, 24, 0xA0A0A0);
		drawString(this.fontRendererObj, I18n.format("gui.xaero_initial"), cx + 74, 24, 0xA0A0A0);
		drawString(this.fontRendererObj, "X", cx - 110, 60, 0xA0A0A0);
		drawString(this.fontRendererObj, "Y (~ = ?)", cx - 35, 60, 0xA0A0A0);
		drawString(this.fontRendererObj, "Z", cx + 40, 60, 0xA0A0A0);

		for (int i = 0; i < this.fields.length; ++i) {
			this.fields[i].drawTextBox();
		}

		super.drawScreen(mouseX, mouseY, partialTicks);

		String colorName = I18n.format(MinimapConfig.CHAT_COLOR_KEYS[this.color & 15]);
		drawCenteredString(this.fontRendererObj, colorName, cx, this.colorGridY + 36 - 10, 0xE0E0E0);

		if (this.editing != null && this.editing.crossDim) {
			drawCenteredString(this.fontRendererObj,
					EnumChatFormatting.YELLOW + I18n.format(worldIdentityDimKey(this.editing.sourceDim)), cx,
					this.height - 12, 0xFFFF55);
		}
	}

	private static String worldIdentityDimKey(int dim) {
		return WorldIdentity.dimensionTranslationKey(dim);
	}

	private class ColorSwatchButton extends GuiButton {
		private final int colorIdx;

		ColorSwatchButton(int id, int x, int y, int w, int h, int colorIdx) {
			super(id, x, y, w, h, "");
			this.colorIdx = colorIdx;
		}

		@Override
		public void drawButton(net.minecraft.client.Minecraft mc, int mouseX, int mouseY) {
			if (!this.visible) {
				return;
			}
			this.hovered = mouseX >= this.xPosition && mouseY >= this.yPosition
					&& mouseX < this.xPosition + this.width && mouseY < this.yPosition + this.height;
			boolean sel = GuiMinimapEditWaypoint.this.color == this.colorIdx;
			int border = sel ? 0xFFFFFFFF : (this.hovered ? 0xFFBBBBBB : 0xFF333333);
			int thick = sel ? 2 : 1;
			for (int t = 0; t < thick; ++t) {
				int x1 = this.xPosition - 1 - t, y1 = this.yPosition - 1 - t;
				int x2 = this.xPosition + this.width + 1 + t, y2 = this.yPosition + this.height + 1 + t;
				drawRect(x1, y1, x2, y1 + 1, border);
				drawRect(x1, y2 - 1, x2, y2, border);
				drawRect(x1, y1, x1 + 1, y2, border);
				drawRect(x2 - 1, y1, x2, y2, border);
			}
			drawRect(this.xPosition, this.yPosition, this.xPosition + this.width, this.yPosition + this.height,
					0xFF000000 | MinimapConfig.WAYPOINT_COLOR_RGB[this.colorIdx]);
		}
	}
}
