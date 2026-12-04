package net.minecraft.client.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.lax1dude.eaglercraft.v1_8.Mouse;
import net.lax1dude.eaglercraft.v1_8.internal.KeyboardConstants;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The "About Distant Horizons" help screen, opened from the Distant Horizons
 * config screen. It is a single page of prose explaining how the renderer
 * works: what a level of detail is, where the far terrain comes from, how the
 * work is scheduled, what the quality presets change and how this port
 * differs from the upstream mod.
 *
 * <p>
 * Vanilla 1.8 screens do not scroll, so this one scrolls by hand: the mouse
 * wheel, the arrow keys, PgUp/PgDn and Home/End move the page, a scrollbar on
 * the right shows how much is left, and the panel edges fade when there is
 * more text above or below. Every section gets a coloured number badge, a rule
 * under its heading and a matching body indent, so the page stays readable
 * instead of being a wall of identical grey lines.
 *
 * <p>
 * All strings come from the language files, so the whole page is translated.
 * Values may contain '§' colour codes if a translation wants extra emphasis;
 * they are passed straight to the font renderer.
 */
public class GuiDistantHorizonsAbout extends GuiScreen {

	private static final String UPSTREAM_URL = "https://gitlab.com/distant-horizons-team/distant-horizons";

	private static final int ID_DONE = 200;
	private static final int ID_LINK = 201;
	private static final int ID_CONFIRM_LINK = 31102010;

	/** Height of one rendered text line, matching the 6pt GUI font. */
	private static final int LINE_H = 10;
	/** Inner margin between the panel border and the text. */
	private static final int PAD = 8;
	/** Pixels moved per mouse wheel notch. */
	private static final int SCROLL_STEP = 24;
	/** Width of the number badge drawn in front of a section heading. */
	private static final int BADGE_W = 11;

	private static final int STYLE_BODY = 0;
	private static final int STYLE_HEADING = 1;
	private static final int STYLE_FOOTER = 2;

	private static final int COLOR_PANEL = 0x8C0A0E14;
	private static final int COLOR_BODY = 0xFFE2E2E2;
	private static final int COLOR_INTRO = 0xFFFFFFFF;
	private static final int COLOR_FOOTER = 0xFF9C9C9C;

	/** Section heading key followed by its body key, in reading order. */
	private static final String[][] SECTIONS = new String[][] {
			{ "distanthorizons.about.what", "distanthorizons.about.what.body" },
			{ "distanthorizons.about.data", "distanthorizons.about.data.body" },
			{ "distanthorizons.about.draw", "distanthorizons.about.draw.body" },
			{ "distanthorizons.about.settings", "distanthorizons.about.settings.body" },
			{ "distanthorizons.about.port", "distanthorizons.about.port.body" } };

	/** One colour per section, used for its badge, heading and rule. */
	private static final int[] SECTION_COLORS = new int[] { 0xFFFFC24A, 0xFF63D2F5, 0xFF7FE08A, 0xFFFF8FD1,
			0xFFB9A5FF };

	private final GuiScreen parentGuiScreen;

	private int scroll = 0;
	private int contentHeight = 0;
	private int builtWidth = -1;

	private int panelLeft;
	private int panelTop;
	private int panelRight;
	private int panelBottom;
	private int textLeft;
	private int textWidth;

	private final List<Line> content = new ArrayList<Line>();

	private static class Line {
		final String text;
		final int color;
		final int style;
		final int indent;
		final int y;
		final int section;

		Line(String text, int color, int style, int indent, int y, int section) {
			this.text = text;
			this.color = color;
			this.style = style;
			this.indent = indent;
			this.y = y;
			this.section = section;
		}
	}

	public GuiDistantHorizonsAbout(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
	}

