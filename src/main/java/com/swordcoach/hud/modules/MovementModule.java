package com.swordcoach.hud.modules;

import com.swordcoach.combat.Observer;
import com.swordcoach.combat.core.MovementTracker;
import com.swordcoach.config.ModuleIds;
import com.swordcoach.hud.Anim;
import com.swordcoach.hud.Arrows;
import com.swordcoach.hud.Gfx;
import com.swordcoach.hud.HudData;
import com.swordcoach.hud.HudModule;
import com.swordcoach.hud.Style;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Locale;

/**
 * What your movement actually looked like over the last 5 seconds: live direction arrow (animated),
 * left/right strafe balance, jumps, stillness and W/S-tap patterns. Observed facts only, no advice yet.
 */
public final class MovementModule extends HudModule {
	private static final int W = 128, H = 84, PAD = 6;
	private float marker;   // eased -1..1

	public MovementModule() {
		super(ModuleIds.MOVEMENT, "Movement", "Live direction, strafe balance, jumps, stillness and tap patterns");
	}

	@Override public int width() { return W; }

	@Override public int height() { return H; }

	@Override
	public void render(GuiGraphics g, Font font, HudData d, Style s) {
		Gfx.rounded(g, 0, 0, W, H, s.radius(), s.bg());
		g.fill(s.radius(), 0, W - s.radius(), 1, s.accent());
		g.drawString(font, "MOVEMENT", PAD + 2, PAD, s.accent(), true);

		String paused = Observer.pausedReason();
		if (paused != null) {
			g.drawString(font, "Paused:", PAD + 2, PAD + 14, Style.GREY, true);
			g.drawString(font, font.plainSubstrByWidth(paused, W - PAD * 2 - 4), PAD + 2, PAD + 25, Style.WHITE, true);
			return;
		}

		MovementTracker m = Observer.state().movement;
		int y = PAD + 13;

		// ---- animated live direction arrow + label
		float dx = (m.moveRight ? 1f : 0f) - (m.moveLeft ? 1f : 0f);
		float dz = (m.moveBack ? 1f : 0f) - (m.moveForward ? 1f : 0f); // up = forward
		float bob = (float) Math.sin(Anim.now() * 9.0) * 1.5f;
		String[] arrow = null;
		String label;
		if (dx != 0f) { arrow = dx < 0 ? Arrows.LEFT : Arrows.RIGHT; label = dx < 0 ? "Strafing left" : "Strafing right"; }
		else if (dz != 0f) { arrow = dz < 0 ? Arrows.UP : Arrows.DOWN; label = dz < 0 ? "Moving forward" : "Moving back"; }
		else label = "Standing still";
		if (dx != 0f && dz != 0f) label = (dz < 0 ? "Forward + " : "Back + ") + (dx < 0 ? "left" : "right");

		int ax = PAD + 2, ay = y;
		if (arrow != null) {
			int offX = Math.round(arrow == Arrows.LEFT || arrow == Arrows.RIGHT ? bob * Math.signum(dx) : 0f);
			int offY = Math.round(arrow == Arrows.UP || arrow == Arrows.DOWN ? bob * Math.signum(dz) : 0f);
			Arrows.draw(g, arrow, ax + offX, ay + offY + (12 - Arrows.height(arrow)) / 2, s.accent());
		} else {
			float breathe = 0.5f + 0.5f * Anim.pulse(0.8f);
			g.fill(ax + 4, ay + 4, ax + 8, ay + 8, Gfx.withAlpha(0xFFFFFF, Math.round(90 + 120 * breathe)));
		}
		g.drawString(font, font.plainSubstrByWidth(label, W - PAD * 2 - 24), PAD + 26, y + 2, Style.WHITE, true);
		y += 17;

		// ---- strafe balance bar with an eased marker
		int bw = W - PAD * 2;
		float target = m.hasStrafeData() ? m.balance() : 0f;
		marker = HudData.approach(marker, target, d.dt, 9f);
		Gfx.rounded(g, PAD, y, bw, 7, 2, Style.TRACK);
		g.fill(PAD + bw / 2, y + 1, PAD + bw / 2 + 1, y + 6, 0x66FFFFFF);
		int mx = PAD + Math.round((bw - 4) * (0.5f + 0.5f * marker));
		int mc = m.hasStrafeData() ? s.accent() : 0xFF6B7380;
		g.fill(mx, y, mx + 4, y + 7, mc);
		y += 10;

		String strafe;
		if (m.hasStrafeData()) {
			int total = m.leftTicks() + m.rightTicks();
			strafe = String.format(Locale.ROOT, "Strafe L %d%% / R %d%%", Math.round(100f * m.leftTicks() / total), Math.round(100f * m.rightTicks() / total));
		} else {
			strafe = "Strafe: not enough data";
		}
		g.drawString(font, font.plainSubstrByWidth(strafe, bw), PAD, y, Style.GREY, true);
		y += 11;
		g.drawString(font, font.plainSubstrByWidth("Jumps " + m.jumpsInWindow() + " (5s)   Flips " + m.flipsInWindow(), bw), PAD, y, Style.WHITE, true);
		y += 11;
		g.drawString(font, font.plainSubstrByWidth(String.format(Locale.ROOT, "Still %.1fs  W-taps %d  S-taps %d", m.stillSeconds(), m.wTaps(), m.sTaps()), bw), PAD, y, Style.WHITE, true);
	}

	@Override
	public void drawIcon(GuiGraphics g, int x, int y, int argb) {
		Gfx.bitmap(g, x, y + 1, 1, new String[] {
				"......X.........",
				".....XX.........",
				"....XXXXXXXXXXX.",
				".....XX.........",
				"......X........." }, argb);
		Gfx.bitmap(g, x + 1, y + 8, 1, new String[] {
				".........X......",
				".........XX.....",
				".XXXXXXXXXXX....",
				".........XX.....",
				".........X......" }, argb);
	}
}
