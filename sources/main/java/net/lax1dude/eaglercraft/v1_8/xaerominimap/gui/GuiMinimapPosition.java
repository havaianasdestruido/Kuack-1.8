package net.lax1dude.eaglercraft.v1_8.xaerominimap.gui;


import net.lax1dude.eaglercraft.v1_8.internal.KeyboardConstants;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapAPI;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapConfig;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapLayout;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapMath;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * Xaero's "Change Position" / Edit Mode screen.
 *
 * <p>
 * Left-click and drag the live minimap to any custom screen position, or click
 * one of the four corner presets. Arrow keys nudge by 1 px (Shift: 10 px).
 * Confirm commits to {@code options.txt}; Cancel / Esc restores the position
 * that was active when the screen opened.
 */
public class GuiMinimapPosition extends GuiMinimapScreen {

	private static final int ID_CONFIRM = 1;
	private static final int ID_CANCEL = 2;
	private static final int ID_PRESET_BASE = 10;

	private final int savedPreset;
	private final int savedX;
	private final int savedY;

	private boolean dragging = false;
	private int dragOffsetX;
	private int dragOffsetY;

	public GuiMinimapPosition(GuiScreen parent) {
		super(parent);
		MinimapConfig cfg = MinimapAPI.config;
		this.savedPreset = cfg.positionPreset;
		this.savedX = cfg.customX;
		this.savedY = cfg.customY;
	}

	@Override
	public void initGui() {
		super.initGui();
		int cx = this.width / 2;
		int w = Math.min(88, (this.width - 24) / 4);
		int totalW = w * 4 + 12;
		int x0 = cx - totalW / 2;
		String[] presetKeys = { "gui.xaero_preset_topleft", "gui.xaero_preset_topright",
				"gui.xaero_preset_bottom_left", "gui.xaero_preset_bottom_right" };
		for (int i = 0; i < 4; ++i) {
			GuiButton b = new GuiButton(ID_PRESET_BASE + i, x0 + i * (w + 4), this.height - 50, w, 20,
					I18n.format(presetKeys[i]));
			fitButton(b);
			this.buttonList.add(b);
		}
		this.buttonList.add(new GuiButton(ID_CONFIRM, cx - 104, this.height - 26, 100, 20,
				I18n.format("gui.xaero_category_confirm")));
		this.buttonList.add(new GuiButton(ID_CANCEL, cx + 4, this.height - 26, 100, 20,
				I18n.format("gui.xaero_category_settings_cancel")));
	}

	private boolean overMinimap(int mx, int my) {
		if (!MinimapAPI.shouldRenderMinimap(this.mc)) {
			return false;
		}
		MinimapLayout.Result r = MinimapAPI.getLayoutResult();
		return mx >= r.x - 6 && my >= r.y - 6 && mx < r.x + r.size + 6 && my < r.y + r.size + 6;
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
		if (mouseButton == 0 && overMinimap(mouseX, mouseY)) {
			MinimapLayout.Result r = MinimapAPI.getLayoutResult();
			this.dragging = true;
			this.dragOffsetX = mouseX - r.x;
			this.dragOffsetY = mouseY - r.y;
			MinimapConfig cfg = this.mc.gameSettings.minimapConfig;
			cfg.positionPreset = MinimapConfig.POS_CUSTOM;
			cfg.customX = r.x;
			cfg.customY = r.y;
			return;
		}
		super.mouseClicked(mouseX, mouseY, mouseButton);
	}

