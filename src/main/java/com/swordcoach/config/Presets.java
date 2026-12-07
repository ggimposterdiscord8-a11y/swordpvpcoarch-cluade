package com.swordcoach.config;

public final class Presets {
	private Presets() {}

	public static ModuleLayout defaultLayout(String id) {
		return switch (id) {
			case ModuleIds.VITALS -> new ModuleLayout(true, 0.14f, 0.08f, 100);
			case ModuleIds.STATS -> new ModuleLayout(true, 0.13f, 0.24f, 100);
			case ModuleIds.MOVEMENT -> new ModuleLayout(true, 0.14f, 0.48f, 100);
			case ModuleIds.COOLDOWN_BAR -> new ModuleLayout(true, 0.50f, 0.56f, 100);
			case ModuleIds.COACH_PANEL -> new ModuleLayout(true, 0.84f, 0.30f, 100);
			case ModuleIds.COMBAT -> new ModuleLayout(true, 0.84f, 0.66f, 100);
			default -> new ModuleLayout();
		};
	}

	/** Replaces every module layout with the preset's layout. Global settings (colours, server list...) are untouched. */
	public static void apply(SwordCoachConfig cfg, Preset preset) {
		for (String id : ModuleIds.ALL) cfg.modules.put(id, defaultLayout(id));
		switch (preset) {
			case STANDARD -> { }
			case MINIMAL -> {
				cfg.layout(ModuleIds.VITALS).enabled = false;
				cfg.layout(ModuleIds.STATS).enabled = false;
				cfg.layout(ModuleIds.MOVEMENT).enabled = false;
				cfg.layout(ModuleIds.COMBAT).enabled = false;
			}
			case COMPETITIVE -> {
				cfg.layout(ModuleIds.VITALS).enabled = false;
				cfg.layout(ModuleIds.STATS).enabled = false;
				ModuleLayout p = cfg.layout(ModuleIds.COACH_PANEL);
				p.scalePercent = 85;
				p.cx = 0.88f;
				p.cy = 0.12f;
				ModuleLayout c = cfg.layout(ModuleIds.COMBAT);
				c.scalePercent = 85;
				c.cx = 0.88f;
				c.cy = 0.40f;
				ModuleLayout m = cfg.layout(ModuleIds.MOVEMENT);
				m.scalePercent = 85;
				m.cy = 0.40f;
			}
			case TRAINING -> {
				ModuleLayout p = cfg.layout(ModuleIds.COACH_PANEL);
				p.scalePercent = 120;
				p.cy = 0.28f;
				cfg.layout(ModuleIds.STATS).scalePercent = 110;
				cfg.layout(ModuleIds.COMBAT).scalePercent = 115;
			}
		}
		cfg.sanitize();
	}
}
