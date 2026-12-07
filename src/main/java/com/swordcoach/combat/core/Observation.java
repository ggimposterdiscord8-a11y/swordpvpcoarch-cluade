package com.swordcoach.combat.core;

/**
 * One tick of locally observable information, filled in by the Minecraft-side Observer and consumed by the
 * pure-Java trackers. Only data the client already has: your own inputs, the entity under your crosshair,
 * and (with line of sight) the nearest other player in front of you. Nothing is read from the server.
 */
public final class Observation {
	public final InputFrame input = new InputFrame();

	public boolean attackDown;
	public float cooldown = 1f;          // 0..1 vanilla attack-strength scale
	public float readyThreshold = 0.9f;  // configurable "cooldown is ready" level

	public boolean targetVisible;        // a target is visible this tick (crosshair, or in view with line of sight)
	public boolean targetInCrosshair;    // the visible target is exactly under the crosshair
	public int targetId = -1;
	public String targetName;
	public float targetDistance = Float.NaN; // approx. centre-to-centre blocks

	public int crosshairTargetHurtTime;  // LivingEntity.hurtTime of the crosshair target (client animation state)
	public int pendingTargetHurtTime = -1; // hurtTime of the entity a pending swing was aimed at, -1 if unknown
}
