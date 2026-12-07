package com.swordcoach;

import com.swordcoach.combat.Observer;
import com.swordcoach.command.CommandManager;
import com.swordcoach.config.ConfigManager;
import com.swordcoach.hud.HudManager;
import com.swordcoach.input.KeyBinds;
import com.swordcoach.util.ScreenOpener;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client-only entrypoint. Phase 2: live observation of your own gameplay (read-only), modular animated HUD,
 * editor, commands. No mixins, no packets, nothing is ever sent to a server.
 */
public final class SwordCoachClient implements ClientModInitializer {
	public static final String MOD_ID = "swordcoach";
	public static final Logger LOGGER = LoggerFactory.getLogger("SwordCoach");

	@Override
	public void onInitializeClient() {
		ConfigManager.load();
		KeyBinds.register();
		HudManager.register();
		CommandManager.register();

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			ScreenOpener.tick(client); // screens requested by commands (chat must close first)
			KeyBinds.tick(client);
			Observer.tick(client);     // once per client tick, read-only
		});

		// Fresh state for every world / server and after any disconnect.
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> Observer.reset());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Observer.reset());

		LOGGER.info("Sword Coach initialised (client-only, Phase 2: read-only live observation)");
	}
}
