package net.lax1dude.eaglercraft.v1_8.xaerominimap.gui;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.internal.KeyboardConstants;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapAPI;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/**
 * Base class for all built-in Xaero's Minimap screens.
 *
 * <p>
 * Like the upstream mod, minimap screens do not pause the game and leave the
 * live minimap visible behind them. Provides the shared tooltip box, trimmed
 * button labels and parent-screen navigation.
 */
public abstract class GuiMinimapScreen extends GuiScreen {

	protected final GuiScreen parentScreen;
	protected String hoveredTooltip = null;

	protected GuiMinimapScreen(GuiScreen parentScreen) {
		this.parentScreen = parentScreen;
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		this.labelList.clear();
	}

	protected void closeToParent() {
		if (this.mc != null && this.mc.gameSettings != null) {
			this.mc.gameSettings.saveOptions();
		}
		MinimapAPI.saveWaypointsNow();
		this.mc.displayGuiScreen(this.parentScreen);
	}

	@Override
	public void onGuiClosed() {
		if (this.mc != null && this.mc.gameSettings != null) {
			this.mc.gameSettings.saveOptions();
		}
		MinimapAPI.saveWaypointsNow();
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) {
		if (keyCode == KeyboardConstants.KEY_ESCAPE || keyCode == this.mc.gameSettings.keyBindXmSettings.getKeyCode()
				|| keyCode == this.mc.gameSettings.keyBindInventory.getKeyCode()) {
			closeToParent();
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	protected void mouseReleased(int mouseX, int mouseY, int state) {
		super.mouseReleased(mouseX, mouseY, state);
		for (int i = 0; i < this.buttonList.size(); ++i) {
			GuiButton b = (GuiButton) this.buttonList.get(i);
			if (b instanceof GuiMinimapSlider) {
				((GuiMinimapSlider) b).mouseReleased(mouseX, mouseY);
			}
		}
	}

	protected void drawTooltipBox(int mouseX, int mouseY, String text) {
		if (text == null || text.isEmpty()) {
			return;
		}
		int maxW = Math.min(240, Math.max(120, this.width - 24));
		List<String> lines = this.fontRendererObj.listFormattedStringToWidth(text, maxW);
		int w = 0;
		for (int i = 0; i < lines.size(); ++i) {
			int lw = this.fontRendererObj.getStringWidth(lines.get(i));
			if (lw > w) {
				w = lw;
			}
		}
		int x = mouseX + 12;
		int y = mouseY - 12;
		int h = lines.size() * 10 + 6;
		if (x + w + 6 > this.width) {
			x = this.width - w - 6;
		}
		if (x < 2) {
			x = 2;
		}
		if (y + h > this.height - 4) {
			y = this.height - h - 4;
		}
		if (y < 4) {
			y = 4;
		}
		drawRect(x - 3, y - 3, x + w + 3, y + h - 3, 0xF0100010);
		drawRect(x - 3, y - 3, x + w + 3, y - 2, 0xFF5040A0);
		drawRect(x - 3, y + h - 4, x + w + 3, y + h - 3, 0xFF282050);
		for (int i = 0; i < lines.size(); ++i) {
			this.fontRendererObj.drawString(lines.get(i), x, y + i * 10, 0xFFFFFF, false);
		}
	}

	protected static void fitButton(GuiButton btn) {
		MinimapGuiUtil.fitButtonText(btn, net.minecraft.client.Minecraft.getMinecraft().fontRendererObj);
	}

	/** Draws a semi-transparent panel so text stays readable over the live world. */
	protected void drawPanelBackground() {
		if (this.mc.theWorld != null) {
			drawGradientRect(0, 0, this.width, this.height, 0xB0101018, 0xD0101018);
		} else {
			this.drawDefaultBackground();
		}
	}
}
