package com.swordcoach.hud;

import net.minecraft.client.gui.GuiGraphics;

/** Tiny 2D drawing helpers on top of GuiGraphics.fill / fillGradient (no textures, no external assets). */
public final class Gfx {
	private Gfx() {}

	public static int withAlpha(int rgb, int alpha) {
		return (alpha << 24) | (rgb & 0xFFFFFF);
	}

	public static int lerpColor(int a, int b, float t) {
		t = Math.max(0f, Math.min(1f, t));
		int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
		int br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
		return 0xFF000000 | (Math.round(ar + (br - ar) * t) << 16) | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
	}

	/** Filled rounded rectangle built from disjoint row fills (safe with translucent colours). */
	public static void rounded(GuiGraphics g, int x, int y, int w, int h, int r, int argb) {
		r = Math.min(r, Math.min(w, h) / 2);
		if (r <= 0) {
			g.fill(x, y, x + w, y + h, argb);
			return;
		}
		g.fill(x, y + r, x + w, y + h - r, argb);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
			g.fill(x + inset, y + i, x + w - inset, y + i + 1, argb);
			g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, argb);
		}
	}

	public static void outline(GuiGraphics g, int x, int y, int w, int h, int argb) {
		g.fill(x, y, x + w, y + 1, argb);
		g.fill(x, y + h - 1, x + w, y + h, argb);
		g.fill(x, y + 1, x + 1, y + h - 1, argb);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
	}

	/** Horizontal bar: dark track + vertical-gradient fill. frac is clamped to 0..1. */
	public static void bar(GuiGraphics g, int x, int y, int w, int h, float frac, int top, int bottom) {
		rounded(g, x, y, w, h, 2, Style.TRACK);
		frac = Math.max(0f, Math.min(1f, frac));
		int fw = Math.round((w - 2) * frac);
		if (fw > 0) g.fillGradient(x + 1, y + 1, x + 1 + fw, y + h - 1, top, bottom);
	}

	/** Draws a tiny bitmap: every non-'.' character becomes a scale x scale pixel block. */
	public static void bitmap(GuiGraphics g, int x, int y, int scale, String[] rows, int argb) {
		for (int ry = 0; ry < rows.length; ry++) {
			String row = rows[ry];
			for (int rx = 0; rx < row.length(); rx++) {
				if (row.charAt(rx) != '.') g.fill(x + rx * scale, y + ry * scale, x + (rx + 1) * scale, y + (ry + 1) * scale, argb);
			}
		}
	}
}
