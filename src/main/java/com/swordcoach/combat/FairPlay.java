package com.swordcoach.combat;

import com.swordcoach.config.ConfigManager;
import com.swordcoach.config.SwordCoachConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

import java.util.Locale;

/**
 * The server-rules gate. Live observation is ON in singleplayer and OFF on every multiplayer server until the
 * player explicitly allows that server (/swordcoach server allow). Many servers forbid combat-assist mods and this
 * mod cannot know a server's rules, so it never decides for you.
 */
public final class FairPlay {
	private FairPlay() {}

	/** Lower-cased host (port stripped) of the current multiplayer server, or null in singleplayer. */
	public static String serverKey(Minecraft mc) {
		ServerData sd = mc.getCurrentServer();
		if (sd == null || sd.ip == null) return null;
		String ip = sd.ip.trim().toLowerCase(Locale.ROOT);
		if (ip.startsWith("[")) { // [ipv6]:port
			int end = ip.indexOf(']');
			return end > 0 ? ip.substring(0, end + 1) : ip;
		}
		int colon = ip.indexOf(':');
		if (colon > 0 && ip.indexOf(':', colon + 1) < 0) ip = ip.substring(0, colon);
		return ip;
	}

	public static boolean coachingAllowed(Minecraft mc) {
		SwordCoachConfig cfg = ConfigManager.get();
		String key = serverKey(mc);
		if (key == null) return cfg.allowSingleplayer;
		return cfg.allowedServers.contains(key);
	}

	public static String describe(Minecraft mc) {
		String key = serverKey(mc);
		if (key == null) return "singleplayer (" + (ConfigManager.get().allowSingleplayer ? "coaching allowed" : "coaching disabled in settings") + ")";
		return key + " (" + (coachingAllowed(mc) ? "coaching ALLOWED by you" : "coaching OFF - not allowed by you") + ")";
	}
}
