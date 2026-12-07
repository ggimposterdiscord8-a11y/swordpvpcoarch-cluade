package com.swordcoach.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Snapshot of values read from the LOCAL player only (nothing about other players, nothing from the server
 * beyond what the client already knows). When there is no player (editor opened from the title screen) it
 * returns clearly-flagged sample data so the layout can still be edited.
 */
public final class HudData {
	public float health = 20f;
	public float maxHealth = 20f;
	public int food = 20;
	public int armor = 0;
	public float cooldown = 1f;     // 0..1 attack strength scale
	public float speedBps = 0f;     // horizontal blocks per second
	public boolean sprinting;
	public boolean onGround = true;
	public boolean sample;
	public float dt = 0.016f;       // seconds since previous capture (for smoothing)

	private static long last;

	public static HudData capture(Minecraft mc) {
		HudData d = new HudData();
		long now = System.currentTimeMillis();
		d.dt = last == 0 ? 0.016f : Math.min(0.1f, (now - last) / 1000f);
		last = now;

		LocalPlayer p = mc.player;
		if (p == null) {
			d.sample = true;
			d.armor = 10;
			d.speedBps = 4.3f;
			return d;
		}
		d.health = p.getHealth();
		d.maxHealth = Math.max(1f, p.getMaxHealth());
		d.food = p.getFoodData().getFoodLevel();
		d.armor = p.getArmorValue();
		d.cooldown = Math.min(1f, p.getAttackStrengthScale(0f));
		Vec3 v = p.getDeltaMovement();
		d.speedBps = (float) Math.sqrt(v.x * v.x + v.z * v.z) * 20f;
		d.sprinting = p.isSprinting();
		d.onGround = p.onGround();
		return d;
	}

	/** Exponential smoothing toward a target, frame-rate independent. */
	public static float approach(float current, float target, float dt, float rate) {
		return current + (target - current) * (1f - (float) Math.exp(-rate * dt));
	}
}
