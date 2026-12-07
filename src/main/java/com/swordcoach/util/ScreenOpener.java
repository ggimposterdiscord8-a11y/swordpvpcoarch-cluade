package com.swordcoach.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.Function;

/** Defers opening a screen to the next client tick (commands run while the chat screen is still open). */
public final class ScreenOpener {
	private static Function<Screen, Screen> pending;

	private ScreenOpener() {}

	public static void request(Function<Screen, Screen> factory) {
		pending = factory;
	}

	public static void tick(Minecraft client) {
		if (pending == null) return;
		Function<Screen, Screen> factory = pending;
		pending = null;
		client.setScreen(factory.apply(client.screen));
	}
}
