package com.swordcoach.config;

import java.util.List;

/** Stable ids of the HUD modules. Order = draw order (later is drawn on top). */
public final class ModuleIds {
	public static final String VITALS = "vitals";
	public static final String STATS = "stats";
	public static final String COOLDOWN_BAR = "cooldown_bar";
	public static final String MOVEMENT = "movement";
	public static final String COMBAT = "combat";
	public static final String COACH_PANEL = "coach_panel";

	public static final List<String> ALL = List.of(VITALS, STATS, COOLDOWN_BAR, MOVEMENT, COMBAT, COACH_PANEL);

	private ModuleIds() {}
}
