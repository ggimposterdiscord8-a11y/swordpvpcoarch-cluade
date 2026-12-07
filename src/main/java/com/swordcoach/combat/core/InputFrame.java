package com.swordcoach.combat.core;

/** What the local player's controls and movement looked like this tick. Reused every tick (no allocation). */
public final class InputFrame {
	public boolean forward, back, left, right, jump, sprinting;
	public boolean onGround = true;
	public float speedBps;
}
