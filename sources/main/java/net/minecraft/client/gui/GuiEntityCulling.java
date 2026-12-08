package net.minecraft.client.gui;

import java.util.List;

import net.lax1dude.eaglercraft.v1_8.entityculling.EntityCullingConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/** Native Entity Culling settings screen. */
public class GuiEntityCulling extends GuiScreen {
	private static final int ID_ENABLED = 1;
	private static final int ID_NAMETAGS = 2;
	private static final int ID_BLOCK_ENTITIES = 3;
	private static final int ID_LEAVES = 4;
	private static final int ID_TRACE_DISTANCE = 5;
	private static final int ID_TIME_BUDGET = 6;
	private static final int ID_THIRD_PERSON = 7;
	private static final int ID_MARKER_STANDS = 8;
	private static final int ID_HITBOX_LIMIT = 9;
	private static final int ID_PAGE = 10;
	private static final int ID_RESET = 11;
	private static final int ID_DONE = 200;

	private final GuiScreen parentGuiScreen;
	private final EntityCullingConfig config;
	private int page;

	public GuiEntityCulling(GuiScreen parentGuiScreen) {
		this.parentGuiScreen = parentGuiScreen;
		this.config = Minecraft.getMinecraft().gameSettings.entityCullingConfig;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 155;
		int y = 32;
		if (page == 0) {
			addToggle(ID_ENABLED, x, y, "entityculling.gui.enabled", config.enabled);
			addToggle(ID_NAMETAGS, x, y + 23, "entityculling.gui.nametags", config.renderNametagsThroughWalls);
			addToggle(ID_BLOCK_ENTITIES, x, y + 46, "entityculling.gui.blockEntities", config.cullBlockEntities);
			addToggle(ID_LEAVES, x, y + 69, "entityculling.gui.leaves", config.treatLeavesAsOpaque);
			this.buttonList.add(new GuiDistantHorizonsSlider(ID_TRACE_DISTANCE, x, y + 92, 310,
					I18n.format("entityculling.gui.traceDistance"), EntityCullingConfig.MIN_TRACE_DISTANCE,
					EntityCullingConfig.MAX_TRACE_DISTANCE, 15, GuiDistantHorizonsSlider.FMT_INT,
					" " + I18n.format("entityculling.value.blocks"), config.tracingDistance));
			this.buttonList.add(new GuiDistantHorizonsSlider(ID_TIME_BUDGET, x, y + 115, 310,
					I18n.format("entityculling.gui.timeBudget"), EntityCullingConfig.MIN_TIME_BUDGET_MS,
					EntityCullingConfig.MAX_TIME_BUDGET_MS, 31, GuiDistantHorizonsSlider.FMT_FLOAT1,
					" " + I18n.format("entityculling.value.ms"), config.timeBudgetMs));
		} else {
			addToggle(ID_THIRD_PERSON, x, y, "entityculling.gui.thirdPerson", config.bypassThirdPerson);
			addToggle(ID_MARKER_STANDS, x, y + 23, "entityculling.gui.markerStands", config.skipMarkerArmorStands);
			this.buttonList.add(new GuiDistantHorizonsSlider(ID_HITBOX_LIMIT, x, y + 46, 310,
					I18n.format("entityculling.gui.hitboxLimit"), EntityCullingConfig.MIN_HITBOX_LIMIT,
					EntityCullingConfig.MAX_HITBOX_LIMIT, 63, GuiDistantHorizonsSlider.FMT_INT,
					" " + I18n.format("entityculling.value.blocks"), config.hitboxLimit));
			this.buttonList.add(new GuiButton(ID_RESET, x, y + 76, 310, 20,
					I18n.format("entityculling.gui.reset")));
		}
		this.buttonList.add(new GuiButton(ID_PAGE, x, this.height - 52, 150, 20,
				I18n.format(page == 0 ? "entityculling.gui.more" : "entityculling.gui.back")));
		this.buttonList.add(new GuiButton(ID_DONE, this.width / 2 - 75, this.height - 27, 150, 20,
				I18n.format("gui.done")));
	}

