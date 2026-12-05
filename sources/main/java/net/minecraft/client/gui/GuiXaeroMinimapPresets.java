package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapPresets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The "Minimap Presets" submenu of the Xaero's Minimap config screen. The
 * upstream mod ships a set of ready-made minimap configurations; the port
 * mirrors that list with the same grouped settings (size, scale, opacity,
 * grid, radar and cave layer), and every preset row shows what it changes,
 * like the mod's preset selector.
 */
public class GuiXaeroMinimapPresets extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final XaeroMinimapConfig cfg;

	private String hoveredTooltip = null;

	public GuiXaeroMinimapPresets(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
		this.cfg = Minecraft.getMinecraft().gameSettings.xaeroMinimapConfig;
	}

	public void initGui() {
		this.buttonList.clear();
		int count = XaeroMinimapPresets.PRESET_COUNT;
		int y = 40;
		for (int i = 0; i < count; ++i) {
			this.buttonList.add(new GuiButton(100 + i, this.width / 2 - 155, y, 310, 20,
					XaeroMinimapPresets.getPresetLabel(i)));
			y += 24;
		}
		this.buttonList.add(new GuiButton(200, this.width / 2 - 100, this.height - 27, 200, 20,
				I18n.format("gui.done")));
		fitLabels();
	}

	private void fitLabels() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			int textWidth = this.fontRendererObj.getStringWidth(btn.displayString == null ? "" : btn.displayString);
			btn.fontScale = textWidth > btn.width - 8 ? Math.max(0.6F, (float) (btn.width - 8) / textWidth) : 1.0F;
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		if (button.id >= 100 && button.id < 100 + XaeroMinimapPresets.PRESET_COUNT) {
			XaeroMinimapPresets.applyPreset(button.id - 100, cfg);
			this.mc.gameSettings.saveOptions();
			initGui();
			return;
		}
		if (button.id == 200) {
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(this.parentGuiScreen);
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj,
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.presetsTitle"), this.width / 2, 12, 16777215);
		this.drawCenteredString(this.fontRendererObj,
				EnumChatFormatting.GRAY + I18n.format("xaerominimap.gui.presetsHint"), this.width / 2, 25, 0xA0A0A0);
		super.drawScreen(mouseX, mouseY, partialTicks);

		this.hoveredTooltip = null;
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.isMouseOver() && btn.id >= 100 && btn.id < 100 + XaeroMinimapPresets.PRESET_COUNT) {
				this.hoveredTooltip = XaeroMinimapPresets.getPresetDescription(btn.id - 100);
				break;
			}
		}
		if (this.hoveredTooltip != null) {
			GuiXaeroMinimapTooltip.draw(this, this.fontRendererObj, mouseX, mouseY, this.hoveredTooltip);
		}
	}

	/** The "Minimap Size" label for a size index (used by the main screen). */
	public static String sizeLabel(int size) {
		switch (size) {
		case XaeroMinimapConfig.SIZE_SMALL:
			return I18n.format("xaerominimap.value.size.small");
		case XaeroMinimapConfig.SIZE_LARGE:
			return I18n.format("xaerominimap.value.size.large");
		default:
			return I18n.format("xaerominimap.value.size.medium");
		}
	}

	/** The "Coordinates Mode" label for a mode index (used by the main screen). */
	public static String coordsLabel(int mode) {
		switch (mode) {
		case XaeroMinimapConfig.COORDS_HIDDEN:
			return I18n.format("xaerominimap.value.coords.hidden");
		case XaeroMinimapConfig.COORDS_ALWAYS:
			return I18n.format("xaerominimap.value.coords.always");
		default:
			return I18n.format("xaerominimap.value.coords.auto");
		}
	}

	/** The "Cave Maps" label for a mode index (used by the advanced screen). */
	public static String caveModeLabel(int mode) {
		switch (mode) {
		case XaeroMinimapConfig.CAVE_MODE_DISABLED:
			return I18n.format("xaerominimap.value.caveMaps.disabled");
		case XaeroMinimapConfig.CAVE_MODE_CAVE_ONLY:
			return I18n.format("xaerominimap.value.caveMaps.caveOnly");
		case XaeroMinimapConfig.CAVE_MODE_DEPTH:
			return I18n.format("xaerominimap.value.caveMaps.depth");
		case XaeroMinimapConfig.CAVE_MODE_SURFACE:
			return I18n.format("xaerominimap.value.caveMaps.surface");
		default:
			return I18n.format("xaerominimap.value.caveMaps.auto");
		}
	}
}
