package com.swordcoach.combat;

import com.swordcoach.SwordCoachClient;
import com.swordcoach.combat.core.CombatState;
import com.swordcoach.combat.core.Observation;
import com.swordcoach.combat.core.InputFrame;
import com.swordcoach.config.ConfigManager;
import com.swordcoach.config.SwordCoachConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Reads LOCAL client state once per client tick and feeds the pure-Java trackers.
 * Read-only by design: no packets, no input injection, nothing the client does not already know.
 * Target = the entity under your crosshair, or the nearest other player in front of you that you have
 * line of sight to. Invisible players and spectators are never considered.
 */
public final class Observer {
	private static final CombatState STATE = new CombatState();
	private static final Observation OBS = new Observation(); // reused every tick (no allocation)
	private static final double MAX_SCAN_DIST_SQ = 12.0 * 12.0;
	private static final double MIN_VIEW_DOT = 0.34; // ~70 degrees around where you look

	private static String pausedReason = "no world";
	private static boolean noticeShown;

	private Observer() {}

	public static CombatState state() { return STATE; }

	/** null while observing; otherwise a short human-readable reason why it is paused. */
	public static String pausedReason() { return pausedReason; }

	public static void reset() {
		STATE.reset();
		pausedReason = "no world";
		noticeShown = false;
	}

	public static void tick(Minecraft mc) {
		SwordCoachConfig cfg = ConfigManager.get();
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null) { pausedReason = "no world"; return; }
		if (!cfg.modEnabled) { pausedReason = "mod disabled"; return; }
		if (!cfg.liveCoachEnabled) { pausedReason = "live coach off"; return; }
		if (!FairPlay.coachingAllowed(mc)) {
			pausedReason = FairPlay.serverKey(mc) == null ? "disabled in settings" : "server not allowed";
			showNoticeOnce(mc, p);
			return;
		}
		if (!STATE.session.recording) { pausedReason = "analysis paused"; return; }
		if (mc.isPaused()) return; // game paused: keep the last values, don't count time
		pausedReason = null;

		Options opt = mc.options;
		InputFrame f = OBS.input;
		f.forward = opt.keyUp.isDown();
		f.back = opt.keyDown.isDown();
		f.left = opt.keyLeft.isDown();
		f.right = opt.keyRight.isDown();
		f.jump = opt.keyJump.isDown();
		f.sprinting = p.isSprinting();
		f.onGround = p.onGround();
		Vec3 v = p.getDeltaMovement();
		f.speedBps = (float) Math.sqrt(v.x * v.x + v.z * v.z) * 20f;

		OBS.attackDown = opt.keyAttack.isDown(); // read only; the click is never consumed or generated
		OBS.cooldown = Math.min(1f, p.getAttackStrengthScale(0f));
		OBS.readyThreshold = cfg.cooldownReadyPercent / 100f;

		resolveTarget(mc, p);

		OBS.pendingTargetHurtTime = -1;
		int pid = STATE.attack.pendingTargetId();
		if (pid >= 0 && mc.level.getEntity(pid) instanceof LivingEntity pending) OBS.pendingTargetHurtTime = pending.hurtTime;

		STATE.tick(OBS);

		if (cfg.debugLogging && STATE.tickCount() % 20 == 0) {
			SwordCoachClient.LOGGER.info("[observe] combat={} target={} dist={} swings={} feedback={} unconfirmed={} L/R={}/{} jumps={}",
					STATE.inCombat(), STATE.target.name(), STATE.target.distance(), STATE.attack.swings(),
					STATE.attack.hitFeedback(), STATE.attack.unconfirmed(), STATE.movement.leftTicks(),
					STATE.movement.rightTicks(), STATE.movement.jumpsInWindow());
		}
	}

	private static void resolveTarget(Minecraft mc, LocalPlayer p) {
		OBS.targetVisible = false;
		OBS.targetInCrosshair = false;
		OBS.targetId = -1;
		OBS.targetName = null;
		OBS.targetDistance = Float.NaN;
		OBS.crosshairTargetHurtTime = 0;

		HitResult hr = mc.hitResult;
		if (hr instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity le && le != p && !le.isSpectator()) {
			OBS.targetVisible = true;
			OBS.targetInCrosshair = true;
			OBS.targetId = le.getId();
			OBS.targetName = le.getName().getString();
			OBS.targetDistance = p.distanceTo(le);
			OBS.crosshairTargetHurtTime = le.hurtTime;
			return;
		}

		// Nothing under the crosshair: nearest OTHER PLAYER in front of you with a clear line of sight.
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getLookAngle();
		double best = MAX_SCAN_DIST_SQ;
		AbstractClientPlayer chosen = null;
		for (AbstractClientPlayer other : mc.level.players()) {
			if (other == p || other.isSpectator() || other.isInvisible()) continue;
			double d2 = p.distanceToSqr(other);
			if (d2 >= best) continue;
			Vec3 to = other.getEyePosition().subtract(eye).normalize();
			if (to.dot(look) < MIN_VIEW_DOT) continue;
			if (!p.hasLineOfSight(other)) continue;
			best = d2;
			chosen = other;
		}
		if (chosen != null) {
			OBS.targetVisible = true;
			OBS.targetId = chosen.getId();
			OBS.targetName = chosen.getName().getString();
			OBS.targetDistance = (float) Math.sqrt(best);
		}
	}

	private static void showNoticeOnce(Minecraft mc, LocalPlayer p) {
		if (noticeShown || FairPlay.serverKey(mc) == null) return;
		noticeShown = true;
		p.displayClientMessage(Component.literal("[Sword Coach] Live coaching is OFF on this server. Check the server's rules first; "
				+ "if combat-assist HUDs are allowed, enable it with /swordcoach server allow"), false);
	}
}
