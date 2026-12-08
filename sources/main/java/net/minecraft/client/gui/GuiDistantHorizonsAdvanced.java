package net.minecraft.client.gui;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.PerformancePresets;
import net.lax1dude.eaglercraft.v1_8.distanthorizons.DistantHorizonsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * The "Advanced Options" submenu of the Distant Horizons config screen,
 * ported from the upstream mod's advanced config with its three client tabs:
 * Rendering, World Generator and Debug. Every option keeps the upstream
 * name, value labels and tooltip; rows are paged like vanilla's controls
 * screen since 1.8 screens do not scroll.
 */
public class GuiDistantHorizonsAdvanced extends GuiScreen {

	private final GuiScreen parentGuiScreen;
	private final DistantHorizonsConfig cfg;

	private int tab = 0;
	private int page = 0;

	private static final int ROWS_PER_PAGE = 8;

	private static final int ID_TAB_RENDERING = 200;
	private static final int ID_TAB_WORLDGEN = 201;
	private static final int ID_TAB_DEBUG = 202;
	private static final int ID_PREV = 203;
	private static final int ID_NEXT = 204;
	private static final int ID_RESET = 205;
	private static final int ID_DONE = 206;

	// field ids
	private static final int F_OVERRIDE_VANILLA = 1;
	private static final int F_OPTIONS_BUTTON = 2;
	private static final int F_DITHER_FADE = 3;
	private static final int F_VANILLA_FADE = 4;
	private static final int F_FADE_FAR_CLIP = 5;
	private static final int F_ENABLE_DH_FOG = 6;
	private static final int F_ENABLE_VANILLA_FOG = 7;
	private static final int F_FOG_START = 8;
	private static final int F_FOG_END = 9;
	private static final int F_FOG_FALLOFF = 10;
	private static final int F_FOG_DENSITY = 11;
	private static final int F_FOG_MIN = 12;
	private static final int F_FOG_MAX = 13;
	private static final int F_FOG_COLOR_MODE = 14;
	private static final int F_MAX_RES = 15;
	private static final int F_VERT_QUALITY = 16;
	private static final int F_HORIZ_QUALITY = 17;
	private static final int F_BRIGHTNESS = 18;
	private static final int F_SATURATION = 19;
	private static final int F_BIOME_BLEND = 20;
	private static final int F_GRASS_SIDE = 21;
	private static final int F_TINT_AVOIDED = 22;
	private static final int F_BLOCKS_TO_IGNORE = 23;
	private static final int F_LOD_SHADING = 24;
	private static final int F_TRANSPARENCY = 25;
	private static final int F_NOISE = 26;
	private static final int F_NOISE_INTENSITY = 27;
	private static final int F_NOISE_DROPOFF = 28;
	private static final int F_NOISE_STEPS = 29;
	private static final int F_OVERDRAW = 30;
	private static final int F_CAVE_CULLING = 31;
	private static final int F_CAVE_CULL_HEIGHT = 32;
	private static final int F_NO_FRUSTUM_CULL = 33;

	private static final int F_DISTANT_GEN = 50;
	private static final int F_GEN_MODE = 51;
	private static final int F_GEN_PROGRESS = 52;
	private static final int F_GEN_INTERVAL = 53;
	private static final int F_GEN_CPS = 54;
	private static final int F_GEN_MAX_RADIUS = 55;

	private static final int F_LOD_ONLY = 70;
	private static final int F_RENDERER_MODE = 71;
	private static final int F_WIREFRAME = 72;
	private static final int F_DEBUG_RENDERING = 73;
	private static final int F_DEBUG_KEYS = 74;
	private static final int F_DEBUG_WIREFRAME = 75;
	private static final int F_SHOW_GEN_QUEUE = 76;
	private static final int F_F3_QUEUE = 77;
	private static final int F_F3_POS = 78;
	private static final int F_F3_LEVELS = 79;
	private static final int F_F3_THREADS = 80;

	private static final int F_HEIGHT_FOG_DIR = 90;
	private static final int F_HEIGHT_FOG_MIN = 91;
	private static final int F_HEIGHT_FOG_BASE = 92;
	private static final int F_HEIGHT_FOG_MAX = 93;
	private static final int F_HEIGHT_FOG_FALLOFF = 94;
	private static final int F_HEIGHT_FOG_DENSITY = 95;
	private static final int F_HEIGHT_FOG_MIX = 96;
	private static final int F_HEIGHT_FOG_START = 97;
	private static final int F_HEIGHT_FOG_END = 98;
	private static final int F_GENERIC_RENDERING = 99;
	private static final int F_BEACON_RENDERING = 100;
	private static final int F_BEACON_HEIGHT = 101;

	// row types
	private static final int T_BOOL = 0;
	private static final int T_ENUM = 1;
	private static final int T_SLIDER_INT = 2;
	private static final int T_SLIDER_FLOAT = 3;

	private static final int[] TAB_RENDERING_ROWS = new int[] {
			F_OVERRIDE_VANILLA, F_OPTIONS_BUTTON, F_DITHER_FADE, F_VANILLA_FADE, F_FADE_FAR_CLIP,
			F_ENABLE_DH_FOG, F_ENABLE_VANILLA_FOG, F_FOG_START, F_FOG_END, F_FOG_FALLOFF, F_FOG_DENSITY,
			F_FOG_MIN, F_FOG_MAX, F_FOG_COLOR_MODE,
			F_MAX_RES, F_VERT_QUALITY, F_HORIZ_QUALITY, F_BRIGHTNESS, F_SATURATION, F_BIOME_BLEND,
			F_GRASS_SIDE, F_TINT_AVOIDED, F_BLOCKS_TO_IGNORE, F_LOD_SHADING, F_TRANSPARENCY,
			F_NOISE, F_NOISE_INTENSITY, F_NOISE_DROPOFF, F_NOISE_STEPS,
			F_OVERDRAW, F_CAVE_CULLING, F_CAVE_CULL_HEIGHT, F_NO_FRUSTUM_CULL,
			F_HEIGHT_FOG_DIR, F_HEIGHT_FOG_MIN, F_HEIGHT_FOG_BASE, F_HEIGHT_FOG_MAX,
			F_HEIGHT_FOG_FALLOFF, F_HEIGHT_FOG_DENSITY, F_HEIGHT_FOG_MIX,
			F_HEIGHT_FOG_START, F_HEIGHT_FOG_END,
			F_GENERIC_RENDERING, F_BEACON_RENDERING, F_BEACON_HEIGHT };

	private static final int[] TAB_WORLDGEN_ROWS = new int[] {
			F_DISTANT_GEN, F_GEN_MODE, F_GEN_PROGRESS, F_GEN_INTERVAL, F_GEN_CPS, F_GEN_MAX_RADIUS };

