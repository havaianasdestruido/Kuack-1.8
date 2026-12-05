package net.minecraft.client.gui;

import java.util.Arrays;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.HString;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapAPI;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.XaeroMinimapConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The "Debug" submenu of the Xaero's Minimap config screen, ported from the
 * mod's debug page: the F3 screen toggles, the raw-colour debug map mode and
 * the debug key bindings. The page also prints live counters (cached chunks,
 * last rebuild time, rebuild duration) so a slow minimap can be measured
 * without opening the F3 screen.
 */
public class GuiXaeroMinimapDebug extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final XaeroMinimapConfig cfg;

	private static final int ID_F3_INFO = 1;
	private static final int ID_UPDATE_TIME = 2;
	private static final int ID_SAMPLE_COUNT = 3;
	private static final int ID_DEBUG_COLORS = 4;
	private static final int ID_DEBUG_KEYS = 5;
	private static final int ID_CLEAR_CACHE = 6;
	private static final int ID_RESET = 50;
	private static final int ID_DONE = 200;

	private String hoveredTooltip = null;

	public GuiXaeroMinimapDebug(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
		this.cfg = Minecraft.getMinecraft().gameSettings.xaeroMinimapConfig;
	}

	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 155;
		int y = 40;
		this.buttonList.add(new GuiButton(ID_F3_INFO, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_UPDATE_TIME, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_SAMPLE_COUNT, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_DEBUG_COLORS, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_DEBUG_KEYS, x, y, 310, 20, ""));
		y += 22;
		this.buttonList.add(new GuiButton(ID_CLEAR_CACHE, x, y, 310, 20,
				I18n.format("xaerominimap.debug.clearCache")));

		this.buttonList.add(new GuiButton(ID_RESET, this.width / 2 - 155, this.height - 27, 150, 20,
				I18n.format("xaerominimap.gui.reset")));
		this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 + 5, this.height - 27, 150, 20,
				I18n.format("gui.done")));
		updateButtons();
	}

	private void updateButtons() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			switch (btn.id) {
			case ID_F3_INFO:
				btn.displayString = row("xaerominimap.option.showF3Info", cfg.showF3Info);
				break;
			case ID_UPDATE_TIME:
				btn.displayString = row("xaerominimap.option.showUpdateTime", cfg.showUpdateTime);
				break;
			case ID_SAMPLE_COUNT:
				btn.displayString = row("xaerominimap.option.showSampleCount", cfg.showSampleCount);
				break;
			case ID_DEBUG_COLORS:
				btn.displayString = row("xaerominimap.option.debugMapColors", cfg.debugMapColors);
				break;
			case ID_DEBUG_KEYS:
				btn.displayString = row("xaerominimap.option.enableDebugKeybindings", cfg.enableDebugKeybindings);
				break;
			default:
				break;
			}
		}
	}

	private static String row(String key, boolean value) {
		return I18n.format(key) + ": " + GuiXaeroMinimap.valueBool(value);
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_F3_INFO:
			cfg.showF3Info = !cfg.showF3Info;
			break;
		case ID_UPDATE_TIME:
			cfg.showUpdateTime = !cfg.showUpdateTime;
			break;
		case ID_SAMPLE_COUNT:
			cfg.showSampleCount = !cfg.showSampleCount;
			break;
		case ID_DEBUG_COLORS:
			cfg.debugMapColors = !cfg.debugMapColors;
			XaeroMinimapAPI.mapData.clear();
			break;
		case ID_DEBUG_KEYS:
			cfg.enableDebugKeybindings = !cfg.enableDebugKeybindings;
			break;
		case ID_CLEAR_CACHE:
			XaeroMinimapAPI.mapData.clear();
			XaeroMinimapAPI.lastSampleCount = 0;
			break;
		case ID_RESET:
			cfg.resetToDefaults();
			break;
		case ID_DONE:
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(this.parentGuiScreen);
			return;
		default:
			break;
		}
		updateButtons();
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj,
				EnumChatFormatting.WHITE + I18n.format("xaerominimap.gui.debugTitle"), this.width / 2, 14, 16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);

		int y = 180;
		String[] stats = new String[] {
				HString.format("Cached chunks: %d", Integer.valueOf(XaeroMinimapAPI.mapData.getCachedChunkCount())),
				HString.format("Rebuilds: %d", Integer.valueOf(XaeroMinimapAPI.statRebuilds)),
				HString.format("Last rebuild: %d ms (%d ms ago)",
						Long.valueOf(XaeroMinimapAPI.lastSampleTimeMs),
						Long.valueOf(XaeroMinimapAPI.lastUpdateAgeMs)),
				HString.format("Cells sampled last rebuild: %d", Integer.valueOf(XaeroMinimapAPI.lastSampleCount)),
				HString.format("Waypoints: %d", Integer.valueOf(XaeroMinimapAPI.waypoints.size())) };
		for (int i = 0; i < stats.length; ++i) {
			this.drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + stats[i], this.width / 2,
					y + i * 10, 0xAAAAAA);
		}

		this.hoveredTooltip = null;
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.isMouseOver()) {
				this.hoveredTooltip = tooltipFor(btn.id);
				break;
			}
		}
		if (this.hoveredTooltip != null) {
			List<String> lines = Arrays.asList(this.hoveredTooltip);
			this.drawHoveringText(lines, mouseX, mouseY);
		}
	}

	private String tooltipFor(int id) {
		switch (id) {
		case ID_F3_INFO:
			return I18n.format("xaerominimap.tooltip.showF3Info");
		case ID_UPDATE_TIME:
			return I18n.format("xaerominimap.tooltip.showUpdateTime");
		case ID_SAMPLE_COUNT:
			return I18n.format("xaerominimap.tooltip.showSampleCount");
		case ID_DEBUG_COLORS:
			return I18n.format("xaerominimap.tooltip.debugMapColors");
		case ID_DEBUG_KEYS:
			return I18n.format("xaerominimap.tooltip.enableDebugKeybindings");
		case ID_CLEAR_CACHE:
			return I18n.format("xaerominimap.tooltip.clearCache");
		default:
			return null;
		}
	}
}
