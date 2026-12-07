package com.swordcoach.integration;

import com.swordcoach.config.YaclScreenFactory;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Loaded ONLY by Mod Menu through the "modmenu" entrypoint in fabric.mod.json.
 * Nothing in the normal startup path references this class, so Mod Menu stays optional.
 */
public final class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> YaclScreenFactory.create(parent);
	}
}