	private static final int[] TAB_DEBUG_ROWS = new int[] {
			F_LOD_ONLY, F_RENDERER_MODE, F_WIREFRAME, F_DEBUG_RENDERING, F_DEBUG_KEYS,
			F_DEBUG_WIREFRAME, F_SHOW_GEN_QUEUE,
			F_F3_QUEUE, F_F3_POS, F_F3_LEVELS, F_F3_THREADS };

	private String hoveredTooltip = null;

	public GuiDistantHorizonsAdvanced(GuiScreen parentScreenIn) {
		this.parentGuiScreen = parentScreenIn;
		this.cfg = Minecraft.getMinecraft().gameSettings.distantHorizonsConfig;
	}

	private int[] rows() {
		switch (tab) {
		case 1:
			return TAB_WORLDGEN_ROWS;
		case 2:
			return TAB_DEBUG_ROWS;
		default:
			return TAB_RENDERING_ROWS;
		}
	}

	private int pageCount() {
		return (rows().length + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE;
	}

	public void initGui() {
		this.buttonList.clear();
		int[] tabBtns = new int[] { ID_TAB_RENDERING, ID_TAB_WORLDGEN, ID_TAB_DEBUG };
		String[] tabNames = new String[] { I18n.format("distanthorizons.tab.rendering"),
				I18n.format("distanthorizons.tab.worldGenerator"), I18n.format("distanthorizons.tab.debug") };
		for (int i = 0; i < 3; ++i) {
			GuiButton tabBtn = new GuiButton(tabBtns[i], this.width / 2 - 155 + i * 105, 12, 100, 20, tabNames[i]);
			tabBtn.enabled = tab != i;
			this.buttonList.add(tabBtn);
		}

		if (page >= pageCount()) {
			page = 0;
		}

		int[] rows = rows();
		int start = page * ROWS_PER_PAGE;
		int y = 40;
		for (int i = 0; i < ROWS_PER_PAGE && start + i < rows.length; ++i) {
			int field = rows[start + i];
			int id = 100 + i;
			int type = rowType(field);
			if (type == T_SLIDER_INT || type == T_SLIDER_FLOAT) {
				float min = sliderMin(field);
				float max = sliderMax(field);
				int steps = sliderSteps(field);
				this.buttonList.add(new GuiDistantHorizonsSlider(id, this.width / 2 - 155, y, 310,
						I18n.format(labelKey(field)), min, max, steps,
						type == T_SLIDER_FLOAT ? GuiDistantHorizonsSlider.FMT_FLOAT1 : GuiDistantHorizonsSlider.FMT_INT,
						sliderSuffix(field), type == T_SLIDER_FLOAT ? getFloatValue(field) : getIntValue(field)));
			} else {
				this.buttonList.add(new GuiButton(id, this.width / 2 - 155, y, 310, 20, ""));
			}
			y += 22;
		}

		this.buttonList.add(new GuiButton(ID_PREV, this.width / 2 - 155, this.height - 27, 50, 20, "<"));
		this.buttonList.add(new GuiButton(ID_NEXT, this.width / 2 - 100, this.height - 27, 50, 20, ">"));
		this.buttonList.add(new GuiButton(ID_RESET, this.width / 2 - 45, this.height - 27, 100, 20,
				I18n.format("distanthorizons.gui.reset")));
		this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 + 60, this.height - 27, 95, 20,
				I18n.format("gui.done")));

