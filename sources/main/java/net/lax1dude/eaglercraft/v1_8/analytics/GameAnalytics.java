package net.lax1dude.eaglercraft.v1_8.analytics;

import java.util.Collection;

import net.lax1dude.eaglercraft.v1_8.PerformancePresets;
import net.lax1dude.eaglercraft.v1_8.internal.PlatformAnalytics;
import net.lax1dude.eaglercraft.v1_8.log4j.LogManager;
import net.lax1dude.eaglercraft.v1_8.log4j.Logger;
import net.lax1dude.eaglercraft.v1_8.xaerominimap.MinimapConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.settings.GameSettings;

/**
 * Helper used to send custom gameplay events to GameAnalytics, through the
 * official GameAnalytics JavaScript SDK (v5) that the client HTML loads.
 *
 * The browser implementation forwards each event to the SDK as a design event,
 * which is the GameAnalytics event type for free-form gameplay tracking. On the
 * desktop runtime this class is a no-op.
 *
 * Event names are turned into design event ids and the key/value pairs become
 * the custom fields of the event. Everything is sanitized to the limits imposed
 * by GameAnalytics (64 characters per id part, at most 5 id parts, 64 character
 * custom field keys that only use {@code A-z 0-9 _}, 256 character values and at
 * most 50 custom fields per event), so that a malformed event can never make the
 * SDK drop a whole batch of valid events.
 */
public final class GameAnalytics {

	private static final Logger logger = LogManager.getLogger("GameAnalytics");

	private static final int MAX_EVENT_NAME_LENGTH = 64;
	private static final int MAX_EVENT_NAME_PARTS = 5;
	private static final int MAX_PARAM_NAME_LENGTH = 64;
	private static final int MAX_PARAM_VALUE_LENGTH = 256; // the SDK's custom field value limit
	private static final int MAX_PARAMS = 50;
	private static final char[] HEX_CHARS = "0123456789abcdef".toCharArray();

	private static boolean enabled = true;

	private static boolean settingsLoggedThisSession;

	private GameAnalytics() {
	}

	public static void setEnabled(boolean enable) {
		enabled = enable;
	}

	public static boolean isEnabled() {
		return enabled;
	}

	/**
	 * Sends an event with no custom fields.
	 */
	public static void logEvent(String eventName) {
		logEvent(eventName, new Object[0]);
	}

	/**
	 * Sends an event. Custom fields are supplied as alternating key/value
	 * pairs, for example:
	 *
	 * <pre>
	 * GameAnalytics.logEvent("join_multiplayer", "server_address", address, "join_type", "direct");
	 * </pre>
	 *
	 * The event name is used as the design event id, so {@code "join_multiplayer"}
	 * shows up in GameAnalytics as {@code join_multiplayer}. Colons are kept as
	 * the id separator when a caller wants them, for example
	 * {@code "join:multiplayer"}.
	 */
	public static void logEvent(String eventName, Object... keyValuePairs) {
		if (!enabled || eventName == null || eventName.length() == 0) {
			return;
		}
		try {
			PlatformAnalytics.logDesignEvent(normalizeEventName(eventName), buildFieldsJson(keyValuePairs));
		} catch (Throwable t) {
			logger.error("Failed to send GameAnalytics event: " + eventName);
		}
	}

	/**
	 * Reports a non-fatal error to GameAnalytics. {@code severity} is one of
	 * {@code debug}, {@code info}, {@code warning}, {@code error} or
	 * {@code critical}; anything else is reported as a warning.
	 */
	public static void logError(String severity, String message) {
		if (!enabled || message == null || message.length() == 0) {
			return;
		}
		try {
			PlatformAnalytics.logErrorEvent(severityValue(severity), truncate(message, MAX_PARAM_VALUE_LENGTH));
		} catch (Throwable t) {
			logger.error("Failed to send GameAnalytics error event: " + message);
		}
	}

