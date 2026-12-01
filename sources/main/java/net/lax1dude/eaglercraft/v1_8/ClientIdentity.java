package net.lax1dude.eaglercraft.v1_8;

/**
 * Selects the self-reported brand strings. These strings do not authenticate
 * a Minecraft account or conceal the Eaglercraft protocol from a server.
 */
public class ClientIdentity {

	/**
	 * Minecraft brand reported by default.
	 */
	public static final String MINECRAFT_BRAND_EAGLER = "eagler";

	/**
	 * Minecraft brand reported when spoofing an official (vanilla) client.
	 * This is the exact string a vanilla Minecraft 1.8 client sends.
	 */
	public static final String MINECRAFT_BRAND_VANILLA = "vanilla";

	/**
	 * Returns the {@code MC|Brand} string to report to the server.
	 *
	 * @param reportCrackedClient whether to report the original client identity
	 * @return {@value #MINECRAFT_BRAND_EAGLER} when reporting honestly,
	 *         {@value #MINECRAFT_BRAND_VANILLA} when spoofing an official
	 *         client
	 */
	public static String getMinecraftBrand(boolean reportCrackedClient) {
		return reportCrackedClient ? MINECRAFT_BRAND_EAGLER : MINECRAFT_BRAND_VANILLA;
	}

	/**
	 * Returns the client brand string sent in the Eagler handshake.
	 *
	 * @param reportCrackedClient whether to report the original client identity
	 * @return this fork's name when reporting honestly, the official
	 *         EaglercraftX name when spoofing an official client
	 */
	public static String getEaglerHandshakeBrand(boolean reportCrackedClient) {
		return reportCrackedClient ? EaglercraftVersion.projectForkName : EaglercraftVersion.projectOriginName;
	}
}
