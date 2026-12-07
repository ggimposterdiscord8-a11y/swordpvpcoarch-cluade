package com.swordcoach.hud.modules;

import com.swordcoach.combat.Observer;
import com.swordcoach.combat.core.AttackTracker;
import com.swordcoach.combat.core.CombatState;
import com.swordcoach.config.ConfigManager;
import com.swordcoach.config.ModuleIds;
import com.swordcoach.config.SwordCoachConfig;
import com.swordcoach.hud.Anim;
import com.swordcoach.hud.Gfx;
import com.swordcoach.hud.HudData;
import com.swordcoach.hud.HudModule;
import com.swordcoach.hud.Style;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Locale;

/**
 * Visible target, an animated distance gauge with your configured engagement band, and your swing record.
 * "Hit feedback" means the target's hurt animation appeared after your swing: it is client-side evidence,
 * not server confirmation, and the labels say so.
 */
public final class CombatModule extends HudModule {
	private static final int W = 136, H = 90, PAD = 6;
	private static final float GAUGE_MAX = 6f; // blocks shown on the gauge

	private float shownDist = Float.NaN;
	private int seenSeq;
	private float flash;
	private int flashColor;

	public CombatModule() {
		super(ModuleIds.COMBAT, "Combat", "Visible target, distance gauge and your swing record (client-side evidence only)");
	}

	@Override public int width() { return W; }

	@Override public int height() { return H; }

	@Override
	public void render(GuiGraphics g, Font font, HudData d, Style s) {
		Gfx.rounded(g, 0, 0, W, H, s.radius(), s.bg());
		g.fill(s.radius(), 0, W - s.radius(), 1, s.accent());
		g.drawString(font, "COMBAT", PAD + 2, PAD, s.accent(), true);

		String paused = Observer.pausedReason();
		if (paused != null) {
			g.drawString(font, "Paused:", PAD + 2, PAD + 14, Style.GREY, true);
			g.drawString(font, font.plainSubstrByWidth(paused, W - PAD * 2 - 4), PAD + 2, PAD + 25, Style.WHITE, true);
			if (paused.startsWith("server")) g.drawString(font, "/sc server allow", PAD + 2, PAD + 36, Style.GREY, true);
			return;
		}

		CombatState st = Observer.state();
		SwordCoachConfig cfg = ConfigManager.get();

		// pulsing status dot: green + pulsing in combat, grey when idle
		boolean combat = st.inCombat();
		int dot = combat ? 0x3DD68C : 0x6B7380;
		int alpha = combat ? Math.round(110 + 145 * Anim.pulse(1.6f)) : 150;
		Gfx.rounded(g, W - PAD - 6, PAD + 1, 6, 6, 3, Gfx.withAlpha(dot, alpha));

		int bw = W - PAD * 2;
		int y = PAD + 12;

		// ---- target line
		String tgt = st.target.isVisible() ? st.target.name() : (st.target.hasTarget() ? "(out of view)" : "none");
		g.drawString(font, font.plainSubstrByWidth("Target: " + (tgt == null ? "?" : tgt), bw), PAD, y, Style.WHITE, true);
		y += 12;

		// ---- distance gauge with the configured engagement band
		Gfx.rounded(g, PAD, y, bw, 8, 2, Style.TRACK);
		int bx1 = PAD + Math.round(bw * Math.min(cfg.engageMin, GAUGE_MAX) / GAUGE_MAX);
		int bx2 = PAD + Math.round(bw * Math.min(cfg.engageMax, GAUGE_MAX) / GAUGE_MAX);
		g.fillGradient(bx1, y + 1, Math.max(bx1 + 1, bx2), y + 7, Gfx.withAlpha(s.accent(), 0x99), Gfx.withAlpha(s.accent(), 0x44));
		boolean live = st.target.isVisible() && !Float.isNaN(st.target.distance());
		if (live) {
			float dist = st.target.distance();
			shownDist = Float.isNaN(shownDist) ? dist : HudData.approach(shownDist, dist, d.dt, 14f);
			int mx = PAD + Math.round((bw - 2) * Math.min(1f, shownDist / GAUGE_MAX));
			g.fill(mx, y - 1, mx + 2, y + 9, Style.WHITE);
		} else {
			shownDist = Float.NaN;
		}
		y += 11;
		String dtxt = live
				? String.format(Locale.ROOT, "~%.1f blocks%s", st.target.distance(), st.target.inCrosshair() ? "  (crosshair)" : "  (in view)")
				: "no visible target";
		g.drawString(font, font.plainSubstrByWidth(dtxt, bw), PAD, y, live ? Style.WHITE : Style.GREY, true);
		y += 12;

		// ---- swing record
		AttackTracker a = st.attack;
		g.drawString(font, font.plainSubstrByWidth("Swings " + a.swings() + "  (early " + a.earlySwings() + ")", bw), PAD, y, Style.WHITE, true);
		y += 11;
		g.drawString(font, font.plainSubstrByWidth("Hit feedback seen: " + a.hitFeedback(), bw), PAD, y, 0xFF6FE07A, true);
		y += 11;
		g.drawString(font, font.plainSubstrByWidth("Unconfirmed " + a.unconfirmed() + "  No target " + a.noTargetSwings(), bw), PAD, y, Style.GREY, true);

		// ---- flash the border when a swing resolves
		if (a.resultSeq() != seenSeq) {
			seenSeq = a.resultSeq();
			switch (a.lastResult()) {
				case HIT_FEEDBACK -> { flash = 1f; flashColor = 0x3DD68C; }
				case UNCONFIRMED -> { flash = 1f; flashColor = 0xF5C542; }
				case NO_TARGET -> { flash = 0.7f; flashColor = 0x9AA0A6; }
				default -> { }
			}
		}
		if (flash > 0.02f) {
			Gfx.outline(g, 0, 0, W, H, Gfx.withAlpha(flashColor, Math.round(255 * flash)));
			Gfx.outline(g, 1, 1, W - 2, H - 2, Gfx.withAlpha(flashColor, Math.round(120 * flash)));
			flash = Math.max(0f, flash - d.dt * 2.2f);
		}
	}

	@Override
	public void drawIcon(GuiGraphics g, int x, int y, int argb) {
		// crosshair-style target: ring + ticks
		Gfx.rounded(g, x + 3, y + 3, 10, 10, 5, argb);
		Gfx.rounded(g, x + 5, y + 5, 6, 6, 3, 0xFF2B3039);
		g.fill(x + 7, y, x + 9, y + 4, argb);
		g.fill(x + 7, y + 12, x + 9, y + 16, argb);
		g.fill(x, y + 7, x + 4, y + 9, argb);
		g.fill(x + 12, y + 7, x + 16, y + 9, argb);
	}
}