	/**
	 * Logs the player's general, visual, and mod configuration settings once per
	 * session.
	 */
	public static void logSettings(GameSettings gs) {
		if (!enabled || gs == null || settingsLoggedThisSession) {
			return;
		}
		settingsLoggedThisSession = true;
		try {
			StringBuilder packs = new StringBuilder();
			if (gs.resourcePacks != null) {
				for (int i = 0; i < gs.resourcePacks.size(); ++i) {
					if (i > 0) {
						packs.append(',');
					}
					packs.append(gs.resourcePacks.get(i));
					if (packs.length() >= MAX_PARAM_VALUE_LENGTH) {
						break;
					}
				}
			}

			logEvent("user_settings",
					"language", gs.language,
					"difficulty", gs.difficulty != null ? gs.difficulty.getDifficultyResourceKey() : "normal",
					"fov", gs.fovSetting,
					"mouse_sensitivity", gs.mouseSensitivity,
					"invert_mouse", gs.invertMouse,
					"gui_scale", gs.guiScale,
					"chat_visibility", gs.chatVisibility != null ? gs.chatVisibility.name() : "FULL",
					"chat_colors", gs.chatColours,
					"chat_opacity", gs.chatOpacity,
					"chat_scale", gs.chatScale,
					"touchscreen", gs.touchscreen,
					"pause_on_lost_focus", gs.pauseOnLostFocus,
					"reduced_debug_info", gs.reducedDebugInfo,
					"advanced_item_tooltips", gs.advancedItemTooltips,
					"hide_server_address", gs.hideServerAddress,
					"snooper_enabled", gs.snooperEnabled,
					"force_unicode_font", gs.forceUnicodeFont,
					"master_volume", gs.getSoundLevel(SoundCategory.MASTER),
					"music_volume", gs.getSoundLevel(SoundCategory.MUSIC),
					"sound_volume", gs.getSoundLevel(SoundCategory.BLOCKS),
					"voice_listen_radius", gs.voiceListenRadius,
					"gamepad_enabled", gs.gamepadEnabled,
					"gamepad_preset", gs.gamepadPreset,
					"gamepad_look", gs.gamepadLookEnabled,
					"spoof_vanilla_brand", gs.spoofVanillaBrand,
					"spoof_official_eagler_brand", gs.spoofOfficialEaglerBrand,
					"resource_packs_count", gs.resourcePacks != null ? gs.resourcePacks.size() : 0,
					"resource_packs", packs.toString());

			logEvent("visual_settings",
					"performance_preset", PerformancePresets.getKey(gs.performancePreset),
					"render_distance", gs.renderDistanceChunks,
					"fancy_graphics", gs.fancyGraphics,
					"ambient_occlusion", gs.ambientOcclusion,
					"clouds", gs.clouds,
					"particles", gs.particleSetting,
					"max_fps", gs.limitFramerate,
					"vsync", gs.enableVsync,
					"mipmap_levels", gs.mipmapLevels,
					"anaglyph", gs.anaglyph,
					"fbo_enable", gs.fboEnable,
					"view_bobbing", gs.viewBobbing,
					"entity_shadows", gs.field_181151_V,
					"block_alternatives", gs.allowBlockAlternatives,
					"fog", gs.fog,
					"fxaa", gs.fxaa,
					"chunk_fix", gs.chunkFix,
					"disable_blur", gs.disableBlur,
					"dynamic_lights", gs.enableDynamicLights,
					"fnaw_skins", gs.enableFNAWSkins,
					"shaders", gs.shaders,
					"gamma", gs.gammaSetting,
					"saturation", gs.saturation,
					"hud_fps", gs.hudFps,
					"hud_coords", gs.hudCoords,
					"hud_player", gs.hudPlayer,
					"hud_world", gs.hudWorld,
					"hud_stats", gs.hudStats,
					"hud_24h", gs.hud24h);

			logEvent("mod_settings",
					"dh_enabled", gs.distantHorizonsConfig.enableRendering,
					"dh_lod_radius", gs.distantHorizonsConfig.lodChunkRenderDistanceRadius,
					"dh_quality_preset", gs.distantHorizonsConfig.qualityPreset,
					"dh_cpu_load", gs.distantHorizonsConfig.cpuLoad,
					"dh_fog", gs.distantHorizonsConfig.enableDhFog,
					"dh_shading", gs.distantHorizonsConfig.lodShading,
					"dh_distant_gen", gs.distantHorizonsConfig.enableDistantGeneration,
					"ec_enabled", gs.entityCullingConfig.enabled,
					"ec_tracing_distance", gs.entityCullingConfig.tracingDistance,
					"ec_cull_block_entities", gs.entityCullingConfig.cullBlockEntities,
					"ec_time_budget_ms", gs.entityCullingConfig.timeBudgetMs,
					"xm_enabled", gs.minimapConfig.getBool(MinimapConfig.OPT_MINIMAP_ENABLED),
					"xm_radar_enabled", gs.minimapConfig.getBool(MinimapConfig.OPT_RADAR_ENABLED),
					"xm_radar_preset", gs.minimapConfig.getRadarPreset(),
					"xm_cave_maps", gs.minimapConfig.getBool(MinimapConfig.OPT_CAVE_MAPS),
					"xm_waypoints", gs.minimapConfig.getBool(MinimapConfig.OPT_DISPLAY_WAYPOINTS),
					"xm_shape", (int) gs.minimapConfig.getNumeric(MinimapConfig.OPT_MINIMAP_SHAPE),
					"xm_size", (int) gs.minimapConfig.getNumeric(MinimapConfig.OPT_MINIMAP_SIZE),
					"xm_zoom", gs.minimapConfig.getNumeric(MinimapConfig.OPT_ZOOM),
					"deferred_waving_blocks", gs.deferredShaderConf.wavingBlocks,
					"deferred_dynamic_lights", gs.deferredShaderConf.dynamicLights,
					"deferred_ssao", gs.deferredShaderConf.ssao,
					"deferred_shadows_sun", gs.deferredShaderConf.shadowsSun,
					"deferred_realistic_water", gs.deferredShaderConf.realisticWater,
					"deferred_raytracing", gs.deferredShaderConf.raytracing,
					"deferred_bloom", gs.deferredShaderConf.bloom,
					"deferred_fxaa", gs.deferredShaderConf.fxaa);
		} catch (Throwable t) {
			logger.error("Failed to send GameAnalytics settings events");
		}
	}

