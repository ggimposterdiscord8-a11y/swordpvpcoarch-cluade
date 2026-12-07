import com.swordcoach.combat.core.*;

/** Plain-Java tests (no JUnit, no Minecraft). Run: see README "Logic tests". */
public class CombatLogicTest {
	static int fails = 0;
	static void check(boolean ok, String name) { System.out.println((ok ? "PASS " : "FAIL ") + name); if (!ok) fails++; }

	static Observation obs() { return new Observation(); }

	public static void main(String[] args) {
		movement();
		attack();
		target();
		combat();
		System.out.println(fails == 0 ? "ALL COMBAT TESTS PASSED" : fails + " FAILED");
		System.exit(fails == 0 ? 0 : 1);
	}

	static void movement() {
		MovementTracker m = new MovementTracker();
		InputFrame f = new InputFrame();
		f.left = true; f.speedBps = 4f;
		for (int i = 0; i < 50; i++) m.accept(f, false);
		check(m.leftTicks() == 50 && m.rightTicks() == 0 && m.balance() == -1f, "all-left strafing -> balance -1");
		check(m.hasStrafeData(), "50 strafe ticks counts as enough data");

		f.left = false; f.right = true;
		for (int i = 0; i < 50; i++) m.accept(f, false);
		check(m.leftTicks() == 50 && m.rightTicks() == 50 && Math.abs(m.balance()) < 0.001f, "50/50 split -> balance 0");
		check(m.flipsInWindow() == 1, "one left->right direction flip counted");

		for (int i = 0; i < MovementTracker.WINDOW; i++) m.accept(f, false);
		check(m.leftTicks() == 0 && m.rightTicks() == 100, "old left ticks expire from the 5 s window");

		// jumps: holding jump is ONE jump
		m.reset();
		f = new InputFrame();
		f.jump = true;
		for (int i = 0; i < 10; i++) m.accept(f, false);
		f.jump = false; m.accept(f, false);
		f.jump = true; m.accept(f, false);
		check(m.jumpsInWindow() == 2, "held jump key counts once; second press counts again");

		// stillness
		m.reset();
		f = new InputFrame();
		for (int i = 0; i < 40; i++) m.accept(f, true);
		check(Math.abs(m.stillSeconds() - 2f) < 0.001f, "40 idle ticks = 2.0 s still");
		f.forward = true; f.speedBps = 4f; m.accept(f, true);
		check(m.stillSeconds() == 0f, "moving resets still timer");

		// W-tap pattern
		m.reset();
		f = new InputFrame(); f.forward = true; f.speedBps = 5f;
		for (int i = 0; i < 10; i++) m.accept(f, true);
		f.forward = false;
		for (int i = 0; i < 3; i++) m.accept(f, true);
		f.forward = true; m.accept(f, true);
		check(m.wTaps() == 1, "hold W, release 3 ticks, press again in combat = 1 W-tap pattern");

		for (int i = 0; i < 10; i++) m.accept(f, true);
		f.forward = false;
		for (int i = 0; i < 25; i++) m.accept(f, true);
		f.forward = true; m.accept(f, true);
		check(m.wTaps() == 1, "long release (25 ticks) is NOT a W-tap");

		m.reset();
		f = new InputFrame(); f.forward = true;
		for (int i = 0; i < 10; i++) m.accept(f, false);
		f.forward = false;
		for (int i = 0; i < 3; i++) m.accept(f, false);
		f.forward = true; m.accept(f, false);
		check(m.wTaps() == 0, "same pattern outside combat is not counted");

		// S-tap pattern
		m.reset();
		f = new InputFrame(); f.forward = true;
		for (int i = 0; i < 10; i++) m.accept(f, true);
		f.forward = false; f.back = true; m.accept(f, true);
		check(m.sTaps() == 1, "back pressed right after forward = 1 S-tap pattern");
	}

