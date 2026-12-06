package net.lax1dude.eaglercraft.v1_8.xaerominimap.gui;

import net.lax1dude.eaglercraft.v1_8.HString;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapConfig;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapMath;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/** Formatting helpers shared by the minimap settings widgets. */
public final class MinimapGuiUtil {

	private MinimapGuiUtil() {
	}

	public static String formatNumeric(MinimapConfig.OptionDef def, float value) {
		int iv = Math.round(value);
		switch (def.format) {
		case MinimapConfig.FMT_PERCENT:
			return iv + "%";
		case MinimapConfig.FMT_AUTO:
			return iv <= (int) def.min ? I18n.format("gui.xaero_ui_scale_auto") : String.valueOf(iv);
		case MinimapConfig.FMT_UNLIMITED:
			return iv <= (int) def.min ? I18n.format("gui.xaero_unlimited") : String.valueOf(iv);
		case MinimapConfig.FMT_NEVER:
			return iv <= (int) def.min ? I18n.format("minimap.value.never") : String.valueOf(iv);
		case MinimapConfig.FMT_OFF:
			return iv <= (int) def.min ? I18n.format("options.off") : String.valueOf(iv);
		case MinimapConfig.FMT_MS:
			return iv == 0 ? "0s" : HString.format("%.1fs", Float.valueOf(iv / 1000.0F));
		case MinimapConfig.FMT_BLOCKS:
			return iv + " " + I18n.format("minimap.value.blocks");
		case MinimapConfig.FMT_CHUNKS:
			// Used for cave roof size (odd NxN).
			return iv + "x" + iv;
		case MinimapConfig.FMT_MULT:
			return HString.format("%.1fx", Float.valueOf(value));
		case MinimapConfig.FMT_NONE_ITEM:
			return "-".equals(def.labelKey) ? I18n.format("minimap.value.none") : String.valueOf(iv);
		case MinimapConfig.FMT_RAW:
		default:
			return def.type == MinimapConfig.TYPE_FLOAT ? HString.format("%.2f", Float.valueOf(value))
					: String.valueOf(iv);
		}
	}

	/** 1.8 Locale returns the key itself when untranslated. */
	public static boolean hasKey(String key) {
		return key != null && !key.isEmpty() && !key.equals(I18n.format(key));
	}

	public static String formatBool(boolean b) {
		return b ? EnumChatFormatting.GREEN + I18n.format("options.on")
				: EnumChatFormatting.RED + I18n.format("options.off");
	}

	public static String trimToWidth(FontRenderer fr, String s, int maxWidth) {
		if (s == null) {
			return "";
		}
		if (fr.getStringWidth(s) <= maxWidth) {
			return s;
		}
		String ell = "...";
		int ellW = fr.getStringWidth(ell);
		StringBuilder sb = new StringBuilder();
		int w = 0;
		for (int i = 0; i < s.length(); ++i) {
			char c = s.charAt(i);
			if (c == '\u00a7' && i + 1 < s.length()) {
				sb.append(c).append(s.charAt(++i));
				continue;
			}
			int cw = fr.getCharWidth(c);
			if (w + cw + ellW > maxWidth) {
				break;
			}
			sb.append(c);
			w += cw;
		}
		return sb.toString() + ell;
	}

	/** Shrinks a button's font scale (and clips if still too wide) so labels never overflow. */
	public static void fitButtonText(GuiButton btn, FontRenderer fr) {
		if (btn == null || btn.displayString == null || fr == null) {
			return;
		}
		btn.fontScale = 1.0F;
		String plain = btn.displayString;
		int avail = btn.width - 8;
		int w = fr.getStringWidth(plain);
		if (w <= avail) {
			return;
		}
		float scale = Math.max(0.72F, (float) avail / (float) w);
		if (scale < 0.98F) {
			btn.fontScale = scale;
			if (fr.getStringWidth(plain) * scale <= avail) {
				return;
			}
		}
		btn.fontScale = 1.0F;
		btn.displayString = trimToWidth(fr, plain, avail);
	}

	/** True if the option defines a 16-color palette (renders a color swatch on the button). */
	public static boolean isColorEnum(MinimapConfig.OptionDef def) {
		if (def.enumValueKeys == null || def.enumValueKeys.length != 16) {
			return false;
		}
		return "gui.xaero_black".equals(def.enumValueKeys[0]) && "gui.xaero_white".equals(def.enumValueKeys[15]);
	}

	public static int swatchRGB(int colorIndex, boolean bright) {
		int[] pal = bright ? MinimapConfig.WAYPOINT_COLOR_RGB : MinimapConfig.CHAT_COLOR_RGB;
		return pal[MinimapMath.clamp(colorIndex, 0, 15)];
	}
}