	/**
	 * Logs the current server's player count, max players, and player list.
	 */
	public static void logServerPlayers(Minecraft mc) {
		if (!enabled || mc == null) {
			return;
		}
		try {
			NetHandlerPlayClient netHandler = mc.getNetHandler();
			if (netHandler == null) {
				return;
			}
			Collection<NetworkPlayerInfo> playerInfoMap = netHandler.getPlayerInfoMap();
			int playerCount = playerInfoMap != null ? playerInfoMap.size() : 0;
			StringBuilder players = new StringBuilder();
			if (playerInfoMap != null) {
				boolean first = true;
				for (NetworkPlayerInfo info : playerInfoMap) {
					if (info == null || info.getGameProfile() == null) {
						continue;
					}
					String name = info.getGameProfile().getName();
					if (name == null || name.length() == 0) {
						continue;
					}
					if (!first) {
						players.append(',');
					}
					first = false;
					players.append(name);
					if (players.length() >= MAX_PARAM_VALUE_LENGTH) {
						break;
					}
				}
			}

			ServerData serverData = mc.getCurrentServerData();
			String serverName = serverData != null ? serverData.serverName : "singleplayer";
			String serverIp = serverData != null ? serverData.serverIP : "local";
			String localPlayer = mc.getSession() != null ? mc.getSession().getProfile().getName() : "";

			logEvent("server_players",
					"server_name", serverName,
					"server_ip", serverIp,
					"player_count", playerCount,
					"max_players", netHandler.currentServerMaxPlayers,
					"local_player", localPlayer,
					"players", players.toString());
		} catch (Throwable t) {
			logger.error("Failed to send GameAnalytics server players event");
		}
	}

	/**
	 * Maps a severity name to the numeric value of the GameAnalytics
	 * {@code EGAErrorSeverity} enum.
	 */
	private static int severityValue(String severity) {
		if (severity != null) {
			if (severity.equalsIgnoreCase("debug")) {
				return 1;
			} else if (severity.equalsIgnoreCase("info")) {
				return 2;
			} else if (severity.equalsIgnoreCase("error")) {
				return 4;
			} else if (severity.equalsIgnoreCase("critical")) {
				return 5;
			}
		}
		return 3; // warning
	}

