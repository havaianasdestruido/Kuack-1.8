package net.lax1dude.eaglercraft.v1_8.xaerominimap.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.Mouse;
import net.lax1dude.eaglercraft.v1_8.internal.KeyboardConstants;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapAPI;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapConfig;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapMath;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.Waypoint;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.WaypointShareCodec;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.WaypointStore;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.WorldIdentity;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.EnumChatFormatting;

/**
 * Waypoint manager (bound to {@code U} by default).
 *
 * <p>
 * Implements the 1.8.8 waypoint screen and its Options / Transfer sub-panels:
 * filtering, sorting (name / initials / distance / angle / color, reversible),
 * teleport, add/edit, disable/enable, chat sharing ({@code xaero-waypoint:}),
 * deletion, waypoint-set management, sub-world selection & custom naming,
 * Nether coordinate scaling (*8 and /8), single/all waypoint transfer between
 * dimensions/sub-worlds/sets, and world/sub-world cleanup.
 */
public class GuiMinimapWaypoints extends GuiMinimapScreen implements GuiYesNoCallback {

	private static final int MODE_LIST = 0;
	private static final int MODE_OPTIONS = 1;
	private static final int MODE_TRANSFER = 2;

	private static final int ID_DONE = 1;
	private static final int ID_BACK = 2;
	private static final int ID_ADD = 3;
	private static final int ID_EDIT = 4;
	private static final int ID_TOGGLE = 5;
	private static final int ID_TELEPORT = 6;
	private static final int ID_SHARE = 7;
	private static final int ID_DELETE = 8;
	private static final int ID_OPTIONS = 9;
	private static final int ID_SUBWORLD = 10;
	private static final int ID_SET = 11;
	private static final int ID_SORT = 12;
	private static final int ID_SORT_REV = 13;

	// Options panel
	private static final int ID_CREATE_SET = 30;
	private static final int ID_RENAME_SET = 31;
	private static final int ID_DELETE_SET = 32;
	private static final int ID_CLEAR_SET = 33;
	private static final int ID_SUB_AUTO = 34;
	private static final int ID_SUB_RENAME = 35;
	private static final int ID_SUB_DELETE = 36;
	private static final int ID_SUB_NEW = 37;
	private static final int ID_MUL8 = 38;
	private static final int ID_DIV8 = 39;
	private static final int ID_TRANSFER_ONE = 40;
	private static final int ID_TRANSFER_ALL = 41;
	private static final int ID_DELETE_WORLD = 42;
	private static final int ID_WP_SETTINGS = 43;

	// Transfer panel
	private static final int ID_TR_DIM = 50;
	private static final int ID_TR_SUB = 51;
	private static final int ID_TR_SET = 52;
	private static final int ID_TR_CONFIRM = 53;

	private static final int CONFIRM_DELETE_WP = 100;
	private static final int CONFIRM_SHARE = 101;
	private static final int CONFIRM_DELETE_SET = 102;
	private static final int CONFIRM_CLEAR_SET = 103;
	private static final int CONFIRM_DELETE_SUB = 104;
	private static final int CONFIRM_DELETE_WORLD = 105;
	private static final int CONFIRM_MUL8 = 106;
	private static final int CONFIRM_DIV8 = 107;
	private static final int CONFIRM_SUB_AUTO = 108;

	private static final int[] SORT_MODES = { WaypointStore.SORT_UNSORTED, WaypointStore.SORT_NAME,
			WaypointStore.SORT_SYMBOL, WaypointStore.SORT_DISTANCE, WaypointStore.SORT_ANGLE, WaypointStore.SORT_COLOR };
	private static final String[] SORT_KEYS = { "gui.xaero_sort_unsorted", "gui.xaero_sort_name",
			"gui.xaero_sort_symbol", "gui.xaero_sort_distance", "minimap.gui.sort.angle", "gui.xaero_sort_color" };

	private int mode = MODE_LIST;
	private boolean globalView = false;

	private GuiTextField filterField;
	private final List<WaypointStore.WaypointEntry> displayed = new ArrayList<WaypointStore.WaypointEntry>();
	private WaypointStore.WaypointEntry selected = null;
	private String lastFilter = null;
	private long lastRefreshTick = -1L;

	private int scroll = 0;
	private int maxScroll = 0;
	private int listTop = 66;
	private int listBottom = 0;
	private long lastClickMs = 0L;
	private Waypoint lastDoubleClickCandidate = null;

	private GuiButton btnEdit;
	private GuiButton btnToggle;
	private GuiButton btnTeleport;
	private GuiButton btnShare;
	private GuiButton btnDelete;

	// Transfer state
	private boolean transferAll = false;
	private int transferDim = 0;
	private int transferSubIndex = 0;
	private int transferSetIndex = 0;
	private final List<String> transferSubs = new ArrayList<String>();
	private final List<String> transferSets = new ArrayList<String>();

	public GuiMinimapWaypoints(GuiScreen parent) {
		super(parent);
	}

	private WaypointStore store() {
		return MinimapAPI.waypoints;
	}

	private WaypointStore.Scope scope() {
		return MinimapAPI.currentScope(this.globalView);
	}

	@Override
	public void initGui() {
		super.initGui();
		this.listTop = 68;
		this.listBottom = this.height - 54;
		if (this.mode == MODE_OPTIONS) {
			initOptions();
		} else if (this.mode == MODE_TRANSFER) {
			initTransfer();
		} else {
			initList();
		}
	}

	private int panelWidth() {
		return Math.min(320, this.width - 16);
	}

