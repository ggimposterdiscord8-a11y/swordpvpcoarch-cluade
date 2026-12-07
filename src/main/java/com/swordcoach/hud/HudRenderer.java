package com.swordcoach.hud;

import com.swordcoach.SwordCoachClient;
import com.swordcoach.config.ConfigManager;
import com.swordcoach.config.ModuleLayout;
import com.swordcoach.config.SwordCoachConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** In-game HUD pass + the shared module drawing used by the editor screen. */
public final class HudRenderer {
	private static boolean failedOnce = false;
	/** 0..1 per module: animates in (slide + scale) when enabled, out when disabled. */
	private static final float[] APPEAR = new float[HudModules.ALL.size()];
	private static boolean appearInit;

	private HudRenderer() {}

	public static void resetFailure() {
		failedOnce = false;
	}

	public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
		if (failedOnce) return;
		try {
			draw(g);
		} catch (Throwable t) { // a HUD bug must never crash the game: log once, stop drawing
			failedOnce = true;
			SwordCoachClient.LOGGER.error("HUD rendering failed; HUD disabled until /swordcoach reload or restart", t);
		}
	}

	private static void draw(GuiGraphics g) {
		SwordCoachConfig cfg = ConfigManager.get();
		if (!cfg.modEnabled) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.options.hideGui) return;
		if (mc.screen instanceof HudEditorScreen) return; // the editor draws the modules itself

		HudData data = HudData.capture(mc);
		Style style = style(cfg);
		int sw = g.guiWidth(), sh = g.guiHeight();
		for (int i = 0; i < HudModules.ALL.size(); i++) {
			HudModule m = HudModules.ALL.get(i);
			ModuleLayout l = cfg.layout(m.id);
			float target = l.enabled ? 1f : 0f;
			if (!appearInit) APPEAR[i] = target;                       // first frame: no pop-in
			else APPEAR[i] = HudData.approach(APPEAR[i], target, data.dt, 14f);
			if (APPEAR[i] < 0.02f) continue;
			drawModule(g, mc.font, m, l, sw, sh, data, style, APPEAR[i]);
		}
		appearInit = true;
	}

	public static Style style(SwordCoachConfig cfg) {
		int alpha = Math.round(255 * cfg.backgroundOpacityPercent / 100f);
		return new Style(0xFF000000 | cfg.accentRgb, Gfx.withAlpha(0x0E1116, alpha), cfg.cornerRadius);
	}

	/** Screen-space bounds of a module after scale, clamped fully on screen. */
	public static Rect bounds(HudModule m, ModuleLayout l, int sw, int sh) {
		float s = l.scalePercent / 100f;
		int w = Math.max(1, Math.round(m.width() * s));
		int h = Math.max(1, Math.round(m.height() * s));
		int x = Math.round(l.cx * sw - w / 2f);
		int y = Math.round(l.cy * sh - h / 2f);
		x = Math.max(0, Math.min(Math.max(0, sw - w), x));
		y = Math.max(0, Math.min(Math.max(0, sh - h), y));
		return new Rect(x, y, w, h);
	}

	public static void drawModule(GuiGraphics g, Font font, HudModule m, ModuleLayout l, int sw, int sh, HudData data, Style style) {
		drawModule(g, font, m, l, sw, sh, data, style, 1f);
	}

	/** appear: 1 = fully shown. Below 1 the module slides in from the nearest side edge while scaling up. */
	public static void drawModule(GuiGraphics g, Font font, HudModule m, ModuleLayout l, int sw, int sh, HudData data, Style style, float appear) {
		Rect r = bounds(m, l, sw, sh);
		float s = l.scalePercent / 100f;
		float e = Anim.easeOutCubic(appear);
		float slide = (1f - e) * 18f * (l.cx < 0.5f ? -1f : 1f);
		float k = s * (0.9f + 0.1f * e);
		g.pose().pushMatrix();
		g.pose().translate(r.x() + r.w() / 2f + slide, r.y() + r.h() / 2f);
		g.pose().scale(k, k);
		g.pose().translate(-m.width() / 2f, -m.height() / 2f);
		m.render(g, font, data, style);
		g.pose().popMatrix();
	}
}