	private static String buildFieldsJson(Object[] keyValuePairs) {
		if (keyValuePairs == null || keyValuePairs.length < 2) {
			return "{}";
		}
		StringBuilder json = new StringBuilder(64);
		json.append('{');
		int written = 0;
		for (int i = 0; i + 1 < keyValuePairs.length && written < MAX_PARAMS; i += 2) {
			Object key = keyValuePairs[i];
			Object value = keyValuePairs[i + 1];
			if (key == null || value == null) {
				continue;
			}
			String paramName = normalizeParamName(String.valueOf(key));
			if (paramName.length() == 0) {
				continue;
			}
			if (written > 0) {
				json.append(',');
			}
			++written;
			json.append('"').append(escapeJson(paramName)).append("\":\"");
			json.append(escapeJson(truncate(String.valueOf(value), MAX_PARAM_VALUE_LENGTH))).append('"');
		}
		json.append('}');
		return json.toString();
	}

	private static String normalizeEventName(String name) {
		// Keep at most MAX_EVENT_NAME_PARTS ':' separated parts of at most
		// MAX_EVENT_NAME_LENGTH characters, and turn the first underscore of the
		// first part into the id separator so "open_options" becomes "open:options".
		String[] parts = new String[MAX_EVENT_NAME_PARTS];
		int partCount = 0;
		int start = 0;
		for (int i = 0; i <= name.length() && partCount < MAX_EVENT_NAME_PARTS; ++i) {
			if (i == name.length() || name.charAt(i) == ':') {
				String part = normalizeEventNamePart(name.substring(start, i));
				if (part.length() > 0) {
					parts[partCount++] = part;
				}
				start = i + 1;
			}
		}
		if (partCount == 0) {
			return "game:event";
		}
		StringBuilder ret = new StringBuilder();
		for (int i = 0; i < partCount; ++i) {
			if (i > 0) {
				ret.append(':');
			}
			ret.append(parts[i]);
		}
		return ret.toString();
	}

	private static String normalizeEventNamePart(String part) {
		String normalized = normalizeIdentifier(part, MAX_EVENT_NAME_LENGTH, true, true);
		if (normalized.length() == 0) {
			return "";
		}
		char first = normalized.charAt(0);
		if (!((first >= 'a' && first <= 'z') || (first >= 'A' && first <= 'Z'))) {
			normalized = "event_" + normalized;
		}
		return normalized;
	}

	private static String normalizeParamName(String name) {
		// Custom field keys are stricter than event ids: only A-z 0-9 _ are allowed.
		String normalized = normalizeIdentifier(name, MAX_PARAM_NAME_LENGTH, false, false);
		if (normalized.length() == 0) {
			return "";
		}
		char first = normalized.charAt(0);
		if (!((first >= 'a' && first <= 'z') || (first >= 'A' && first <= 'Z'))) {
			normalized = "field_" + normalized;
		}
		return normalized;
	}

	private static String normalizeIdentifier(String name, int maxLength, boolean allowSpace, boolean allowPunctuation) {
		int len = Math.min(name.length(), maxLength);
		StringBuilder ret = new StringBuilder(MAX_EVENT_NAME_LENGTH);
		for (int i = 0; i < len; ++i) {
			char c = name.charAt(i);
			if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_') {
				ret.append(c);
			} else if (allowSpace && c == ' ') {
				ret.append(c);
			} else if (allowPunctuation && (c == '-' || c == '.')) {
				ret.append(c);
			} else {
				ret.append('_');
			}
		}
		return ret.toString();
	}

	private static String truncate(String value, int maxLength) {
		return value.length() <= maxLength ? value : value.substring(0, maxLength);
	}

	private static String escapeJson(String value) {
		StringBuilder ret = new StringBuilder();
		for (int i = 0; i < value.length(); ++i) {
			char c = value.charAt(i);
			switch (c) {
			case '"':
				ret.append("\\\"");
				break;
			case '\\':
				ret.append("\\\\");
				break;
			case '\n':
				ret.append("\\n");
				break;
			case '\r':
				ret.append("\\r");
				break;
			case '\t':
				ret.append("\\t");
				break;
			case '\b':
				ret.append("\\b");
				break;
			case '\f':
				ret.append("\\f");
				break;
			default:
				if (c < 0x20) {
					ret.append("\\u00");
					ret.append(HEX_CHARS[(c >> 4) & 0xF]);
					ret.append(HEX_CHARS[c & 0xF]);
				} else {
					ret.append(c);
				}
			}
		}
		return ret.toString();
	}
}
