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
 * The "About Xaero's Minimap" help page, opened from the minimap config
 * screen - the same idea as the Distant Horizons about page: a single page of
 * prose that explains what the port draws, where the map data comes from, what
 * the options change, and how this differs from the upstream mod.
 *
 * <p>
 * Vanilla 1.8 screens do not scroll, so this one scrolls by hand: the mouse
 * wheel, the arrow keys and PgUp/PgDn move the page and a scrollbar shows how
 * much is left. All strings come from the language files.
 */
public class GuiXaeroMinimapAbout extends GuiScreen {

	private static final String UPSTREAM_URL = "https://www.curseforge.com/minecraft/mc-mods/xaeros-minimap";

	private static final int ID_DONE = 200;
	private static final int ID_LINK = 201;
	private static final int ID_CONFIRM_LINK = 31102011;

	private static final int LINE_H = 10;
	private static final int PAD = 8;
	private static final int SCROLL_STEP = 24;

	private static final int COLOR_PANEL = 0x8C14100A;
	private static final int COLOR_BODY = 0xFFE2E2E2;
	private static final int COLOR_INTRO = 0xFFFFFFFF;
	private static final int COLOR_HEADING = 0xFFFFD24A;
	private static final int COLOR_FOOTER = 0xFF9C9C9C;

	/** Section heading key followed by its body key, in reading order. */
	private static final String[][] SECTIONS = new String[][] {
			{ "xaerominimap.about.map", "xaerominimap.about.map.body" },
			{ "xaerominimap.about.data", "xaerominimap.about.data.body" },
			{ "xaerominimap.about.waypoints", "xaerominimap.about.waypoints.body" },
			{ "xaerominimap.about.settings", "xaerominimap.about.settings.body" },
			{ "xaerominimap.about.port", "xaerominimap.about.port.body" } };

	private static class Line {
		final String text;
		final int color;
		final boolean heading;
		final int y;

		Line(String text, int color, boolean heading, int y) {
			this.text = text;
			this.color = color;
			this.heading = heading;
			this.y = y;
		}
	}

	private final GuiScreen parentGuiScreen;
	private final List<Line> content = new ArrayList<>();
	private int scroll = 0;
	private int contentHeight = 0;
	private int panelLeft;
	private int panelRight;
	private int panelTop;
	private int panelBottom;
	private int textLeft;
	private int textWidth;
	private int builtWidth = -1;

	public GuiXaeroMinimapAbout(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
	}

	public void initGui() {
		this.buttonList.clear();
		GuiButton link = new GuiButton(ID_LINK, this.width / 2 - 155, this.height - 26, 190, 20,
				I18n.format("xaerominimap.about.openLink"));
		GuiButton done = new GuiButton(ID_DONE, this.width / 2 + 40, this.height - 26, 115, 20,
				I18n.format("gui.done"));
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

	private void buildContent() {
		this.content.clear();
		int y = addParagraph(0, I18n.format("xaerominimap.about.intro"), COLOR_INTRO, 0);
		for (int i = 0; i < SECTIONS.length; ++i) {
			y += 12;
			List<String> heading = this.fontRendererObj.listFormattedStringToWidth(
					EnumChatFormatting.BOLD + I18n.format(SECTIONS[i][0]), this.textWidth);
			for (int j = 0; j < heading.size(); ++j) {
				this.content.add(new Line(heading.get(j), COLOR_HEADING, true, y));
				y += LINE_H;
			}
			y += 2;
			y = addParagraph(y, I18n.format(SECTIONS[i][1]), COLOR_BODY, 4);
		}
		y = addParagraph(y + 12, I18n.format("xaerominimap.about.footer"), COLOR_FOOTER, 0);
		this.contentHeight = y + 2;
	}

	private int addParagraph(int y, String text, int color, int gapTop) {
		List<String> parts = this.fontRendererObj.listFormattedStringToWidth(text, this.textWidth);
		int yy = y + gapTop;
		for (int i = 0; i < parts.size(); ++i) {
			this.content.add(new Line(parts.get(i), color, false, yy));
			yy += LINE_H;
		}
		return yy;
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_LINK:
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
			initGui();
		}
		this.drawDefaultBackground();
		drawRect(this.panelLeft, this.panelTop, this.panelRight, this.panelBottom, COLOR_PANEL);
		drawRect(this.panelLeft, this.panelTop, this.panelRight, this.panelTop + 1, 0x66FFFFFF);
		drawRect(this.panelLeft, this.panelBottom - 1, this.panelRight, this.panelBottom, 0x66FFFFFF);

		this.drawCenteredString(this.fontRendererObj,
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.aboutTitle"), this.width / 2, 8, 16777215);

		int contentTop = this.panelTop + PAD;
		int contentBottom = this.panelBottom - PAD;
		int offset = contentTop - this.scroll;
		for (int i = 0, l = this.content.size(); i < l; ++i) {
			Line line = this.content.get(i);
			int y = offset + line.y;
			if (y + LINE_H < contentTop || y > contentBottom) {
				continue;
			}
			this.drawString(this.fontRendererObj, line.text, this.textLeft, y, line.color);
			if (line.heading) {
				int w = Math.min(this.textWidth, this.fontRendererObj.getStringWidth(line.text));
				drawRect(this.textLeft, y + LINE_H, this.textLeft + w, y + LINE_H + 1, 0x55FFD24A);
			}
		}

		int max = maxScroll();
		if (this.scroll > 0) {
			this.drawGradientRect(this.panelLeft + 1, contentTop - PAD, this.panelRight - 1, contentTop + 8,
					0xD914100A, 0x0014100A);
		}
		if (this.scroll < max) {
			this.drawGradientRect(this.panelLeft + 1, contentBottom - 8, this.panelRight - 1, contentBottom + PAD,
					0x0014100A, 0xD914100A);
		}
		if (max > 0) {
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

		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
