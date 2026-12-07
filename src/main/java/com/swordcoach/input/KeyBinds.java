package com.swordcoach.input;

import com.mojang.blaze3d.platform.InputConstants;
import com.swordcoach.SwordCoachClient;
import com.swordcoach.hud.HudEditorScreen;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/** Key bindings. N opens the HUD editor (rebindable in Options > Controls > Sword Coach). */
public final class KeyBinds {
	public static KeyMapping OPEN_EDITOR;

	private KeyBinds() {}

	public static void register() {
		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath(SwordCoachClient.MOD_ID, "main"));
		OPEN_EDITOR = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.swordcoach.open_editor", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, category));
	}

	public static void tick(Minecraft client) {
		while (OPEN_EDITOR.consumeClick()) {
			// Only from gameplay: mappings don't fire while another screen (e.g. chat) is open.
			if (client.player != null && client.screen == null) {
				client.setScreen(new HudEditorScreen(null));
			}
		}
	}
}