	@Override
	protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
		if (this.dragging && clickedMouseButton == 0) {
			MinimapConfig cfg = this.mc.gameSettings.minimapConfig;
			cfg.positionPreset = MinimapConfig.POS_CUSTOM;
			cfg.customX = MinimapMath.clamp(mouseX - this.dragOffsetX, 0, Math.max(0, this.width - 40));
			cfg.customY = MinimapMath.clamp(mouseY - this.dragOffsetY, 0, Math.max(0, this.height - 40));
		} else {
			super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
		}
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int state) {
		this.dragging = false;
		super.mouseReleased(mouseX, mouseY, state);
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		MinimapConfig cfg = this.mc.gameSettings.minimapConfig;
		if (button.id == ID_CONFIRM) {
			if (cfg.positionPreset != MinimapConfig.POS_CUSTOM) {
				MinimapLayout.Result r = MinimapAPI.getLayoutResult();
				cfg.customX = r.x;
				cfg.customY = r.y;
			}
			this.mc.gameSettings.saveOptions();
			MinimapAPI.printAction(this.mc, I18n.format("minimap.gui.editModeOff"));
			this.mc.displayGuiScreen(this.parentScreen);
			return;
		}
		if (button.id == ID_CANCEL) {
			cancelAndRestore();
			return;
		}
		if (button.id >= ID_PRESET_BASE && button.id < ID_PRESET_BASE + 4) {
			cfg.positionPreset = button.id - ID_PRESET_BASE;
			MinimapLayout.Result r = MinimapAPI.getLayoutResult();
			cfg.customX = r.x;
			cfg.customY = r.y;
		}
	}

	private void cancelAndRestore() {
		MinimapConfig cfg = this.mc.gameSettings.minimapConfig;
		cfg.positionPreset = this.savedPreset;
		cfg.customX = this.savedX;
		cfg.customY = this.savedY;
		this.mc.displayGuiScreen(this.parentScreen);
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) {
		if (keyCode == KeyboardConstants.KEY_ESCAPE) {
			cancelAndRestore();
			return;
		}
		if (keyCode == KeyboardConstants.KEY_RETURN || keyCode == KeyboardConstants.KEY_NUMPADENTER) {
			actionPerformed((GuiButton) this.buttonList.get(4));
			return;
		}
		MinimapConfig cfg = this.mc.gameSettings.minimapConfig;
		int step = GuiScreen.isShiftKeyDown() ? 10 : 1;
		int dx = 0;
		int dy = 0;
		if (keyCode == KeyboardConstants.KEY_LEFT) {
			dx = -step;
		} else if (keyCode == KeyboardConstants.KEY_RIGHT) {
			dx = step;
		} else if (keyCode == KeyboardConstants.KEY_UP) {
			dy = -step;
		} else if (keyCode == KeyboardConstants.KEY_DOWN) {
			dy = step;
		}
		if (dx != 0 || dy != 0) {
			MinimapLayout.Result r = MinimapAPI.getLayoutResult();
			cfg.positionPreset = MinimapConfig.POS_CUSTOM;
			cfg.customX = MinimapMath.clamp(r.x + dx, 0, Math.max(0, this.width - r.size));
			cfg.customY = MinimapMath.clamp(r.y + dy, 0, Math.max(0, this.height - r.size - r.infoHeight));
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		// Dim edges only; keep the world visible while dragging the minimap.
		drawRect(0, 0, this.width, 34, 0x90000000);
		drawRect(0, this.height - 56, this.width, this.height, 0x90000000);

		drawCenteredString(this.fontRendererObj, EnumChatFormatting.WHITE + I18n.format("gui.xaero_edit_mode"),
				this.width / 2, 6, 0xFFFFFF);
		drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + I18n.format("gui.xaero_minimap_guide"),
				this.width / 2, 19, 0xAAAAAA);

		super.drawScreen(mouseX, mouseY, partialTicks);

		// Draw selection frame just outside the live minimap bounds.
		if (MinimapAPI.shouldRenderMinimap(this.mc)) {
			MinimapLayout.Result r = MinimapAPI.getLayoutResult();
			boolean hov = this.dragging || overMinimap(mouseX, mouseY);
			int c = hov ? 0xFFFFFF55 : 0xFFCCCCCC;
			int x1 = r.x - 7;
			int y1 = r.y - 7;
			int x2 = r.x + r.size + 7;
			int y2 = r.y + r.size + 7;
			drawRect(x1 - 1, y1 - 1, x2 + 1, y1, c);
			drawRect(x1 - 1, y2, x2 + 1, y2 + 1, c);
			drawRect(x1 - 1, y1, x1, y2, c);
			drawRect(x2, y1, x2 + 1, y2, c);

			MinimapConfig cfg = this.mc.gameSettings.minimapConfig;
			String pos = "X: " + r.x + "  Y: " + r.y + "  ("
					+ (cfg.positionPreset == MinimapConfig.POS_CUSTOM ? I18n.format("minimap.value.position.custom")
							: I18n.format("gui.xaero_choose_a_preset"))
					+ ")";
			drawCenteredString(this.fontRendererObj, pos, this.width / 2, this.height - 64, 0xE0E0E0);
		} else if (this.mc.theWorld == null) {
			drawCenteredString(this.fontRendererObj, EnumChatFormatting.YELLOW + I18n.format("gui.xaero_not_ingame"),
					this.width / 2, this.height / 2 - 4, 0xFFFF55);
		}
	}
}
