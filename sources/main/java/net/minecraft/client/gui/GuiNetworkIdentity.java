package net.minecraft.client.gui;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;

/** Settings for self-reported multiplayer brands, not account authentication. */
public class GuiNetworkIdentity extends GuiScreen {
	private final GuiScreen parent;
	private final GameSettings settings;

	public GuiNetworkIdentity(GuiScreen parent, GameSettings settings) {
		this.parent = parent;
		this.settings = settings;
	}

	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, 38, label("options.networkIdentity.vanilla", settings.spoofVanillaBrand)));
		this.buttonList.add(new GuiButton(1, this.width / 2 - 100, 62, label("options.networkIdentity.eagler", settings.spoofOfficialEaglerBrand)));
		this.buttonList.add(new GuiButton(2, this.width / 2 - 100, this.height - 28, I18n.format("gui.done")));
	}

	private String label(String key, boolean enabled) {
		return I18n.format(key) + ": " + I18n.format(enabled ? "options.on" : "options.off");
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) return;
		if (button.id == 0) {
			settings.spoofVanillaBrand = !settings.spoofVanillaBrand;
			button.displayString = label("options.networkIdentity.vanilla", settings.spoofVanillaBrand);
			settings.saveOptions();
		} else if (button.id == 1) {
			settings.spoofOfficialEaglerBrand = !settings.spoofOfficialEaglerBrand;
			button.displayString = label("options.networkIdentity.eagler", settings.spoofOfficialEaglerBrand);
			settings.saveOptions();
		} else if (button.id == 2) {
			this.mc.displayGuiScreen(parent);
		}
	}

	protected void keyTyped(char character, int keyCode) {
		if (keyCode == 1) {
			this.mc.displayGuiScreen(parent);
		} else {
			super.keyTyped(character, keyCode);
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, I18n.format("options.networkIdentity"), this.width / 2, 15, 0xFFFFFF);
		this.fontRendererObj.drawSplitString(I18n.format("options.networkIdentity.warning"),
				this.width / 2 - 150, 92, 300, 0xFFFF55);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
