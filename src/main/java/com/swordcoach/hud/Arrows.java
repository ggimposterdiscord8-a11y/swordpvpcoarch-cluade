package com.swordcoach.hud;

import net.minecraft.client.gui.GuiGraphics;

/** Pixel-art arrows drawn with plain fills (no textures). Used by the Movement module; Phase 4 builds on them. */
public final class Arrows {
	public static final String[] LEFT = {
			"...X.....",
			"..XX.....",
			".XXXXXXXX",
			"..XX.....",
			"...X....." };
	public static final String[] RIGHT = {
			".....X...",
			".....XX..",
			"XXXXXXXX.",
			".....XX..",
			".....X..." };
	public static final String[] UP = {
			"...X...",
			"..XXX..",
			".XXXXX.",
			"...X...",
			"...X...",
			"...X..." };
	public static final String[] DOWN = {
			"...X...",
			"...X...",
			"...X...",
			".XXXXX.",
			"..XXX..",
			"...X..." };

	private Arrows() {}

	public static int width(String[] a) { return a[0].length() * 2; }
	public static int height(String[] a) { return a.length * 2; }

	public static void draw(GuiGraphics g, String[] arrow, int x, int y, int argb) {
		Gfx.bitmap(g, x, y, 2, arrow, argb);
	}
}