	private void initList() {
		int cx = this.width / 2;
		int pw = panelWidth();
		int lx = cx - pw / 2;
		int half = (pw - 4) / 2;

		// Row 1: Sub-World / Global-Local | Waypoint Set
		addFitted(new GuiButton(ID_SUBWORLD, lx, 26, half, 20, ""));
		addFitted(new GuiButton(ID_SET, lx + half + 4, 26, half, 20, ""));

		// Row 2: Filter box + Sort + Reverse
		int filterW = pw - 96;
		this.filterField = new GuiTextField(0, this.fontRendererObj, lx, 48, filterW, 16);
		this.filterField.setMaxStringLength(48);
		if (this.lastFilter != null) {
			this.filterField.setText(this.lastFilter);
		}
		addFitted(new GuiButton(ID_SORT, lx + filterW + 3, 48, 64, 16, ""));
		addFitted(new GuiButton(ID_SORT_REV, lx + filterW + 70, 48, 23, 16, "\u2195"));

		// Bottom action bar: 2 rows of 4 buttons
		int bw = (pw - 12) / 4;
		int by = this.height - 48;
		this.btnTeleport = addFitted(new GuiButton(ID_TELEPORT, lx, by, bw, 20, I18n.format("gui.xaero_waypoint_teleport")));
		this.btnEdit = addFitted(new GuiButton(ID_EDIT, lx + (bw + 4), by, bw, 20, I18n.format("gui.xaero_add_edit")));
		this.btnToggle = addFitted(new GuiButton(ID_TOGGLE, lx + (bw + 4) * 2, by, bw, 20,
				I18n.format("gui.xaero_disable_enable")));
		this.btnShare = addFitted(new GuiButton(ID_SHARE, lx + (bw + 4) * 3, by, bw, 20, I18n.format("gui.xaero_share")));

		this.btnDelete = addFitted(new GuiButton(ID_DELETE, lx, by + 24, bw, 20, I18n.format("gui.xaero_delete")));
		addFitted(new GuiButton(ID_ADD, lx + (bw + 4), by + 24, bw, 20, I18n.format("gui.xaero_new_waypoint")));
		addFitted(new GuiButton(ID_OPTIONS, lx + (bw + 4) * 2, by + 24, bw, 20, I18n.format("gui.xaero_options")));
		addFitted(new GuiButton(ID_DONE, lx + (bw + 4) * 3, by + 24, bw, 20, I18n.format("gui.done")));

		refreshEntries();
		refreshHeaderLabels();
	}

	private GuiButton addFitted(GuiButton b) {
		fitButton(b);
		this.buttonList.add(b);
		return b;
	}

	private void initOptions() {
		int cx = this.width / 2;
		int pw = panelWidth();
		int lx = cx - pw / 2;
		int half = (pw - 4) / 2;
		int y = 30;
		int step = 22;
		int maxRows = Math.max(4, (this.height - 64) / step);
		if (maxRows < 9) {
			step = Math.max(18, (this.height - 64) / 9);
		}
		int bh = Math.min(20, step - 2);

		addFitted(new GuiButton(ID_CREATE_SET, lx, y, half, bh, I18n.format("gui.xaero_create_set")));
		addFitted(new GuiButton(ID_RENAME_SET, lx + half + 4, y, half, bh, I18n.format("minimap.gui.renameSet")));
		y += step;
		addFitted(new GuiButton(ID_DELETE_SET, lx, y, half, bh, I18n.format("gui.xaero_delete_set")));
		addFitted(new GuiButton(ID_CLEAR_SET, lx + half + 4, y, half, bh, I18n.format("gui.xaero_clear")));
		y += step;
		addFitted(new GuiButton(ID_SUB_AUTO, lx, y, half, bh, I18n.format("gui.xaero_make_multi_automatic")));
		addFitted(new GuiButton(ID_SUB_NEW, lx + half + 4, y, half, bh, I18n.format("minimap.gui.subWorlds") + " +"));
		y += step;
		addFitted(new GuiButton(ID_SUB_RENAME, lx, y, half, bh, I18n.format("minimap.gui.renameSubWorld")));
		addFitted(new GuiButton(ID_SUB_DELETE, lx + half + 4, y, half, bh, I18n.format("gui.xaero_delete_multi_world")));
		y += step;
		addFitted(new GuiButton(ID_MUL8, lx, y, half, bh, I18n.format("gui.xaero_multiply_all_by_8")));
		addFitted(new GuiButton(ID_DIV8, lx + half + 4, y, half, bh, I18n.format("gui.xaero_divide_all_by_8")));
		y += step;
		addFitted(new GuiButton(ID_TRANSFER_ONE, lx, y, half, bh, I18n.format("gui.xaero_transfer")));
		addFitted(new GuiButton(ID_TRANSFER_ALL, lx + half + 4, y, half, bh, I18n.format("gui.xaero_transfer_all")));
		y += step;
		addFitted(new GuiButton(ID_DELETE_WORLD, lx, y, half, bh, I18n.format("gui.xaero_delete_world")));
		addFitted(new GuiButton(ID_WP_SETTINGS, lx + half + 4, y, half, bh, I18n.format("gui.xaero_waypoint_settings")));

		addFitted(new GuiButton(ID_BACK, cx - 100, this.height - 26, 200, 20, I18n.format("gui.back")));

		// Gray out unavailable actions.
		WaypointStore store = store();
		WaypointStore.Scope sc = scope();
		String curSet = store.getCurrentSetKey(sc);
		for (int i = 0; i < this.buttonList.size(); ++i) {
			GuiButton b = (GuiButton) this.buttonList.get(i);
			if (b.id == ID_RENAME_SET || b.id == ID_DELETE_SET) {
				b.enabled = WaypointStore.DEFAULT_SET_KEY.equals(curSet) == false;
			} else if (b.id == ID_TRANSFER_ONE) {
				b.enabled = this.selected != null;
			} else if (b.id == ID_SUB_AUTO) {
				b.enabled = !MinimapAPI.identity.selectedSubWorldId.isEmpty();
			} else if (b.id == ID_MUL8 || b.id == ID_DIV8 || b.id == ID_SUB_DELETE || b.id == ID_SUB_RENAME) {
				b.enabled = !this.globalView;
			}
		}
	}

