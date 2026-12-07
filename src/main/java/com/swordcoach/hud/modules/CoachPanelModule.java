package com.swordcoach.hud.modules;

import com.swordcoach.combat.Observer;
import com.swordcoach.combat.core.CombatState;
import com.swordcoach.config.ConfigManager;
import com.swordcoach.config.ModuleIds;
import com.swordcoach.hud.Anim;
import com.swordcoach.hud.Gfx;
import com.swordcoach.hud.HudData;
import com.swordcoach.hud.HudModule;
import com.swordcoach.hud.Style;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The coach panel. Phase 2 shows the observer state (true facts). Recommendations arrive with the Phase 3
 * engine; none are invented here.
 */
public final class CoachPanelModule extends HudModule {
	private static final int W = 150, PAD = 6, LINE = 12;

	public CoachPanelModule() {
		super(ModuleIds.COACH_PANEL, "Coach", "The Sword Coach side panel");
	}

	@Override public int width() { return W; }

	@Override public int height() { return PAD * 2 + LINE * 4 - 3; }

	@Override
	public void render(GuiGraphics g, Font font, HudData d, Style s) {
		int h = height();
		int inner = W - PAD * 2 - 4;
		Gfx.rounded(g, 0, 0, W, h, s.radius(), s.bg());
		g.fill(s.radius(), 0, W - s.radius(), 1, s.accent());

		int x = PAD + 2, y = PAD;
		g.drawString(font, "SWORD COACH", x, y, s.accent(), true);

		String paused = Observer.pausedReason();
		boolean live = paused == null;
		boolean combat = live && Observer.state().inCombat();
		int dotColor = !live ? 0xE5484D : (combat ? 0x3DD68C : 0xF5C542);
		int a = Math.round((live ? 110 : 160) + (live ? 145 : 0) * Anim.pulse(combat ? 1.8f : 0.7f));
		Gfx.rounded(g, W - PAD - 6, y + 1, 6, 6, 3, Gfx.withAlpha(dotColor, Math.min(255, a)));
		y += LINE;

		String status = !live ? "Paused: " + paused : (combat ? "Observing: in combat" : "Observing: idle");
		g.drawString(font, font.plainSubstrByWidth(status, inner), x, y, Style.WHITE, true);
		y += LINE;

		CombatState st = Observer.state();
		String line3 = live && st.session.combatSeconds() > 0f
				? String.format(java.util.Locale.ROOT, "Combat time: %.0fs", st.session.combatSeconds())
				: "Attack cooldown: " + Math.round(d.cooldown * 100f) + "%";
		g.drawString(font, font.plainSubstrByWidth(line3, inner), x, y, Style.WHITE, true);
		y += LINE;

		String last = !ConfigManager.get().liveCoachEnabled ? "Live coach is off" : "Recommendations: coming in Phase 3";
		g.drawString(font, font.plainSubstrByWidth(last, inner), x, y, Style.GREY, true);
	}

	@Override
	public void drawIcon(GuiGraphics g, int x, int y, int argb) {
		Gfx.rounded(g, x, y + 1, 16, 11, 3, argb);
		g.fill(x + 3, y + 12, x + 6, y + 15, argb);
		g.fill(x + 3, y + 4, x + 13, y + 5, 0xFF11151B);
		g.fill(x + 3, y + 7, x + 10, y + 8, 0xFF11151B);
	}
}