	public void initGui() {
		this.buttonList.clear();
		GuiButton link = new GuiButton(ID_LINK, this.width / 2 - 155, this.height - 26, 190, 20,
				I18n.format("distanthorizons.about.openLink"));
		GuiButton done = new GuiButton(ID_DONE, this.width / 2 + 40, this.height - 26, 115, 20,
				I18n.format("gui.done"));
		// a few translations of the link label are long enough to overflow the
		// button, so shrink the label instead of cutting it off
		fitButtonText(link);
		this.buttonList.add(link);
		this.buttonList.add(done);

		int panelW = Math.min(this.width - 20, 330);
		this.panelLeft = this.width / 2 - panelW / 2;
		this.panelRight = this.panelLeft + panelW;
		this.panelTop = 24;
		this.panelBottom = this.height - 30;
		this.textLeft = this.panelLeft + PAD;
		this.textWidth = panelW - PAD * 2 - 8;

		// the wording is wrapped for the current panel width, and wrapped again
		// if the window is resized (initGui runs for every resize)
		this.content.clear();
		this.contentHeight = 0;
		this.builtWidth = this.width;
		buildContent();
		clampScroll();
	}

	private void fitButtonText(GuiButton button) {
		int textWidth = this.fontRendererObj.getStringWidth(button.displayString);
		if (textWidth > button.width - 8) {
			float scale = (float) (button.width - 8) / (float) textWidth;
			button.fontScale = scale < 0.5F ? 0.5F : scale;
		} else {
			button.fontScale = 1.0F;
		}
	}

	private int viewHeight() {
		return this.panelBottom - PAD - (this.panelTop + PAD);
	}

	private int maxScroll() {
		int overflow = this.contentHeight - viewHeight();
		return overflow > 0 ? overflow : 0;
	}

	private void clampScroll() {
		int max = maxScroll();
		if (this.scroll > max) {
			this.scroll = max;
		}
		if (this.scroll < 0) {
			this.scroll = 0;
		}
	}

	private void scrollBy(int amount) {
		this.scroll += amount;
		clampScroll();
	}

	private int headingIndent() {
		return BADGE_W + 4;
	}

	private void buildContent() {
		this.content.clear();
		int y = 0;

		y = addParagraph(y, I18n.format("distanthorizons.about.intro"), COLOR_INTRO, STYLE_BODY, 0, 0, 0);

		for (int i = 0; i < SECTIONS.length; ++i) {
			int color = SECTION_COLORS[i];
			int indent = headingIndent();
			List<String> heading = this.fontRendererObj.listFormattedStringToWidth(
					EnumChatFormatting.BOLD + I18n.format(SECTIONS[i][0]), this.textWidth - indent);
			y += 14;
			for (int j = 0; j < heading.size(); ++j) {
				this.content.add(new Line(heading.get(j), color, STYLE_HEADING, j == 0 ? 0 : indent, y, i));
				y += LINE_H;
			}
			y += 3; // room for the rule drawn under the heading
			y = addParagraph(y, I18n.format(SECTIONS[i][1]), COLOR_BODY, STYLE_BODY, 0, indent, i);
		}

		addParagraph(y, I18n.format("distanthorizons.about.footer"), COLOR_FOOTER, STYLE_FOOTER, 12, 0, 0);
	}