	private void initTransfer() {
		rebuildTransferChoices();
		int cx = this.width / 2;
		int pw = panelWidth();
		int lx = cx - pw / 2;
		int y = 56;
		addFitted(new GuiButton(ID_TR_DIM, lx, y, pw, 20, ""));
		addFitted(new GuiButton(ID_TR_SUB, lx, y + 26, pw, 20, ""));
		addFitted(new GuiButton(ID_TR_SET, lx, y + 52, pw, 20, ""));
		int by = Math.max(y + 82, this.height - 26);
		if (by > this.height - 26) {
			by = this.height - 26;
		}
		addFitted(new GuiButton(ID_TR_CONFIRM, lx, by, (pw - 4) / 2, 20, I18n.format("gui.xaero_transfer")));
		addFitted(new GuiButton(ID_BACK, lx + (pw - 4) / 2 + 4, by, (pw - 4) / 2, 20, I18n.format("gui.back")));
		refreshTransferLabels();
	}

	private void rebuildTransferChoices() {
		transferSubs.clear();
		transferSets.clear();
		if (this.transferDim == MinimapAPI.identity.dimensionId) {
			transferSubs.addAll(MinimapAPI.identity.customSubWorlds.keySet());
		}
		WaypointStore.DimensionData d = store().getDimension(this.transferDim, false);
		if (d != null) {
			for (String id : d.subWorlds.keySet()) {
				if (!transferSubs.contains(id)) {
					transferSubs.add(id);
				}
			}
			for (String id : d.customSubWorldNames.keySet()) {
				if (!transferSubs.contains(id)) {
					transferSubs.add(id);
				}
			}
		}
		if (transferSubs.isEmpty()) {
			transferSubs.add(WaypointStore.DEFAULT_SUBWORLD);
		}
		if (this.transferSubIndex >= transferSubs.size()) {
			this.transferSubIndex = 0;
		}
		String subId = transferSubs.get(this.transferSubIndex);
		Map<String, WaypointStore.WaypointSet> sets = store().getSets(
				new WaypointStore.Scope(this.transferDim, subId, false), false);
		if (sets != null) {
			transferSets.addAll(sets.keySet());
		}
		if (!transferSets.contains(WaypointStore.DEFAULT_SET_KEY)) {
			transferSets.add(0, WaypointStore.DEFAULT_SET_KEY);
		}
		if (this.transferSetIndex >= transferSets.size()) {
			this.transferSetIndex = 0;
		}
	}

	private void refreshTransferLabels() {
		if (transferSubs.isEmpty()) {
			return;
		}
		String subId = transferSubs.get(this.transferSubIndex);
		String setKey = transferSets.get(this.transferSetIndex);
		WaypointStore.Scope sc = new WaypointStore.Scope(this.transferDim, subId, false);
		String setName = MinimapAPI.setDisplayName(store().getSet(sc, setKey, false));
		String customSub = null;
		if (this.transferDim == MinimapAPI.identity.dimensionId) {
			customSub = MinimapAPI.identity.customSubWorlds.get(subId);
		}
		WaypointStore.DimensionData dd = store().getDimension(this.transferDim, false);
		if (customSub == null && dd != null) {
			customSub = dd.customSubWorldNames.get(subId);
		}
		String subLabel = customSub != null ? customSub : ("0".equals(subId) ? I18n.format("minimap.gui.subworld.spawn") : subId);
		for (int i = 0; i < this.buttonList.size(); ++i) {
			GuiButton b = (GuiButton) this.buttonList.get(i);
			if (b.id == ID_TR_DIM) {
				b.displayString = I18n.format(WorldIdentity.dimensionTranslationKey(this.transferDim));
			} else if (b.id == ID_TR_SUB) {
				b.displayString = I18n.format("gui.xaero_subworld_dimension") + ": " + subLabel;
			} else if (b.id == ID_TR_SET) {
				b.displayString = I18n.format("gui.xaero_dropdown_waypoint_set") + ": " + setName;
			}
			fitButton(b);
		}
	}

	private void refreshEntries() {
		WaypointStore store = store();
		WaypointStore.DimensionData d = store.getDimension(MinimapAPI.identity.dimensionId, true);
		double px = 0, py = 0, pz = 0;
		float yaw = 0;
		if (this.mc.thePlayer != null) {
			px = this.mc.thePlayer.posX;
			py = this.mc.thePlayer.posY;
			pz = this.mc.thePlayer.posZ;
			yaw = this.mc.thePlayer.rotationYaw;
		}
		// Waypoint menu shows all waypoints of the current view regardless of max
		// render distance (upstream behaviour), so temporarily lift the cap.
		int savedMax = MinimapAPI.config.waypointsMaxDistance;
		MinimapAPI.config.waypointsMaxDistance = 0;
		List<WaypointStore.WaypointEntry> all;
		try {
			all = store.resolveForView(scope(), MinimapAPI.config, px, py, pz, yaw);
		} finally {
			MinimapAPI.config.waypointsMaxDistance = savedMax;
		}
		this.displayed.clear();
		this.displayed.addAll(all);
		String filter = this.filterField != null ? this.filterField.getText() : "";
		WaypointStore.filterEntries(this.displayed, filter);
		WaypointStore.sortEntries(this.displayed, d.sortMode, d.sortReversed);

		if (this.selected != null && !containsWp(this.displayed, this.selected.wp)) {
			this.selected = findEntry(this.displayed, this.selected.wp);
		}
		int rowH = 20;
		int contentH = this.displayed.size() * rowH;
		this.maxScroll = Math.max(0, contentH - (this.listBottom - this.listTop));
		this.scroll = MinimapMath.clamp(this.scroll, 0, this.maxScroll);
		refreshSelectionButtons();
	}

