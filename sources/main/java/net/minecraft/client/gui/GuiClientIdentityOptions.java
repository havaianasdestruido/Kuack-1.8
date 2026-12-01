package net.minecraft.client.gui;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;

/** Client-side reporting and advertised identity controls for Eagler handshakes. */
public class GuiClientIdentityOptions extends GuiScreen {
	private final GuiScreen parentScreen;
	private final GameSettings gameSettings;

	public GuiClientIdentityOptions(GuiScreen parentScreen, GameSettings gameSettings) {
		this.parentScreen = parentScreen;
		this.gameSettings = gameSettings;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width / 2 - 145, this.height / 2 - 34, 290, 20,
				this.getCrackedStatusLabel()));
		this.buttonList.add(new GuiButton(1, this.width / 2 - 145, this.height / 2 - 8, 290, 20,
				this.getOfficialSpoofLabel()));
		this.buttonList.add(new GuiButton(2, this.width / 2 - 100, this.height / 2 + 62, 200, 20,
				I18n.format("gui.done")));
	}

	private String getCrackedStatusLabel() {
		return I18n.format("kuack.identity.reportCracked") + ": "
				+ I18n.format(this.gameSettings.reportCrackedStatus ? "options.on" : "options.off");
	}

	private String getOfficialSpoofLabel() {
		return I18n.format("kuack.identity.officialSpoof") + ": "
				+ I18n.format(this.gameSettings.spoofOfficialClient ? "options.on" : "options.off");
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		if (button.id == 0) {
			this.gameSettings.reportCrackedStatus = !this.gameSettings.reportCrackedStatus;
			button.displayString = this.getCrackedStatusLabel();
			this.gameSettings.saveOptions();
		} else if (button.id == 1) {
			this.gameSettings.spoofOfficialClient = !this.gameSettings.spoofOfficialClient;
			button.displayString = this.getOfficialSpoofLabel();
			this.gameSettings.saveOptions();
		} else if (button.id == 2) {
			this.gameSettings.saveOptions();
			this.mc.displayGuiScreen(this.parentScreen);
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, I18n.format("kuack.identity.title"), this.width / 2,
				this.height / 2 - 78, 0xFFFFFF);
		this.drawCenteredString(this.fontRendererObj, I18n.format("kuack.identity.warning1"), this.width / 2,
				this.height / 2 + 25, 0xFFCC55);
		this.drawCenteredString(this.fontRendererObj, I18n.format("kuack.identity.warning2"), this.width / 2,
				this.height / 2 + 37, 0xFFCC55);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
