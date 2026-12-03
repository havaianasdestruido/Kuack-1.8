package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.HString;
import net.minecraft.client.Minecraft;

/**
 * Slider used by the Distant Horizons config screens, styled after the
 * upstream config rows: a label with the live value on the button face.
 */
public class GuiDistantHorizonsSlider extends GuiButton {

	/** Value format for the row label. */
	public static final int FMT_INT = 0;
	public static final int FMT_FLOAT1 = 1;

	private final String label;
	public float value;
	private final float minValue;
	private final float maxValue;
	private final int steps;
	private final int format;
	private final String suffix;
	private boolean dragging = false;

	public GuiDistantHorizonsSlider(int id, int x, int y, int width, String label, float min, float max, int steps,
			int format, String suffix, float current) {
		super(id, x, y, width, 20, "");
		this.label = label;
		this.minValue = min;
		this.maxValue = max;
		this.steps = steps;
		this.format = format;
		this.suffix = suffix == null ? "" : suffix;
		this.value = clamp(current);
		updateText();
	}

	private float clamp(float v) {
		if (v < minValue) {
			return minValue;
		}
		if (v > maxValue) {
			return maxValue;
		}
		return v;
	}

	public void setValue(float v) {
		this.value = clamp(v);
		updateText();
	}

	private void updateText() {
		String val;
		if (format == FMT_FLOAT1) {
			val = HString.format("%.1f", Float.valueOf(value));
		} else {
			val = String.valueOf((int) Math.round(value));
		}
		this.displayString = label + ": " + val + suffix;
	}

	private void setFromMouse(int mouseX) {
		float t = (float) (mouseX - (this.xPosition + 4)) / (float) (this.width - 8);
		if (t < 0.0F) {
			t = 0.0F;
		} else if (t > 1.0F) {
			t = 1.0F;
		}
		float v = minValue + (maxValue - minValue) * t;
		if (steps > 1) {
			float stepSize = (maxValue - minValue) / (float) steps;
			v = minValue + Math.round((v - minValue) / stepSize) * stepSize;
		}
		this.value = clamp(v);
		updateText();
	}

	public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
		if (super.mousePressed(mc, mouseX, mouseY)) {
			this.dragging = true;
			setFromMouse(mouseX);
			return true;
		}
		return false;
	}

	public void mouseReleased(int mouseX, int mouseY) {
		this.dragging = false;
	}

	protected void mouseDragged(Minecraft mc, int mouseX, int mouseY) {
		if (this.dragging) {
			setFromMouse(mouseX);
		}
		// slider knob
		int knobX = this.xPosition + (int) ((this.value - minValue) / (maxValue - minValue) * (this.width - 8));
		drawRect(knobX, this.yPosition + 2, knobX + 4, this.yPosition + this.height - 2, -1);
	}

	public boolean isDragging() {
		return this.dragging;
	}
}
