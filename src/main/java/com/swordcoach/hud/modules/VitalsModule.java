package com.swordcoach.hud.modules;

import com.swordcoach.config.ModuleIds;
import com.swordcoach.hud.Gfx;
import com.swordcoach.hud.HudData;
import com.swordcoach.hud.HudModule;
import com.swordcoach.hud.Style;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Health / hunger / armor bars (the "RPG HUD" look). Smoothly animated. */
public final class VitalsModule extends HudModule {
	private static final int W = 124, PAD = 5, ROW = 10, GAP = 3;
	private float hp = -1, food = -1, armor = -1;

	public VitalsModule() {
		super(ModuleIds.VITALS, "Vitals", "Health, hunger and armor bars");
	}

	@Override public int width() { return W; }

	@Override public int height() { return PAD * 2 + ROW * 3 + GAP * 2; }

	@Override
	public void render(GuiGraphics g, Font font, HudData d, Style s) {
		if (hp < 0) { hp = d.health / d.maxHealth; food = d.food / 20f; armor = d.armor / 20f; }
		hp = HudData.approach(hp, d.health / d.maxHealth, d.dt, 10f);
		food = HudData.approach(food, d.food / 20f, d.dt, 10f);
		armor = HudData.approach(armor, d.armor / 20f, d.dt, 10f);

		Gfx.rounded(g, 0, 0, W, height(), s.radius(), s.bg());
		int x = PAD, w = W - PAD * 2, y = PAD;
		row(g, font, x, y, w, hp, 0xFFFF5A5F, 0xFFB3262B, fmt(d.health) + "/" + fmt(d.maxHealth));
		y += ROW + GAP;
		row(g, font, x, y, w, food, 0xFF6FE07A, 0xFF2E9E3F, d.food + "/20");
		y += ROW + GAP;
		row(g, font, x, y, w, armor, 0xFF7FB8FF, 0xFF3A6FB5, String.valueOf(d.armor));
	}

	private static void row(GuiGraphics g, Font font, int x, int y, int w, float frac, int top, int bottom, String text) {
		Gfx.bar(g, x, y, w, ROW, frac, top, bottom);
		g.drawString(font, text, x + (w - font.width(text)) / 2, y + 1, Style.WHITE, true);
	}

	private static String fmt(float v) {
		return String.valueOf(Math.round(v));
	}

	@Override
	public void drawIcon(GuiGraphics g, int x, int y, int argb) {
		Gfx.bitmap(g, x + 1, y + 2, 2, new String[] {
				".XX.XX.",
				"XXXXXXX",
				"XXXXXXX",
				".XXXXX.",
				"..XXX..",
				"...X..." }, argb);
	}
}
