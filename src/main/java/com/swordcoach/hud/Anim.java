package com.swordcoach.hud;

/** Time helpers for HUD animation. Rendering runs per frame; the clock is real time, not game ticks. */
public final class Anim {
	private Anim() {}

	public static double now() {
		return System.nanoTime() / 1_000_000_000.0;
	}

	/** Smooth 0..1..0 wave at the given frequency (Hz). */
	public static float pulse(float hz) {
		return 0.5f + 0.5f * (float) Math.sin(now() * Math.PI * 2.0 * hz);
	}

	public static float easeOutCubic(float t) {
		t = Math.max(0f, Math.min(1f, t));
		float u = 1f - t;
		return 1f - u * u * u;
	}

	public static float clamp01(float v) {
		return Math.max(0f, Math.min(1f, v));
	}
}
