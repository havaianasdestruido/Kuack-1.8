package net.lax1dude.eaglercraft.v1_8.xaerominimap.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.lax1dude.eaglercraft.v1_8.Mouse;
import net.lax1dude.eaglercraft.v1_8.internal.KeyboardConstants;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapMath;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiConfirmOpenLink;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * Scrollable About / Instructions screen for the built-in Xaero's Minimap
 * (1.8.8) port, with upstream attribution, feature summary, default controls and
 * fair-play documentation.
 */
public class GuiMinimapAbout extends GuiMinimapScreen implements GuiYesNoCallback {

	private static final String UPSTREAM_URL = "https://www.curseforge.com/minecraft/mc-mods/xaeros-minimap";
	private static final int ID_DONE = 1;
	private static final int ID_LINK = 2;
	private static final int ID_CONFIRM_LINK = 31102011;

	private static final String[][] SECTIONS = {
			{ "minimap.about.features", "minimap.about.features.body" },
			{ "minimap.about.keys", "minimap.about.keys.body" },
			{ "minimap.about.waypoints", "minimap.about.waypoints.body" },
			{ "minimap.about.fairplay", "minimap.about.fairplay.body" },
			{ "minimap.about.port", "minimap.about.port.body" },
	};

	private static final int LINE_H = 10;
	private static final int PAD = 8;
	private static final int COLOR_PANEL = 0xC010141C;

	private static final class Line {
		final String text;
		final int color;
		final boolean heading;
		final int indent;
		final int y;

		Line(String text, int color, boolean heading, int indent, int y) {
			this.text = text;
			this.color = color;
			this.heading = heading;
			this.indent = indent;
			this.y = y;
		}
	}

	private final List<Line> lines = new ArrayList<Line>();
	private int scroll = 0;
	private int contentHeight = 0;
	private int panelLeft;
	private int panelRight;
	private int panelTop;
	private int panelBottom;
	private int textWidth;

	public GuiMinimapAbout(GuiScreen parent) {
		super(parent);
	}

	@Override
	public void initGui() {
		super.initGui();
		this.panelTop = 26;
		this.panelBottom = this.height - 34;
		int pw = Math.min(340, this.width - 12);
		this.panelLeft = (this.width - pw) / 2;
		this.panelRight = this.panelLeft + pw;
		this.textWidth = pw - PAD * 2 - 6;

		GuiButton link = new GuiButton(ID_LINK, this.panelLeft, this.height - 26, pw / 2 - 2, 20,
				I18n.format("minimap.about.openLink"));
		fitButton(link);
		this.buttonList.add(link);
		this.buttonList.add(new GuiButton(ID_DONE, this.panelLeft + pw / 2 + 2, this.height - 26, pw / 2 - 2, 20,
				I18n.format("gui.done")));
		buildContent();
		this.scroll = MinimapMath.clamp(this.scroll, 0, maxScroll());
	}

	private void buildContent() {
		this.lines.clear();
		int y = 2;
		y = addParagraph(y, I18n.format("minimap.about.intro"), 0xFFE0E8F0, false, 0, 0);
		y += 6;
		for (int i = 0; i < SECTIONS.length; ++i) {
			y = addParagraph(y, EnumChatFormatting.AQUA + I18n.format(SECTIONS[i][0]), 0xFF55FFFF, true, 4, 0);
			y += 3;
			y = addParagraph(y, I18n.format(SECTIONS[i][1]), 0xFFD8D8D8, false, 0, 10);
			y += 6;
		}
		addParagraph(y, I18n.format("minimap.about.footer"), 0xFF999999, false, 4, 0);
	}

	private int addParagraph(int y, String text, int color, boolean heading, int gapTop, int indent) {
		List<String> parts = this.fontRendererObj.listFormattedStringToWidth(text, this.textWidth - indent);
		int yy = y + gapTop;
		for (int i = 0; i < parts.size(); ++i) {
			this.lines.add(new Line(parts.get(i), color, heading && i == 0, indent, yy));
			yy += LINE_H;
		}
		this.contentHeight = yy + 2;
		return yy;
	}

	private int viewHeight() {
		return Math.max(20, this.panelBottom - this.panelTop - PAD * 2);
	}

	private int maxScroll() {
		return Math.max(0, this.contentHeight - viewHeight());
	}

