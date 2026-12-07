package com.swordcoach.hud;

/** Per-frame look shared by all modules. Colours are ARGB. */
public record Style(int accent, int bg, int radius) {
	public static final int WHITE = 0xFFFFFFFF;
	public static final int GREY = 0xFF9AA0A6;
	public static final int TRACK = 0xFF1B1F26;
}
