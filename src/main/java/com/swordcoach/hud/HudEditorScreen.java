package com.swordcoach.hud;

import com.swordcoach.SwordCoachClient;
import com.swordcoach.config.ConfigManager;
import com.swordcoach.config.ModuleLayout;
import com.swordcoach.config.Preset;
import com.swordcoach.config.Presets;
import com.swordcoach.config.SwordCoachConfig;
import com.swordcoach.config.YaclScreenFactory;
import com.swordcoach.input.KeyBinds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * HUD editor, opened with N. A "Modules" window (tiles toggle modules, presets, settings) floats over a live
 * preview of the HUD: drag a module to move it, scroll over it to resize, right-click to hide it.
 * Drag the window by its title bar. N or Esc closes; changes are saved on release / close.
 */
public final class HudEditorScreen extends Screen {
	private static final int WIN_W = 208, TITLE_H = 16, PAD = 8, TILE_W = 60, TILE_H = 46, GAP = 6, PRESET_H = 14;

	private final Screen parent;
	private int winX = -1, winY = 14;
	private boolean windowDrag;
	private int winDragDx, winDragDy;
	private String selected;
	private String dragging;
	private int dragDx, dragDy;
	private boolean dirty;
	private final long openedAt = System.nanoTime();

	public HudEditorScreen(Screen parent) {
		super(Component.literal("Sword Coach HUD Editor"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		if (winX < 0) winX = (width - WIN_W) / 2;
		clampWindow();
	}

	@Override
	public boolean isPauseScreen() {
		return false; // keep the world running so live values (speed, cooldown) can be previewed
	}

	@Override
	public void onClose() {
		saveIfDirty();
		minecraft.setScreen(parent);
	}

	@Override
	public void removed() {
		saveIfDirty();
	}

	private void saveIfDirty() {
		if (dirty) {
			ConfigManager.get().sanitize();
			ConfigManager.save();
			dirty = false;
		}
	}

	// ------------------------------------------------------------------ rendering

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		try {
			doRender(g, mouseX, mouseY);
		} catch (Throwable t) {
			SwordCoachClient.LOGGER.error("HUD editor failed to render; closing it", t);
			onClose();
		}
	}

	private void doRender(GuiGraphics g, int mx, int my) {
		SwordCoachConfig cfg = ConfigManager.get();
		Minecraft mc = Minecraft.getInstance();
		Font font = mc.font;
		Style style = HudRenderer.style(cfg);
		HudData data = HudData.capture(mc);

		g.fill(0, 0, width, height, 0x55000000);

		for (HudModule m : HudModules.ALL) {
			ModuleLayout l = cfg.layout(m.id);
			if (!l.enabled) continue;
			HudRenderer.drawModule(g, font, m, l, width, height, data, style);
			Rect r = HudRenderer.bounds(m, l, width, height);
			boolean sel = m.id.equals(selected) || m.id.equals(dragging);
			Gfx.outline(g, r.x() - 1, r.y() - 1, r.w() + 2, r.h() + 2, sel ? style.accent() : 0x66FFFFFF);
			g.drawString(font, m.title, r.x(), r.y() - 10, sel ? style.accent() : Style.GREY, true);
		}

		float open = Anim.easeOutCubic((System.nanoTime() - openedAt) / 220_000_000f);
		g.pose().pushMatrix();
		g.pose().translate(0f, (1f - open) * -22f);
		drawWindow(g, font, style, cfg, mx, my);
		g.pose().popMatrix();
		drawHint(g, font, cfg, mx, my);
	}

	private void drawWindow(GuiGraphics g, Font font, Style style, SwordCoachConfig cfg, int mx, int my) {
		int accent = style.accent();
		Gfx.rounded(g, winX - 1, winY - 1, WIN_W + 2, winH() + 2, 4, 0xFF000000);
		Gfx.rounded(g, winX, winY, WIN_W, winH(), 3, 0xFF2B3039);
		g.fill(winX + 1, winY + 1, winX + WIN_W - 1, winY + TITLE_H, 0xFF3A414D);
		g.fill(winX + 1, winY + TITLE_H, winX + WIN_W - 1, winY + TITLE_H + 1, accent);
		g.drawCenteredString(font, "Modules", winX + WIN_W / 2, winY + 4, Style.WHITE);

		Rect close = closeRect();
		boolean closeHover = close.contains(mx, my);
		g.fill(close.x(), close.y(), close.x() + close.w(), close.y() + close.h(), closeHover ? 0xFFB3262B : 0xFF4A515E);
		g.drawString(font, "x", close.x() + 3, close.y() + 1, Style.WHITE, false);

		List<HudModule> mods = HudModules.ALL;
		for (int i = 0; i < tileCount(); i++) {
			Rect t = tileRect(i);
			boolean hover = t.contains(mx, my);
			boolean isModule = i < mods.size();
			boolean on = isModule && cfg.layout(mods.get(i).id).enabled;
			int bg = on ? 0xFF3C4552 : 0xFF232830;
			if (hover) bg = Gfx.lerpColor(bg, 0xFFFFFFFF, 0.12f);
			Gfx.rounded(g, t.x(), t.y(), t.w(), t.h(), 3, bg);
			if (on) g.fill(t.x() + 3, t.y() + t.h() - 2, t.x() + t.w() - 3, t.y() + t.h() - 1, accent);

			int iconColor = isModule ? (on ? Style.WHITE : 0xFF6B7380) : Style.WHITE;
			int ix = t.x() + (t.w() - 16) / 2, iy = t.y() + 6;
			String label;
			if (isModule) {
				mods.get(i).drawIcon(g, ix, iy, iconColor);
				label = mods.get(i).title;
				g.fill(t.x() + t.w() - 8, t.y() + 3, t.x() + t.w() - 4, t.y() + 7, on ? 0xFF3DD68C : 0xFFE5484D);
			} else if (i == HudModules.ALL.size()) {
				drawGear(g, ix, iy, iconColor);
				label = "Settings";
			} else {
				Gfx.bitmap(g, ix + 2, iy + 2, 2, new String[] { "XXXXX", "X...X", "X...X", "X...X", "XXXXX" }, iconColor);
				label = "Reset";
			}
			g.drawString(font, font.plainSubstrByWidth(label, t.w() - 4), t.x() + (t.w() - font.width(label)) / 2, t.y() + 28, Style.WHITE, true);
		}

		Preset[] presets = Preset.values();
		for (int i = 0; i < presets.length; i++) {
			Rect r = presetRect(i);
			boolean hover = r.contains(mx, my);
			Gfx.rounded(g, r.x(), r.y(), r.w(), r.h(), 2, hover ? 0xFF4A5362 : 0xFF353C47);
			String label = shortName(presets[i]);
			g.drawString(font, label, r.x() + (r.w() - font.width(label)) / 2, r.y() + 3, Style.WHITE, false);
		}
	}

	private static void drawGear(GuiGraphics g, int x, int y, int argb) {
		Gfx.rounded(g, x + 3, y + 3, 10, 10, 5, argb);
		g.fill(x + 7, y, x + 9, y + 16, argb);
		g.fill(x, y + 7, x + 16, y + 9, argb);
		g.fill(x + 6, y + 6, x + 10, y + 10, 0xFF2B3039);
	}

	private void drawHint(GuiGraphics g, Font font, SwordCoachConfig cfg, int mx, int my) {
		String hint = "Drag a module to move it  |  Scroll to resize  |  Right-click to hide  |  N or Esc to close";
		List<HudModule> mods = HudModules.ALL;
		for (int i = 0; i < tileCount(); i++) {
			if (!tileRect(i).contains(mx, my)) continue;
			if (i < mods.size()) hint = mods.get(i).title + ": " + mods.get(i).description + " (click to " + (cfg.layout(mods.get(i).id).enabled ? "hide" : "show") + ")";
			else if (i == HudModules.ALL.size()) hint = "Open the full settings screen";
			else hint = "Reset the layout to the Standard preset";
		}
		Preset[] presets = Preset.values();
		for (int i = 0; i < presets.length; i++) {
			if (presetRect(i).contains(mx, my)) hint = presets[i].name().charAt(0) + presets[i].name().substring(1).toLowerCase() + ": " + presets[i].description;
		}
		hint = font.plainSubstrByWidth(hint, width - 16);
		int w = font.width(hint) + 12;
		int x = (width - w) / 2, y = height - 18;
		Gfx.rounded(g, x, y, w, 13, 3, 0xCC0E1116);
		g.drawString(font, hint, x + 6, y + 3, Style.WHITE, true);
	}

	// ------------------------------------------------------------------ geometry

	/** One tile per module + Settings + Reset, 3 per row. */
	private static int tileCount() { return HudModules.ALL.size() + 2; }

	private static int rows() { return (tileCount() + 2) / 3; }

	private static int winH() { return TITLE_H + PAD + rows() * TILE_H + (rows() - 1) * GAP + PAD + PRESET_H + PAD; }

	private Rect windowRect() { return new Rect(winX, winY, WIN_W, winH()); }

	private Rect titleRect() { return new Rect(winX, winY, WIN_W - 16, TITLE_H); }

	private Rect closeRect() { return new Rect(winX + WIN_W - 14, winY + 3, 10, 10); }

	private Rect tileRect(int i) {
		int col = i % 3, row = i / 3;
		return new Rect(winX + PAD + col * (TILE_W + GAP), winY + TITLE_H + PAD + row * (TILE_H + GAP), TILE_W, TILE_H);
	}

	private Rect presetRect(int i) {
		int w = (WIN_W - PAD * 2 - 12) / 4; // 4 buttons, 3 gaps of 4px
		int y = winY + TITLE_H + PAD + rows() * TILE_H + (rows() - 1) * GAP + PAD;
		return new Rect(winX + PAD + i * (w + 4), y, w, PRESET_H);
	}

	private static String shortName(Preset p) {
		return switch (p) {
			case MINIMAL -> "Min";
			case STANDARD -> "Std";
			case COMPETITIVE -> "Comp";
			case TRAINING -> "Train";
		};
	}

	private void clampWindow() {
		winX = Math.max(0, Math.min(Math.max(0, width - WIN_W), winX));
		winY = Math.max(0, Math.min(Math.max(0, height - winH()), winY));
	}

	// ------------------------------------------------------------------ input (1.21.9+ event objects)

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		int button = event.button();
		SwordCoachConfig cfg = ConfigManager.get();

		if (windowRect().contains(mx, my)) {
			if (button != 0) return true;
			if (closeRect().contains(mx, my)) { onClose(); return true; }
			if (titleRect().contains(mx, my)) {
				windowDrag = true;
				winDragDx = (int) (mx - winX);
				winDragDy = (int) (my - winY);
				return true;
			}
			for (int i = 0; i < tileCount(); i++) {
				if (tileRect(i).contains(mx, my)) { tileClicked(i, cfg); return true; }
			}
			Preset[] presets = Preset.values();
			for (int i = 0; i < presets.length; i++) {
				if (presetRect(i).contains(mx, my)) {
					Presets.apply(cfg, presets[i]);
					dirty = true;
					return true;
				}
			}
			return true;
		}

		for (int i = HudModules.ALL.size() - 1; i >= 0; i--) { // topmost first
			HudModule m = HudModules.ALL.get(i);
			ModuleLayout l = cfg.layout(m.id);
			if (!l.enabled) continue;
			Rect r = HudRenderer.bounds(m, l, width, height);
			if (!r.contains(mx, my)) continue;
			selected = m.id;
			if (button == 1) {
				l.enabled = false;
				dirty = true;
			} else {
				dragging = m.id;
				dragDx = (int) (mx - (r.x() + r.w() / 2.0));
				dragDy = (int) (my - (r.y() + r.h() / 2.0));
			}
			return true;
		}
		selected = null;
		return super.mouseClicked(event, doubleClick);
	}

