package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.HString;
import net.minecraft.client.Minecraft;

/**
 * Slider used by the Xaero's Minimap config screens, styled after the
 * upstream config rows: a label with the live value on the button face.
 * Supports percent (shared with the Distant Horizons screen), block-distance
 * and plain integer formats.
 */
public class GuiXaeroMinimapSlider extends GuiButton {

	public static final int FMT_INT = 0;
	public static final int FMT_FLOAT1 = 1;
	public static final int FMT_PERCENT = 2;
	public static final int FMT_BLOCKS = 3;

	private final String label;
	public float value;
	private final float minValue;
	private final float maxValue;
	private final int steps;
	private final int format;
	private boolean dragging = false;

	public GuiXaeroMinimapSlider(int id, int x, int y, int width, String label, float min, float max, int steps,
			int format, float current) {
		super(id, x, y, width, 20, "");
		this.label = label;
		this.minValue = min;
		this.maxValue = max;
		this.steps = steps;
		this.format = format;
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
		switch (format) {
		case FMT_PERCENT:
			val = String.valueOf((int) Math.round(value)) + "%";
			break;
		case FMT_BLOCKS:
			val = String.valueOf((int) Math.round(value)) + " blocks";
			break;
		case FMT_FLOAT1:
			val = HString.format("%.1f", Float.valueOf(value));
			break;
		case FMT_INT:
		default:
			val = String.valueOf((int) Math.round(value));
			break;
		}
		this.displayString = label + ": " + val;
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
		int knobX = this.xPosition + (int) ((this.value - minValue) / (maxValue - minValue) * (this.width - 8));
		drawRect(knobX, this.yPosition + 2, knobX + 4, this.yPosition + this.height - 2, -1);
	}

	public boolean isDragging() {
		return this.dragging;
	}
}
