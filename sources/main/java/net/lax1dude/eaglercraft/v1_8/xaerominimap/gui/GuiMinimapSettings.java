package net.lax1dude.eaglercraft.v1_8.xaerominimap.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.v1_8.Mouse;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.FairPlayState;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapAPI;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapConfig;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapMath;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * Xaero's Minimap settings hub, option-group submenus and entity-radar category
 * editor. Mirrors the upstream submenu hierarchy:
 *
 * <pre>
 * Minimap Settings
 *   |- View Settings
 *   |- Block Map Settings
 *   |- Cave Maps Settings
 *   |- Entity Radar Settings -> Entity Radar Categories -> [Category] Settings
 *   |- Overlay Settings
 *   |- Waypoint Settings
 *   |- Minimap Info Settings
 *   |- Misc Settings
 *   |- Change Position (Edit Mode) / Reset All / About
 * </pre>
 */
public class GuiMinimapSettings extends GuiMinimapScreen implements GuiYesNoCallback {

	private static final int ID_DONE = 9000;
	private static final int ID_BACK = 9001;
	private static final int ID_EDIT_MODE = 9002;
	private static final int ID_RESET = 9003;
	private static final int ID_ABOUT = 9004;
	private static final int ID_RADAR_CATS = 9005;
	private static final int ID_GROUP_BASE = 9100;
	private static final int ID_CAT_OPEN_BASE = 9200;

	private static final int CONFIRM_RESET_GROUP = 1;
	private static final int CONFIRM_RESET_ALL = 2;
	private static final int CONFIRM_RESET_RADAR = 3;
	private static final int CONFIRM_CLEAR_CACHE = 4;

	private static final String[] GROUP_TITLE_KEYS = { null, "gui.xaero_minimap_view_settings",
			"gui.xaero_minimap_block_map_settings", "gui.xaero_cave_maps", "gui.xaero_entity_radar_settings",
			"gui.xaero_overlay_settings", "gui.xaero_waypoint_settings", "gui.xaero_minimap_info_settings",
			"gui.xaero_minimap_misc_settings" };

	private final int group;
	private int radarCategory; // -1 when not editing a radar category
	private final GuiScreen hubScreen;

	private final List<GuiButton> optionButtons = new ArrayList<GuiButton>();
	private final List<GuiButton> fixedButtons = new ArrayList<GuiButton>();
	private int scroll = 0;
	private int maxScroll = 0;
	private int listTop = 28;
	private int listBottom = 0;

	public GuiMinimapSettings(GuiScreen parent) {
		this(parent, MinimapConfig.GROUP_MAIN);
	}

	public GuiMinimapSettings(GuiScreen parent, int group) {
		this(parent, group, -1, null);
	}

	public GuiMinimapSettings(GuiScreen parent, int group, int radarCategory) {
		this(parent, group, radarCategory, parent);
	}

	private GuiMinimapSettings(GuiScreen parent, int group, int radarCategory, GuiScreen hub) {
		super(parent);
		this.group = group;
		this.radarCategory = radarCategory;
		this.hubScreen = hub;
	}

	@Override
	public void initGui() {
		super.initGui();
		this.optionButtons.clear();
		this.fixedButtons.clear();
		MinimapConfig cfg = this.mc.gameSettings.minimapConfig;

		if (this.group == MinimapConfig.GROUP_MAIN) {
			initMain(cfg);
		} else if (this.radarCategory == -2) {
			initRadarCategories(cfg);
		} else if (this.radarCategory >= 0 && this.radarCategory < cfg.radar.length) {
			initRadarCategory(cfg, cfg.radar[this.radarCategory]);
		} else {
			initGroup(cfg);
		}
		this.scroll = MinimapMath.clamp(this.scroll, 0, this.maxScroll);
		applyScroll();
	}

	private int colWidth() {
		return Math.min(168, (this.width - 28) / 2);
	}

	private int leftX() {
		return this.width / 2 - colWidth() - 3;
	}

	private void addFixed(GuiButton b) {
		fitButton(b);
		this.buttonList.add(b);
		this.fixedButtons.add(b);
	}

