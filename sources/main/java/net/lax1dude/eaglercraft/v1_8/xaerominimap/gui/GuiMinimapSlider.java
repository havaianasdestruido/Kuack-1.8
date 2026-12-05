package net.lax1dude.eaglercraft.v1_8.xaerominimap.gui;

import net.lax1dude.eaglercraft.v1_8.opengl.GlStateManager;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;

/**
 * Discrete-step slider bound to a {@link MinimapConfig.OptionDef}, matching the
 * knob-drag behavior of {@code GuiDistantHorizonsSlider} with mouse-wheel and
 * right-click step-down support.
 */
public class GuiMinimapSlider extends GuiButton {

	public final MinimapConfig.OptionDef def;
	private final MinimapConfig cfg;
	private final String label;
	private boolean dragging = false;

	public GuiMinimapSlider(MinimapConfig cfg, MinimapConfig.OptionDef def, int x, int y, int width, String label) {
		super(def.id, x, y, width, 20, "");
		this.cfg = cfg;
		this.def = def;
		this.label = label;
		updateText();
	}

	public void updateText() {
		float v = cfg.getNumeric(def.id);
		String full = label + ": " + MinimapGuiUtil.formatNumeric(def, v);
		this.displayString = full;
	}

	private void setFromMouse(int mouseX) {
		float t = (float) (mouseX - (this.xPosition + 4)) / (float) Math.max(1, this.width - 8);
		t = t < 0.0F ? 0.0F : (t > 1.0F ? 1.0F : t);
		float range = def.max - def.min;
		float v = def.min + range * t;
		if (def.steps > 1 && range > 0.0F) {
			float stepSize = range / (float) def.steps;
			v = def.min + Math.round((v - def.min) / stepSize) * stepSize;
		} else if (def.type == MinimapConfig.TYPE_INT) {
			v = Math.round(v);
		}
		cfg.setNumeric(def.id, v);
		updateText();
	}

	public void stepBy(int dir) {
		float range = def.max - def.min;
		float stepSize = def.steps > 1 ? range / def.steps : 1.0F;
		float v = cfg.getNumeric(def.id) + stepSize * dir;
		cfg.setNumeric(def.id, v);
		updateText();
	}

	@Override
	public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
		if (super.mousePressed(mc, mouseX, mouseY)) {
			this.dragging = true;
			setFromMouse(mouseX);
			return true;
		}
		return false;
	}

	@Override
	public void mouseReleased(int mouseX, int mouseY) {
		this.dragging = false;
	}

	@Override
	protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {
		if (this.dragging) {
			setFromMouse(mouseX);
		}
		if (this.enabled) {
			int denom = this.width - 8;
			float t = (cfg.getNumeric(def.id) - def.min) / Math.max(1.0E-4F, def.max - def.min);
			int knobX = this.xPosition + (int) (t * denom);
			drawRect(knobX, this.yPosition + 2, knobX + 4, this.yPosition + this.height - 2, 0xFFFFFFFF);
			// Redraw label over the knob so text stays legible.
			GlStateManager.enableBlend();
			int color = this.hovered ? 0xFFFFA0 : 0xE0E0E0;
			drawCenteredString(mc.fontRendererObj, this.displayString, this.xPosition + this.width / 2,
					this.yPosition + (this.height - 8) / 2, color);
		}
	}

	@Override
	public void drawButton(Minecraft mc, int mouseX, int mouseY) {
		this.updateText();
		MinimapGuiUtil.fitButtonText(this, mc.fontRendererObj);
		super.drawButton(mc, mouseX, mouseY);
	}

	public boolean isDragging() {
		return dragging;
	}
}
