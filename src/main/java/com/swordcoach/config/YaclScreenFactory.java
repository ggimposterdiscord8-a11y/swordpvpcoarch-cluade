package com.swordcoach.config;

import com.swordcoach.hud.HudEditorScreen;
import com.swordcoach.hud.HudModule;
import com.swordcoach.hud.HudModules;
import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.api.controller.FloatSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.awt.Color;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Builds the YACL settings screen. Only referenced from commands, the editor and the optional Mod Menu entrypoint. */
public final class YaclScreenFactory {
	private YaclScreenFactory() {}

	public static Screen create(Screen parent) {
		SwordCoachConfig d = new SwordCoachConfig(); // defaults for the per-option reset buttons

		ConfigCategory general = ConfigCategory.createBuilder()
				.name(Component.literal("General"))
				.option(bool("Enable mod", "Master switch. When off, nothing is drawn or analysed.",
						d.modEnabled, () -> ConfigManager.get().modEnabled, v -> ConfigManager.get().modEnabled = v))
				.option(bool("Enable live coach", "Live coaching during fights. (The coaching engine arrives in a later phase.)",
						d.liveCoachEnabled, () -> ConfigManager.get().liveCoachEnabled, v -> ConfigManager.get().liveCoachEnabled = v))
				.option(bool("Debug logging", "Write extra diagnostic lines to the game log.",
						d.debugLogging, () -> ConfigManager.get().debugLogging, v -> ConfigManager.get().debugLogging = v))
				.build();

		ConfigCategory liveCoach = ConfigCategory.createBuilder()
				.name(Component.literal("Live Coach"))
				.option(bool("Allow in singleplayer", "Run live observation in singleplayer worlds. On multiplayer servers it only runs on servers you allow with /swordcoach server allow.",
						d.allowSingleplayer, () -> ConfigManager.get().allowSingleplayer, v -> ConfigManager.get().allowSingleplayer = v))
				.option(floatSlider("Engagement distance: min", "Closest distance (blocks, approximate) you consider a good fighting range. Servers differ; set what suits yours.",
						d.engageMin, 0.5f, 6f, 0.1f, () -> ConfigManager.get().engageMin, v -> ConfigManager.get().engageMin = v))
				.option(floatSlider("Engagement distance: max", "Farthest distance (blocks, approximate) you consider a good fighting range.",
						d.engageMax, 1f, 8f, 0.1f, () -> ConfigManager.get().engageMax, v -> ConfigManager.get().engageMax = v))
				.option(slider("Cooldown counts as ready at", "Attack cooldown level at which a swing is NOT counted as early.",
						d.cooldownReadyPercent, 50, 100, 5, "%", () -> ConfigManager.get().cooldownReadyPercent, v -> ConfigManager.get().cooldownReadyPercent = v))
				.build();

		ConfigCategory.Builder hud = ConfigCategory.createBuilder()
				.name(Component.literal("HUD"))
				.option(ButtonOption.createBuilder()
						.name(Component.literal("Open HUD editor"))
						.description(OptionDescription.of(Component.literal("Drag, resize and toggle HUD modules. Also opened with the N key.")))
						.text(Component.literal("Open"))
						.action((screen, option) -> Minecraft.getInstance().setScreen(new HudEditorScreen(screen)))
						.build())
				.option(Option.<Color>createBuilder()
						.name(Component.literal("Accent color"))
						.description(OptionDescription.of(Component.literal("Colour of titles, accent lines and the selection outline.")))
						.binding(new Color(d.accentRgb), () -> new Color(ConfigManager.get().accentRgb), c -> ConfigManager.get().accentRgb = c.getRGB() & 0xFFFFFF)
						.controller(o -> ColorControllerBuilder.create(o).allowAlpha(false))
						.build())
				.option(slider("Background opacity", "Opacity of module backgrounds.",
						d.backgroundOpacityPercent, 10, 100, 5, "%", () -> ConfigManager.get().backgroundOpacityPercent, v -> ConfigManager.get().backgroundOpacityPercent = v))
				.option(slider("Corner radius", "Roundness of module corners.",
						d.cornerRadius, 0, 8, 1, " px", () -> ConfigManager.get().cornerRadius, v -> ConfigManager.get().cornerRadius = v));
		for (HudModule m : HudModules.ALL) {
			hud.option(bool("Show " + m.title, m.description,
					true, () -> ConfigManager.get().layout(m.id).enabled, v -> ConfigManager.get().layout(m.id).enabled = v));
		}

		return YetAnotherConfigLib.createBuilder()
				.title(Component.literal("Sword Coach"))
				.category(general)
				.category(liveCoach)
				.category(hud.build())
				.save(() -> {
					ConfigManager.get().sanitize();
					ConfigManager.save();
				})
				.build()
				.generateScreen(parent);
	}

	private static Option<Boolean> bool(String name, String desc, boolean def, Supplier<Boolean> get, Consumer<Boolean> set) {
		return Option.<Boolean>createBuilder()
				.name(Component.literal(name))
				.description(OptionDescription.of(Component.literal(desc)))
				.binding(def, get, set)
				.controller(TickBoxControllerBuilder::create)
				.build();
	}

	private static Option<Float> floatSlider(String name, String desc, float def, float min, float max, float step,
											Supplier<Float> get, Consumer<Float> set) {
		return Option.<Float>createBuilder()
				.name(Component.literal(name))
				.description(OptionDescription.of(Component.literal(desc)))
				.binding(def, get, set)
				.controller(o -> FloatSliderControllerBuilder.create(o)
						.range(min, max)
						.step(step)
						.formatValue(v -> Component.literal(String.format(java.util.Locale.ROOT, "%.1f blocks", v))))
				.build();
	}

	private static Option<Integer> slider(String name, String desc, int def, int min, int max, int step, String unit,
										  Supplier<Integer> get, Consumer<Integer> set) {
		return Option.<Integer>createBuilder()
				.name(Component.literal(name))
				.description(OptionDescription.of(Component.literal(desc)))
				.binding(def, get, set)
				.controller(o -> IntegerSliderControllerBuilder.create(o)
						.range(min, max)
						.step(step)
						.formatValue(v -> Component.literal(v + unit)))
				.build();
	}
}