	private void addBottomRow(String leftKey, int leftId, String rightKey, int rightId, boolean showReset) {
		int cw = colWidth();
		int lx = leftX();
		int y = this.height - 26;
		if (showReset) {
			int w3 = (cw * 2 + 6 - 12) / 3;
			addFixed(new GuiButton(ID_RESET, lx, y, w3, 20, I18n.format("gui.xaero_waypoints_edit_reset")));
			addFixed(new GuiButton(leftId, lx + w3 + 6, y, w3, 20, I18n.format(leftKey)));
			addFixed(new GuiButton(rightId, lx + (w3 + 6) * 2, y, w3, 20, I18n.format(rightKey)));
		} else {
			addFixed(new GuiButton(leftId, lx, y, cw, 20, I18n.format(leftKey)));
			addFixed(new GuiButton(rightId, lx + cw + 6, y, cw, 20, I18n.format(rightKey)));
		}
	}

	private void initMain(MinimapConfig cfg) {
		int cw = colWidth();
		int lx = leftX();
		int y = 30;

		// 8 submenus in a 2x4 grid, just like upstream's settings hub
		for (int g = 1; g < GROUP_TITLE_KEYS.length; ++g) {
			int col = (g - 1) & 1;
			int row = (g - 1) >> 1;
			GuiButton b = new GuiButton(ID_GROUP_BASE + g, lx + col * (cw + 6), y + row * 24, cw, 20,
					I18n.format(GROUP_TITLE_KEYS[g]));
			addFixed(b);
		}
		y += 4 * 24 + 4;

		// Master toggles on the main page for quick on/off access
		MinimapConfig.OptionDef[] quick = new MinimapConfig.OptionDef[6];
		quick[0] = MinimapConfig.findOption(MinimapConfig.OPT_MINIMAP_ENABLED);
		quick[1] = MinimapConfig.findOption(MinimapConfig.OPT_RADAR_ENABLED);
		quick[2] = MinimapConfig.findOption(MinimapConfig.OPT_CAVE_MAPS);
		quick[3] = MinimapConfig.findOption(MinimapConfig.OPT_SAFE_MODE);
		quick[4] = MinimapConfig.findOption(MinimapConfig.OPT_DISPLAY_WAYPOINTS);
		quick[5] = MinimapConfig.findOption(MinimapConfig.OPT_INGAME_WAYPOINTS);
		for (int i = 0; i < quick.length; ++i) {
			if (quick[i] == null) {
				continue;
			}
			MinimapConfig.OptionDef d = quick[i];
			GuiButton b = new GuiMinimapOptionButton(cfg, d, lx + (i & 1) * (cw + 6), y + (i >> 1) * 24, cw,
					I18n.format(d.labelKey));
			if (isBlockedByFairPlay(d.id)) {
				b.enabled = false;
			}
			addFixed(b);
		}
		y += 3 * 24 + 4;
		if (y + 24 < this.height - 26) {
			addFixed(new GuiButton(ID_EDIT_MODE, lx, y, cw, 20, I18n.format("gui.xaero_change_position")));
			addFixed(new GuiButton(ID_ABOUT, lx + cw + 6, y, cw, 20, I18n.format("minimap.gui.about")));
		}
		addBottomRow("gui.xaero_waypoints_edit_reset", ID_RESET, "gui.done", ID_DONE, false);
	}

	private void initGroup(MinimapConfig cfg) {
		int cw = colWidth();
		int lx = leftX();
		this.listTop = 28;
		this.listBottom = this.height - 34;

		List<MinimapConfig.OptionDef> defs = new ArrayList<MinimapConfig.OptionDef>();
		for (int i = 0; i < MinimapConfig.OPTIONS.length; ++i) {
			MinimapConfig.OptionDef d = MinimapConfig.OPTIONS[i];
			if (d.group == this.group) {
				defs.add(d);
			}
		}
		int row = 0;
		if (this.group == MinimapConfig.GROUP_RADAR) {
			GuiButton cats = new GuiButton(ID_RADAR_CATS, lx, this.listTop - scroll, cw * 2 + 6, 20,
					I18n.format("gui.xaero_category_settings"));
			this.buttonList.add(cats);
			this.optionButtons.add(cats);
			row = 2;
		}
		for (int i = 0; i < defs.size(); ++i) {
			MinimapConfig.OptionDef d = defs.get(i);
			int col = row & 1;
			int r = row >> 1;
			int bx = lx + col * (cw + 6);
			int by = this.listTop + r * 24 - this.scroll;
			GuiButton b = createOptionWidget(cfg, d, bx, by, cw);
			if (isBlockedByFairPlay(d.id) || !cfg.isRowEnabled(d)) {
				b.enabled = false;
			}
			this.buttonList.add(b);
			this.optionButtons.add(b);
			++row;
		}
		int rows = (row + 1) >> 1;
		int contentH = rows * 24;
		this.maxScroll = Math.max(0, contentH - (this.listBottom - this.listTop));
		if (this.group == MinimapConfig.GROUP_RADAR) {
			addBottomRow("gui.xaero_waypoints_edit_reset", ID_RESET, "gui.back", ID_BACK, true);
		} else {
			addBottomRow("gui.xaero_waypoints_edit_reset", ID_RESET, "gui.done", ID_DONE, true);
		}
	}

