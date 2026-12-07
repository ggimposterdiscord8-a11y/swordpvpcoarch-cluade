package com.swordcoach.config;

import java.util.Locale;

public enum Preset {
	MINIMAL("Only the coach panel and cooldown bar"),
	STANDARD("Everything on, default positions"),
	COMPETITIVE("Compact: small panel, stats and cooldown bar"),
	TRAINING("Everything on, larger panel and stats");

	public final String description;

	Preset(String description) {
		this.description = description;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
