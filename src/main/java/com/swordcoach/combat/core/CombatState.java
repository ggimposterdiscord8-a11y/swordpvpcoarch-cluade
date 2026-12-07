package com.swordcoach.combat.core;

/** Aggregates all trackers. Pure Java: unit-testable without Minecraft. */
public final class CombatState {
	public static final int COMBAT_LINGER_TICKS = 80; // 4 s after the last combat sign
	public static final float COMBAT_RANGE = 8f;      // blocks

	public final MovementTracker movement = new MovementTracker();
	public final AttackTracker attack = new AttackTracker();
	public final TargetTracker target = new TargetTracker();
	public final SessionStats session = new SessionStats();

	private int tick;
	private int lastCombatTick = -1000;
	private int lastSwingsAtTarget;

	public void tick(Observation o) {
		tick++;
		target.update(o, tick);
		attack.tick(tick, o);

		boolean closeTarget = target.isVisible() && target.distance() <= COMBAT_RANGE;
		boolean swungAtTarget = attack.swingsAtTarget() != lastSwingsAtTarget;
		lastSwingsAtTarget = attack.swingsAtTarget();
		if (closeTarget || swungAtTarget) lastCombatTick = tick;

		boolean inCombat = inCombat();
		movement.accept(o.input, inCombat);
		session.accumulate(inCombat, target, movement);
	}

	public boolean inCombat() { return tick - lastCombatTick <= COMBAT_LINGER_TICKS; }
	public int tickCount() { return tick; }

	/** Full reset (new session). Keeps nothing, recording turns back on. */
	public void reset() {
		tick = 0;
		lastCombatTick = -1000;
		lastSwingsAtTarget = 0;
		movement.reset();
		attack.reset();
		target.reset();
		session.reset();
		session.recording = true;
	}
}