	private GuiButton createOptionWidget(MinimapConfig cfg, MinimapConfig.OptionDef d, int x, int y, int w) {
		String label = I18n.format(d.labelKey);
		GuiButton b;
		if (d.type == MinimapConfig.TYPE_INT || d.type == MinimapConfig.TYPE_FLOAT) {
			b = new GuiMinimapSlider(cfg, d, x, y, w, label);
		} else {
			b = new GuiMinimapOptionButton(cfg, d, x, y, w, label);
		}
		fitButton(b);
		return b;
	}

	private void initRadarCategories(MinimapConfig cfg) {
		this.radarCategory = -2;
		int cw = colWidth() * 2 + 6;
		int lx = leftX();
		int y = 34;
		for (int i = 0; i < cfg.radar.length; ++i) {
			MinimapConfig.RadarCategory cat = cfg.radar[i];
			GuiButton b = new RadarCatButton(ID_CAT_OPEN_BASE + i, lx, y + i * 26, cw, 22, cat);
			addFixed(b);
		}
		int by = Math.max(y + cfg.radar.length * 26 + 6, this.height - 26);
		if (by > this.height - 26) {
			by = this.height - 26;
		}
		int w2 = colWidth();
		addFixed(new GuiButton(ID_RESET, lx, by, w2, 20, I18n.format("gui.xaero_waypoints_edit_reset")));
		addFixed(new GuiButton(ID_BACK, lx + w2 + 6, by, w2, 20, I18n.format("gui.back")));
	}

	private void initRadarCategory(MinimapConfig cfg, MinimapConfig.RadarCategory cat) {
		// Category settings: Enabled, Color, [Untamed Color], Icons, Names,
		// Icon Scale, Name Scale, plus "All Categories..." shortcut.
		int cw = colWidth() * 2 + 6;
		int lx = leftX();
		int y = 30;
		addFixed(new RadarToggleButton(MinimapConfig.OPT_MINIMAP_ENABLED, lx, y, cw, 20, cat, cfg));
		y += 24;
		addFixed(new RadarColorButton(MinimapConfig.OPT_MINIMAP_ENABLED + 1, lx, y, cw, 20, cat, false));
		y += 24;
		if (cat.hasUntamedColor) {
			addFixed(new RadarColorButton(MinimapConfig.OPT_MINIMAP_ENABLED + 2, lx, y, cw, 20, cat, true));
			y += 24;
		}
		addFixed(new RadarEnumButton(MinimapConfig.OPT_MINIMAP_ENABLED + 3, lx, y, cw, 20, cat, true));
		y += 24;
		addFixed(new RadarEnumButton(MinimapConfig.OPT_MINIMAP_ENABLED + 4, lx, y, cw, 20, cat, false));
		y += 24;
		if (y + 52 < this.height - 26) {
			addFixed(new RadarScaleButton(MinimapConfig.OPT_MINIMAP_ENABLED + 5, lx, y, colWidth(), 20, cat, true));
			addFixed(new RadarScaleButton(MinimapConfig.OPT_MINIMAP_ENABLED + 6, lx + colWidth() + 6, y, colWidth(), 20,
					cat, false));
		}
		addBottomRow("gui.xaero_category_settings", ID_RADAR_CATS, "gui.back", ID_BACK, false);
	}

