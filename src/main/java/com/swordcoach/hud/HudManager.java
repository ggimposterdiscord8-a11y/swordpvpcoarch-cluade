package com.swordcoach.hud;

import com.swordcoach.SwordCoachClient;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

/** Registers the HUD through Fabric's HudElementRegistry (HudRenderCallback is deprecated and not used). */
public final class HudManager {
	private static final Identifier HUD_ID = Identifier.fromNamespaceAndPath(SwordCoachClient.MOD_ID, "modules");

	private HudManager() {}

	public static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, HUD_ID, HudRenderer::render);
	}
}
