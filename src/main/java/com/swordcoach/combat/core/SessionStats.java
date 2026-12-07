package com.swordcoach.combat.core;

/** Aggregates for the current analysis session. Swing/hit/movement counters live in their trackers. */
public final class SessionStats {
	public boolean recording = true;
	private int combatTicks, stillCombatTicks, distSamples;
	private double distSum;

	void accumulate(boolean inCombat, TargetTracker target, MovementTracker movement) {
		if (!inCombat) return;
		combatTicks++;
		if (movement.stillSeconds() > 0f) stillCombatTicks++;
		if (target.isVisible() && !Float.isNaN(target.distance())) {
			distSum += target.distance();
			distSamples++;
		}
	}

	public float combatSeconds() { return combatTicks / 20f; }
	public float stillCombatSeconds() { return stillCombatTicks / 20f; }
	public float averageDistance() { return distSamples == 0 ? Float.NaN : (float) (distSum / distSamples); }

	void reset() {
		combatTicks = stillCombatTicks = distSamples = 0;
		distSum = 0;
	}
}
