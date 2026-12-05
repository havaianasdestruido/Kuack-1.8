package net.minecraft.client.gui;

import java.io.IOException;

import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapWaypoints;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The waypoint editor: name, coordinates (pre-filled from the player or the
 * waypoint being edited), colour and type. It is the port's combined
 * "Create Waypoint" / "Edit Waypoint" page from the upstream world-map
 * waypoint manager, with the mod's 16-colour palette and its name list.
 */
public class GuiXaeroMinimapWaypointEditor extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final boolean editing;
	private final int editIndex;

	private GuiTextField nameField;
	private GuiTextField xField;
	private GuiTextField yField;
	private GuiTextField zField;

	private int colorIndex;
	private char type = 'N';
	private int selectedPreset = 0;
	private int presetPage = 0;

	private static final int PRESETS_PER_PAGE = 9;

	private static final int ID_COLOR = 1;
	private static final int ID_TYPE = 2;
	private static final int ID_PRESET_PREV = 3;
	private static final int ID_PRESET_NEXT = 4;
	private static final int ID_SAVE = 5;
	private static final int ID_DELETE = 6;
	private static final int ID_CANCEL = 200;

	public GuiXaeroMinimapWaypointEditor(GuiScreen parentScreenIn, boolean editing, int editIndex) {
		this.parentGuiScreen = parentScreenIn;
		this.editing = editing;
		this.editIndex = editIndex;
		Minecraft mc = Minecraft.getMinecraft();
		XaeroMinimapConfig cfg = mc.gameSettings.xaeroMinimapConfig;
		XaeroMinimapWaypoints.Waypoint existing = editing ? XaeroMinimapWaypoints.get(editIndex) : null;
		if (existing != null) {
			this.colorIndex = existing.colorIndex;
			this.type = existing.type;
		} else {
			this.colorIndex = XaeroMinimapWaypoints.count() % XaeroMinimapWaypoints.COLOR_PALETTE.length;
		}
		// the preset list drives the suggested names
		if (cfg != null) {
			this.selectedPreset = 0;
		}
	}

	public void initGui() {
		this.buttonList.clear();
		this.nameField = new GuiTextField(0, this.fontRendererObj, this.width / 2 - 100, 46, 200, 20);
		this.nameField.setMaxStringLength(XaeroMinimapWaypoints.MAX_NAME_LEN);
		this.xField = new GuiTextField(1, this.fontRendererObj, this.width / 2 - 100, 92, 60, 20);
		this.yField = new GuiTextField(2, this.fontRendererObj, this.width / 2 - 30, 92, 60, 20);
		this.zField = new GuiTextField(3, this.fontRendererObj, this.width / 2 + 40, 92, 60, 20);
		this.xField.setMaxStringLength(8);
		this.yField.setMaxStringLength(4);
		this.zField.setMaxStringLength(8);

		XaeroMinimapWaypoints.Waypoint existing = this.editing ? XaeroMinimapWaypoints.get(this.editIndex) : null;
		if (existing != null) {
			this.nameField.setText(existing.name);
			this.xField.setText(String.valueOf(existing.x));
			this.yField.setText(String.valueOf(existing.y));
			this.zField.setText(String.valueOf(existing.z));
		} else {
			Minecraft mc = Minecraft.getMinecraft();
			int px = mc.thePlayer != null ? (int) Math.floor(mc.thePlayer.posX) : 0;
			int py = mc.thePlayer != null ? (int) Math.floor(mc.thePlayer.posY) : 64;
			int pz = mc.thePlayer != null ? (int) Math.floor(mc.thePlayer.posZ) : 0;
			this.nameField.setText(XaeroMinimapWaypoints.PRESET_NAMES[0]);
			this.xField.setText(String.valueOf(px));
			this.yField.setText(String.valueOf(py));
			this.zField.setText(String.valueOf(pz));
		}

		int row = this.height - 52;
		this.buttonList.add(new GuiButton(ID_COLOR, this.width / 2 - 155, row, 150, 20, ""));
		this.buttonList.add(new GuiButton(ID_TYPE, this.width / 2 + 5, row, 150, 20, ""));
		this.buttonList.add(new GuiButton(ID_PRESET_PREV, this.width / 2 - 155, row + 24, 20, 20, "<"));
		this.buttonList.add(new GuiButton(ID_PRESET_NEXT, this.width / 2 + 135, row + 24, 20, 20, ">"));
		this.buttonList.add(new GuiButton(ID_SAVE, this.width / 2 - 155, this.height - 24, 100, 20,
				I18n.format("xaerominimap.gui.saveWaypoint")));
		this.buttonList.add(new GuiButton(ID_DELETE, this.width / 2 - 45, this.height - 24, 90, 20,
				I18n.format("xaerominimap.gui.deleteWaypoint")));
		this.buttonList.add(new GuiButton(ID_CANCEL, this.width / 2 + 55, this.height - 24, 100, 20,
				I18n.format("gui.cancel")));
		this.buttonList.get(this.buttonList.size() - 2).enabled = this.editing;
		updateButtons();
	}

	private void updateButtons() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.id == ID_COLOR) {
				btn.displayString = I18n.format("xaerominimap.gui.waypointColor") + ": "
						+ I18n.format("xaerominimap.color." + XaeroMinimapWaypoints.COLOR_NAMES[colorIndex].toLowerCase()
								.replace(" ", "_"));
			} else if (btn.id == ID_TYPE) {
				btn.displayString = I18n.format("xaerominimap.gui.waypointType") + ": " + typeLabel(type);
			}
		}
	}

	private String typeLabel(char t) {
		switch (t) {
		case 'D':
			return I18n.format("xaerominimap.value.type.deathpoint");
		case 'H':
			return I18n.format("xaerominimap.value.type.hidden");
		default:
			return I18n.format("xaerominimap.value.type.normal");
		}
	}

	/** One of the mod's preset destination names for the current page. */
	private String presetFor(int slot) {
		int idx = presetPage * PRESETS_PER_PAGE + slot;
		if (idx >= 0 && idx < XaeroMinimapWaypoints.PRESET_NAMES.length) {
			return XaeroMinimapWaypoints.PRESET_NAMES[idx];
		}
		return null;
	}

	public void updateScreen() {
		this.nameField.updateCursorCounter();
		this.xField.updateCursorCounter();
		this.yField.updateCursorCounter();
		this.zField.updateCursorCounter();
	}

	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		this.nameField.textboxKeyTyped(typedChar, keyCode);
		this.xField.textboxKeyTyped(typedChar, keyCode);
		this.yField.textboxKeyTyped(typedChar, keyCode);
		this.zField.textboxKeyTyped(typedChar, keyCode);
		if (keyCode == 28 || keyCode == 156) {
			this.actionPerformed(this.buttonList.get(this.buttonList.size() - 3));
		}
		super.keyTyped(typedChar, keyCode);
	}

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		this.nameField.mouseClicked(mouseX, mouseY, mouseButton);
		this.xField.mouseClicked(mouseX, mouseY, mouseButton);
		this.yField.mouseClicked(mouseX, mouseY, mouseButton);
		this.zField.mouseClicked(mouseX, mouseY, mouseButton);
	}

	private int parseInt(GuiTextField field, int def) {
		try {
			return Integer.parseInt(field.getText().trim());
		} catch (NumberFormatException e) {
			return def;
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_COLOR:
			colorIndex = (colorIndex + 1) % XaeroMinimapWaypoints.COLOR_PALETTE.length;
			updateButtons();
			break;
		case ID_TYPE:
			type = type == 'N' ? 'D' : (type == 'D' ? 'H' : 'N');
			updateButtons();
			break;
		case ID_PRESET_PREV:
			presetPage = Math.max(0, presetPage - 1);
			break;
		case ID_PRESET_NEXT:
			if ((presetPage + 1) * PRESETS_PER_PAGE < XaeroMinimapWaypoints.PRESET_NAMES.length) {
				++presetPage;
			}
			break;
		case ID_SAVE:
			save();
			break;
		case ID_DELETE:
			XaeroMinimapWaypoints.remove(editIndex);
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapWaypointList(this.parentGuiScreen));
			break;
		case ID_CANCEL:
			this.mc.displayGuiScreen(this.parentGuiScreen);
			break;
		default:
			break;
		}
	}

	private void save() {
		String name = XaeroMinimapWaypoints.sanitizeName(this.nameField.getText());
		int x = parseInt(this.xField, 0);
		int y = parseInt(this.yField, 64);
		int z = parseInt(this.zField, 0);
		if (this.editing) {
			XaeroMinimapWaypoints.Waypoint wp = XaeroMinimapWaypoints.get(this.editIndex);
			if (wp != null) {
				wp.name = name;
				wp.x = x;
				wp.y = y;
				wp.z = z;
				wp.colorIndex = colorIndex;
				wp.type = type;
			}
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiXaeroMinimapWaypointList(this.parentGuiScreen));
		} else {
			if (XaeroMinimapWaypoints.add(new XaeroMinimapWaypoints.Waypoint(name, x, y, z, colorIndex, type))) {
				this.mc.gameSettings.saveOptions();
				this.mc.displayGuiScreen(new GuiXaeroMinimapWaypointList(this.parentGuiScreen));
			} else {
				// list full: bounce back, the list screen shows the count
				this.mc.gameSettings.saveOptions();
				this.mc.displayGuiScreen(new GuiXaeroMinimapWaypointList(this.parentGuiScreen));
			}
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.WHITE
				+ I18n.format(this.editing ? "xaerominimap.gui.editWaypointTitle" : "xaerominimap.gui.createWaypointTitle"),
				this.width / 2, 14, 16777215);
		this.drawString(this.fontRendererObj, I18n.format("xaerominimap.gui.waypointName"), this.width / 2 - 100, 34,
				0xA0A0A0);
		this.drawString(this.fontRendererObj, I18n.format("xaerominimap.gui.waypointX"), this.width / 2 - 100, 80,
				0xA0A0A0);
		this.drawString(this.fontRendererObj, I18n.format("xaerominimap.gui.waypointY"), this.width / 2 - 30, 80,
				0xA0A0A0);
		this.drawString(this.fontRendererObj, I18n.format("xaerominimap.gui.waypointZ"), this.width / 2 + 40, 80,
				0xA0A0A0);
		this.nameField.drawTextBox();
		this.xField.drawTextBox();
		this.yField.drawTextBox();
		this.zField.drawTextBox();

		// suggested names, laid out as a clickable preset row
		int listY = this.height - 90;
		this.drawString(this.fontRendererObj, I18n.format("xaerominimap.gui.waypointPresets"), this.width / 2 - 155,
				listY - 12, 0xA0A0A0);
		for (int i = 0; i < PRESETS_PER_PAGE; ++i) {
			String preset = presetFor(i);
			if (preset == null) {
				break;
			}
			int px = this.width / 2 - 155 + (i % 3) * 105;
			int py = listY + (i / 3) * 12;
			boolean hover = mouseX >= px && mouseX < px + 100 && mouseY >= py && mouseY < py + 11;
			this.drawString(this.fontRendererObj, (hover ? EnumChatFormatting.YELLOW : EnumChatFormatting.GRAY)
					+ preset, px, py, 0xFFFFFF);
		}
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	/** Lets the preset row fill the name field, handled from the mouse click. */
	protected void mouseReleased(int mouseX, int mouseY, int state) {
		super.mouseReleased(mouseX, mouseY, state);
		int listY = this.height - 90;
		for (int i = 0; i < PRESETS_PER_PAGE; ++i) {
			String preset = presetFor(i);
			if (preset == null) {
				break;
			}
			int px = this.width / 2 - 155 + (i % 3) * 105;
			int py = listY + (i / 3) * 12;
			if (mouseX >= px && mouseX < px + 100 && mouseY >= py && mouseY < py + 11) {
				this.nameField.setText(preset);
			}
		}
	}
}