	static void attack() {
		AttackTracker a = new AttackTracker();
		Observation o = obs();
		int t = 0;

		// swing at nothing
		o.attackDown = true; o.targetInCrosshair = false;
		a.tick(++t, o);
		check(a.swings() == 1 && a.noTargetSwings() == 1 && a.lastResult() == AttackTracker.Result.NO_TARGET, "swing without crosshair target = no-target swing");
		a.tick(++t, o);
		check(a.swings() == 1, "holding the button is not a new swing");
		o.attackDown = false; a.tick(++t, o);

		// swing at target, hurt animation appears 3 ticks later
		a.reset(); t = 0;
		o = obs(); o.targetInCrosshair = true; o.targetId = 7; o.cooldown = 1f; o.crosshairTargetHurtTime = 0;
		o.attackDown = true; a.tick(++t, o);
		check(a.lastResult() == AttackTracker.Result.PENDING && a.pendingTargetId() == 7, "swing at target becomes pending");
		o.attackDown = false;
		o.pendingTargetHurtTime = 0; a.tick(++t, o); a.tick(++t, o);
		o.pendingTargetHurtTime = 10; a.tick(++t, o);
		check(a.hitFeedback() == 1 && a.lastResult() == AttackTracker.Result.HIT_FEEDBACK && a.pendingTargetId() == -1, "hurt animation rising after swing = hit FEEDBACK (not 'confirmed')");
		check(a.unconfirmed() == 0, "no unconfirmed when feedback arrived");

		// swing at target, nothing happens -> unconfirmed after window
		a.reset(); t = 0;
		o = obs(); o.targetInCrosshair = true; o.targetId = 3; o.attackDown = true; a.tick(++t, o);
		o.attackDown = false; o.pendingTargetHurtTime = 0;
		for (int i = 0; i < AttackTracker.FEEDBACK_WINDOW; i++) a.tick(++t, o);
		check(a.unconfirmed() == 1 && a.hitFeedback() == 0, "no hurt feedback within 10 ticks = unconfirmed");

		// early swing
		a.reset(); t = 0;
		o = obs(); o.targetInCrosshair = true; o.targetId = 3; o.cooldown = 0.4f; o.readyThreshold = 0.9f; o.attackDown = true; a.tick(++t, o);
		check(a.earlySwings() == 1, "swing at 40% cooldown counted as early");

		// target already in i-frames (hurtTime 8) then hurt again (10) still counts as rise
		a.reset(); t = 0;
		o = obs(); o.targetInCrosshair = true; o.targetId = 3; o.crosshairTargetHurtTime = 8; o.attackDown = true; a.tick(++t, o);
		o.attackDown = false; o.pendingTargetHurtTime = 6; a.tick(++t, o);
		o.pendingTargetHurtTime = 10; a.tick(++t, o);
		check(a.hitFeedback() == 1, "hurtTime falling then jumping back up counts as new feedback");

		// hurtTime merely counting down is not feedback
		a.reset(); t = 0;
		o = obs(); o.targetInCrosshair = true; o.targetId = 3; o.crosshairTargetHurtTime = 8; o.attackDown = true; a.tick(++t, o);
		o.attackDown = false;
		for (int h = 7; h >= 0; h--) { o.pendingTargetHurtTime = h; a.tick(++t, o); }
		check(a.hitFeedback() == 0, "hurtTime only counting down is not feedback");

		// two swings back to back: first one closed as unconfirmed
		a.reset(); t = 0;
		o = obs(); o.targetInCrosshair = true; o.targetId = 3; o.attackDown = true; a.tick(++t, o);
		o.attackDown = false; a.tick(++t, o);
		o.attackDown = true; a.tick(++t, o);
		check(a.swingsAtTarget() == 2 && a.unconfirmed() == 1, "second swing closes the first as unconfirmed");
	}

	static void target() {
		TargetTracker tt = new TargetTracker();
		Observation o = obs();
		o.targetVisible = true; o.targetId = 5; o.targetDistance = 3f; o.targetName = "Bob";
		tt.update(o, 1);
		check(tt.isVisible() && tt.distance() == 3f && "Bob".equals(tt.name()), "target locks with its distance");
		o.targetDistance = 5f; tt.update(o, 2);
		check(Math.abs(tt.distance() - 4f) < 0.001f, "distance is smoothed for the same target");
		o.targetId = 9; o.targetDistance = 2f; tt.update(o, 3);
		check(tt.distance() == 2f, "new target resets smoothing");

		o.targetVisible = false;
		tt.update(o, 4);
		check(tt.hasTarget() && !tt.isVisible(), "grace period: still locked but not visible");
		tt.update(o, 3 + TargetTracker.GRACE_TICKS + 1);
		check(!tt.hasTarget() && Float.isNaN(tt.distance()), "after grace the target and its stale distance are cleared");
	}

	static void combat() {
		CombatState s = new CombatState();
		Observation o = obs();
		for (int i = 0; i < 10; i++) s.tick(o);
		check(!s.inCombat(), "no target = not in combat");

		o.targetVisible = true; o.targetId = 1; o.targetDistance = 3f; o.targetInCrosshair = true;
		s.tick(o);
		check(s.inCombat(), "close visible target = in combat");
		o.targetVisible = false;
		for (int i = 0; i < CombatState.COMBAT_LINGER_TICKS; i++) s.tick(o);
		check(s.inCombat(), "combat lingers 4 s after target leaves");
		s.tick(o); s.tick(o);
		check(!s.inCombat(), "combat ends after the linger time");

		// far target (12 blocks) is visible but is not combat
		s.reset();
		o = obs(); o.targetVisible = true; o.targetId = 2; o.targetDistance = 12f;
		for (int i = 0; i < 200; i++) s.tick(o);
		check(!s.inCombat(), "visible target 12 blocks away is not combat");

		s.reset();
		check(s.session.recording && s.attack.swings() == 0 && s.tickCount() == 0, "reset clears everything and re-enables recording");
	}
}