	private void tileClicked(int i, SwordCoachConfig cfg) {
		if (i < HudModules.ALL.size()) {
			ModuleLayout l = cfg.layout(HudModules.ALL.get(i).id);
			l.enabled = !l.enabled;
			dirty = true;
		} else if (i == HudModules.ALL.size()) {
			saveIfDirty();
			minecraft.setScreen(YaclScreenFactory.create(this));
		} else {
			Presets.apply(cfg, Preset.STANDARD);
			dirty = true;
		}
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (windowDrag) {
			winX = (int) (event.x() - winDragDx);
			winY = (int) (event.y() - winDragDy);
			clampWindow();
			return true;
		}
		if (dragging != null) {
			SwordCoachConfig cfg = ConfigManager.get();
			HudModule m = find(dragging);
			if (m != null) {
				ModuleLayout l = cfg.layout(m.id);
				Rect r = HudRenderer.bounds(m, l, width, height);
				float halfW = r.w() / 2f / width, halfH = r.h() / 2f / height;
				l.cx = clamp((float) ((event.x() - dragDx) / width), halfW, 1f - halfW);
				l.cy = clamp((float) ((event.y() - dragDy) / height), halfH, 1f - halfH);
				dirty = true;
			}
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		boolean was = windowDrag || dragging != null;
		windowDrag = false;
		dragging = null;
		if (was) saveIfDirty();
		return was || super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		if (scrollY == 0) return super.mouseScrolled(mx, my, scrollX, scrollY);
		SwordCoachConfig cfg = ConfigManager.get();
		String target = null;
		for (int i = HudModules.ALL.size() - 1; i >= 0 && target == null; i--) {
			HudModule m = HudModules.ALL.get(i);
			ModuleLayout l = cfg.layout(m.id);
			if (l.enabled && HudRenderer.bounds(m, l, width, height).contains(mx, my)) target = m.id;
		}
		if (target == null) target = selected;
		if (target == null) return false;
		ModuleLayout l = cfg.layout(target);
		l.scalePercent = Math.max(50, Math.min(200, l.scalePercent + (scrollY > 0 ? 10 : -10)));
		selected = target;
		dirty = true;
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (KeyBinds.OPEN_EDITOR != null && KeyBinds.OPEN_EDITOR.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event); // Esc -> onClose()
	}

	private static HudModule find(String id) {
		for (HudModule m : HudModules.ALL) if (m.id.equals(id)) return m;
		return null;
	}

	private static float clamp(float v, float lo, float hi) {
		return Math.max(lo, Math.min(hi, v));
	}
}
