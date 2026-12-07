package com.swordcoach.hud;

public record Rect(int x, int y, int w, int h) {
	public boolean contains(double px, double py) {
		return px >= x && px < x + w && py >= y && py < y + h;
	}
}
