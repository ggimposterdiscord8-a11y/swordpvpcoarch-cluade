package com.swordcoach.hud.modules;

import com.swordcoach.config.ModuleIds;
import com.swordcoach.hud.Gfx;
import com.swordcoach.hud.HudData;
import com.swordcoach.hud.HudModule;
import com.swordcoach.hud.Style;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Locale;

/** Stat list: label on the left, value on the right. Only locally observable values. */
public final class StatsModule extends HudModule {
	private static final int W = 116, PAD = 6, LINE = 11, ROWS = 4;

	public StatsModule() {
		super(ModuleIds.STATS, "Stats", "Cooldown, speed, sprint and ground state");
	}

	@Override public int width() { return W; }

	@Override public int height() { return PAD * 2 + LINE * ROWS - 2; }

	@Override
	public void render(GuiGraphics g, Font font, HudData d, Style s) {
		Gfx.rounded(g, 0, 0, W, height(), s.radius(), s.bg());
		int y = PAD;
		row(g, font, y, 0xFFF5C542, "Cooldown", Math.round(d.cooldown * 100f) + "%");
		y += LINE;
		row(g, font, y, 0xFF4FC3F7, "Speed", String.format(Locale.ROOT, "%.1f b/s", d.speedBps));
		y += LINE;
		row(g, font, y, 0xFF6FE07A, "Sprint", d.sprinting ? "ON" : "OFF");
		y += LINE;
		row(g, font, y, 0xFFB388FF, "State", d.onGround ? "Ground" : "Air");
	}

	private static void row(GuiGraphics g, Font font, int y, int chip, String label, String value) {
		g.fill(PAD, y + 1, PAD + 3, y + 8, chip);
		g.drawString(font, label, PAD + 7, y, Style.GREY, true);
		g.drawString(font, value, W - PAD - font.width(value), y, Style.WHITE, true);
	}

	@Override
	public void drawIcon(GuiGraphics g, int x, int y, int argb) {
		for (int i = 0; i < 4; i++) {
			g.fill(x + 1, y + 2 + i * 3, x + 3, y + 4 + i * 3, argb);
			g.fill(x + 5, y + 2 + i * 3, x + 15 - (i % 2) * 4, y + 4 + i * 3, argb);
		}
	}
}