	private static boolean containsWp(List<WaypointStore.WaypointEntry> list, Waypoint wp) {
		for (int i = 0; i < list.size(); ++i) {
			if (list.get(i).wp == wp) {
				return true;
			}
		}
		return false;
	}

	private static WaypointStore.WaypointEntry findEntry(List<WaypointStore.WaypointEntry> list, Waypoint wp) {
		for (int i = 0; i < list.size(); ++i) {
			if (list.get(i).wp == wp) {
				return list.get(i);
			}
		}
		return null;
	}

	private void refreshHeaderLabels() {
		if (this.mode != MODE_LIST) {
			return;
		}
		WaypointStore store = store();
		WaypointStore.Scope sc = scope();
		String subName;
		if (this.globalView) {
			subName = I18n.format("gui.xaero_waypoints_global");
		} else {
			subName = MinimapAPI.identity.getEffectiveSubWorldDisplay();
			if ("auto".equals(subName)) {
				subName = I18n.format("minimap.gui.subworld.auto");
			}
		}
		String setName = MinimapAPI.setDisplayName(store.getCurrentSet(sc));
		WaypointStore.DimensionData d = store.getDimension(MinimapAPI.identity.dimensionId, true);
		String sortLabel = I18n.format("gui.xaero_sort_unsorted");
		for (int i = 0; i < SORT_MODES.length; ++i) {
			if (SORT_MODES[i] == d.sortMode) {
				sortLabel = I18n.format(SORT_KEYS[i]);
				break;
			}
		}
		for (int i = 0; i < this.buttonList.size(); ++i) {
			GuiButton b = (GuiButton) this.buttonList.get(i);
			if (b.id == ID_SUBWORLD) {
				b.displayString = (this.globalView ? "" : I18n.format("gui.xaero_subworld_dimension") + ": ") + subName;
				fitButton(b);
			} else if (b.id == ID_SET) {
				b.displayString = I18n.format("gui.xaero_dropdown_waypoint_set") + ": " + setName;
				fitButton(b);
			} else if (b.id == ID_SORT) {
				b.displayString = sortLabel;
				fitButton(b);
			} else if (b.id == ID_SORT_REV) {
				b.displayString = d.sortReversed ? "\u2193" : "\u2191";
			}
		}
	}

