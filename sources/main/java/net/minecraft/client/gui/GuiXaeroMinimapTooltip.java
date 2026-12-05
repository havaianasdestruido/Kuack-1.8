package net.minecraft.client.gui;

import java.util.List;

import net.minecraft.client.gui.FontRenderer;

/**
 * Shared tooltip drawer for the Xaero's Minimap config screens, so every
 * submenu renders option help text exactly like the main screen does: a dark
 * plate, 300px word wrap and clamped to the screen edges.
 */
public final class GuiXaeroMinimapTooltip {

	private GuiXaeroMinimapTooltip() {
	}

	@SuppressWarnings("unchecked")
	public static void draw(GuiScreen screen, FontRenderer fontRenderer, int mouseX, int mouseY, String text) {
		if (text == null || text.length() == 0) {
			return;
		}
		List<String> lines = fontRenderer.listFormattedStringToWidth(text, 300);
		int w = 0;
		for (int i = 0; i < lines.size(); ++i) {
			int lw = fontRenderer.getStringWidth(lines.get(i));
			if (lw > w) {
				w = lw;
			}
		}
		int x = mouseX + 12;
		int y = mouseY - 12;
		if (x + w + 8 > screen.width) {
			x = screen.width - w - 8;
		}
		if (y < 4) {
			y = 4;
		}
		int h = lines.size() * 10 + 8;
		Gui.drawRect(x - 3, y - 3, x + w + 3, y + h - 3, 0xF0100010);
		Gui.drawRect(x - 2, y - 2, x + w + 2, y + h - 4, 0xF0201028);
		for (int i = 0; i < lines.size(); ++i) {
			fontRenderer.drawStringWithShadow(lines.get(i), x, y + i * 10, 0xFFFFFFFF);
		}
	}
}
