package net.lax1dude.eaglercraft.v1_8.xaerominimap.gui;

import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;

/**
 * Button widget for boolean, enum, string and action rows in the minimap
 * settings screens. Color enums render a live palette swatch on the left edge
 * of the button. Right-clicking an enum cycles backwards (handled by
 * {@link GuiMinimapSettings}).
 */
public class GuiMinimapOptionButton extends GuiButton {

	public final MinimapConfig.OptionDef def;
	private final MinimapConfig cfg;
	private final String label;
	private boolean swatch;

	public GuiMinimapOptionButton(MinimapConfig cfg, MinimapConfig.OptionDef def, int x, int y, int width,
			String label) {
		super(def.id, x, y, width, 20, "");
		this.cfg = cfg;
		this.def = def;
		this.label = label;
		refreshText();
	}

	public void refreshText() {
		String val;
		swatch = false;
		switch (def.type) {
		case MinimapConfig.TYPE_BOOL:
			val = MinimapGuiUtil.formatBool(cfg.getBool(def.id));
			break;
		case MinimapConfig.TYPE_ENUM:
			int idx = (int) cfg.getNumeric(def.id);
			if (def.enumValueKeys != null && def.enumValueKeys.length > 0) {
				idx = ((idx % def.enumValueKeys.length) + def.enumValueKeys.length) % def.enumValueKeys.length;
				val = I18n.format(def.enumValueKeys[idx]);
				swatch = MinimapGuiUtil.isColorEnum(def);
			} else {
				val = String.valueOf(idx);
			}
			break;
		case MinimapConfig.TYPE_STRING:
			String s = cfg.getString(def.id);
			if (def.format == MinimapConfig.FMT_NONE_ITEM && (s.isEmpty() || s.equals("-"))) {
				val = I18n.format("minimap.value.none");
			} else {
				val = s;
			}
			break;
		case MinimapConfig.TYPE_ACTION:
		default:
			this.displayString = label;
			return;
		}
		this.displayString = label + ": " + val;
	}

	@Override
	public void drawButton(Minecraft mc, int mouseX, int mouseY) {
		refreshText();
		int pad = swatch ? 16 : 6;
		String text = this.displayString;
		this.displayString = MinimapGuiUtil.trimToWidth(mc.fontRendererObj, text, this.width - pad - 4);
		super.drawButton(mc, mouseX, mouseY);
		this.displayString = text;
		if (swatch && this.visible) {
			int rgb = MinimapGuiUtil.swatchRGB((int) cfg.getNumeric(def.id), true);
			int sx = this.xPosition + 4;
			int sy = this.yPosition + 4;
			drawRect(sx - 1, sy - 1, sx + 11, sy + 13, this.enabled ? 0xFF000000 : 0xFF444444);
			int c = this.enabled ? rgb : ((rgb >> 1) & 0x7F7F7F);
			drawRect(sx, sy, sx + 10, sy + 12, 0xFF000000 | c);
		}
	}
}