	private void scrollBy(int delta) {
		this.scroll = MinimapMath.clamp(this.scroll + delta, 0, maxScroll());
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (button.id == ID_LINK) {
			this.mc.displayGuiScreen(new GuiConfirmOpenLink(this, UPSTREAM_URL, ID_CONFIRM_LINK, true));
		} else if (button.id == ID_DONE) {
			closeToParent();
		}
	}

	@Override
	public void confirmClicked(boolean result, int id) {
		if (id == ID_CONFIRM_LINK) {
			if (result) {
				EagRuntime.openLink(UPSTREAM_URL);
			}
			this.mc.displayGuiScreen(this);
		}
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0) {
			scrollBy(wheel > 0 ? -24 : 24);
		}
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) {
		int page = Math.max(LINE_H * 4, viewHeight() - LINE_H * 2);
		if (keyCode == KeyboardConstants.KEY_UP) {
			scrollBy(-LINE_H * 2);
			return;
		}
		if (keyCode == KeyboardConstants.KEY_DOWN) {
			scrollBy(LINE_H * 2);
			return;
		}
		if (keyCode == KeyboardConstants.KEY_PRIOR) {
			scrollBy(-page);
			return;
		}
		if (keyCode == KeyboardConstants.KEY_NEXT) {
			scrollBy(page);
			return;
		}
		if (keyCode == KeyboardConstants.KEY_HOME) {
			this.scroll = 0;
			return;
		}
		if (keyCode == KeyboardConstants.KEY_END) {
			this.scroll = maxScroll();
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		// Clicking scrollbar track pages up/down.
		int trackX = this.panelRight - 5;
		if (mouseButton == 0 && mouseX >= trackX - 2 && mouseX <= trackX + 4 && mouseY >= this.panelTop
				&& mouseY <= this.panelBottom && maxScroll() > 0) {
			float t = (float) (mouseY - this.panelTop - PAD) / (float) viewHeight();
			this.scroll = (int) (t * maxScroll());
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawPanelBackground();
		drawCenteredString(this.fontRendererObj, EnumChatFormatting.WHITE + I18n.format("minimap.about.title"),
				this.width / 2, 8, 0xFFFFFF);

		drawRect(this.panelLeft, this.panelTop, this.panelRight, this.panelBottom, COLOR_PANEL);
		drawRect(this.panelLeft, this.panelTop, this.panelRight, this.panelTop + 1, 0x55FFFFFF);
		drawRect(this.panelLeft, this.panelBottom - 1, this.panelRight, this.panelBottom, 0x55FFFFFF);

		int top = this.panelTop + PAD;
		int bottom = this.panelBottom - PAD;
		int offset = top - this.scroll;
		for (int i = 0; i < this.lines.size(); ++i) {
			Line ln = this.lines.get(i);
			int y = offset + ln.y;
			if (y + LINE_H < top || y > bottom) {
				continue;
			}
			int x = this.panelLeft + PAD + ln.indent;
			if (ln.heading) {
				drawRect(x, y + LINE_H + 1, x + this.textWidth - ln.indent, y + LINE_H + 2, 0x3355FFFF);
			}
			this.fontRendererObj.drawString(ln.text, x, y, ln.color, false);
		}

		if (this.scroll > 0) {
			drawGradientRect(this.panelLeft + 1, this.panelTop + 1, this.panelRight - 1, top + 6, 0xFF10141C,
					0x0010141C);
		}
		if (this.scroll < maxScroll()) {
			drawGradientRect(this.panelLeft + 1, bottom - 6, this.panelRight - 1, this.panelBottom - 1, 0x0010141C,
					0xFF10141C);
		}
		if (maxScroll() > 0) {
			int trackX = this.panelRight - 5;
			int trackH = viewHeight();
			drawRect(trackX, top, trackX + 2, bottom, 0x30FFFFFF);
			int thumbH = Math.max(12, Math.min(trackH, trackH * trackH / Math.max(1, this.contentHeight)));
			int thumbY = top + (trackH - thumbH) * this.scroll / maxScroll();
			drawRect(trackX, thumbY, trackX + 2, thumbY + thumbH, 0xB0FFFFFF);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
		if (MinimapGuiUtil.hasKey("minimap.about.openLink.tooltip") && !this.buttonList.isEmpty()
				&& ((GuiButton) this.buttonList.get(0)).isMouseOver()) {
			drawTooltipBox(mouseX, mouseY, I18n.format("minimap.about.openLink.tooltip"));
		}
	}
}