	private boolean isBlockedByFairPlay(int optId) {
		FairPlayState fp = MinimapAPI.fairPlay;
		MinimapConfig cfg = MinimapAPI.config;
		if (optId == MinimapConfig.OPT_MINIMAP_ENABLED) {
			return fp.isMinimapBlocked();
		}
		if (optId == MinimapConfig.OPT_RADAR_ENABLED || optId == MinimapConfig.OPT_SAFE_MODE) {
			return fp.isRadarBlocked(cfg) && optId == MinimapConfig.OPT_RADAR_ENABLED;
		}
		if (optId == MinimapConfig.OPT_CAVE_MAPS) {
			return fp.serverNoCaveMaps || (cfg.safeMode && this.mc.theWorld != null
					&& this.mc.theWorld.provider.getDimensionId() != -1);
		}
		return false;
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		int id = button.id;
		if (id == ID_DONE) {
			closeToParent();
			return;
		}
		if (id == ID_BACK) {
			if (this.radarCategory == -2) {
				this.mc.displayGuiScreen(new GuiMinimapSettings(this.hubScreen, MinimapConfig.GROUP_RADAR));
			} else if (this.radarCategory >= 0) {
				this.radarCategorySetMode();
			} else {
				this.mc.displayGuiScreen(this.hubScreen != null ? this.hubScreen : new GuiMinimapSettings(null));
			}
			return;
		}
		if (id == ID_EDIT_MODE) {
			this.mc.displayGuiScreen(new GuiMinimapPosition(this));
			return;
		}
		if (id == ID_ABOUT) {
			this.mc.displayGuiScreen(new GuiMinimapAbout(this));
			return;
		}
		if (id == ID_RADAR_CATS) {
			this.radarCategorySetMode();
			return;
		}
		if (id == ID_RESET) {
			int cid = this.group == MinimapConfig.GROUP_MAIN ? CONFIRM_RESET_ALL
					: (this.radarCategory == -2 ? CONFIRM_RESET_RADAR : CONFIRM_RESET_GROUP);
			this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("minimap.gui.resetConfirm"),
					I18n.format("minimap.gui.resetConfirmLine2"), cid));
			return;
		}
		if (id >= ID_GROUP_BASE && id < ID_GROUP_BASE + 9) {
			this.mc.displayGuiScreen(new GuiMinimapSettings(this, id - ID_GROUP_BASE));
			return;
		}
		if (id >= ID_CAT_OPEN_BASE && id < ID_CAT_OPEN_BASE + 16) {
			this.mc.displayGuiScreen(new GuiMinimapSettings(this.hubScreen, MinimapConfig.GROUP_RADAR,
					id - ID_CAT_OPEN_BASE, this.hubScreen));
			return;
		}
		if (button instanceof GuiMinimapOptionButton) {
			MinimapConfig.OptionDef def = ((GuiMinimapOptionButton) button).def;
			if (def.type == MinimapConfig.TYPE_ACTION) {
				if ("clearMapCache".equals(def.action)) {
					this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("minimap.gui.clearCacheConfirm1"),
							I18n.format("minimap.gui.clearCacheConfirm2"), CONFIRM_CLEAR_CACHE));
				}
				return;
			}
			if (def.type == MinimapConfig.TYPE_STRING) {
				openStringEditor(def);
				return;
			}
			cycleOption(def, 1);
		} else if (button instanceof RadarBaseButton) {
			((RadarBaseButton) button).cycle(1);
		}
		this.mc.gameSettings.saveOptions();
	}

	private void radarCategorySetMode() {
		this.radarCategory = -2;
		this.scroll = 0;
		super.initGui();
		initRadarCategories(this.mc.gameSettings.minimapConfig);
	}

	private void openStringEditor(final MinimapConfig.OptionDef def) {
		final MinimapConfig cfg = this.mc.gameSettings.minimapConfig;
		String[][] presets = null;
		if (def.format == MinimapConfig.FMT_NONE_ITEM) {
			presets = new String[][] { { I18n.format("minimap.value.none"), "-" },
					{ "item.compass.name", "minecraft:compass" }, { "item.clock.name", "minecraft:clock" },
					{ "item.map.name", "minecraft:filled_map" } };
			for (int i = 1; i < presets.length; ++i) {
				presets[i][0] = I18n.format(presets[i][0]);
			}
		}
		this.mc.displayGuiScreen(new GuiMinimapTextPrompt(this, I18n.format(def.labelKey),
				I18n.format(def.tooltipKey), cfg.getString(def.id), 96, true, presets,
				new GuiMinimapTextPrompt.Callback() {
					@Override
					public void onTextConfirmed(String text) {
						cfg.setString(def.id, def.format == MinimapConfig.FMT_NONE_ITEM && text.isEmpty() ? "-" : text);
						mc.gameSettings.saveOptions();
					}
				}));
	}

	private void cycleOption(MinimapConfig.OptionDef def, int dir) {
		MinimapConfig cfg = this.mc.gameSettings.minimapConfig;
		if (def.id == MinimapConfig.OPT_RADAR_PRESET && def.enumValueKeys != null) {
			// Presets apply immediately (category enables + radar on) instead
			// of just storing the enum value like a plain row would.
			int len = def.enumValueKeys.length;
			int cur = (int) cfg.getNumeric(def.id);
			cfg.applyRadarPreset((cur + (dir >= 0 ? 1 : len - 1)) % len);
			return;
		}
		if (def.type == MinimapConfig.TYPE_BOOL) {
			cfg.setBool(def.id, !cfg.getBool(def.id));
		} else if (def.type == MinimapConfig.TYPE_ENUM && def.enumValueKeys != null) {
			int len = def.enumValueKeys.length;
			int cur = (int) cfg.getNumeric(def.id);
			cfg.setNumeric(def.id, (cur + (dir >= 0 ? 1 : len - 1)) % len);
		} else if (def.type == MinimapConfig.TYPE_STRING) {
			String s = cfg.getString(def.id);
			cfg.setString(def.id, s.isEmpty() || s.equals("-") ? "-" : "");
		}
	}

	@Override
	public void confirmClicked(boolean result, int id) {
		if (result) {
			MinimapConfig cfg = this.mc.gameSettings.minimapConfig;
			if (id == CONFIRM_RESET_ALL) {
				cfg.resetAll();
			} else if (id == CONFIRM_RESET_GROUP) {
				cfg.resetGroup(this.group);
			} else if (id == CONFIRM_RESET_RADAR) {
				cfg.resetRadarDefaults();
			} else if (id == CONFIRM_CLEAR_CACHE) {
				MinimapAPI.clearMapCache(this.mc);
			}
			this.mc.gameSettings.saveOptions();
			initGui();
		}
		this.mc.displayGuiScreen(this);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
		// Right-click on an enum option cycles backwards (upstream behaviour).
		if (mouseButton == 1) {
			for (int i = 0; i < this.buttonList.size(); ++i) {
				GuiButton b = (GuiButton) this.buttonList.get(i);
				if (!b.enabled || !b.visible || mouseX < b.xPosition || mouseY < b.yPosition
						|| mouseX >= b.xPosition + b.width || mouseY >= b.yPosition + b.height) {
					continue;
				}
				if (b instanceof GuiMinimapOptionButton) {
					cycleOption(((GuiMinimapOptionButton) b).def, -1);
					this.mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord
							.create(new net.minecraft.util.ResourceLocation("gui.button.press"), 1.0F));
					this.mc.gameSettings.saveOptions();
					return;
				}
				if (b instanceof GuiMinimapSlider) {
					((GuiMinimapSlider) b).stepBy(-1);
					this.mc.gameSettings.saveOptions();
					return;
				}
				if (b instanceof RadarBaseButton) {
					((RadarBaseButton) b).cycle(-1);
					this.mc.gameSettings.saveOptions();
					return;
				}
			}
			return;
		}
		if (!this.optionButtons.isEmpty() && (mouseY < this.listTop || mouseY > this.listBottom)) {
			// block clicks on scrolled-out widgets behind title/footer
			for (int i = 0; i < this.fixedButtons.size(); ++i) {
				GuiButton b = (GuiButton) this.fixedButtons.get(i);
				if (b.mousePressed(this.mc, mouseX, mouseY)) {
					b.playPressSound(this.mc.getSoundHandler());
					actionPerformed(b);
					return;
				}
			}
			return;
		}
		super.mouseClicked(mouseX, mouseY, mouseButton);
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0 && this.maxScroll > 0) {
			scrollBy(wheel > 0 ? -24 : 24);
		}
	}

	private void scrollBy(int delta) {
		int ns = MinimapMath.clamp(this.scroll + delta, 0, this.maxScroll);
		if (ns != this.scroll) {
			this.scroll = ns;
			applyScroll();
		}
	}

	private void applyScroll() {
		for (int i = 0; i < this.optionButtons.size(); ++i) {
			GuiButton b = (GuiButton) this.optionButtons.get(i);
			b.yPosition = this.listTop + (i >> 1) * 24 - this.scroll;
			b.visible = b.yPosition + b.height > this.listTop && b.yPosition < this.listBottom;
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawPanelBackground();
		MinimapConfig cfg = this.mc.gameSettings.minimapConfig;

		String title;
		if (this.radarCategory == -2) {
			title = I18n.format("gui.xaero_category_settings");
		} else if (this.radarCategory >= 0 && this.radarCategory < cfg.radar.length) {
			title = I18n.format(cfg.radar[this.radarCategory].nameKey);
		} else if (this.group == MinimapConfig.GROUP_MAIN) {
			title = I18n.format("minimap.gui.settingsTitle");
		} else {
			title = I18n.format(GROUP_TITLE_KEYS[this.group]);
		}
		drawCenteredString(this.fontRendererObj, EnumChatFormatting.WHITE + title, this.width / 2, 10, 0xFFFFFF);

		if (!this.optionButtons.isEmpty()) {
			// darkened title & footer strips so scrolled rows slide underneath cleanly
			drawRect(0, 0, this.width, this.listTop - 2, 0xC0101018);
			drawCenteredString(this.fontRendererObj, EnumChatFormatting.WHITE + title, this.width / 2, 10, 0xFFFFFF);
			for (int i = 0; i < this.optionButtons.size(); ++i) {
				GuiButton b = (GuiButton) this.optionButtons.get(i);
				if (b.visible) {
					b.drawButton(this.mc, mouseX, mouseY);
				}
			}
			drawRect(0, this.listBottom + 2, this.width, this.height, 0xC0101018);
			if (this.maxScroll > 0) {
				int trackX = leftX() + colWidth() * 2 + 9;
				int trackH = this.listBottom - this.listTop;
				drawRect(trackX, this.listTop, trackX + 3, this.listBottom, 0x60000000);
				int thumbH = Math.max(12, trackH * trackH / (trackH + this.maxScroll));
				int thumbY = this.listTop + (trackH - thumbH) * this.scroll / Math.max(1, this.maxScroll);
				drawRect(trackX, thumbY, trackX + 3, thumbY + thumbH, 0xFFCCCCCC);
			}
			for (int i = 0; i < this.fixedButtons.size(); ++i) {
				this.fixedButtons.get(i).drawButton(this.mc, mouseX, mouseY);
			}
		} else {
			super.drawScreen(mouseX, mouseY, partialTicks);
		}

		// Fair-play banner
		FairPlayState fp = MinimapAPI.fairPlay;
		String notice = null;
		if (fp.isMinimapBlocked()) {
			notice = I18n.format("minimap.gui.fairPlayMapBlocked");
		} else if (fp.isRadarBlocked(cfg)) {
			notice = I18n.format("minimap.gui.fairPlayRadarBlocked");
		}
		if (notice != null && this.group == MinimapConfig.GROUP_MAIN) {
			int ny = this.height - 50;
			drawCenteredString(this.fontRendererObj, EnumChatFormatting.RED + notice, this.width / 2, ny, 0xFF5555);
		}

		// Live dependency + fair-play enabled state
		for (int i = 0; i < this.optionButtons.size(); ++i) {
			GuiButton b = this.optionButtons.get(i);
			MinimapConfig.OptionDef d = null;
			if (b instanceof GuiMinimapOptionButton) {
				d = ((GuiMinimapOptionButton) b).def;
			} else if (b instanceof GuiMinimapSlider) {
				d = ((GuiMinimapSlider) b).def;
			}
			if (d != null) {
				b.enabled = cfg.isRowEnabled(d) && !isBlockedByFairPlay(d.id);
			}
		}

		// Tooltips
		this.hoveredTooltip = null;
		for (int i = 0; i < this.buttonList.size(); ++i) {
			GuiButton b = (GuiButton) this.buttonList.get(i);
			if (b.visible && b.isMouseOver()) {
				String key = null;
				if (b instanceof GuiMinimapOptionButton) {
					key = ((GuiMinimapOptionButton) b).def.tooltipKey;
				} else if (b instanceof GuiMinimapSlider) {
					key = ((GuiMinimapSlider) b).def.tooltipKey;
				} else if (b.id == ID_EDIT_MODE) {
					key = "minimap.gui.positionGuide";
				} else if (b.id == ID_RESET) {
					key = "minimap.tooltip.resetSettings";
				}
				if (key != null && MinimapGuiUtil.hasKey(key)) {
					this.hoveredTooltip = I18n.format(key);
				}
				if (!b.enabled && b instanceof GuiMinimapOptionButton && isBlockedByFairPlay(b.id)) {
					this.hoveredTooltip = I18n.format("gui.xaero_config_redirect_fairplay");
				}
				break;
			}
		}
		if (this.hoveredTooltip != null) {
			drawTooltipBox(mouseX, mouseY, this.hoveredTooltip);
		}
	}

	// ------------------------------------------------------------------
	// Radar category widgets
	// ------------------------------------------------------------------

	private static class RadarCatButton extends GuiButton {
		private final MinimapConfig.RadarCategory cat;

		RadarCatButton(int id, int x, int y, int w, int h, MinimapConfig.RadarCategory cat) {
			super(id, x, y, w, h, "");
			this.cat = cat;
		}

		@Override
		public void drawButton(net.minecraft.client.Minecraft mc, int mouseX, int mouseY) {
			this.displayString = I18n.format(cat.nameKey) + ": "
					+ (MinimapAPI.fairPlay.isRadarBlocked(MinimapAPI.config) ? I18n.format("options.off")
							: MinimapGuiUtil.formatBool(cat.enabled));
			super.drawButton(mc, mouseX, mouseY);
			if (this.visible) {
				int rgb = MinimapGuiUtil.swatchRGB(cat.color, true);
				drawRect(this.xPosition + 4, this.yPosition + 5, this.xPosition + 16, this.yPosition + 17,
						0xFF000000 | rgb);
			}
		}
	}

	private abstract static class RadarBaseButton extends GuiButton {
		final MinimapConfig.RadarCategory cat;

		RadarBaseButton(int id, int x, int y, int w, int h, MinimapConfig.RadarCategory cat) {
			super(id, x, y, w, h, "");
			this.cat = cat;
		}

		abstract void cycle(int dir);
	}

	private static class RadarToggleButton extends RadarBaseButton {
		private final MinimapConfig cfg;

		RadarToggleButton(int id, int x, int y, int w, int h, MinimapConfig.RadarCategory cat,
				MinimapConfig cfg) {
			super(id, x, y, w, h, cat);
			this.cfg = cfg;
		}

		@Override
		void cycle(int dir) {
			cat.enabled = !cat.enabled;
			// A manual toggle means the preset row must stop claiming a preset
			// (or start claiming the one the new flags happen to match).
			if (this.cfg != null) {
				this.cfg.syncRadarPreset();
			}
		}

		@Override
		public void drawButton(net.minecraft.client.Minecraft mc, int mouseX, int mouseY) {
			this.displayString = I18n.format("minimap.gui.categoryEnabled") + ": " + MinimapGuiUtil.formatBool(cat.enabled);
			fitButton(this);
			super.drawButton(mc, mouseX, mouseY);
		}
	}

	private static class RadarColorButton extends RadarBaseButton {
		private final boolean untamed;

		RadarColorButton(int id, int x, int y, int w, int h, MinimapConfig.RadarCategory cat, boolean untamed) {
			super(id, x, y, w, h, cat);
			this.untamed = untamed;
		}

		@Override
		void cycle(int dir) {
			if (untamed) {
				cat.untamedColor = (cat.untamedColor + (dir >= 0 ? 1 : 15)) & 15;
			} else {
				cat.color = (cat.color + (dir >= 0 ? 1 : 15)) & 15;
			}
		}

		@Override
		public void drawButton(net.minecraft.client.Minecraft mc, int mouseX, int mouseY) {
			int idx = untamed ? cat.untamedColor : cat.color;
			this.displayString = I18n.format(untamed ? "gui.xaero_untamed_color" : "gui.xaero_dropdown_waypoint_color") + ": "
					+ I18n.format(MinimapConfig.CHAT_COLOR_KEYS[idx]);
			this.displayString = MinimapGuiUtil.trimToWidth(mc.fontRendererObj, this.displayString, this.width - 22);
			super.drawButton(mc, mouseX, mouseY);
			if (this.visible) {
				int sx = this.xPosition + 4;
				int sy = this.yPosition + 4;
				drawRect(sx - 1, sy - 1, sx + 11, sy + 13, 0xFF000000);
				drawRect(sx, sy, sx + 10, sy + 12, 0xFF000000 | MinimapGuiUtil.swatchRGB(idx, true));
			}
		}
	}

	private static class RadarEnumButton extends RadarBaseButton {
		private final boolean icons;

		RadarEnumButton(int id, int x, int y, int w, int h, MinimapConfig.RadarCategory cat, boolean icons) {
			super(id, x, y, w, h, cat);
			this.icons = icons;
		}

		@Override
		void cycle(int dir) {
			if (icons) {
				cat.icons = (cat.icons + (dir >= 0 ? 1 : 2)) % 3;
			} else {
				cat.names = (cat.names + (dir >= 0 ? 1 : 2)) % 3;
			}
		}

		@Override
		public void drawButton(net.minecraft.client.Minecraft mc, int mouseX, int mouseY) {
			int v = icons ? cat.icons : cat.names;
			this.displayString = I18n.format(icons ? "gui.xaero_radar_icons_displayed" : "gui.xaero_radar_names_displayed") + ": "
					+ I18n.format(MinimapConfig.LIST_ALWAYS_KEYS[v]);
			fitButton(this);
			super.drawButton(mc, mouseX, mouseY);
		}
	}

	private static class RadarScaleButton extends RadarBaseButton {
		private final boolean icon;
		private boolean dragging = false;

		RadarScaleButton(int id, int x, int y, int w, int h, MinimapConfig.RadarCategory cat, boolean icon) {
			super(id, x, y, w, h, cat);
			this.icon = icon;
		}

		@Override
		void cycle(int dir) {
			if (icon) {
				cat.iconScale = MinimapMath.clamp(cat.iconScale + dir * 10, 50, 200);
			} else {
				cat.nameScale = MinimapMath.clamp(cat.nameScale + dir * 10, 50, 200);
			}
		}

		private void setFromMouse(int mx) {
			float t = (float) (mx - this.xPosition - 4) / (float) Math.max(1, this.width - 8);
			int v = 50 + Math.round(MinimapMath.clamp(t, 0.0F, 1.0F) * 15.0F) * 10;
			if (icon) {
				cat.iconScale = v;
			} else {
				cat.nameScale = v;
			}
		}

		@Override
		public boolean mousePressed(net.minecraft.client.Minecraft mc, int mouseX, int mouseY) {
			if (super.mousePressed(mc, mouseX, mouseY)) {
				this.dragging = true;
				setFromMouse(mouseX);
				return true;
			}
			return false;
		}

		@Override
		public void mouseReleased(int mouseX, int mouseY) {
			this.dragging = false;
		}

		@Override
		protected void mouseDragged(net.minecraft.client.Minecraft mc, int mouseX, int mouseY) {
			if (this.dragging) {
				setFromMouse(mouseX);
			}
			int v = icon ? cat.iconScale : cat.nameScale;
			int knobX = this.xPosition + (v - 50) * (this.width - 8) / 150;
			drawRect(knobX, this.yPosition + 2, knobX + 4, this.yPosition + this.height - 2, 0xFFFFFFFF);
			drawCenteredString(mc.fontRendererObj, this.displayString, this.xPosition + this.width / 2,
					this.yPosition + 6, this.hovered ? 0xFFFFA0 : 0xE0E0E0);
		}

		@Override
		public void drawButton(net.minecraft.client.Minecraft mc, int mouseX, int mouseY) {
			int v = icon ? cat.iconScale : cat.nameScale;
			this.displayString = I18n.format(icon ? "minimap.gui.categoryIconScale" : "minimap.gui.categoryNameScale")
					+ ": " + v + "%";
			fitButton(this);
			super.drawButton(mc, mouseX, mouseY);
		}
	}
}