	private int addParagraph(int y, String text, int color, int style, int gapTop, int indent, int section) {
		List<String> parts = this.fontRendererObj.listFormattedStringToWidth(text, this.textWidth - indent);
		int yy = y + gapTop;
		for (int i = 0; i < parts.size(); ++i) {
			this.content.add(new Line(parts.get(i), color, style, indent, yy, section));
			yy += LINE_H;
		}
		this.contentHeight = yy + 2;
		return yy;
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_LINK:
			// same confirmation prompt vanilla uses for links in chat
			this.mc.displayGuiScreen(new GuiConfirmOpenLink(this, UPSTREAM_URL, ID_CONFIRM_LINK, true));
			return;
		case ID_DONE:
			this.mc.displayGuiScreen(this.parentGuiScreen);
			return;
		default:
			break;
		}
	}

	public void confirmClicked(boolean result, int id) {
		if (id == ID_CONFIRM_LINK) {
			if (result) {
				EagRuntime.openLink(UPSTREAM_URL);
			}
			this.mc.displayGuiScreen(this);
		}
	}

	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0) {
			scrollBy(wheel > 0 ? -SCROLL_STEP : SCROLL_STEP);
		}
	}

	protected void keyTyped(char typedChar, int keyCode) {
		int page = Math.max(LINE_H * 4, viewHeight() - LINE_H * 2);
		switch (keyCode) {
		case KeyboardConstants.KEY_UP:
			scrollBy(-LINE_H * 2);
			return;
		case KeyboardConstants.KEY_DOWN:
			scrollBy(LINE_H * 2);
			return;
		case KeyboardConstants.KEY_PRIOR:
			scrollBy(-page);
			return;
		case KeyboardConstants.KEY_NEXT:
			scrollBy(page);
			return;
		case KeyboardConstants.KEY_HOME:
			this.scroll = 0;
			return;
		case KeyboardConstants.KEY_END:
			this.scroll = maxScroll();
			return;
		case KeyboardConstants.KEY_ESCAPE:
			this.mc.displayGuiScreen(this.parentGuiScreen);
			return;
		default:
			super.keyTyped(typedChar, keyCode);
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		if (this.builtWidth != this.width) {
			// stale wrap from before the resize
			initGui();
		}

		this.drawDefaultBackground();
		drawPanel();

		String title = EnumChatFormatting.WHITE + I18n.format("distanthorizons.gui.aboutTitle");
		this.drawCenteredString(this.fontRendererObj, title, this.width / 2, 8, 16777215);

		int contentTop = this.panelTop + PAD;
		int contentBottom = this.panelBottom - PAD;
		int max = maxScroll();

		drawContent(contentTop, contentBottom);

		// edge fades, so it is obvious the page continues in that direction
		if (this.scroll > 0) {
			this.drawGradientRect(this.panelLeft + 1, contentTop - PAD, this.panelRight - 1, contentTop + 8, 0xD90A0E14,
					0x000A0E14);
		}
		if (this.scroll < max) {
			this.drawGradientRect(this.panelLeft + 1, contentBottom - 8, this.panelRight - 1, contentBottom + PAD,
					0x000A0E14, 0xD90A0E14);
		}
		if (max > 0) {
			drawScrollbar(contentTop, contentBottom, max);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void drawPanel() {
		drawRect(this.panelLeft, this.panelTop, this.panelRight, this.panelBottom, COLOR_PANEL);
		drawRect(this.panelLeft, this.panelTop, this.panelRight, this.panelTop + 1, 0x66FFFFFF);
		drawRect(this.panelLeft, this.panelBottom - 1, this.panelRight, this.panelBottom, 0x66FFFFFF);
	}

	private void drawContent(int contentTop, int contentBottom) {
		int offset = contentTop - this.scroll;
		for (int i = 0, l = this.content.size(); i < l; ++i) {
			Line line = this.content.get(i);
			int y = offset + line.y;
			if (y + LINE_H < contentTop || y > contentBottom) {
				continue;
			}
			int x = this.textLeft + line.indent;
			if (line.style == STYLE_HEADING && line.indent == 0) {
				int badge = SECTION_COLORS[line.section];
				drawRect(x, y, x + BADGE_W, y + LINE_H, badge);
				this.drawCenteredString(this.fontRendererObj, "" + (line.section + 1), x + BADGE_W / 2 + 1, y + 1,
						0xFF16181F);
				// the rule goes under the heading, so skip it while a long
				// heading still has another line to draw
				boolean wrapped = i + 1 < l && this.content.get(i + 1).style == STYLE_HEADING
						&& this.content.get(i + 1).section == line.section;
				if (!wrapped) {
					drawRect(x, y + LINE_H + 2, x + this.textWidth, y + LINE_H + 3,
							(badge & 0x00FFFFFF) | 0x55000000);
				}
			}
			this.drawString(this.fontRendererObj, line.text, x, y, line.color);
		}
	}

	private void drawScrollbar(int contentTop, int contentBottom, int max) {
		int trackX = this.panelRight - 5;
		int trackH = contentBottom - contentTop;
		drawRect(trackX, contentTop, trackX + 2, contentBottom, 0x30FFFFFF);

		int thumbH = trackH * viewHeight() / (this.contentHeight > 1 ? this.contentHeight : 1);
		if (thumbH < 12) {
			thumbH = 12;
		}
		if (thumbH > trackH) {
			thumbH = trackH;
		}
		int thumbY = contentTop + (trackH - thumbH) * this.scroll / (max > 0 ? max : 1);
		drawRect(trackX, thumbY, trackX + 2, thumbY + thumbH, 0xB0FFFFFF);
	}
}
