package net.minecraft.client.gui;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.PerformancePresets;
import net.lax1dude.eaglercraft.v1_8.distanthorizons.DistantHorizonsConfig;
import net.lax1dude.eaglercraft.v1_8.distanthorizons.DistantHorizonsPresets;
import net.lax1dude.eaglercraft.v1_8.analytics.GoogleAnalytics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The main "Distant Horizons" config screen, ported from the upstream mod's
 * config screen: Enable Rendering, LOD Chunk Render Distance Radius, Quality
 * Preset, CPU Load, Distant Generator Plan, Show Generation Progress and
 * Enable Cloud Rendering, with the Advanced Options submenu and the "About
 * Distant Horizons" explanation screen behind their own buttons. Hovering a
 * row shows its tooltip like the mod's config UI.
 */
public class GuiDistantHorizons extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final DistantHorizonsConfig cfg;

	private static final int ID_ENABLE_RENDERING = 1;
	private static final int ID_RADIUS = 2;
	private static final int ID_QUALITY = 3;
	private static final int ID_CPU = 4;
	private static final int ID_PLAN = 5;
	private static final int ID_GEN_PROGRESS = 6;
	private static final int ID_CLOUDS = 7;

	private static final int ID_ADVANCED = 50;
	private static final int ID_RESET = 51;
	private static final int ID_ABOUT = 52;
	private static final int ID_DONE = 200;

	private String hoveredTooltip = null;

	public GuiDistantHorizons(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
		this.cfg = Minecraft.getMinecraft().gameSettings.distantHorizonsConfig;
	}

	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 155;
		// the option rows have to leave room for the two button rows at the
		// bottom, so they tighten up a little on short screens
		int y = this.height < 260 ? 28 : 30;
		int step = this.height < 260 ? 20 : 22;

		this.buttonList.add(new GuiButton(ID_ENABLE_RENDERING, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiDistantHorizonsSlider(ID_RADIUS, x, y, 310,
				I18n.format("distanthorizons.option.lodChunkRenderDistanceRadius"), 32.0F, 4096.0F, 126,
				GuiDistantHorizonsSlider.FMT_INT, "",
				(float) cfg.lodChunkRenderDistanceRadius));
		y += step;
		this.buttonList.add(new GuiButton(ID_QUALITY, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_CPU, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_PLAN, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_GEN_PROGRESS, x, y, 310, 20, ""));
		y += step;
		this.buttonList.add(new GuiButton(ID_CLOUDS, x, y, 310, 20, ""));

		// "Advanced Options..." is a long label in most languages, so it keeps
		// its own full-width row; Reset, About and Done share the row below
		this.buttonList.add(new GuiButton(ID_ADVANCED, this.width / 2 - 155, this.height - 52, 310, 20,
				I18n.format("distanthorizons.gui.advanced")));
		this.buttonList.add(new GuiButton(ID_RESET, this.width / 2 - 155, this.height - 27, 100, 20,
				I18n.format("distanthorizons.gui.reset")));
		this.buttonList.add(new GuiButton(ID_ABOUT, this.width / 2 - 50, this.height - 27, 100, 20,
				I18n.format("distanthorizons.gui.about")));
		this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 + 55, this.height - 27, 100, 20,
				I18n.format("gui.done")));

		updateButtons();
		fitButtonLabels();
	}

	/**
	 * Long option values ("Distant Generator Plan: Surface Then Chunks") and
	 * long button labels in some languages overflow the button, where the font
	 * renderer would just clip them. Shrink those few labels instead.
	 */
	private void fitButtonLabels() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn instanceof GuiDistantHorizonsSlider || btn.displayString == null
					|| btn.displayString.length() == 0) {
				continue;
			}
			int textWidth = this.fontRendererObj.getStringWidth(btn.displayString);
			if (textWidth > btn.width - 6) {
				float scale = (float) (btn.width - 6) / (float) textWidth;
				btn.fontScale = scale < 0.6F ? 0.6F : scale;
			} else {
				btn.fontScale = 1.0F;
			}
		}
	}

	private void updateButtons() {
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			switch (btn.id) {
			case ID_ENABLE_RENDERING:
				btn.displayString = I18n.format("distanthorizons.option.enableRendering") + ": "
						+ valueBool(cfg.enableRendering);
				break;
			case ID_QUALITY:
				btn.displayString = I18n.format("distanthorizons.option.qualityPreset") + ": "
						+ DistantHorizonsPresets.getQualityLabel(cfg.qualityPreset);
				break;
			case ID_CPU:
				btn.displayString = I18n.format("distanthorizons.option.cpuLoad") + ": "
						+ DistantHorizonsPresets.getCpuLabel(cfg.cpuLoad);
				break;
			case ID_PLAN:
				btn.displayString = I18n.format("distanthorizons.option.distantGeneratorPlan") + ": "
						+ planLabel(cfg.distantGeneratorPlan);
				break;
			case ID_GEN_PROGRESS:
				btn.displayString = I18n.format("distanthorizons.option.showGenerationProgress") + ": "
						+ genProgressLabel(cfg.showGenerationProgress);
				break;
			case ID_CLOUDS:
				btn.displayString = I18n.format("distanthorizons.option.enableCloudRendering") + ": "
						+ valueBool(cfg.enableCloudRendering);
				break;
			default:
				break;
			}
		}
		fitButtonLabels();
	}

	public static String valueBool(boolean value) {
		return I18n.format(value ? "distanthorizons.value.true" : "distanthorizons.value.false");
	}

	public static String planLabel(int plan) {
		switch (plan) {
		case DistantHorizonsConfig.PLAN_SURFACE:
			return I18n.format("distanthorizons.value.plan.surface");
		case DistantHorizonsConfig.PLAN_CHUNKS:
			return I18n.format("distanthorizons.value.plan.chunks");
		case DistantHorizonsConfig.PLAN_PRE_EXISTING:
			return I18n.format("distanthorizons.value.plan.preExisting");
		default:
			return I18n.format("distanthorizons.value.plan.surfaceThenChunks");
		}
	}

	public static String genProgressLabel(int mode) {
		switch (mode) {
		case DistantHorizonsConfig.GEN_PROGRESS_OVERLAY:
			return I18n.format("distanthorizons.value.genProgress.overlay");
		case DistantHorizonsConfig.GEN_PROGRESS_CHAT:
			return I18n.format("distanthorizons.value.genProgress.chat");
		case DistantHorizonsConfig.GEN_PROGRESS_LOG:
			return I18n.format("distanthorizons.value.genProgress.log");
		default:
			return I18n.format("distanthorizons.value.genProgress.disabled");
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_ENABLE_RENDERING:
			cfg.enableRendering = !cfg.enableRendering;
			markFlexPresetCustom();
			break;
		case ID_QUALITY:
			DistantHorizonsPresets.applyQualityPreset((cfg.qualityPreset + 1) % DistantHorizonsPresets.QUALITY_COUNT,
					cfg);
			markFlexPresetCustom();
			break;
		case ID_CPU:
			DistantHorizonsPresets.applyCpuLoadPreset((cfg.cpuLoad + 1) % DistantHorizonsPresets.CPU_COUNT, cfg);
			markFlexPresetCustom();
			break;
		case ID_PLAN:
			cfg.distantGeneratorPlan = (cfg.distantGeneratorPlan + 1) % 4;
			markFlexPresetCustom();
			break;
		case ID_GEN_PROGRESS:
			cfg.showGenerationProgress = (cfg.showGenerationProgress + 1) % 4;
			break;
		case ID_CLOUDS:
			cfg.enableCloudRendering = !cfg.enableCloudRendering;
			markFlexPresetCustom();
			break;
		case ID_ABOUT:
			GoogleAnalytics.logEvent("open_distant_horizons_about");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiDistantHorizonsAbout(this));
			return;
		case ID_ADVANCED:
			GoogleAnalytics.logEvent("open_distant_horizons_advanced");
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(new GuiDistantHorizonsAdvanced(this));
			return;
		case ID_RESET:
			cfg.resetToDefaults();
			markFlexPresetCustom();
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

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		// note: the slider widget handles its own drag state in mousePressed
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj,
				EnumChatFormatting.WHITE + I18n.format("distanthorizons.gui.title"), this.width / 2, 10, 16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);

		this.hoveredTooltip = null;
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.isMouseOver()) {
				this.hoveredTooltip = tooltipFor(btn.id);
				break;
			}
		}
		if (this.hoveredTooltip != null) {
			drawTooltip(mouseX, mouseY, this.hoveredTooltip);
		}

		// slider label is derived from the live value
		for (int i = 0, l = this.buttonList.size(); i < l; ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.id == ID_RADIUS && btn instanceof GuiDistantHorizonsSlider) {
				int newRadius = (int) Math.round(((GuiDistantHorizonsSlider) btn).value);
				if (newRadius != cfg.lodChunkRenderDistanceRadius) {
					cfg.lodChunkRenderDistanceRadius = newRadius;
					markFlexPresetCustom();
				}
			}
		}
	}

	private void markFlexPresetCustom() {
		if (this.mc != null && this.mc.gameSettings != null
				&& this.mc.gameSettings.performancePreset == PerformancePresets.PRESET_FLEX) {
			this.mc.gameSettings.performancePreset = PerformancePresets.PRESET_CUSTOM;
		}
	}

	private String tooltipFor(int id) {
		switch (id) {
		case ID_ENABLE_RENDERING:
			return I18n.format("distanthorizons.tooltip.enableRendering");
		case ID_RADIUS:
			return I18n.format("distanthorizons.tooltip.lodChunkRenderDistanceRadius");
		case ID_QUALITY:
			return I18n.format("distanthorizons.tooltip.qualityPreset");
		case ID_CPU:
			return I18n.format("distanthorizons.tooltip.cpuLoad");
		case ID_PLAN:
			return I18n.format("distanthorizons.tooltip.distantGeneratorPlan");
		case ID_GEN_PROGRESS:
			return I18n.format("distanthorizons.tooltip.showGenerationProgress");
		case ID_CLOUDS:
			return I18n.format("distanthorizons.tooltip.enableCloudRendering");
		case ID_ABOUT:
			return I18n.format("distanthorizons.about.openLink.tooltip");
		case ID_ADVANCED:
			return I18n.format("distanthorizons.tooltip.advancedOptions");
		case ID_RESET:
			return I18n.format("distanthorizons.tooltip.reset");
		default:
			return null;
		}
	}

	@SuppressWarnings("unchecked")
	private void drawTooltip(int mouseX, int mouseY, String text) {
		List<String> lines = this.fontRendererObj.listFormattedStringToWidth(text, 300);
		int w = 0;
		for (int i = 0; i < lines.size(); ++i) {
			int lw = this.fontRendererObj.getStringWidth(lines.get(i));
			if (lw > w) {
				w = lw;
			}
		}
		int x = mouseX + 12;
		int y = mouseY - 12;
		if (x + w + 8 > this.width) {
			x = this.width - w - 8;
		}
		if (y < 4) {
			y = 4;
		}
		int h = lines.size() * 10 + 8;
		drawRect(x - 3, y - 3, x + w + 3, y + h - 3, 0xF0100010);
		for (int i = 0; i < lines.size(); ++i) {
			this.drawString(this.fontRendererObj, lines.get(i), x, y + i * 10, 0xFFFFFF);
		}
	}
}