	private void addToggle(int id, int x, int y, String key, boolean value) {
		this.buttonList.add(new GuiButton(id, x, y, 310, 20, toggleLabel(key, value)));
	}

	private static String toggleLabel(String key, boolean value) {
		return I18n.format(key) + ": "
				+ (value ? EnumChatFormatting.GREEN + I18n.format("entityculling.gui.on")
						: EnumChatFormatting.GRAY + I18n.format("entityculling.gui.off"));
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case ID_ENABLED:
			config.enabled = !config.enabled;
			break;
		case ID_NAMETAGS:
			config.renderNametagsThroughWalls = !config.renderNametagsThroughWalls;
			break;
		case ID_BLOCK_ENTITIES:
			config.cullBlockEntities = !config.cullBlockEntities;
			break;
		case ID_LEAVES:
			config.treatLeavesAsOpaque = !config.treatLeavesAsOpaque;
			break;
		case ID_THIRD_PERSON:
			config.bypassThirdPerson = !config.bypassThirdPerson;
			break;
		case ID_MARKER_STANDS:
			config.skipMarkerArmorStands = !config.skipMarkerArmorStands;
			break;
		case ID_PAGE:
			page = page == 0 ? 1 : 0;
			initGui();
			return;
		case ID_RESET:
			config.resetToDefaults();
			initGui();
			return;
		case ID_DONE:
			syncSliders();
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(this.parentGuiScreen);
			return;
		default:
			return;
		}
		config.normalize();
		updateToggleLabels();
	}

	private void updateToggleLabels() {
		for (int i = 0; i < this.buttonList.size(); ++i) {
			GuiButton button = (GuiButton) this.buttonList.get(i);
			switch (button.id) {
			case ID_ENABLED:
				button.displayString = toggleLabel("entityculling.gui.enabled", config.enabled);
				break;
			case ID_NAMETAGS:
				button.displayString = toggleLabel("entityculling.gui.nametags", config.renderNametagsThroughWalls);
				break;
			case ID_BLOCK_ENTITIES:
				button.displayString = toggleLabel("entityculling.gui.blockEntities", config.cullBlockEntities);
				break;
			case ID_LEAVES:
				button.displayString = toggleLabel("entityculling.gui.leaves", config.treatLeavesAsOpaque);
				break;
			case ID_THIRD_PERSON:
				button.displayString = toggleLabel("entityculling.gui.thirdPerson", config.bypassThirdPerson);
				break;
			case ID_MARKER_STANDS:
				button.displayString = toggleLabel("entityculling.gui.markerStands", config.skipMarkerArmorStands);
				break;
			default:
				break;
			}
		}
	}

	private void syncSliders() {
		for (int i = 0; i < this.buttonList.size(); ++i) {
			GuiButton button = (GuiButton) this.buttonList.get(i);
			if (button instanceof GuiDistantHorizonsSlider) {
				float value = ((GuiDistantHorizonsSlider) button).value;
				if (button.id == ID_TRACE_DISTANCE) {
					config.tracingDistance = Math.round(value);
				} else if (button.id == ID_TIME_BUDGET) {
					config.timeBudgetMs = value;
				} else if (button.id == ID_HITBOX_LIMIT) {
					config.hitboxLimit = Math.round(value);
				}
			}
		}
		config.normalize();
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj,
				I18n.format(page == 0 ? "entityculling.gui.title" : "entityculling.gui.safetyTitle"),
				this.width / 2, 10, 16777215);
		if (page == 1) {
			List<String> lines = this.fontRendererObj.listFormattedStringToWidth(
					I18n.format("entityculling.gui.safetyHelp"), 310);
			int y = 132;
			for (int i = 0; i < lines.size() && y < this.height - 60; ++i) {
				this.drawString(this.fontRendererObj, lines.get(i), this.width / 2 - 155, y, 13421772);
				y += 10;
			}
		}
		super.drawScreen(mouseX, mouseY, partialTicks);
		syncSliders();
	}
}
