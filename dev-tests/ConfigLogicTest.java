import com.swordcoach.config.*;
import java.util.*;

public class ConfigLogicTest {
	static int fails = 0;
	static void check(boolean ok, String name) { System.out.println((ok ? "PASS " : "FAIL ") + name); if (!ok) fails++; }

	public static void main(String[] a) {
		SwordCoachConfig c = new SwordCoachConfig();
		check(c.modules.keySet().containsAll(ModuleIds.ALL) && ModuleIds.ALL.size() == 6, "defaults contain all 6 modules");

		c.modules = null; c.cornerRadius = 99; c.backgroundOpacityPercent = -5; c.accentRgb = 0x12FFFFFF;
		c.sanitize();
		check(c.modules.size() == ModuleIds.ALL.size(), "null module map rebuilt");
		check(c.cornerRadius == 8 && c.backgroundOpacityPercent == 10, "global values clamped");
		check(c.accentRgb == 0xFFFFFF, "accent masked to RGB");

		c.layout(ModuleIds.STATS).cx = Float.NaN; c.layout(ModuleIds.STATS).cy = 7f; c.layout(ModuleIds.STATS).scalePercent = 1000;
		c.sanitize();
		ModuleLayout s = c.layout(ModuleIds.STATS);
		check(s.cx == 0.5f && s.cy == 1f && s.scalePercent == 200, "NaN/out-of-range layout repaired");

		c.modules.put(ModuleIds.VITALS, null);
		c.sanitize();
		check(c.layout(ModuleIds.VITALS) != null && c.layout(ModuleIds.VITALS).enabled, "null module entry replaced by default");

		// fair-play fields
		c.allowedServers = new ArrayList<>(Arrays.asList("  Play.Example.COM ", "play.example.com", null, "", "b.net"));
		c.sanitize();
		check(c.allowedServers.equals(List.of("play.example.com", "b.net")), "server list trimmed, lower-cased, de-duplicated, nulls dropped");
		c.allowedServers = null; c.sanitize();
		check(c.allowedServers != null && c.allowedServers.isEmpty(), "null server list becomes empty (nothing allowed)");
		check(c.allowSingleplayer, "singleplayer allowed by default");
		check(new SwordCoachConfig().allowedServers.isEmpty(), "NO multiplayer server is allowed by default");

		c.engageMin = 5f; c.engageMax = 1f; c.cooldownReadyPercent = 5;
		c.sanitize();
		check(c.engageMax >= c.engageMin + 0.2f - 1e-6 && c.cooldownReadyPercent == 50, "engage band ordered, cooldown threshold clamped");
		c.engageMin = Float.NaN; c.sanitize();
		check(!Float.isNaN(c.engageMin), "NaN threshold repaired");

		// presets
		Presets.apply(c, Preset.MINIMAL);
		boolean minimalOk = c.layout(ModuleIds.COACH_PANEL).enabled && c.layout(ModuleIds.COOLDOWN_BAR).enabled;
		for (String id : List.of(ModuleIds.VITALS, ModuleIds.STATS, ModuleIds.MOVEMENT, ModuleIds.COMBAT)) minimalOk &= !c.layout(id).enabled;
		check(minimalOk, "MINIMAL = coach panel + cooldown bar only");
		Presets.apply(c, Preset.COMPETITIVE);
		check(!c.layout(ModuleIds.VITALS).enabled && c.layout(ModuleIds.COMBAT).enabled && c.layout(ModuleIds.COACH_PANEL).scalePercent == 85, "COMPETITIVE: compact, combat on, vitals off");
		Presets.apply(c, Preset.TRAINING);
		check(c.layout(ModuleIds.COACH_PANEL).scalePercent == 120 && c.layout(ModuleIds.VITALS).enabled, "TRAINING: larger panel, everything on");
		Presets.apply(c, Preset.STANDARD);
		boolean allOn = true; for (String id : ModuleIds.ALL) allOn &= c.layout(id).enabled && c.layout(id).scalePercent == 100;
		check(allOn, "STANDARD restores everything");

		c.allowedServers = new ArrayList<>(List.of("x.net")); c.accentRgb = 0x112233;
		Presets.apply(c, Preset.MINIMAL);
		check(c.allowedServers.contains("x.net") && c.accentRgb == 0x112233, "presets never touch the allowed-server list or colours");

		boolean inside = true;
		for (String id : ModuleIds.ALL) { ModuleLayout l = Presets.defaultLayout(id); inside &= l.cx >= 0 && l.cx <= 1 && l.cy >= 0 && l.cy <= 1; }
		check(inside, "default centres within 0..1");
		check(Preset.valueOf("STANDARD").id().equals("standard"), "preset id() lowercase for commands");
		System.out.println(fails == 0 ? "ALL CONFIG TESTS PASSED" : fails + " FAILED");
		System.exit(fails == 0 ? 0 : 1);
	}
}
