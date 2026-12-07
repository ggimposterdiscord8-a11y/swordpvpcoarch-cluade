package com.swordcoach.config;

/** Per-module layout. Position is the module CENTER as a fraction of the GUI size, so it survives resolution changes. */
public final class ModuleLayout {
	public boolean enabled = true;
	public float cx = 0.5f;
	public float cy = 0.5f;
	public int scalePercent = 100; // 50..200

	public ModuleLayout() {}

	public ModuleLayout(boolean enabled, float cx, float cy, int scalePercent) {
		this.enabled = enabled;
		this.cx = cx;
		this.cy = cy;
		this.scalePercent = scalePercent;
	}

	public void sanitize() {
		if (Float.isNaN(cx)) cx = 0.5f;
		if (Float.isNaN(cy)) cy = 0.5f;
		cx = Math.max(0f, Math.min(1f, cx));
		cy = Math.max(0f, Math.min(1f, cy));
		scalePercent = Math.max(50, Math.min(200, scalePercent));
	}
}
