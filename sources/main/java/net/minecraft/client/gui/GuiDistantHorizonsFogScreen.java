package net.minecraft.client.gui;

import net.lax1dude.eaglercraft.v1_8.analytics.GoogleAnalytics;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.DistantHorizonsSettings;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.util.EnumChatFormatting;

/**
 * Distant Horizons fog settings submenu.
 *
 * <p>Mirrors the actual mod's fog category: toggles for DH fog and vanilla fog,
 * a fade-mode cycle, and sliders for far-fog start/end percent and height fog.
 */
public class GuiDistantHorizonsFogScreen extends GuiScreen {

	private static final int BTN_DONE = 200;
	private static final int BTN_DH_FOG = 30;
	private static final int BTN_VANILLA_FOG = 31;
	private static final int BTN_FADE_MODE = 32;
	private static final int BTN_FAR_START = 33;
	private static final int BTN_FAR_END = 34;
	private static final int BTN_HEIGHT_FOG = 35;

	private final GuiScreen parentGuiScreen;
	private final GameSettings guiGameSettings;
	private final DistantHorizonsSettings dh;

	public GuiDistantHorizonsFogScreen(GuiScreen parentScreenIn, GameSettings gameSettingsIn) {
		this.parentGuiScreen = parentScreenIn;
		this.guiGameSettings = gameSettingsIn;
		this.dh = gameSettingsIn.distantHorizons;
	}

	@Override
	public void initGui() {
		this.screenTitle = I18n.format("distantHorizons.title.fog");
		this.buttonList.clear();

		int cx = this.width / 2 - 150;
		int cy = 60;
		int step = 26;
		int w = 300;

		this.buttonList.add(new GuiOptionButton(BTN_DH_FOG, cx, cy, w, 20,
				toggleLabel("distantHorizons.fog.dhFog", this.dh.enableDhFog)));
		this.buttonList.add(new GuiOptionButton(BTN_VANILLA_FOG, cx, cy + step, w, 20,
				toggleLabel("distantHorizons.fog.vanillaFog", this.dh.enableVanillaFog)));
		this.buttonList.add(new GuiOptionButton(BTN_FADE_MODE, cx, cy + step * 2, w, 20,
				I18n.format("distantHorizons.fog.fadeMode") + ": "
						+ EnumChatFormatting.GRAY + fadeModeLabel()));
		this.buttonList.add(new GuiOptionButton(BTN_FAR_START, cx, cy + step * 3, w, 20,
				I18n.format("distantHorizons.fog.farStart") + ": "
						+ EnumChatFormatting.GRAY + percent(this.dh.farFogStartPercent)));
		this.buttonList.add(new GuiOptionButton(BTN_FAR_END, cx, cy + step * 4, w, 20,
				I18n.format("distantHorizons.fog.farEnd") + ": "
						+ EnumChatFormatting.GRAY + percent(this.dh.farFogEndPercent)));
		this.buttonList.add(new GuiOptionButton(BTN_HEIGHT_FOG, cx, cy + step * 5, w, 20,
				toggleLabel("distantHorizons.fog.heightFog", this.dh.heightFogEnd > 0.0F)));

		this.buttonList.add(new GuiButton(BTN_DONE, this.width / 2 - 100, this.height - 27,
				I18n.format("gui.done")));
	}

	private String toggleLabel(String key, boolean value) {
		return I18n.format(key) + ": "
				+ EnumChatFormatting.GRAY + (value ? I18n.format("options.on") : I18n.format("options.off"));
	}

	private String fadeModeLabel() {
		switch (this.dh.vanillaFadeMode) {
			case NONE: return I18n.format("distantHorizons.fog.fadeNone");
			case SINGLE_PASS: return I18n.format("distantHorizons.fog.fadeSinglePass");
			default: return I18n.format("distantHorizons.fog.fadeDoublePass");
		}
	}

	private String percent(float value) {
		return Math.round(value * 100.0F) + "%";
	}

	@Override
	protected void actionPerformed(GuiButton parGuiButton) {
		if (!parGuiButton.enabled) {
			return;
		}
		if (parGuiButton.id == BTN_DONE) {
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(this.parentGuiScreen);
		} else if (parGuiButton.id == BTN_DH_FOG) {
			this.dh.enableDhFog = !this.dh.enableDhFog;
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == BTN_VANILLA_FOG) {
			this.dh.enableVanillaFog = !this.dh.enableVanillaFog;
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == BTN_FADE_MODE) {
			DistantHorizonsSettings.EDhApiMcRenderingFadeMode[] modes = {
					DistantHorizonsSettings.EDhApiMcRenderingFadeMode.NONE,
					DistantHorizonsSettings.EDhApiMcRenderingFadeMode.SINGLE_PASS,
					DistantHorizonsSettings.EDhApiMcRenderingFadeMode.DOUBLE_PASS };
			int idx = 0;
			for (int i = 0; i < modes.length; ++i) {
				if (modes[i] == this.dh.vanillaFadeMode) {
					idx = i;
					break;
				}
			}
			this.dh.vanillaFadeMode = modes[(idx + 1) % modes.length];
			GoogleAnalytics.logEvent("cycle_distant_horizons_fog", "fadeMode", this.dh.vanillaFadeMode.name());
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == BTN_FAR_START) {
			float[] steps = { 0.1F, 0.3F, 0.55F, 0.7F, 0.85F };
			int idx = indexOf(steps, this.dh.farFogStartPercent);
			this.dh.farFogStartPercent = steps[(idx + 1) % steps.length];
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == BTN_FAR_END) {
			float[] steps = { 0.65F, 0.8F, 0.95F, 1.0F };
			int idx = indexOf(steps, this.dh.farFogEndPercent);
			this.dh.farFogEndPercent = steps[(idx + 1) % steps.length];
			this.mc.gameSettings.saveOptions();
			this.initGui();
		} else if (parGuiButton.id == BTN_HEIGHT_FOG) {
			this.dh.heightFogEnd = this.dh.heightFogEnd > 0.0F ? 0.0F : 64.0F;
			this.mc.gameSettings.saveOptions();
			this.initGui();
		}
	}

	private static int indexOf(float[] steps, float value) {
		for (int i = 0; i < steps.length; ++i) {
			if (steps[i] == value) {
				return i;
			}
		}
		return 0;
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, this.screenTitle, this.width / 2, 12, 16777215);

		int boxLeft = this.width / 2 - 155;
		int boxRight = this.width / 2 + 155;
		int boxTop = 144;
		int boxBottom = this.height - 34;
		if (boxBottom - boxTop >= 46) {
			this.drawRect(boxLeft, boxTop, boxRight, boxBottom, -1073741824);
			this.drawHorizontalLine(boxLeft, boxRight - 1, boxTop, -6250336);
			this.drawHorizontalLine(boxLeft, boxRight - 1, boxBottom - 1, -6250336);
			this.drawVerticalLine(boxLeft, boxTop, boxBottom - 1, -6250336);
			this.drawVerticalLine(boxRight - 1, boxTop, boxBottom - 1, -6250336);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

}
