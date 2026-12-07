package com.swordcoach.hud.modules;

import com.swordcoach.config.ModuleIds;
import com.swordcoach.hud.Gfx;
import com.swordcoach.hud.HudData;
import com.swordcoach.hud.HudModule;
import com.swordcoach.hud.Style;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Slim attack-cooldown bar: red -> yellow -> green, and a bright edge once fully ready. */
public final class CooldownBarModule extends HudModule {
	private static final int W = 72, H = 8;

	public CooldownBarModule() {
		super(ModuleIds.COOLDOWN_BAR, "Cooldown", "Attack cooldown bar");
	}

	@Override public int width() { return W; }

	@Override public int height() { return H; }

	@Override
	public void render(GuiGraphics g, Font font, HudData d, Style s) {
		float c = d.cooldown;
		int base = c < 0.5f
				? Gfx.lerpColor(0xFFE5484D, 0xFFF5C542, c * 2f)
				: Gfx.lerpColor(0xFFF5C542, 0xFF3DD68C, (c - 0.5f) * 2f);
		Gfx.rounded(g, 0, 0, W, H, Math.min(s.radius(), 3), s.bg());
		int top = Gfx.lerpColor(base, 0xFFFFFFFF, 0.25f);
		int fw = Math.round((W - 2) * c);
		if (fw > 0) g.fillGradient(1, 1, 1 + fw, H - 1, top, base);
		if (c >= 1f) Gfx.outline(g, 0, 0, W, H, Gfx.withAlpha(s.accent(), 0xFF));
	}

	@Override
	public void drawIcon(GuiGraphics g, int x, int y, int argb) {
		Gfx.rounded(g, x, y + 5, 16, 6, 2, Gfx.withAlpha(argb, 0x66));
		Gfx.rounded(g, x, y + 5, 10, 6, 2, argb);
	}
}
