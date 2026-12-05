package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.HString;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;

/**
 * Slider used by the Xaero's Minimap config screens, styled after the mod's
 * config rows: a label, the live value on the button face, and a draggable
 * knob. It is a sibling of {@code GuiDistantHorizonsSlider} rather than a
 * subclass so the two ports can diverge (the minimap formats zoom and opacity
 * differently) without one screen's changes leaking into the other.
 */
public class GuiXaeroMinimapSlider extends GuiButton {

	/** Value format for the row label. */
	public static final int FMT_INT = 0;
	public static final int FMT_PERCENT = 1;
	public static final int FMT_MILLISECONDS = 2;
	public static final int FMT_BLOCKS = 3;

	private final String label;
	private final int format;
	public float value;
	private final float minValue;
	private final float maxValue;
	private final int steps;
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

	public int getIntValue() {
		return (int) Math.round(value);
	}

	private void updateText() {
		String val;
		switch (format) {
		case FMT_PERCENT:
			val = HString.format("%d%%", Integer.valueOf((int) Math.round(value)));
			break;
		case FMT_MILLISECONDS:
			val = HString.format("%d ms", Integer.valueOf((int) Math.round(value)));
			break;
		case FMT_BLOCKS:
			val = HString.format("%d blocks", Integer.valueOf((int) Math.round(value)));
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
		if (maxValue > minValue) {
			int knobX = this.xPosition + (int) ((this.value - minValue) / (maxValue - minValue) * (this.width - 8));
			drawRect(knobX, this.yPosition + 2, knobX + 4, this.yPosition + this.height - 2, -1);
		}
	}

	public boolean isDragging() {
		return this.dragging;
	}
}
