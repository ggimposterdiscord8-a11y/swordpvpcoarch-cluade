package com.swordcoach.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.swordcoach.combat.FairPlay;
import com.swordcoach.combat.Observer;
import com.swordcoach.combat.core.CombatState;
import com.swordcoach.config.ConfigManager;
import com.swordcoach.config.ModuleIds;
import com.swordcoach.config.Preset;
import com.swordcoach.config.Presets;
import com.swordcoach.config.SwordCoachConfig;
import com.swordcoach.config.YaclScreenFactory;
import com.swordcoach.hud.HudEditorScreen;
import com.swordcoach.hud.HudRenderer;
import com.swordcoach.util.ScreenOpener;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * /swordcoach and /sc. Fabric's client command API executes these locally; they are never sent to the server.
 * Implemented so far: help, toggle, coach, panel, editor, hud, server, analysis, settings, status, debug, reload.
 */
public final class CommandManager {
	private CommandManager() {}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			dispatcher.register(build("swordcoach"));
			dispatcher.register(build("sc"));
		});
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
		return ClientCommandManager.literal(name);
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> build(String root) {
		LiteralArgumentBuilder<FabricClientCommandSource> presetNode = literal("preset");
		for (Preset p : Preset.values()) {
			presetNode.then(literal(p.id()).executes(ctx -> {
				set(c -> Presets.apply(c, p));
				return say(ctx.getSource(), "HUD preset applied: " + p.id());
			}));
		}

		return literal(root)
				.executes(ctx -> help(ctx.getSource()))
				.then(literal("help").executes(ctx -> help(ctx.getSource())))
				.then(literal("toggle").executes(ctx -> {
					boolean now = !ConfigManager.get().modEnabled;
					set(c -> c.modEnabled = now);
					return say(ctx.getSource(), "Mod " + (now ? "enabled" : "disabled"));
				}))
				.then(literal("coach")
						.then(literal("on").executes(ctx -> {
							set(c -> c.liveCoachEnabled = true);
							return say(ctx.getSource(), "Live coach enabled");
						}))
						.then(literal("off").executes(ctx -> {
							set(c -> c.liveCoachEnabled = false);
							return say(ctx.getSource(), "Live coach disabled");
						})))
				.then(literal("panel")
						.then(literal("show").executes(ctx -> {
							set(c -> c.layout(ModuleIds.COACH_PANEL).enabled = true);
							return say(ctx.getSource(), "Coach panel shown");
						}))
						.then(literal("hide").executes(ctx -> {
							set(c -> c.layout(ModuleIds.COACH_PANEL).enabled = false);
							return say(ctx.getSource(), "Coach panel hidden");
						})))
				.then(literal("hud")
						.then(literal("reset").executes(ctx -> {
							set(c -> Presets.apply(c, Preset.STANDARD));
							return say(ctx.getSource(), "HUD layout reset");
						}))
						.then(presetNode))
				.then(literal("server")
						.then(literal("status").executes(ctx -> say(ctx.getSource(), "Server: " + FairPlay.describe(Minecraft.getInstance()))))
						.then(literal("allow").executes(ctx -> serverAllow(ctx.getSource())))
						.then(literal("block").executes(ctx -> serverBlock(ctx.getSource())))
						.then(literal("list").executes(ctx -> serverList(ctx.getSource()))))
				.then(literal("analysis")
						.then(literal("start").executes(ctx -> {
							Observer.state().reset();
							say(ctx.getSource(), "New analysis session started");
							return Command.SINGLE_SUCCESS;
						}))
						.then(literal("pause").executes(ctx -> {
							Observer.state().session.recording = false;
							return say(ctx.getSource(), "Analysis paused");
						}))
						.then(literal("resume").executes(ctx -> {
							Observer.state().session.recording = true;
							return say(ctx.getSource(), "Analysis resumed");
						}))
						.then(literal("stop").executes(ctx -> {
							analysisStatus(ctx.getSource());
							Observer.state().session.recording = false;
							return say(ctx.getSource(), "Session finished (paused). /sc analysis start begins a new one.");
						}))
						.then(literal("status").executes(ctx -> analysisStatus(ctx.getSource())))
						.then(literal("reset")
								.executes(ctx -> say(ctx.getSource(), "This clears this session's numbers. Run /swordcoach analysis reset confirm to proceed."))
								.then(literal("confirm").executes(ctx -> {
									Observer.state().reset();
									return say(ctx.getSource(), "Session statistics reset");
								}))))
				.then(literal("editor").executes(ctx -> {
					ScreenOpener.request(parent -> new HudEditorScreen(parent));
					return Command.SINGLE_SUCCESS;
				}))
				.then(literal("settings").executes(ctx -> {
					ScreenOpener.request(YaclScreenFactory::create);
					return Command.SINGLE_SUCCESS;
				}))
				.then(literal("status").executes(ctx -> status(ctx.getSource())))
				.then(literal("debug").executes(ctx -> {
					boolean now = !ConfigManager.get().debugLogging;
					set(c -> c.debugLogging = now);
					return say(ctx.getSource(), "Debug logging " + (now ? "on (observer writes a line per second to the game log)" : "off"));
				}))
				.then(literal("reload").executes(ctx -> {
					ConfigManager.load();
					HudRenderer.resetFailure();
					return say(ctx.getSource(), "Configuration reloaded");
				}));
	}

	// ---------------------------------------------------------------- server rules

	private static int serverAllow(FabricClientCommandSource src) {
		String key = FairPlay.serverKey(Minecraft.getInstance());
		if (key == null) return say(src, "You are in singleplayer, so there is no server to allow. Singleplayer coaching is "
				+ (ConfigManager.get().allowSingleplayer ? "already on." : "off in Settings > Live Coach."));
		set(c -> { if (!c.allowedServers.contains(key)) c.allowedServers.add(key); });
		say(src, "Live coaching enabled for " + key);
		src.sendFeedback(Component.literal("  You are responsible for checking that this server allows combat-assist HUDs. "
				+ "This mod only reads what your own client already knows and never acts for you, but it cannot know a server's rules, "
				+ "and no mod can guarantee you will not be punished by one.").withStyle(ChatFormatting.YELLOW));
		return Command.SINGLE_SUCCESS;
	}

	private static int serverBlock(FabricClientCommandSource src) {
		String key = FairPlay.serverKey(Minecraft.getInstance());
		if (key == null) return say(src, "You are in singleplayer. Use /sc coach off to stop coaching.");
		set(c -> c.allowedServers.remove(key));
		Observer.reset();
		return say(src, "Live coaching disabled for " + key);
	}

	private static int serverList(FabricClientCommandSource src) {
		SwordCoachConfig c = ConfigManager.get();
		say(src, "Allowed servers (" + c.allowedServers.size() + "):");
		for (String s : c.allowedServers) src.sendFeedback(Component.literal("  " + s).withStyle(ChatFormatting.GRAY));
		if (c.allowedServers.isEmpty()) src.sendFeedback(Component.literal("  (none - live coaching is off on every multiplayer server)").withStyle(ChatFormatting.GRAY));
		return Command.SINGLE_SUCCESS;
	}

	// ---------------------------------------------------------------- analysis / status

	private static int analysisStatus(FabricClientCommandSource src) {
		CombatState s = Observer.state();
		String paused = Observer.pausedReason();
		say(src, "Analysis: " + (paused == null ? "observing" : "paused (" + paused + ")"));
		gray(src, String.format(Locale.ROOT, "  Combat time %.0fs | avg distance %s | still in combat %.0fs",
				s.session.combatSeconds(),
				Float.isNaN(s.session.averageDistance()) ? "n/a" : String.format(Locale.ROOT, "~%.1f blocks", s.session.averageDistance()),
				s.session.stillCombatSeconds()));
		gray(src, "  Swings " + s.attack.swings() + " (early " + s.attack.earlySwings() + ", at nothing " + s.attack.noTargetSwings() + ")");
		gray(src, "  Hit feedback seen " + s.attack.hitFeedback() + " | unconfirmed " + s.attack.unconfirmed()
				+ "  (feedback = target hurt animation seen after your swing; NOT server-confirmed)");
		gray(src, "  Last 5s: strafe L " + s.movement.leftTicks() + " / R " + s.movement.rightTicks() + " ticks, jumps "
				+ s.movement.jumpsInWindow() + " | W-tap patterns " + s.movement.wTaps() + ", S-tap patterns " + s.movement.sTaps());
		return Command.SINGLE_SUCCESS;
	}

	private static int status(FabricClientCommandSource src) {
		SwordCoachConfig c = ConfigManager.get();
		say(src, "Status");
		gray(src, "  Mod: " + onOff(c.modEnabled) + " | Live coach: " + onOff(c.liveCoachEnabled) + " | Debug: " + onOff(c.debugLogging));
		gray(src, "  Server: " + FairPlay.describe(Minecraft.getInstance()));
		String paused = Observer.pausedReason();
		gray(src, "  Observer: " + (paused == null ? "running" : "paused (" + paused + ")"));
		StringBuilder mods = new StringBuilder("  Modules: ");
		for (String id : ModuleIds.ALL) mods.append(id).append('=').append(onOff(c.layout(id).enabled)).append(' ');
		gray(src, mods.toString().trim());
		gray(src, "  Build: Phase 2 (live observation; recommendations come in Phase 3)");
		return Command.SINGLE_SUCCESS;
	}

	private static void gray(FabricClientCommandSource src, String msg) {
		src.sendFeedback(Component.literal(msg).withStyle(ChatFormatting.GRAY));
	}

	private static void set(Consumer<SwordCoachConfig> change) {
		ConfigManager.update(change);
	}

	private static int help(FabricClientCommandSource src) {
		say(src, "Press N to open the HUD editor. Commands (/sc is an alias):");
		String[] lines = {
				"help - this list",
				"toggle - enable/disable the whole mod",
				"coach on|off - live coaching",
				"panel show|hide - the coach panel module",
				"editor - open the HUD editor (same as N)",
				"hud reset | hud preset minimal|standard|competitive|training",
				"server status|allow|block|list - per-server live coaching",
				"analysis start|pause|resume|stop|status|reset - analysis session",
				"settings - open the settings screen",
				"status - show current state",
				"debug - toggle diagnostic logging",
				"reload - reload config from disk"
		};
		for (String l : lines) gray(src, "  /swordcoach " + l);
		return Command.SINGLE_SUCCESS;
	}

	private static String onOff(boolean b) {
		return b ? "on" : "off";
	}

	private static int say(FabricClientCommandSource src, String msg) {
		src.sendFeedback(Component.literal("[Sword Coach] ").withStyle(ChatFormatting.AQUA).append(Component.literal(msg)));
		return Command.SINGLE_SUCCESS;
	}
}
