package com.swordcoach.combat.core;

/** Keeps the currently visible combat target, with a 1 s grace period when it briefly leaves view. */
public final class TargetTracker {
	public static final int GRACE_TICKS = 20;

	private boolean locked, visible, inCrosshair;
	private int id = -1;
	private String name;
	private float distance = Float.NaN;
	private int lastSeen;

	public void update(Observation o, int tick) {
		if (o.targetVisible) {
			if (!locked || id != o.targetId) {
				id = o.targetId;
				distance = o.targetDistance; // new target: no smoothing carry-over
			} else {
				distance += (o.targetDistance - distance) * 0.5f;
			}
			name = o.targetName;
			locked = true;
			visible = true;
			inCrosshair = o.targetInCrosshair;
			lastSeen = tick;
		} else if (locked && tick - lastSeen <= GRACE_TICKS) {
			visible = false; // keep the lock, but the distance is stale and must not be shown as current
			inCrosshair = false;
		} else {
			clear();
		}
	}

	private void clear() {
		locked = visible = inCrosshair = false;
		id = -1;
		name = null;
		distance = Float.NaN;
	}

	public boolean hasTarget() { return locked; }
	public boolean isVisible() { return locked && visible; }
	public boolean inCrosshair() { return locked && inCrosshair; }
	public float distance() { return distance; }
	public String name() { return name; }
	public int id() { return id; }
	public void reset() { clear(); lastSeen = 0; }
}