		updateRowLabels();
	}

	private void updateRowLabels() {
		int[] rows = rows();
		int start = page * ROWS_PER_PAGE;
		for (int i = 0; i < ROWS_PER_PAGE && start + i < rows.length; ++i) {
			int field = rows[start + i];
			int id = 100 + i;
			for (int b = 0; b < this.buttonList.size(); ++b) {
				GuiButton btn = (GuiButton) this.buttonList.get(b);
				if (btn.id == id && !(btn instanceof GuiDistantHorizonsSlider)) {
					btn.displayString = I18n.format(labelKey(field)) + ": " + valueLabel(field);
					break;
				}
			}
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		if (button.id == ID_DONE) {
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(this.parentGuiScreen);
			return;
		}
		if (button.id == ID_RESET) {
			cfg.resetToDefaults();
			markFlexPresetCustom();
			initGui();
			return;
		}
		if (button.id == ID_PREV) {
			page = (page + pageCount() - 1) % pageCount();
			initGui();
			return;
		}
		if (button.id == ID_NEXT) {
			page = (page + 1) % pageCount();
			initGui();
			return;
		}
		if (button.id == ID_TAB_RENDERING) {
			tab = 0;
			page = 0;
			initGui();
			return;
		}
		if (button.id == ID_TAB_WORLDGEN) {
			tab = 1;
			page = 0;
			initGui();
			return;
		}
		if (button.id == ID_TAB_DEBUG) {
			tab = 2;
			page = 0;
			initGui();
			return;
		}
		if (button.id >= 100 && button.id < 100 + ROWS_PER_PAGE) {
			int idx = page * ROWS_PER_PAGE + (button.id - 100);
			int[] rows = rows();
			if (idx < rows.length) {
				int field = rows[idx];
				int type = rowType(field);
				if (type == T_BOOL) {
					setBoolValue(field, !getBoolValue(field));
					if (tab != 2) {
						markFlexPresetCustom();
					}
				} else if (type == T_ENUM) {
					cycleEnum(field);
					if (tab != 2) {
						markFlexPresetCustom();
					}
				}
				updateRowLabels();
			}
		}
	}

	private void markFlexPresetCustom() {
		if (this.mc != null && this.mc.gameSettings != null
				&& this.mc.gameSettings.performancePreset == PerformancePresets.PRESET_FLEX) {
			this.mc.gameSettings.performancePreset = PerformancePresets.PRESET_CUSTOM;
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj,
				EnumChatFormatting.WHITE + I18n.format("distanthorizons.gui.advancedTitle"), this.width / 2, 0,
				16777215);
		// page indicator
		String pageInfo = (page + 1) + "/" + pageCount();
		this.drawString(this.fontRendererObj, pageInfo, this.width / 2 + 112, this.height - 21, 0xAAAAAA);
		super.drawScreen(mouseX, mouseY, partialTicks);

		this.hoveredTooltip = null;
		int[] rows = rows();
		int start = page * ROWS_PER_PAGE;
		for (int i = 0; i < this.buttonList.size(); ++i) {
			GuiButton btn = (GuiButton) this.buttonList.get(i);
			if (btn.isMouseOver() && btn.id >= 100 && btn.id < 100 + ROWS_PER_PAGE) {
				int idx = start + (btn.id - 100);
				if (idx < rows.length) {
					this.hoveredTooltip = I18n.format(tooltipKey(rows[idx]));
				}
				break;
			}
		}
		if (this.hoveredTooltip != null) {
			drawTooltip(mouseX, mouseY, this.hoveredTooltip);
		}

		// live slider values
		for (int i = 0; i < ROWS_PER_PAGE && start + i < rows.length; ++i) {
			int field = rows[start + i];
			for (int b = 0; b < this.buttonList.size(); ++b) {
				GuiButton btn = (GuiButton) this.buttonList.get(b);
				if (btn.id == 100 + i && btn instanceof GuiDistantHorizonsSlider) {
					float v = ((GuiDistantHorizonsSlider) btn).value;
					if (rowType(field) == T_SLIDER_FLOAT) {
						if (v != getFloatValue(field)) {
							setFloatValue(field, v);
							if (tab != 2) {
								markFlexPresetCustom();
							}
						}
					} else {
						int iv = (int) Math.round(v);
						if (iv != getIntValue(field)) {
							setIntValue(field, iv);
							if (tab != 2) {
								markFlexPresetCustom();
							}
						}
					}
					break;
				}
			}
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

	// ------------------------------------------------------------------
	// Row metadata / accessors
	// ------------------------------------------------------------------

	private static int rowType(int field) {
		switch (field) {
		case F_OVERRIDE_VANILLA:
		case F_OPTIONS_BUTTON:
		case F_DITHER_FADE:
		case F_FADE_FAR_CLIP:
		case F_ENABLE_DH_FOG:
		case F_ENABLE_VANILLA_FOG:
		case F_TINT_AVOIDED:
		case F_NOISE:
		case F_CAVE_CULLING:
		case F_NO_FRUSTUM_CULL:
		case F_DISTANT_GEN:
		case F_GEN_CPS:
		case F_LOD_ONLY:
		case F_WIREFRAME:
		case F_DEBUG_KEYS:
		case F_DEBUG_WIREFRAME:
		case F_SHOW_GEN_QUEUE:
		case F_F3_QUEUE:
		case F_F3_POS:
		case F_F3_LEVELS:
		case F_F3_THREADS:
		case F_GENERIC_RENDERING:
		case F_BEACON_RENDERING:
			return T_BOOL;
		case F_FOG_START:
		case F_FOG_END:
		case F_FOG_DENSITY:
		case F_FOG_MIN:
		case F_FOG_MAX:
		case F_BRIGHTNESS:
		case F_SATURATION:
		case F_OVERDRAW:
		case F_HEIGHT_FOG_MIN:
		case F_HEIGHT_FOG_BASE:
		case F_HEIGHT_FOG_MAX:
		case F_HEIGHT_FOG_DENSITY:
		case F_HEIGHT_FOG_START:
		case F_HEIGHT_FOG_END:
			return T_SLIDER_FLOAT;
		case F_BIOME_BLEND:
		case F_NOISE_INTENSITY:
		case F_NOISE_DROPOFF:
		case F_NOISE_STEPS:
		case F_CAVE_CULL_HEIGHT:
		case F_GEN_INTERVAL:
		case F_GEN_MAX_RADIUS:
		case F_BEACON_HEIGHT:
			return T_SLIDER_INT;
		default:
			return T_ENUM;
		}
	}

	private static float sliderMin(int field) {
		switch (field) {
		case F_FOG_START:
		case F_FOG_END:
			return 0.0F;
		case F_FOG_DENSITY:
			return 0.1F;
		case F_FOG_MIN:
		case F_FOG_MAX:
		case F_SATURATION:
		case F_OVERDRAW:
			return 0.0F;
		case F_BRIGHTNESS:
			return 0.0F;
		case F_BIOME_BLEND:
			return 0.0F;
		case F_NOISE_INTENSITY:
			return 0.0F;
		case F_NOISE_DROPOFF:
			return 0.0F;
		case F_NOISE_STEPS:
			return 1.0F;
		case F_CAVE_CULL_HEIGHT:
			return -64.0F;
		case F_GEN_INTERVAL:
			return 5.0F;
		case F_GEN_MAX_RADIUS:
			return 0.0F;
		case F_HEIGHT_FOG_BASE:
		case F_BEACON_HEIGHT:
			return -64.0F;
		default:
			return 0.0F;
		}
	}

	private static float sliderMax(int field) {
		switch (field) {
		case F_FOG_START:
		case F_FOG_END:
			return 1.414F;
		case F_FOG_DENSITY:
			return 20.0F;
		case F_FOG_MIN:
		case F_FOG_MAX:
		case F_SATURATION:
		case F_OVERDRAW:
			return 1.0F;
		case F_BRIGHTNESS:
			return 2.0F;
		case F_BIOME_BLEND:
			return 5.0F;
		case F_NOISE_INTENSITY:
			return 10.0F;
		case F_NOISE_DROPOFF:
			return 4096.0F;
		case F_NOISE_STEPS:
			return 8.0F;
		case F_CAVE_CULL_HEIGHT:
			return 255.0F;
		case F_GEN_INTERVAL:
			return 300.0F;
		case F_GEN_MAX_RADIUS:
			return 4096.0F;
		case F_HEIGHT_FOG_DENSITY:
			return 100.0F;
		case F_HEIGHT_FOG_BASE:
			return 2048.0F;
		case F_BEACON_HEIGHT:
			return 2048.0F;
		default:
			return 1.0F;
		}
	}

	private static int sliderSteps(int field) {
		switch (field) {
		case F_BIOME_BLEND:
			return 5;
		case F_NOISE_INTENSITY:
			return 10;
		case F_NOISE_DROPOFF:
			return 128;
		case F_NOISE_STEPS:
			return 7;
		case F_CAVE_CULL_HEIGHT:
			return 319;
		case F_GEN_INTERVAL:
			return 295;
		case F_GEN_MAX_RADIUS:
			return 128;
		case F_FOG_START:
		case F_FOG_END:
		case F_FOG_DENSITY:
		case F_FOG_MIN:
		case F_FOG_MAX:
		case F_BRIGHTNESS:
		case F_SATURATION:
		case F_OVERDRAW:
		case F_HEIGHT_FOG_MIN:
		case F_HEIGHT_FOG_MAX:
		case F_HEIGHT_FOG_START:
		case F_HEIGHT_FOG_END:
			return 100;
		case F_HEIGHT_FOG_BASE:
			return 2112;
		case F_HEIGHT_FOG_DENSITY:
			return 200;
		case F_BEACON_HEIGHT:
			return 2112;
		default:
			return 0;
		}
	}

	private static String sliderSuffix(int field) {
		if (field == F_GEN_MAX_RADIUS) {
			return " " + I18n.format("distanthorizons.value.chunksSuffix");
		}
		return "";
	}

	private String labelKey(int field) {
		switch (field) {
		case F_OVERRIDE_VANILLA:
			return "distanthorizons.option.overrideVanillaGraphicsSettings";
		case F_OPTIONS_BUTTON:
			return "distanthorizons.option.showOptionsButton";
		case F_DITHER_FADE:
			return "distanthorizons.option.ditherDhFade";
		case F_VANILLA_FADE:
			return "distanthorizons.option.vanillaFadeMode";
		case F_FADE_FAR_CLIP:
			return "distanthorizons.option.dhFadeFarClipPlane";
		case F_ENABLE_DH_FOG:
			return "distanthorizons.option.enableDhFog";
		case F_ENABLE_VANILLA_FOG:
			return "distanthorizons.option.enableVanillaFog";
		case F_FOG_START:
			return "distanthorizons.option.farFogStart";
		case F_FOG_END:
			return "distanthorizons.option.farFogEnd";
		case F_FOG_FALLOFF:
			return "distanthorizons.option.farFogFalloff";
		case F_FOG_DENSITY:
			return "distanthorizons.option.farFogDensity";
		case F_FOG_MIN:
			return "distanthorizons.option.farFogMin";
		case F_FOG_MAX:
			return "distanthorizons.option.farFogMax";
		case F_FOG_COLOR_MODE:
			return "distanthorizons.option.fogColorMode";
		case F_MAX_RES:
			return "distanthorizons.option.maxHorizontalResolution";
		case F_VERT_QUALITY:
			return "distanthorizons.option.verticalQuality";
		case F_HORIZ_QUALITY:
			return "distanthorizons.option.horizontalQuality";
		case F_BRIGHTNESS:
			return "distanthorizons.option.brightnessMultiplier";
		case F_SATURATION:
			return "distanthorizons.option.saturationMultiplier";
		case F_BIOME_BLEND:
			return "distanthorizons.option.lodBiomeBlending";
		case F_GRASS_SIDE:
			return "distanthorizons.option.grassSideRendering";
		case F_TINT_AVOIDED:
			return "distanthorizons.option.tintWithAvoidedBlocks";
		case F_BLOCKS_TO_IGNORE:
			return "distanthorizons.option.blocksToIgnore";
		case F_LOD_SHADING:
			return "distanthorizons.option.lodShading";
		case F_TRANSPARENCY:
			return "distanthorizons.option.transparency";
		case F_NOISE:
			return "distanthorizons.option.enableNoiseTexture";
		case F_NOISE_INTENSITY:
			return "distanthorizons.option.noiseIntensity";
		case F_NOISE_DROPOFF:
			return "distanthorizons.option.noiseDropoff";
		case F_NOISE_STEPS:
			return "distanthorizons.option.noiseSteps";
		case F_OVERDRAW:
			return "distanthorizons.option.overdrawPrevention";
		case F_CAVE_CULLING:
			return "distanthorizons.option.enableCaveCulling";
		case F_CAVE_CULL_HEIGHT:
			return "distanthorizons.option.caveCullingHeight";
		case F_NO_FRUSTUM_CULL:
			return "distanthorizons.option.disableFrustumCulling";
		case F_DISTANT_GEN:
			return "distanthorizons.option.enableDistantGeneration";
		case F_GEN_MODE:
			return "distanthorizons.option.distantGeneratorMode";
		case F_GEN_PROGRESS:
			return "distanthorizons.option.showGenerationProgress";
		case F_GEN_INTERVAL:
			return "distanthorizons.option.generationProgressInterval";
		case F_GEN_CPS:
			return "distanthorizons.option.generationProgressCps";
		case F_GEN_MAX_RADIUS:
			return "distanthorizons.option.generationMaxChunkRadius";
		case F_LOD_ONLY:
			return "distanthorizons.option.lodOnlyMode";
		case F_RENDERER_MODE:
			return "distanthorizons.option.rendererMode";
		case F_WIREFRAME:
			return "distanthorizons.option.renderWireframe";
		case F_DEBUG_RENDERING:
			return "distanthorizons.option.debugRendering";
		case F_DEBUG_KEYS:
			return "distanthorizons.option.enableDebugKeybindings";
		case F_DEBUG_WIREFRAME:
			return "distanthorizons.option.debugWireframeRendering";
		case F_SHOW_GEN_QUEUE:
			return "distanthorizons.option.showWorldGenQueue";
		case F_F3_QUEUE:
			return "distanthorizons.option.f3QueuedChunkUpdates";
		case F_F3_POS:
			return "distanthorizons.option.f3PlayerPos";
		case F_F3_LEVELS:
			return "distanthorizons.option.f3LevelStatus";
		case F_F3_THREADS:
			return "distanthorizons.option.f3ThreadPools";
		case F_HEIGHT_FOG_DIR:
			return "distanthorizons.option.heightFogDirection";
		case F_HEIGHT_FOG_MIN:
			return "distanthorizons.option.heightFogMin";
		case F_HEIGHT_FOG_BASE:
			return "distanthorizons.option.heightFogBaseHeight";
		case F_HEIGHT_FOG_MAX:
			return "distanthorizons.option.heightFogMax";
		case F_HEIGHT_FOG_FALLOFF:
			return "distanthorizons.option.heightFogFalloff";
		case F_HEIGHT_FOG_DENSITY:
			return "distanthorizons.option.heightFogDensity";
		case F_HEIGHT_FOG_MIX:
			return "distanthorizons.option.heightFogMixMode";
		case F_HEIGHT_FOG_START:
			return "distanthorizons.option.heightFogStart";
		case F_HEIGHT_FOG_END:
			return "distanthorizons.option.heightFogEnd";
		case F_GENERIC_RENDERING:
			return "distanthorizons.option.enableGenericRendering";
		case F_BEACON_RENDERING:
			return "distanthorizons.option.enableBeaconRendering";
		case F_BEACON_HEIGHT:
			return "distanthorizons.option.beaconRenderHeight";
		default:
			return "distanthorizons.option.unknown";
		}
	}

	private static String tooltipKey(int field) {
		switch (field) {
		case F_OVERRIDE_VANILLA:
			return "distanthorizons.tooltip.overrideVanillaGraphicsSettings";
		case F_OPTIONS_BUTTON:
			return "distanthorizons.tooltip.showOptionsButton";
		case F_DITHER_FADE:
			return "distanthorizons.tooltip.ditherDhFade";
		case F_VANILLA_FADE:
			return "distanthorizons.tooltip.vanillaFadeMode";
		case F_FADE_FAR_CLIP:
			return "distanthorizons.tooltip.dhFadeFarClipPlane";
		case F_ENABLE_DH_FOG:
			return "distanthorizons.tooltip.enableDhFog";
		case F_ENABLE_VANILLA_FOG:
			return "distanthorizons.tooltip.enableVanillaFog";
		case F_FOG_START:
			return "distanthorizons.tooltip.farFogStart";
		case F_FOG_END:
			return "distanthorizons.tooltip.farFogEnd";
		case F_FOG_FALLOFF:
			return "distanthorizons.tooltip.farFogFalloff";
		case F_FOG_DENSITY:
			return "distanthorizons.tooltip.farFogDensity";
		case F_FOG_MIN:
			return "distanthorizons.tooltip.farFogMin";
		case F_FOG_MAX:
			return "distanthorizons.tooltip.farFogMax";
		case F_FOG_COLOR_MODE:
			return "distanthorizons.tooltip.fogColorMode";
		case F_MAX_RES:
			return "distanthorizons.tooltip.maxHorizontalResolution";
		case F_VERT_QUALITY:
			return "distanthorizons.tooltip.verticalQuality";
		case F_HORIZ_QUALITY:
			return "distanthorizons.tooltip.horizontalQuality";
		case F_BRIGHTNESS:
			return "distanthorizons.tooltip.brightnessMultiplier";
		case F_SATURATION:
			return "distanthorizons.tooltip.saturationMultiplier";
		case F_BIOME_BLEND:
			return "distanthorizons.tooltip.lodBiomeBlending";
		case F_GRASS_SIDE:
			return "distanthorizons.tooltip.grassSideRendering";
		case F_TINT_AVOIDED:
			return "distanthorizons.tooltip.tintWithAvoidedBlocks";
		case F_BLOCKS_TO_IGNORE:
			return "distanthorizons.tooltip.blocksToIgnore";
		case F_LOD_SHADING:
			return "distanthorizons.tooltip.lodShading";
		case F_TRANSPARENCY:
			return "distanthorizons.tooltip.transparency";
		case F_NOISE:
			return "distanthorizons.tooltip.enableNoiseTexture";
		case F_NOISE_INTENSITY:
			return "distanthorizons.tooltip.noiseIntensity";
		case F_NOISE_DROPOFF:
			return "distanthorizons.tooltip.noiseDropoff";
		case F_NOISE_STEPS:
			return "distanthorizons.tooltip.noiseSteps";
		case F_OVERDRAW:
			return "distanthorizons.tooltip.overdrawPrevention";
		case F_CAVE_CULLING:
			return "distanthorizons.tooltip.enableCaveCulling";
		case F_CAVE_CULL_HEIGHT:
			return "distanthorizons.tooltip.caveCullingHeight";
		case F_NO_FRUSTUM_CULL:
			return "distanthorizons.tooltip.disableFrustumCulling";
		case F_DISTANT_GEN:
			return "distanthorizons.tooltip.enableDistantGeneration";
		case F_GEN_MODE:
			return "distanthorizons.tooltip.distantGeneratorMode";
		case F_GEN_PROGRESS:
			return "distanthorizons.tooltip.showGenerationProgress";
		case F_GEN_INTERVAL:
			return "distanthorizons.tooltip.generationProgressInterval";
		case F_GEN_CPS:
			return "distanthorizons.tooltip.generationProgressCps";
		case F_GEN_MAX_RADIUS:
			return "distanthorizons.tooltip.generationMaxChunkRadius";
		case F_LOD_ONLY:
			return "distanthorizons.tooltip.lodOnlyMode";
		case F_RENDERER_MODE:
			return "distanthorizons.tooltip.rendererMode";
		case F_WIREFRAME:
			return "distanthorizons.tooltip.renderWireframe";
		case F_DEBUG_RENDERING:
			return "distanthorizons.tooltip.debugRendering";
		case F_DEBUG_KEYS:
			return "distanthorizons.tooltip.enableDebugKeybindings";
		case F_DEBUG_WIREFRAME:
			return "distanthorizons.tooltip.debugWireframeRendering";
		case F_SHOW_GEN_QUEUE:
			return "distanthorizons.tooltip.showWorldGenQueue";
		case F_F3_QUEUE:
			return "distanthorizons.tooltip.f3QueuedChunkUpdates";
		case F_F3_POS:
			return "distanthorizons.tooltip.f3PlayerPos";
		case F_F3_LEVELS:
			return "distanthorizons.tooltip.f3LevelStatus";
		case F_F3_THREADS:
			return "distanthorizons.tooltip.f3ThreadPools";
		case F_HEIGHT_FOG_DIR:
			return "distanthorizons.tooltip.heightFogDirection";
		case F_HEIGHT_FOG_MIN:
			return "distanthorizons.tooltip.heightFogMin";
		case F_HEIGHT_FOG_BASE:
			return "distanthorizons.tooltip.heightFogBaseHeight";
		case F_HEIGHT_FOG_MAX:
			return "distanthorizons.tooltip.heightFogMax";
		case F_HEIGHT_FOG_FALLOFF:
			return "distanthorizons.tooltip.heightFogFalloff";
		case F_HEIGHT_FOG_DENSITY:
			return "distanthorizons.tooltip.heightFogDensity";
		case F_HEIGHT_FOG_MIX:
			return "distanthorizons.tooltip.heightFogMixMode";
		case F_HEIGHT_FOG_START:
			return "distanthorizons.tooltip.heightFogStart";
		case F_HEIGHT_FOG_END:
			return "distanthorizons.tooltip.heightFogEnd";
		case F_GENERIC_RENDERING:
			return "distanthorizons.tooltip.enableGenericRendering";
		case F_BEACON_RENDERING:
			return "distanthorizons.tooltip.enableBeaconRendering";
		case F_BEACON_HEIGHT:
			return "distanthorizons.tooltip.beaconRenderHeight";
		default:
			return "distanthorizons.tooltip.unknown";
		}
	}

	private boolean getBoolValue(int field) {
		switch (field) {
		case F_OVERRIDE_VANILLA:
			return cfg.overrideVanillaGraphicsSettings;
		case F_OPTIONS_BUTTON:
			return cfg.showDhOptionsButtonInMinecraftUi;
		case F_DITHER_FADE:
			return cfg.ditherDhFade;
		case F_FADE_FAR_CLIP:
			return cfg.dhFadeFarClipPlane;
		case F_ENABLE_DH_FOG:
			return cfg.enableDhFog;
		case F_ENABLE_VANILLA_FOG:
			return cfg.enableVanillaFog;
		case F_TINT_AVOIDED:
			return cfg.tintWithAvoidedBlocks;
		case F_NOISE:
			return cfg.enableNoiseTexture;
		case F_CAVE_CULLING:
			return cfg.enableCaveCulling;
		case F_NO_FRUSTUM_CULL:
			return cfg.disableFrustumCulling;
		case F_DISTANT_GEN:
			return cfg.enableDistantGeneration;
		case F_GEN_CPS:
			return cfg.generationProgressIncludeChunksPerSecond;
		case F_LOD_ONLY:
			return cfg.lodOnlyMode;
		case F_WIREFRAME:
			return cfg.renderWireframe;
		case F_DEBUG_KEYS:
			return cfg.enableDebugKeybindings;
		case F_DEBUG_WIREFRAME:
			return cfg.debugWireframeRendering;
		case F_SHOW_GEN_QUEUE:
			return cfg.showWorldGenQueue;
		case F_F3_QUEUE:
			return cfg.showQueuedChunkUpdateCount;
		case F_F3_POS:
			return cfg.showPlayerPos;
		case F_F3_LEVELS:
			return cfg.showLevelStatus;
		case F_F3_THREADS:
			return cfg.showThreadPools;
		case F_GENERIC_RENDERING:
			return cfg.enableGenericRendering;
		case F_BEACON_RENDERING:
			return cfg.enableBeaconRendering;
		default:
			return false;
		}
	}

	private void setBoolValue(int field, boolean value) {
		switch (field) {
		case F_OVERRIDE_VANILLA:
			cfg.overrideVanillaGraphicsSettings = value;
			break;
		case F_OPTIONS_BUTTON:
			cfg.showDhOptionsButtonInMinecraftUi = value;
			break;
		case F_DITHER_FADE:
			cfg.ditherDhFade = value;
			break;
		case F_FADE_FAR_CLIP:
			cfg.dhFadeFarClipPlane = value;
			break;
		case F_ENABLE_DH_FOG:
			cfg.enableDhFog = value;
			break;
		case F_ENABLE_VANILLA_FOG:
			cfg.enableVanillaFog = value;
			break;
		case F_TINT_AVOIDED:
			cfg.tintWithAvoidedBlocks = value;
			break;
		case F_NOISE:
			cfg.enableNoiseTexture = value;
			break;
		case F_CAVE_CULLING:
			cfg.enableCaveCulling = value;
			break;
		case F_NO_FRUSTUM_CULL:
			cfg.disableFrustumCulling = value;
			break;
		case F_DISTANT_GEN:
			cfg.enableDistantGeneration = value;
			break;
		case F_GEN_CPS:
			cfg.generationProgressIncludeChunksPerSecond = value;
			break;
		case F_LOD_ONLY:
			cfg.lodOnlyMode = value;
			break;
		case F_WIREFRAME:
			cfg.renderWireframe = value;
			break;
		case F_DEBUG_KEYS:
			cfg.enableDebugKeybindings = value;
			break;
		case F_DEBUG_WIREFRAME:
			cfg.debugWireframeRendering = value;
			break;
		case F_SHOW_GEN_QUEUE:
			cfg.showWorldGenQueue = value;
			break;
		case F_F3_QUEUE:
			cfg.showQueuedChunkUpdateCount = value;
			break;
		case F_F3_POS:
			cfg.showPlayerPos = value;
			break;
		case F_F3_LEVELS:
			cfg.showLevelStatus = value;
			break;
		case F_F3_THREADS:
			cfg.showThreadPools = value;
			break;
		case F_GENERIC_RENDERING:
			cfg.enableGenericRendering = value;
			break;
		case F_BEACON_RENDERING:
			cfg.enableBeaconRendering = value;
			break;
		default:
			break;
		}
	}

	private int getIntValue(int field) {
		switch (field) {
		case F_BIOME_BLEND:
			return cfg.lodBiomeBlending;
		case F_NOISE_INTENSITY:
			return (int) cfg.noiseIntensity;
		case F_NOISE_DROPOFF:
			return cfg.noiseDropoff;
		case F_NOISE_STEPS:
			return cfg.noiseSteps;
		case F_CAVE_CULL_HEIGHT:
			return cfg.caveCullingHeight;
		case F_GEN_INTERVAL:
			return cfg.generationProgressDisplayIntervalInSeconds;
		case F_GEN_MAX_RADIUS:
			return cfg.generationMaxChunkRadius;
		case F_BEACON_HEIGHT:
			return cfg.beaconRenderHeight;
		default:
			return 0;
		}
	}

	private void setIntValue(int field, int value) {
		switch (field) {
		case F_BIOME_BLEND:
			cfg.lodBiomeBlending = value;
			break;
		case F_NOISE_INTENSITY:
			cfg.noiseIntensity = value;
			break;
		case F_NOISE_DROPOFF:
			cfg.noiseDropoff = value;
			break;
		case F_NOISE_STEPS:
			cfg.noiseSteps = value;
			break;
		case F_CAVE_CULL_HEIGHT:
			cfg.caveCullingHeight = value;
			break;
		case F_GEN_INTERVAL:
			cfg.generationProgressDisplayIntervalInSeconds = value;
			break;
		case F_GEN_MAX_RADIUS:
			cfg.generationMaxChunkRadius = value;
			break;
		case F_BEACON_HEIGHT:
			cfg.beaconRenderHeight = value;
			break;
		default:
			break;
		}
	}

	private float getFloatValue(int field) {
		switch (field) {
		case F_FOG_START:
			return cfg.farFogStart;
		case F_FOG_END:
			return cfg.farFogEnd;
		case F_FOG_DENSITY:
			return cfg.farFogDensity;
		case F_FOG_MIN:
			return cfg.farFogMin;
		case F_FOG_MAX:
			return cfg.farFogMax;
		case F_BRIGHTNESS:
			return cfg.brightnessMultiplier;
		case F_SATURATION:
			return cfg.saturationMultiplier;
		case F_OVERDRAW:
			return cfg.overdrawPrevention;
		case F_HEIGHT_FOG_MIN:
			return cfg.heightFogMin;
		case F_HEIGHT_FOG_BASE:
			return cfg.heightFogBaseHeight;
		case F_HEIGHT_FOG_MAX:
			return cfg.heightFogMax;
		case F_HEIGHT_FOG_DENSITY:
			return cfg.heightFogDensity;
		case F_HEIGHT_FOG_START:
			return cfg.heightFogStart;
		case F_HEIGHT_FOG_END:
			return cfg.heightFogEnd;
		default:
			return 0.0F;
		}
	}

	private void setFloatValue(int field, float value) {
		switch (field) {
		case F_FOG_START:
			cfg.farFogStart = value;
			break;
		case F_FOG_END:
			cfg.farFogEnd = value;
			break;
		case F_FOG_DENSITY:
			cfg.farFogDensity = value;
			break;
		case F_FOG_MIN:
			cfg.farFogMin = value;
			break;
		case F_FOG_MAX:
			cfg.farFogMax = value;
			break;
		case F_BRIGHTNESS:
			cfg.brightnessMultiplier = value;
			break;
		case F_SATURATION:
			cfg.saturationMultiplier = value;
			break;
		case F_OVERDRAW:
			cfg.overdrawPrevention = value;
			break;
		case F_HEIGHT_FOG_MIN:
			cfg.heightFogMin = value;
			break;
		case F_HEIGHT_FOG_BASE:
			cfg.heightFogBaseHeight = value;
			break;
		case F_HEIGHT_FOG_MAX:
			cfg.heightFogMax = value;
			break;
		case F_HEIGHT_FOG_DENSITY:
			cfg.heightFogDensity = value;
			break;
		case F_HEIGHT_FOG_START:
			cfg.heightFogStart = value;
			break;
		case F_HEIGHT_FOG_END:
			cfg.heightFogEnd = value;
			break;
		default:
			break;
		}
	}

	private String valueLabel(int field) {
		switch (field) {
		case F_VANILLA_FADE:
			switch (cfg.vanillaFadeMode) {
			case DistantHorizonsConfig.FADE_NONE:
				return I18n.format("distanthorizons.value.fade.none");
			case DistantHorizonsConfig.FADE_SINGLE_PASS:
				return I18n.format("distanthorizons.value.fade.singlePass");
			default:
				return I18n.format("distanthorizons.value.fade.doublePass");
			}
		case F_FOG_FALLOFF:
			switch (cfg.farFogFalloff) {
			case DistantHorizonsConfig.FOG_LINEAR:
				return I18n.format("distanthorizons.value.fogFalloff.linear");
			case DistantHorizonsConfig.FOG_EXPONENTIAL_SQUARED:
				return I18n.format("distanthorizons.value.fogFalloff.expSquared");
			default:
				return I18n.format("distanthorizons.value.fogFalloff.exponential");
			}
		case F_FOG_COLOR_MODE:
			return cfg.fogColorMode == DistantHorizonsConfig.FOG_COLOR_SKY
					? I18n.format("distanthorizons.value.fogColor.useSkyColor")
					: I18n.format("distanthorizons.value.fogColor.useWorldFogColor");
		case F_MAX_RES:
			switch (cfg.maxHorizontalResolution) {
			case DistantHorizonsConfig.RES_CHUNK:
				return I18n.format("distanthorizons.value.resolution.chunk");
			case DistantHorizonsConfig.RES_HALF_CHUNK:
				return I18n.format("distanthorizons.value.resolution.halfChunk");
			case DistantHorizonsConfig.RES_TWO_BLOCKS:
				return I18n.format("distanthorizons.value.resolution.twoBlocks");
			case DistantHorizonsConfig.RES_BLOCK:
				return I18n.format("distanthorizons.value.resolution.block");
			default:
				return I18n.format("distanthorizons.value.resolution.fourBlocks");
			}
		case F_VERT_QUALITY:
			switch (cfg.verticalQuality) {
			case DistantHorizonsConfig.VQUAL_HEIGHT_MAP:
				return I18n.format("distanthorizons.value.vqual.heightMap");
			case DistantHorizonsConfig.VQUAL_LOW:
				return I18n.format("distanthorizons.value.vqual.low");
			case DistantHorizonsConfig.VQUAL_HIGH:
				return I18n.format("distanthorizons.value.vqual.high");
			case DistantHorizonsConfig.VQUAL_EXTREME:
				return I18n.format("distanthorizons.value.vqual.extreme");
			default:
				return I18n.format("distanthorizons.value.vqual.medium");
			}
		case F_HORIZ_QUALITY:
			switch (cfg.horizontalQuality) {
			case DistantHorizonsConfig.HQUAL_LOW:
				return I18n.format("distanthorizons.value.hqual.low");
			case DistantHorizonsConfig.HQUAL_HIGH:
				return I18n.format("distanthorizons.value.hqual.high");
			case DistantHorizonsConfig.HQUAL_EXTREME:
				return I18n.format("distanthorizons.value.hqual.extreme");
			default:
				return I18n.format("distanthorizons.value.hqual.medium");
			}
		case F_GRASS_SIDE:
			switch (cfg.grassSideRendering) {
			case DistantHorizonsConfig.GRASS_SIDE_AS_GRASS:
				return I18n.format("distanthorizons.value.grassSide.asGrass");
			case DistantHorizonsConfig.GRASS_SIDE_AS_DIRT:
				return I18n.format("distanthorizons.value.grassSide.asDirt");
			default:
				return I18n.format("distanthorizons.value.grassSide.fadeToDirt");
			}
		case F_BLOCKS_TO_IGNORE:
			return cfg.blocksToIgnore == DistantHorizonsConfig.BLOCKS_NONE
					? I18n.format("distanthorizons.value.blocksToIgnore.none")
					: I18n.format("distanthorizons.value.blocksToIgnore.nonColliding");
		case F_LOD_SHADING:
			switch (cfg.lodShading) {
			case DistantHorizonsConfig.SHADING_ENABLED:
				return I18n.format("distanthorizons.value.lodShading.enabled");
			case DistantHorizonsConfig.SHADING_DISABLED:
				return I18n.format("distanthorizons.value.lodShading.disabled");
			default:
				return I18n.format("distanthorizons.value.lodShading.auto");
			}
		case F_TRANSPARENCY:
			switch (cfg.transparency) {
			case DistantHorizonsConfig.TRANSPARENCY_FAKE:
				return I18n.format("distanthorizons.value.transparency.fake");
			case DistantHorizonsConfig.TRANSPARENCY_DISABLED:
				return I18n.format("distanthorizons.value.transparency.disabled");
			default:
				return I18n.format("distanthorizons.value.transparency.complete");
			}
		case F_GEN_MODE:
			switch (cfg.distantGeneratorMode) {
			case DistantHorizonsConfig.MODE_PRE_EXISTING_ONLY:
				return I18n.format("distanthorizons.value.genMode.preExistingOnly");
			case DistantHorizonsConfig.MODE_SURFACE:
				return I18n.format("distanthorizons.value.genMode.surface");
			case DistantHorizonsConfig.MODE_INTERNAL_SERVER:
				return I18n.format("distanthorizons.value.genMode.internalServer");
			default:
				return I18n.format("distanthorizons.value.genMode.features");
			}
		case F_GEN_PROGRESS:
			return GuiDistantHorizons.genProgressLabel(cfg.showGenerationProgress);
		case F_RENDERER_MODE:
			switch (cfg.rendererMode) {
			case DistantHorizonsConfig.RENDERER_DEBUG:
				return I18n.format("distanthorizons.value.rendererMode.debug");
			case DistantHorizonsConfig.RENDERER_DISABLED:
				return I18n.format("distanthorizons.value.rendererMode.disabled");
			default:
				return I18n.format("distanthorizons.value.rendererMode.default");
			}
		case F_DEBUG_RENDERING:
			switch (cfg.debugRendering) {
			case DistantHorizonsConfig.DEBUG_RENDER_SHOW_DETAIL:
				return I18n.format("distanthorizons.value.debugRendering.showDetail");
			case DistantHorizonsConfig.DEBUG_RENDER_SHOW_BLOCK_MATERIAL:
				return I18n.format("distanthorizons.value.debugRendering.showBlockMaterial");
			case DistantHorizonsConfig.DEBUG_RENDER_SHOW_HEIGHT:
				return I18n.format("distanthorizons.value.debugRendering.showHeight");
			default:
				return I18n.format("distanthorizons.value.debugRendering.off");
			}
		case F_HEIGHT_FOG_DIR:
			switch (cfg.heightFogDirection) {
			case DistantHorizonsConfig.HFDIR_ABOVE_CAMERA:
				return I18n.format("distanthorizons.value.hfdir.aboveCamera");
			case DistantHorizonsConfig.HFDIR_BELOW_CAMERA:
				return I18n.format("distanthorizons.value.hfdir.belowCamera");
			case DistantHorizonsConfig.HFDIR_ABOVE_AND_BELOW_CAMERA:
				return I18n.format("distanthorizons.value.hfdir.aboveAndBelowCamera");
			case DistantHorizonsConfig.HFDIR_ABOVE_SET_HEIGHT:
				return I18n.format("distanthorizons.value.hfdir.aboveSetHeight");
			case DistantHorizonsConfig.HFDIR_ABOVE_AND_BELOW_SET_HEIGHT:
				return I18n.format("distanthorizons.value.hfdir.aboveAndBelowSetHeight");
			default:
				return I18n.format("distanthorizons.value.hfdir.belowSetHeight");
			}
		case F_HEIGHT_FOG_FALLOFF:
			switch (cfg.heightFogFalloff) {
			case DistantHorizonsConfig.FOG_LINEAR:
				return I18n.format("distanthorizons.value.fogFalloff.linear");
			case DistantHorizonsConfig.FOG_EXPONENTIAL_SQUARED:
				return I18n.format("distanthorizons.value.fogFalloff.expSquared");
			default:
				return I18n.format("distanthorizons.value.fogFalloff.exponential");
			}
		case F_HEIGHT_FOG_MIX:
			switch (cfg.heightFogMixMode) {
			case DistantHorizonsConfig.MIX_CYLINDRICAL:
				return I18n.format("distanthorizons.value.hfmix.cylindrical");
			case DistantHorizonsConfig.MIX_MAX:
				return I18n.format("distanthorizons.value.hfmix.max");
			case DistantHorizonsConfig.MIX_ADDITION:
				return I18n.format("distanthorizons.value.hfmix.addition");
			case DistantHorizonsConfig.MIX_MULTIPLY:
				return I18n.format("distanthorizons.value.hfmix.multiply");
			case DistantHorizonsConfig.MIX_INVERSE_MULTIPLY:
				return I18n.format("distanthorizons.value.hfmix.inverseMultiply");
			case DistantHorizonsConfig.MIX_LIMITED_ADDITION:
				return I18n.format("distanthorizons.value.hfmix.limitedAddition");
			case DistantHorizonsConfig.MIX_MULTIPLY_ADDITION:
				return I18n.format("distanthorizons.value.hfmix.multiplyAddition");
			case DistantHorizonsConfig.MIX_INVERSE_MULTIPLY_ADDITION:
				return I18n.format("distanthorizons.value.hfmix.inverseMultiplyAddition");
			case DistantHorizonsConfig.MIX_AVERAGE:
				return I18n.format("distanthorizons.value.hfmix.average");
			default:
				return I18n.format("distanthorizons.value.hfmix.spherical");
			}
		default:
			return GuiDistantHorizons.valueBool(getBoolValue(field));
		}
	}

	private void cycleEnum(int field) {
		switch (field) {
		case F_VANILLA_FADE:
			cfg.vanillaFadeMode = (cfg.vanillaFadeMode + 1) % 3;
			break;
		case F_FOG_FALLOFF:
			cfg.farFogFalloff = (cfg.farFogFalloff + 1) % 3;
			break;
		case F_FOG_COLOR_MODE:
			cfg.fogColorMode = (cfg.fogColorMode + 1) % 2;
			break;
		case F_MAX_RES:
			cfg.maxHorizontalResolution = (cfg.maxHorizontalResolution + 1) % 5;
			break;
		case F_VERT_QUALITY:
			cfg.verticalQuality = (cfg.verticalQuality + 1) % 5;
			break;
		case F_HORIZ_QUALITY:
			cfg.horizontalQuality = (cfg.horizontalQuality + 1) % 4;
			break;
		case F_GRASS_SIDE:
			cfg.grassSideRendering = (cfg.grassSideRendering + 1) % 3;
			break;
		case F_BLOCKS_TO_IGNORE:
			cfg.blocksToIgnore = (cfg.blocksToIgnore + 1) % 2;
			break;
		case F_LOD_SHADING:
			cfg.lodShading = (cfg.lodShading + 1) % 3;
			break;
		case F_TRANSPARENCY:
			cfg.transparency = (cfg.transparency + 1) % 3;
			break;
		case F_GEN_MODE:
			cfg.distantGeneratorMode = (cfg.distantGeneratorMode + 1) % 4;
			break;
		case F_GEN_PROGRESS:
			cfg.showGenerationProgress = (cfg.showGenerationProgress + 1) % 4;
			break;
		case F_RENDERER_MODE:
			cfg.rendererMode = (cfg.rendererMode + 1) % 3;
			break;
		case F_DEBUG_RENDERING:
			cfg.debugRendering = (cfg.debugRendering + 1) % 4;
			break;
		case F_HEIGHT_FOG_DIR:
			cfg.heightFogDirection = (cfg.heightFogDirection + 1) % 6;
			break;
		case F_HEIGHT_FOG_FALLOFF:
			cfg.heightFogFalloff = (cfg.heightFogFalloff + 1) % 3;
			break;
		case F_HEIGHT_FOG_MIX:
			cfg.heightFogMixMode = (cfg.heightFogMixMode + 1) % 10;
			break;
		default:
			break;
		}
	}
}
