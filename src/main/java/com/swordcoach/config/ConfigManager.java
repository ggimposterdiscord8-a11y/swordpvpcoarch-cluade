package com.swordcoach.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.swordcoach.SwordCoachClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Consumer;

/** Loads/saves config/swordcoach.json. Malformed files are quarantined, never crash the game. */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static volatile SwordCoachConfig config = new SwordCoachConfig();

	private ConfigManager() {}

	public static SwordCoachConfig get() {
		return config;
	}

	public static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("swordcoach.json");
	}

	/** Mutate + save in one step (commands, presets; infrequent so no debouncing needed). */
	public static void update(Consumer<SwordCoachConfig> change) {
		change.accept(config);
		config.sanitize();
		save();
	}

	public static synchronized void load() {
		Path file = path();
		if (!Files.exists(file)) {
			config = new SwordCoachConfig();
			save();
			return;
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			SwordCoachConfig loaded = GSON.fromJson(reader, SwordCoachConfig.class);
			if (loaded == null) throw new IOException("config file is empty");
			loaded.sanitize();
			config = loaded;
		} catch (IOException | RuntimeException e) { // RuntimeException covers Gson's JsonParseException
			SwordCoachClient.LOGGER.error("Config unreadable ({}); quarantining it and using defaults", e.toString());
			quarantine(file);
			config = new SwordCoachConfig();
			save();
		}
	}

	public static synchronized void save() {
		Path file = path();
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		try {
			Files.createDirectories(file.getParent());
			try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
				GSON.toJson(config, writer);
			}
			try {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			SwordCoachClient.LOGGER.error("Could not save config", e);
		}
	}

	private static void quarantine(Path file) {
		try {
			Path broken = file.resolveSibling(file.getFileName() + ".broken-" + System.currentTimeMillis());
			Files.move(file, broken, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			SwordCoachClient.LOGGER.error("Could not quarantine broken config", e);
		}
	}
}
