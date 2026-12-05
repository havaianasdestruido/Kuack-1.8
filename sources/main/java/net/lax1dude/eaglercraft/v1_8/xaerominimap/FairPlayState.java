package net.lax1dude.eaglercraft.v1_8.xaerominimap;

/**
 * Xaero's Minimap server fair-play system-code handling.
 *
 * <p>
 * Servers using Xaero's fair-play system embed invisible formatting sequences
 * in join/chat messages. They MUST be matched against the formatted text,
 * because the sequences themselves consist of {@code §} formatting characters:
 * <ul>
 * <li>{@code §f§a§i§r§x§a§e§r§o} - fair-play: disable entity radar and cave maps
 * (Nether cave maps remain allowed unless {@code mmnetherisfair} is also sent)</li>
 * <li>{@code §x§a§e§r§o§m§m§n§e§t§h§e§r§i§s§f§a§i§r} - Nether is also fair-play
 * (disables Nether cave maps)</li>
 * <li>{@code §n§o§m§i§n§i§m§a§p} - disable minimap entirely</li>
 * <li>{@code §r§e§s§e§t§x§a§e§r§o} - reset all server-imposed restrictions</li>
 * </ul>
 *
 * These sequences are stripped from chat before display so players never see
 * stray formatting artifacts; a message that contained only system codes is
 * suppressed (returns {@code null}).
 */
public final class FairPlayState {

	public static final String CODE_FAIR = "\u00a7f\u00a7a\u00a7i\u00a7r\u00a7x\u00a7a\u00a7e\u00a7r\u00a7o";
	public static final String CODE_NETHER_FAIR = "\u00a7x\u00a7a\u00a7e\u00a7r\u00a7o\u00a7m\u00a7m\u00a7n\u00a7e\u00a7t\u00a7h\u00a7e\u00a7r\u00a7i\u00a7s\u00a7f\u00a7a\u00a7i\u00a7r";
	public static final String CODE_NO_MINIMAP = "\u00a7n\u00a7o\u00a7m\u00a7i\u00a7n\u00a7i\u00a7m\u00a7a\u00a7p";
	public static final String CODE_RESET = "\u00a7r\u00a7e\u00a7s\u00a7e\u00a7t\u00a7x\u00a7a\u00a7e\u00a7r\u00a7o";

	public boolean serverNoMinimap;
	public boolean serverNoRadar;
	public boolean serverNoCaveMaps;
	public boolean serverNoNetherCaveMaps;

	public void reset() {
		serverNoMinimap = false;
		serverNoRadar = false;
		serverNoCaveMaps = false;
		serverNoNetherCaveMaps = false;
	}

	/**
	 * Processes one formatted chat line in left-to-right order (so RESET followed
	 * by FAIR works as sent by plugins) and returns the chat text without system
	 * codes, or {@code null} if nothing displayable remains.
	 */
	public String processFormattedChat(String text) {
		if (text == null || text.indexOf('\u00a7') < 0) {
			return text;
		}
		StringBuilder out = null;
		int mark = 0;
		int pos = 0;
		while (pos < text.length()) {
			int next = text.indexOf('\u00a7', pos);
			if (next < 0) {
				break;
			}
			String matched = matchCodeAt(text, next);
			if (matched == null) {
				pos = next + 2;
				continue;
			}
			if (out == null) {
				out = new StringBuilder(text.length());
			}
			out.append(text, mark, next);
			applyCode(matched);
			pos = next + matched.length();
			mark = pos;
		}
		if (out == null) {
			return text;
		}
		out.append(text, mark, text.length());
		String result = out.toString();
		if (hasVisibleText(result)) {
			return result;
		}
		return null;
	}

	/** True if anything other than whitespace and vanilla formatting codes remains. */
	public static boolean hasVisibleText(String s) {
		for (int i = 0; i < s.length(); ++i) {
			char c = s.charAt(i);
			if (c == '\u00a7' && i + 1 < s.length()) {
				++i;
				continue;
			}
			if (c != ' ' && c != '\t' && c != '\r' && c != '\n') {
				return true;
			}
		}
		return false;
	}

	private static String matchCodeAt(String s, int idx) {
		if (s.startsWith(CODE_NETHER_FAIR, idx)) {
			return CODE_NETHER_FAIR;
		}
		if (s.startsWith(CODE_FAIR, idx)) {
			return CODE_FAIR;
		}
		if (s.startsWith(CODE_NO_MINIMAP, idx)) {
			return CODE_NO_MINIMAP;
		}
		if (s.startsWith(CODE_RESET, idx)) {
			return CODE_RESET;
		}
		return null;
	}

	private void applyCode(String code) {
		if (CODE_RESET.equals(code)) {
			reset();
		} else if (CODE_NETHER_FAIR.equals(code)) {
			serverNoNetherCaveMaps = true;
		} else if (CODE_FAIR.equals(code)) {
			serverNoRadar = true;
			serverNoCaveMaps = true;
		} else if (CODE_NO_MINIMAP.equals(code)) {
			serverNoMinimap = true;
		}
	}

	/** Whether cave maps are currently blocked for the given dimension. */
	public boolean isCaveMapsBlocked(MinimapConfig cfg, int dimensionId) {
		boolean nether = dimensionId == -1;
		if (serverNoCaveMaps && (!nether || serverNoNetherCaveMaps)) {
			return true;
		}
		if (cfg.safeMode && !nether) {
			return true;
		}
		return false;
	}

	public boolean isRadarBlocked(MinimapConfig cfg) {
		return serverNoRadar || cfg.safeMode;
	}

	public boolean isMinimapBlocked() {
		return serverNoMinimap;
	}
}