	private void refreshSelectionButtons() {
		if (this.btnEdit == null) {
			return;
		}
		boolean has = this.selected != null;
		this.btnEdit.enabled = has;
		this.btnToggle.enabled = has;
		this.btnShare.enabled = has && this.mc.thePlayer != null;
		this.btnDelete.enabled = has;
		this.btnTeleport.enabled = has && this.mc.thePlayer != null && !MinimapAPI.config.hideWpCoords
				&& (!this.selected.crossDim || MinimapAPI.config.crossDimensionalTp);
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}
		int dir = GuiScreen.isShiftKeyDown() ? -1 : 1;
		switch (button.id) {
		case ID_DONE:
			closeToParent();
			return;
		case ID_BACK:
			this.mode = MODE_LIST;
			initGui();
			return;
		case ID_SUBWORLD:
			if (this.globalView) {
				this.globalView = false;
			} else if (GuiScreen.isCtrlKeyDown()) {
				this.globalView = true;
			} else {
				MinimapAPI.cycleSubWorld(this.mc, dir);
			}
			this.selected = null;
			this.scroll = 0;
			refreshEntries();
			refreshHeaderLabels();
			return;
		case ID_SET:
			store().cycleSet(scope(), dir);
			MinimapAPI.markWaypointsDirty();
			this.scroll = 0;
			refreshEntries();
			refreshHeaderLabels();
			return;
		case ID_SORT: {
			WaypointStore.DimensionData d = store().getDimension(MinimapAPI.identity.dimensionId, true);
			int idx = 0;
			for (int i = 0; i < SORT_MODES.length; ++i) {
				if (SORT_MODES[i] == d.sortMode) {
					idx = i;
					break;
				}
			}
			d.sortMode = SORT_MODES[(idx + (dir > 0 ? 1 : SORT_MODES.length - 1)) % SORT_MODES.length];
			MinimapAPI.markWaypointsDirty();
			refreshEntries();
			refreshHeaderLabels();
			return;
		}
		case ID_SORT_REV: {
			WaypointStore.DimensionData d = store().getDimension(MinimapAPI.identity.dimensionId, true);
			d.sortReversed = !d.sortReversed;
			MinimapAPI.markWaypointsDirty();
			refreshEntries();
			refreshHeaderLabels();
			return;
		}
		case ID_ADD:
			this.mc.displayGuiScreen(new GuiMinimapEditWaypoint(this, null, false));
			return;
		case ID_EDIT:
			if (this.selected != null) {
				this.mc.displayGuiScreen(new GuiMinimapEditWaypoint(this, this.selected, false));
			}
			return;
		case ID_TOGGLE:
			if (this.selected != null) {
				this.selected.wp.disabled = !this.selected.wp.disabled;
				MinimapAPI.markWaypointsDirty();
			}
			return;
		case ID_TELEPORT:
			if (this.selected != null) {
				MinimapAPI.saveWaypointsNow();
				MinimapAPI.teleportTo(this.mc, this.selected);
			}
			return;
		case ID_SHARE:
			if (this.selected != null) {
				this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("gui.xaero_share_msg1"),
						I18n.format("gui.xaero_share_msg2"), CONFIRM_SHARE));
			}
			return;
		case ID_DELETE:
			if (this.selected != null) {
				this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("minimap.gui.deleteWpConfirm"),
						this.selected.wp.name, CONFIRM_DELETE_WP));
			}
			return;
		case ID_OPTIONS:
			this.mode = MODE_OPTIONS;
			initGui();
			return;
		case ID_CREATE_SET:
			openCreateSet();
			return;
		case ID_RENAME_SET:
			openRenameSet();
			return;
		case ID_DELETE_SET:
			this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("gui.xaero_delete_set_message"),
					I18n.format("gui.xaero_delete_set_message2"), CONFIRM_DELETE_SET));
			return;
		case ID_CLEAR_SET:
			this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("gui.xaero_clear_set_message"),
					I18n.format("gui.xaero_clear_set_message2"), CONFIRM_CLEAR_SET));
			return;
		case ID_SUB_AUTO:
			this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("gui.xaero_make_multi_automatic_msg1"),
					I18n.format("gui.xaero_make_multi_automatic_msg2"), CONFIRM_SUB_AUTO));
			return;
		case ID_SUB_NEW:
			openCreateSubWorld();
			return;
		case ID_SUB_RENAME:
			openRenameSubWorld();
			return;
		case ID_SUB_DELETE:
			this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("gui.xaero_delete_multi_world_msg1"),
					I18n.format("gui.xaero_delete_multi_world_msg2"), CONFIRM_DELETE_SUB));
			return;
		case ID_MUL8:
			this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("gui.xaero_multiply_msg1"),
					I18n.format("gui.xaero_multiply_msg2"), CONFIRM_MUL8));
			return;
		case ID_DIV8:
			this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("gui.xaero_multiply_msg1"),
					I18n.format("gui.xaero_divide_msg2"), CONFIRM_DIV8));
			return;
		case ID_TRANSFER_ONE:
		case ID_TRANSFER_ALL:
			this.transferAll = button.id == ID_TRANSFER_ALL;
			this.transferDim = MinimapAPI.identity.dimensionId;
			this.transferSubIndex = 0;
			this.transferSetIndex = 0;
			this.mode = MODE_TRANSFER;
			initGui();
			return;
		case ID_DELETE_WORLD:
			this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("gui.xaero_delete_world_msg1"),
					I18n.format("gui.xaero_delete_world_msg2"), CONFIRM_DELETE_WORLD));
			return;
		case ID_WP_SETTINGS:
			this.mc.displayGuiScreen(new GuiMinimapSettings(this, MinimapConfig.GROUP_WAYPOINTS));
			return;
		case ID_TR_DIM: {
			int[] dims = { 0, -1, 1 };
			int idx = 0;
			for (int i = 0; i < dims.length; ++i) {
				if (dims[i] == this.transferDim) {
					idx = i;
				}
			}
			this.transferDim = dims[(idx + (dir > 0 ? 1 : 2)) % 3];
			this.transferSubIndex = 0;
			this.transferSetIndex = 0;
			rebuildTransferChoices();
			refreshTransferLabels();
			return;
		}
		case ID_TR_SUB:
			this.transferSubIndex = (this.transferSubIndex + (dir > 0 ? 1 : this.transferSubs.size() - 1))
					% this.transferSubs.size();
			this.transferSetIndex = 0;
			rebuildTransferChoices();
			refreshTransferLabels();
			return;
		case ID_TR_SET:
			this.transferSetIndex = (this.transferSetIndex + (dir > 0 ? 1 : this.transferSets.size() - 1))
					% this.transferSets.size();
			refreshTransferLabels();
			return;
		case ID_TR_CONFIRM:
			performTransfer();
			return;
		default:
			break;
		}
	}

	private void openCreateSet() {
		final WaypointStore.Scope sc = scope();
		this.mc.displayGuiScreen(new GuiMinimapTextPrompt(this, I18n.format("gui.xaero_create_set"),
				I18n.format("gui.xaero_set_name"), "", 32, false, new GuiMinimapTextPrompt.Callback() {
					@Override
					public void onTextConfirmed(String text) {
						store().createSet(sc, text);
						MinimapAPI.markWaypointsDirty();
						selected = null;
					}
				}));
	}

	private void openRenameSet() {
		final WaypointStore.Scope sc = scope();
		final String key = store().getCurrentSetKey(sc);
		WaypointStore.WaypointSet cur = store().getSet(sc, key, false);
		if (cur == null) {
			return;
		}
		this.mc.displayGuiScreen(new GuiMinimapTextPrompt(this, I18n.format("minimap.gui.renameSet"),
				I18n.format("gui.xaero_set_name"), cur.name, 32, false, new GuiMinimapTextPrompt.Callback() {
					@Override
					public void onTextConfirmed(String text) {
						store().renameSet(sc, key, text);
						MinimapAPI.markWaypointsDirty();
					}
				}));
	}

	private void openCreateSubWorld() {
		this.mc.displayGuiScreen(new GuiMinimapTextPrompt(this, I18n.format("minimap.gui.subWorlds"),
				I18n.format("minimap.gui.subWorldName"), "", 24, false, new GuiMinimapTextPrompt.Callback() {
					@Override
					public void onTextConfirmed(String text) {
						String id = WorldIdentity.sanitizeKey(text);
						if ("0".equals(id) || id.isEmpty()) {
							id = "sw_" + (MinimapAPI.identity.customSubWorlds.size() + 1);
						}
						MinimapAPI.identity.customSubWorlds.put(id, text);
						MinimapAPI.identity.selectedSubWorldId = id;
						MinimapAPI.markWaypointsDirty();
						globalView = false;
						selected = null;
					}
				}));
	}

	private void openRenameSubWorld() {
		final String id = MinimapAPI.currentScope(false).subWorldId;
		String cur = MinimapAPI.identity.customSubWorlds.get(id);
		this.mc.displayGuiScreen(new GuiMinimapTextPrompt(this, I18n.format("minimap.gui.renameSubWorld"),
				I18n.format("minimap.gui.subWorldName"), cur != null ? cur : "", 32, true,
				new GuiMinimapTextPrompt.Callback() {
					@Override
					public void onTextConfirmed(String text) {
						if (text.isEmpty()) {
							MinimapAPI.identity.customSubWorlds.remove(id);
						} else {
							MinimapAPI.identity.customSubWorlds.put(id, text);
						}
						MinimapAPI.markWaypointsDirty();
					}
				}));
	}

	private void performTransfer() {
		WaypointStore.Scope to = new WaypointStore.Scope(this.transferDim, transferSubs.get(this.transferSubIndex),
				false);
		String toSet = transferSets.get(this.transferSetIndex);
		WaypointStore store = store();
		if (this.transferAll) {
			WaypointStore.Scope from = scope();
			WaypointStore.WaypointSet fromSet = store.getCurrentSet(from);
			if (fromSet == null) {
				return;
			}
			List<Waypoint> copy = new ArrayList<Waypoint>(fromSet.waypoints);
			int moved = 0;
			for (int i = 0; i < copy.size(); ++i) {
				if (store.transferWaypoint(from, to, toSet, copy.get(i))) {
					++moved;
				}
			}
			this.selected = null;
			MinimapAPI.printAction(this.mc, I18n.format("minimap.gui.transferDone") + ": " + moved);
		} else if (this.selected != null) {
			WaypointStore.Scope from = new WaypointStore.Scope(this.selected.sourceDim, this.selected.subWorldId,
					this.selected.global);
			if (store.transferWaypoint(from, to, toSet, this.selected.wp)) {
				this.selected = null;
				MinimapAPI.printAction(this.mc, I18n.format("minimap.gui.transferDone") + ": 1");
			}
		}
		MinimapAPI.markWaypointsDirty();
		this.mode = MODE_OPTIONS;
		initGui();
	}

	@Override
	public void confirmClicked(boolean result, int id) {
		if (result) {
			WaypointStore store = store();
			WaypointStore.Scope sc = scope();
			switch (id) {
			case CONFIRM_DELETE_WP:
				if (this.selected != null) {
					store.removeAnywhere(this.selected.wp);
					this.selected = null;
					MinimapAPI.markWaypointsDirty();
				}
				break;
			case CONFIRM_SHARE:
				if (this.selected != null && this.mc.thePlayer != null) {
					int dim = this.selected.global ? this.selected.wp.dimensionId : this.selected.sourceDim;
					String msg = WaypointShareCodec.encode(this.selected.wp, dim);
					if (msg != null) {
						MinimapAPI.saveWaypointsNow();
						this.mc.displayGuiScreen(null);
						this.mc.thePlayer.sendChatMessage(msg);
						return;
					}
				}
				break;
			case CONFIRM_DELETE_SET:
				store.deleteSet(sc, store.getCurrentSetKey(sc));
				this.selected = null;
				MinimapAPI.markWaypointsDirty();
				break;
			case CONFIRM_CLEAR_SET: {
				WaypointStore.WaypointSet set = store.getCurrentSet(sc);
				if (set != null) {
					set.waypoints.clear();
					this.selected = null;
					MinimapAPI.markWaypointsDirty();
				}
				break;
			}
			case CONFIRM_DELETE_SUB:
				MinimapAPI.deleteWaypointDataForSubWorld(sc);
				this.selected = null;
				break;
			case CONFIRM_DELETE_WORLD:
				MinimapAPI.deleteWaypointDataForWorld(MinimapAPI.identity.worldKey);
				this.selected = null;
				break;
			case CONFIRM_MUL8:
				store.scaleSubWorldCoordinates(sc, 8);
				MinimapAPI.markWaypointsDirty();
				break;
			case CONFIRM_DIV8:
				store.scaleSubWorldCoordinates(sc, -8);
				MinimapAPI.markWaypointsDirty();
				break;
			case CONFIRM_SUB_AUTO: {
				// Swap selected sub-world data with the auto sub-world, then switch to auto.
				String autoId = MinimapAPI.identity.autoSubWorldId;
				String selId = MinimapAPI.identity.selectedSubWorldId;
				if (!selId.isEmpty() && !selId.equals(autoId)) {
					WaypointStore.DimensionData d = store.getDimension(sc.dim, true);
					WaypointStore.SubWorldData selData = d.subWorlds.remove(selId);
					WaypointStore.SubWorldData autoData = d.subWorlds.remove(autoId);
					if (selData != null) {
						d.subWorlds.put(autoId, new WaypointStore.SubWorldData(autoId));
						d.subWorlds.get(autoId).sets.putAll(selData.sets);
						d.subWorlds.get(autoId).currentSetKey = selData.currentSetKey;
					}
					if (autoData != null) {
						d.subWorlds.put(selId, new WaypointStore.SubWorldData(selId));
						d.subWorlds.get(selId).sets.putAll(autoData.sets);
						d.subWorlds.get(selId).currentSetKey = autoData.currentSetKey;
					}
					String selName = MinimapAPI.identity.customSubWorlds.remove(selId);
					String autoName = MinimapAPI.identity.customSubWorlds.remove(autoId);
					if (selName != null) {
						MinimapAPI.identity.customSubWorlds.put(autoId, selName);
					}
					if (autoName != null) {
						MinimapAPI.identity.customSubWorlds.put(selId, autoName);
					}
				}
				MinimapAPI.identity.selectedSubWorldId = "";
				MinimapAPI.markWaypointsDirty();
				this.selected = null;
				break;
			}
			default:
				break;
			}
		}
		this.mc.displayGuiScreen(this);
	}

	@Override
	public void updateScreen() {
		if (this.mode == MODE_LIST) {
			this.filterField.updateCursorCounter();
			String f = this.filterField.getText();
			if (!f.equals(this.lastFilter)) {
				this.lastFilter = f;
				this.scroll = 0;
				refreshEntries();
			} else if (MinimapAPI.waypoints.dirtySinceMs != this.lastRefreshTick) {
				this.lastRefreshTick = MinimapAPI.waypoints.dirtySinceMs;
				refreshEntries();
				refreshHeaderLabels();
			}
		}
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
		if (this.mode == MODE_LIST && mouseY >= this.listTop && mouseY < this.listBottom) {
			int idx = (mouseY - this.listTop + this.scroll) / 20;
			if (idx >= 0 && idx < this.displayed.size()) {
				WaypointStore.WaypointEntry e = this.displayed.get(idx);
				long now = System.currentTimeMillis();
				if (mouseButton == 1) {
					// Right-click toggles enabled/disabled quickly (upstream convenience).
					e.wp.disabled = !e.wp.disabled;
					MinimapAPI.markWaypointsDirty();
					this.selected = e;
				} else {
					if (this.lastDoubleClickCandidate == e.wp && now - this.lastClickMs < 350L
							&& this.btnTeleport.enabled) {
						MinimapAPI.teleportTo(this.mc, e);
						return;
					}
					this.selected = e;
					this.lastDoubleClickCandidate = e.wp;
					this.lastClickMs = now;
				}
				refreshSelectionButtons();
				return;
			}
		}
		if (mouseButton == 1 && this.mode == MODE_LIST) {
			// Right-click on Sub-World / Set / Sort cycles backwards.
			for (int i = 0; i < this.buttonList.size(); ++i) {
				GuiButton b = (GuiButton) this.buttonList.get(i);
				if ((b.id == ID_SUBWORLD || b.id == ID_SET || b.id == ID_SORT) && b.mousePressed(this.mc, mouseX, mouseY)) {
					// Temporarily emulate shift for reverse cycling without changing global state.
					cycleBackward(b.id);
					return;
				}
			}
			return;
		}
		super.mouseClicked(mouseX, mouseY, mouseButton);
		if (this.filterField != null && this.mode == MODE_LIST) {
			this.filterField.mouseClicked(mouseX, mouseY, mouseButton);
		}
	}

	private void cycleBackward(int id) {
		if (id == ID_SUBWORLD) {
			if (this.globalView) {
				this.globalView = false;
			} else {
				MinimapAPI.cycleSubWorld(this.mc, -1);
			}
			this.selected = null;
			this.scroll = 0;
		} else if (id == ID_SET) {
			store().cycleSet(scope(), -1);
			MinimapAPI.markWaypointsDirty();
			this.scroll = 0;
		} else if (id == ID_SORT) {
			WaypointStore.DimensionData d = store().getDimension(MinimapAPI.identity.dimensionId, true);
			int idx = 0;
			for (int i = 0; i < SORT_MODES.length; ++i) {
				if (SORT_MODES[i] == d.sortMode) {
					idx = i;
				}
			}
			d.sortMode = SORT_MODES[(idx + SORT_MODES.length - 1) % SORT_MODES.length];
			MinimapAPI.markWaypointsDirty();
		}
		refreshEntries();
		refreshHeaderLabels();
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) {
		if (keyCode == KeyboardConstants.KEY_ESCAPE) {
			if (this.mode != MODE_LIST) {
				this.mode = MODE_LIST;
				initGui();
			} else {
				closeToParent();
			}
			return;
		}
		if (this.mode == MODE_LIST) {
			if (keyCode == KeyboardConstants.KEY_DELETE && this.selected != null && !this.filterField.isFocused()) {
				actionPerformed(this.btnDelete);
				return;
			}
			if (keyCode == KeyboardConstants.KEY_UP || keyCode == KeyboardConstants.KEY_DOWN) {
				if (!this.displayed.isEmpty()) {
					int idx = this.selected == null ? -1 : this.displayed.indexOf(this.selected);
					idx = keyCode == KeyboardConstants.KEY_UP ? Math.max(0, idx - 1)
							: Math.min(this.displayed.size() - 1, idx + 1);
					this.selected = this.displayed.get(idx);
					int rowY = idx * 20;
					if (rowY < this.scroll) {
						this.scroll = rowY;
					} else if (rowY + 20 > this.scroll + (this.listBottom - this.listTop)) {
						this.scroll = rowY + 20 - (this.listBottom - this.listTop);
					}
					refreshSelectionButtons();
				}
				return;
			}
			if ((keyCode == KeyboardConstants.KEY_RETURN || keyCode == KeyboardConstants.KEY_NUMPADENTER)
					&& !this.filterField.isFocused() && this.selected != null) {
				if (this.btnTeleport.enabled) {
					MinimapAPI.teleportTo(this.mc, this.selected);
				}
				return;
			}
			if (keyCode == this.mc.gameSettings.keyBindXmWaypoints.getKeyCode() && !this.filterField.isFocused()) {
				closeToParent();
				return;
			}
			this.filterField.textboxKeyTyped(typedChar, keyCode);
		}
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0 && this.mode == MODE_LIST && this.maxScroll > 0) {
			this.scroll = MinimapMath.clamp(this.scroll + (wheel > 0 ? -40 : 40), 0, this.maxScroll);
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawPanelBackground();
		if (this.mode == MODE_OPTIONS) {
			drawOptionsScreen(mouseX, mouseY, partialTicks);
			return;
		}
		if (this.mode == MODE_TRANSFER) {
			drawTransferScreen(mouseX, mouseY, partialTicks);
			return;
		}

		int cx = this.width / 2;
		int pw = panelWidth();
		int lx = cx - pw / 2;

		refreshHeaderLabels();
		String worldName = WorldIdentity.maskDisplayName(MinimapAPI.identity.displayName,
				MinimapAPI.config.hideIPsWorldNames);
		String title = I18n.format("gui.xaero_waypoints") + " - "
				+ I18n.format(WorldIdentity.dimensionTranslationKey(MinimapAPI.identity.dimensionId));
		drawCenteredString(this.fontRendererObj, EnumChatFormatting.WHITE + MinimapGuiUtil.trimToWidth(
				this.fontRendererObj, title + " (" + worldName + ")", pw), cx, 8, 0xFFFFFF);

		// List panel
		drawRect(lx - 2, this.listTop - 2, lx + pw + 2, this.listBottom + 2, 0x70000000);
		int visibleRows = (this.listBottom - this.listTop) / 20;
		int first = this.scroll / 20;
		int yOff = -(this.scroll % 20);
		for (int r = 0; r <= visibleRows && first + r < this.displayed.size(); ++r) {
			int idx = first + r;
			int ry = this.listTop + r * 20 + yOff;
			if (ry + 20 <= this.listTop || ry >= this.listBottom) {
				continue;
			}
			drawWaypointRow(this.displayed.get(idx), lx, ry, pw, idx == this.displayed.indexOf(this.selected),
					mouseX, mouseY);
		}
		if (this.displayed.isEmpty()) {
			drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + I18n.format("minimap.gui.noWaypoints"),
					cx, (this.listTop + this.listBottom) / 2 - 4, 0xAAAAAA);
		}
		if (this.maxScroll > 0) {
			int trackH = this.listBottom - this.listTop;
			int tx = lx + pw + 3;
			drawRect(tx, this.listTop, tx + 3, this.listBottom, 0x60000000);
			int thumbH = Math.max(12, trackH * trackH / (trackH + this.maxScroll));
			int thumbY = this.listTop + (trackH - thumbH) * this.scroll / this.maxScroll;
			drawRect(tx, thumbY, tx + 3, thumbY + thumbH, 0xFFCCCCCC);
		}

		if (this.filterField.getText().isEmpty() && !this.filterField.isFocused()) {
			this.fontRendererObj.drawString(EnumChatFormatting.DARK_GRAY
					+ I18n.format("gui.xaero_waypoint_filter_box_suggestion"), lx + 4, 52, 0x707070, false);
		}
		this.filterField.drawTextBox();

		// Count line
		drawCenteredString(this.fontRendererObj,
				this.displayed.size() + " / " + store().countWaypoints() + "  "
						+ (this.globalView ? "(" + I18n.format("gui.xaero_waypoints_global") + ")"
								: I18n.format("minimap.gui.keybindHint")),
				cx, this.height - 62, 0x909090);

		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void drawWaypointRow(WaypointStore.WaypointEntry e, int x, int y, int w, boolean sel, int mouseX,
			int mouseY) {
		boolean hov = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 20;
		if (sel) {
			drawRect(x, y, x + w, y + 19, 0x80FFFFFF);
		} else if (hov) {
			drawRect(x, y, x + w, y + 19, 0x40FFFFFF);
		}
		Waypoint wp = e.wp;
		int rgb = wp.disabled ? ((wp.getRGB() >> 1) & 0x7F7F7F) : wp.getRGB();
		// Swatch + initial
		drawRect(x + 2, y + 2, x + 18, y + 17, 0xFF000000 | rgb);
		String init = wp.initial.isEmpty() ? "?" : wp.initial.substring(0, 1);
		int iw = this.fontRendererObj.getStringWidth(init);
		this.fontRendererObj.drawString(init, x + 10 - iw / 2, y + 5, 0x000000, false);

		String name = (e.crossDim ? "~" : "") + wp.name;
		if (wp.isDeathpoint()) {
			name = EnumChatFormatting.RED + name;
		} else if (wp.temporary) {
			name = EnumChatFormatting.YELLOW + name;
		} else if (wp.destination) {
			name = EnumChatFormatting.AQUA + name;
		} else if (wp.disabled) {
			name = EnumChatFormatting.DARK_GRAY + name;
		}
		int distW = 52;
		int nameMax = w - 24 - distW - 4;
		this.fontRendererObj.drawString(MinimapGuiUtil.trimToWidth(this.fontRendererObj, name, nameMax), x + 22, y + 2,
				0xFFFFFF, false);

		String coords = MinimapAPI.config.hideWpCoords ? "???"
				: ((int) Math.floor(e.effX)) + ", " + (wp.y < 0 ? "~" : String.valueOf(wp.y)) + ", "
						+ ((int) Math.floor(e.effZ));
		this.fontRendererObj.drawString(EnumChatFormatting.GRAY
				+ MinimapGuiUtil.trimToWidth(this.fontRendererObj, coords, nameMax), x + 22, y + 11, 0xA0A0A0, false);

		String dist = String.valueOf((int) Math.round(Math.sqrt(e.distSq))) + "m";
		int dw = this.fontRendererObj.getStringWidth(dist);
		this.fontRendererObj.drawString(dist, x + w - dw - 4, y + 6, 0xE0E0E0, false);
	}

	private void drawOptionsScreen(int mouseX, int mouseY, float partialTicks) {
		int cx = this.width / 2;
		drawCenteredString(this.fontRendererObj, EnumChatFormatting.WHITE + I18n.format("gui.xaero_options"), cx, 10,
				0xFFFFFF);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private void drawTransferScreen(int mouseX, int mouseY, float partialTicks) {
		int cx = this.width / 2;
		drawCenteredString(this.fontRendererObj,
				EnumChatFormatting.WHITE + I18n.format(this.transferAll ? "gui.xaero_transfer_all" : "gui.xaero_transfer"),
				cx, 12, 0xFFFFFF);
		String from = this.transferAll ? I18n.format("gui.xaero_from") + ": "
				+ MinimapAPI.setDisplayName(store().getCurrentSet(scope()))
				: (this.selected != null ? this.selected.wp.name : "");
		drawCenteredString(this.fontRendererObj, EnumChatFormatting.GRAY + from, cx, 34, 0xAAAAAA);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
