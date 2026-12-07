package com.swordcoach.combat.core;

import java.util.Arrays;

/**
 * Rolling 5-second view of how the player actually moves. Only reports patterns that were observed;
 * it never claims a technique "worked" (W-taps are counted as release-and-repress patterns, nothing more).
 */
public final class MovementTracker {
	public static final int WINDOW = 100;       // ticks (5 s)
	private static final int TAP_MAX_TICKS = 8; // max gap between release and re-press to count as a tap

	private final boolean[] leftRing = new boolean[WINDOW];
	private final boolean[] rightRing = new boolean[WINDOW];
	private final boolean[] jumpRing = new boolean[WINDOW];
	private final boolean[] flipRing = new boolean[WINDOW];
	private int idx, filled, leftCount, rightCount, jumpCount, flipCount;

	private boolean prevJump, prevForward, prevBack;
	private int lastStrafeSign;
	private int forwardHeldTicks, ticksSinceForwardHeld = 1000;
	private boolean tapArmed;
	private int sinceRelease;
	private int stillStreak;
	private int wTaps, sTaps;

	public boolean moveForward, moveBack, moveLeft, moveRight;

	public void accept(InputFrame f, boolean inCombat) {
		boolean l = f.left && !f.right;
		boolean r = f.right && !f.left;
		boolean jumpPressed = f.jump && !prevJump;
		prevJump = f.jump;

		int sign = l ? -1 : (r ? 1 : 0);
		boolean flip = false;
		if (sign != 0) {
			if (lastStrafeSign != 0 && sign != lastStrafeSign) flip = true;
			lastStrafeSign = sign;
		}

		if (filled == WINDOW) {
			if (leftRing[idx]) leftCount--;
			if (rightRing[idx]) rightCount--;
			if (jumpRing[idx]) jumpCount--;
			if (flipRing[idx]) flipCount--;
		} else {
			filled++;
		}
		leftRing[idx] = l;
		rightRing[idx] = r;
		jumpRing[idx] = jumpPressed;
		flipRing[idx] = flip;
		if (l) leftCount++;
		if (r) rightCount++;
		if (jumpPressed) jumpCount++;
		if (flip) flipCount++;
		idx = (idx + 1) % WINDOW;

		// ---- forward tap pattern: held >=3 ticks, released, pressed again within TAP_MAX_TICKS
		if (f.forward) {
			if (!prevForward) {
				if (tapArmed && inCombat && sinceRelease >= 1 && sinceRelease <= TAP_MAX_TICKS) wTaps++;
				tapArmed = false;
				forwardHeldTicks = 0;
			}
			forwardHeldTicks++;
			ticksSinceForwardHeld = 0;
		} else {
			if (prevForward) {
				tapArmed = forwardHeldTicks >= 3;
				sinceRelease = 0;
			}
			ticksSinceForwardHeld++;
			if (tapArmed) {
				sinceRelease++;
				if (sinceRelease > TAP_MAX_TICKS) tapArmed = false;
			}
		}
		// ---- back tap pattern: back pressed right after forward was held
		if (f.back && !prevBack && inCombat && ticksSinceForwardHeld <= 3) sTaps++;
		prevForward = f.forward;
		prevBack = f.back;

		boolean noKeys = !(f.forward || f.back || f.left || f.right);
		stillStreak = (noKeys && f.speedBps < 0.5f) ? stillStreak + 1 : 0;

		moveForward = f.forward && !f.back;
		moveBack = f.back && !f.forward;
		moveLeft = l;
		moveRight = r;
	}

	public int leftTicks() { return leftCount; }
	public int rightTicks() { return rightCount; }
	public int jumpsInWindow() { return jumpCount; }
	public int flipsInWindow() { return flipCount; }
	public float stillSeconds() { return stillStreak / 20f; }
	public int wTaps() { return wTaps; }
	public int sTaps() { return sTaps; }
	public int filledTicks() { return filled; }

	/** Enough strafing in the window to say anything about left/right balance. */
	public boolean hasStrafeData() { return leftCount + rightCount >= 10; }

	/** -1 = all left, +1 = all right, 0 = even or no data. */
	public float balance() {
		int total = leftCount + rightCount;
		return total == 0 ? 0f : (rightCount - leftCount) / (float) total;
	}

	public void reset() {
		Arrays.fill(leftRing, false);
		Arrays.fill(rightRing, false);
		Arrays.fill(jumpRing, false);
		Arrays.fill(flipRing, false);
		idx = filled = leftCount = rightCount = jumpCount = flipCount = 0;
		prevJump = prevForward = prevBack = false;
		lastStrafeSign = 0;
		forwardHeldTicks = 0;
		ticksSinceForwardHeld = 1000;
		tapArmed = false;
		sinceRelease = stillStreak = wTaps = sTaps = 0;
		moveForward = moveBack = moveLeft = moveRight = false;
	}
}
