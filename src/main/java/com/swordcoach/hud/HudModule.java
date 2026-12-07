package com.swordcoach.hud;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** One draggable HUD element. render() draws at the local origin (0,0) at its natural size. */
public abstract class HudModule {
	public final String id;
	public final String title;
	public final String description;

	protected HudModule(String id, String title, String description) {
		this.id = id;
		this.title = title;
		this.description = description;
	}

	public abstract int width();

	public abstract int height();

	public abstract void render(GuiGraphics g, Font font, HudData data, Style style);

	/** 16x16 icon used by the editor's module tiles. */
	public abstract void drawIcon(GuiGraphics g, int x, int y, int argb);
}
