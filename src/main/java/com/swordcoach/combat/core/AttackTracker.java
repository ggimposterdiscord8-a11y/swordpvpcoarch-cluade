package com.swordcoach.combat.core;

/**
 * Tracks swings and the only hit evidence a client has: the target's hurt animation appearing shortly after a
 * swing. That is NOT server confirmation (another player's hit, lag or a blocked hit can fool it), so the result
 * is always labelled as feedback/unconfirmed, never as a "registered hit".
 */
public final class AttackTracker {
	public enum Result { NONE, NO_TARGET, PENDING, HIT_FEEDBACK, UNCONFIRMED }

	/** Ticks to wait for hurt feedback; 10 ticks (0.5 s) covers normal latency. */
	public static final int FEEDBACK_WINDOW = 10;

	private boolean prevDown;
	private boolean pending;
	private int pendingId = -1;
	private int pendingStart;
	private int pendingLastHurt;

	private int swings, swingsAtTarget, noTarget, early, hitFeedback, unconfirmed;
	private Result lastResult = Result.NONE;
	private int resultSeq;

	public void tick(int tick, Observation o) {
		boolean rising = o.attackDown && !prevDown;
		prevDown = o.attackDown;

		// 1) resolve a pending swing (never on the same tick it was made)
		if (pending && tick > pendingStart) {
			int hurt = o.pendingTargetHurtTime;
			if (hurt >= 0 && hurt > pendingLastHurt) {
				finish(Result.HIT_FEEDBACK);
			} else {
				if (hurt >= 0) pendingLastHurt = hurt;
				if (tick - pendingStart >= FEEDBACK_WINDOW) finish(Result.UNCONFIRMED);
			}
		}

		// 2) a new swing
		if (rising) {
			swings++;
			if (!o.targetInCrosshair) {
				noTarget++;
				lastResult = Result.NO_TARGET;
				resultSeq++;
			} else {
				if (pending) finish(Result.UNCONFIRMED); // previous swing never produced feedback
				swingsAtTarget++;
				if (o.cooldown < o.readyThreshold) early++;
				pending = true;
				pendingId = o.targetId;
				pendingStart = tick;
				pendingLastHurt = o.crosshairTargetHurtTime;
				lastResult = Result.PENDING;
			}
		}
	}

	private void finish(Result r) {
		if (r == Result.HIT_FEEDBACK) hitFeedback++;
		else if (r == Result.UNCONFIRMED) unconfirmed++;
		lastResult = r;
		resultSeq++;
		pending = false;
		pendingId = -1;
	}

	public int pendingTargetId() { return pending ? pendingId : -1; }
	public int swings() { return swings; }
	public int swingsAtTarget() { return swingsAtTarget; }
	public int noTargetSwings() { return noTarget; }
	public int earlySwings() { return early; }
	public int hitFeedback() { return hitFeedback; }
	public int unconfirmed() { return unconfirmed; }
	public Result lastResult() { return lastResult; }
	public int resultSeq() { return resultSeq; }

	public void reset() {
		prevDown = pending = false;
		pendingId = -1;
		pendingStart = pendingLastHurt = 0;
		swings = swingsAtTarget = noTarget = early = hitFeedback = unconfirmed = 0;
		lastResult = Result.NONE;
		resultSeq = 0;
	}
}
