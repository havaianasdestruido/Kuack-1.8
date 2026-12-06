package net.lax1dude.eaglercraft.v1_8.xaerominimap.gui;


import net.lax1dude.eaglercraft.v1_8.internal.KeyboardConstants;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * Single-line text prompt used for string settings (teleport command, minimap
 * item), waypoint-set creation/renaming and custom sub-world naming.
 */
public class GuiMinimapTextPrompt extends GuiMinimapScreen {

	public interface Callback {
		void onTextConfirmed(String text);
	}

	private static final int ID_CONFIRM = 1;
	private static final int ID_CANCEL = 2;
	private static final int ID_PRESET_BASE = 10;

	private final String title;
	private final String hint;
	private final String initialText;
	private final int maxLength;
	private final boolean allowEmpty;
	private final Callback callback;
	private final String[][] presets;

	private GuiTextField field;
	private GuiButton confirmButton;

	public GuiMinimapTextPrompt(GuiScreen parent, String title, String hint, String initialText, int maxLength,
			boolean allowEmpty, Callback callback) {
		this(parent, title, hint, initialText, maxLength, allowEmpty, null, callback);
	}

	public GuiMinimapTextPrompt(GuiScreen parent, String title, String hint, String initialText, int maxLength,
			boolean allowEmpty, String[][] presets, Callback callback) {
		super(parent);
		this.title = title;
		this.hint = hint;
		this.initialText = initialText == null ? "" : initialText;
		this.maxLength = maxLength;
		this.allowEmpty = allowEmpty;
		this.presets = presets;
		this.callback = callback;
	}

	@Override
	public void initGui() {
		super.initGui();
		int cx = this.width / 2;
		this.field = new GuiTextField(0, this.fontRendererObj, cx - 110, 66, 220, 20);
		this.field.setMaxStringLength(this.maxLength);
		this.field.setFocused(true);
		this.field.setText(this.initialText);
		this.field.setSelectionPos(this.initialText.length());

		int y = 98;
		if (this.presets != null && this.presets.length > 0) {
			for (int i = 0; i < this.presets.length && i < 6; ++i) {
				int col = i & 1;
				int row = i >> 1;
				GuiButton p = new GuiButton(ID_PRESET_BASE + i, cx - 110 + col * 112, y + row * 24, 108, 20,
						this.presets[i][0]);
				fitButton(p);
				this.buttonList.add(p);
			}
			y += ((Math.min(this.presets.length, 6) + 1) >> 1) * 24;
		}
		y = Math.max(y + 4, this.height / 2 + 20);
		this.confirmButton = new GuiButton(ID_CONFIRM, cx - 106, y, 100, 20, I18n.format("gui.xaero_category_confirm"));
		this.buttonList.add(this.confirmButton);
		this.buttonList.add(new GuiButton(ID_CANCEL, cx + 6, y, 100, 20,
				I18n.format("gui.xaero_category_settings_cancel")));
		updateConfirmState();
	}

	private void updateConfirmState() {
		this.confirmButton.enabled = this.allowEmpty || !this.field.getText().trim().isEmpty();
	}

	@Override
	public void updateScreen() {
		this.field.updateCursorCounter();
		updateConfirmState();
	}

	private void confirm() {
		if (!this.confirmButton.enabled) {
			return;
		}
		String val = this.field.getText().trim();
		if (!this.allowEmpty && val.isEmpty()) {
			return;
		}
		if (this.callback != null) {
			this.callback.onTextConfirmed(val);
		}
		this.mc.displayGuiScreen(this.parentScreen);
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		if (button.id == ID_CONFIRM) {
			confirm();
		} else if (button.id == ID_CANCEL) {
			this.mc.displayGuiScreen(this.parentScreen);
		} else if (button.id >= ID_PRESET_BASE && this.presets != null) {
			int idx = button.id - ID_PRESET_BASE;
			if (idx < this.presets.length) {
				this.field.setText(this.presets[idx][1]);
				this.field.setCursorPositionEnd();
				updateConfirmState();
			}
		}
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) {
		if (keyCode == KeyboardConstants.KEY_ESCAPE) {
			this.mc.displayGuiScreen(this.parentScreen);
			return;
		}
		if (keyCode == KeyboardConstants.KEY_RETURN || keyCode == KeyboardConstants.KEY_NUMPADENTER) {
			confirm();
			return;
		}
		if (this.field.textboxKeyTyped(typedChar, keyCode)) {
			updateConfirmState();
		}
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		this.field.mouseClicked(mouseX, mouseY, mouseButton);
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawPanelBackground();
		drawCenteredString(this.fontRendererObj, EnumChatFormatting.WHITE + this.title, this.width / 2, 22, 0xFFFFFF);
		if (this.hint != null && !this.hint.isEmpty()) {
			int hy = 42;
			for (String line : this.fontRendererObj.listFormattedStringToWidth(this.hint, Math.min(260, this.width - 16))) {
				drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + line, this.width / 2, hy, 0xAAAAAA);
				hy += 10;
			}
		}
		this.field.drawTextBox();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
