package com.swordcoach.hud;

import com.swordcoach.hud.modules.CoachPanelModule;
import com.swordcoach.hud.modules.CombatModule;
import com.swordcoach.hud.modules.CooldownBarModule;
import com.swordcoach.hud.modules.MovementModule;
import com.swordcoach.hud.modules.StatsModule;
import com.swordcoach.hud.modules.VitalsModule;

import java.util.List;

public final class HudModules {
	/** Draw order = list order (later on top). Must contain exactly the ids in config.ModuleIds, in the same order. */
	public static final List<HudModule> ALL = List.of(
			new VitalsModule(), new StatsModule(), new CooldownBarModule(),
			new MovementModule(), new CombatModule(), new CoachPanelModule());

	private HudModules() {}
}
