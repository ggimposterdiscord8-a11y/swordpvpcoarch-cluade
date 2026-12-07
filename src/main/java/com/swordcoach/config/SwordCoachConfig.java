package com.swordcoach.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Plain Gson POJO. Only options that already DO something live here; later phases add theirs.
 * Hand-edited / older files are repaired in {@link #sanitize()}; unknown JSON fields are ignored by Gson.
 */
public final class SwordCoachConfig {
	public int configVersion = 3;

	// General
	public boolean modEnabled = true;
	public boolean liveCoachEnabled = true;
	public boolean debugLogging = false;

	// Fair play / server rules. Live observation runs in singleplayer, and on multiplayer ONLY on servers
	// the player explicitly allowed (/sc server allow). Everything else stays off by default.
	public boolean allowSingleplayer = true;
	public List<String> allowedServers = new ArrayList<>();

	// Live observation thresholds (approximate; servers differ, so these are configurable, not universal)
	public float engageMin = 2.0f;       // blocks, centre-to-centre
	public float engageMax = 3.2f;
	public int cooldownReadyPercent = 90;

	// Look
	public int accentRgb = 0x4FC3F7;          // 0xRRGGBB
	public int backgroundOpacityPercent = 70; // 10..100
	public int cornerRadius = 4;              // 0..8

	// HUD modules (id -> layout)
	public Map<String, ModuleLayout> modules = new LinkedHashMap<>();

	public SwordCoachConfig() {
		for (String id : ModuleIds.ALL) modules.put(id, Presets.defaultLayout(id));
	}

	public ModuleLayout layout(String id) {
		return modules.computeIfAbsent(id, Presets::defaultLayout);
	}

	public void sanitize() {
		accentRgb &= 0xFFFFFF;
		backgroundOpacityPercent = clamp(backgroundOpacityPercent, 10, 100);
		cornerRadius = clamp(cornerRadius, 0, 8);
		cooldownReadyPercent = clamp(cooldownReadyPercent, 50, 100);
		if (Float.isNaN(engageMin)) engageMin = 2.0f;
		if (Float.isNaN(engageMax)) engageMax = 3.2f;
		engageMin = Math.max(0.5f, Math.min(6f, engageMin));
		engageMax = Math.max(engageMin + 0.2f, Math.min(8f, engageMax));

		List<String> cleaned = new ArrayList<>();
		if (allowedServers != null) {
			for (String s : allowedServers) {
				if (s == null) continue;
				String k = s.trim().toLowerCase(Locale.ROOT);
				if (!k.isEmpty() && k.length() <= 255 && !cleaned.contains(k) && cleaned.size() < 64) cleaned.add(k);
			}
		}
		allowedServers = cleaned;

		if (modules == null) modules = new LinkedHashMap<>();
		for (String id : ModuleIds.ALL) {
			ModuleLayout l = modules.get(id);
			if (l == null) modules.put(id, Presets.defaultLayout(id));
			else l.sanitize();
		}
		modules.values().removeIf(l -> l == null);
		configVersion = 3;
	}

	private static int clamp(int v, int lo, int hi) {
		return Math.max(lo, Math.min(hi, v));
	}
}
