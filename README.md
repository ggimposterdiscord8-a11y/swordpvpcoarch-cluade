# Sword Coach (Phase 2: live observation)

Client-only Fabric mod for Minecraft **1.21.11**. It watches your own gameplay and shows what it saw.
It never automates anything: no auto-attack, no key simulation, no aim assist, no reach/physics changes,
no server packets, no mixins.

## Staying on the right side of server rules
No mod can promise you will never be punished: every server sets its own rules and some forbid ANY combat HUD.
What this mod does to keep you safe:
- **Multiplayer is OFF by default.** Live observation runs in singleplayer and only on servers you explicitly allow
  with `/sc server allow` (stored per server, `/sc server block` removes it). Check that server's rules first.
- **Read-only.** It reads your own keys, your own movement, the entity under your crosshair, and other players you
  already have a clear line of sight to in front of you. Invisible players and spectators are ignored. Nothing is
  read from the server and nothing is sent.
- **Honest numbers.** "Hit feedback" means the target's hurt animation appeared after your swing. It is client-side
  evidence, not server confirmation, and is labelled that way. Distances are approximate.

## What works
- **N** opens the HUD editor (rebindable): module tiles, presets (Min/Std/Comp/Train), drag to move, scroll to resize,
  right-click to hide. Window and modules animate in and out.
- Modules: **Vitals**, **Stats**, **Cooldown bar**, **Movement** (live animated arrow, strafe balance, jumps, stillness,
  W/S-tap patterns), **Combat** (visible target, animated distance gauge with your engagement band, swing record with
  flash on result), **Coach panel** (observer state; recommendations arrive in Phase 3).
- Settings (YACL): General, Live Coach (engagement distance, cooldown-ready level), HUD. Optional Mod Menu entry.
- Commands (`/swordcoach` or `/sc`): help, toggle, coach, panel, editor, hud reset|preset, server status|allow|block|list,
  analysis start|pause|resume|stop|status|reset, settings, status, debug, reload.

## Not built yet
Recommendations, arrows overlay, demonstrations, adaptive learning, lessons, profiles, custom saved layouts.

## Build
```
gradle build          # jar in build/libs/ (use the one WITHOUT -sources)
gradle runClient      # dev client
```
Needs JDK 21 and Gradle 9.2+. Install with Fabric API and YACL (Mod Menu optional).
GitHub Actions (`.github/workflows/main.yml`) builds it and runs the logic tests on every push.

## Tests that exist
`dev-tests/` holds plain-Java tests for the observation logic (strafing, jumps, tap patterns, swing/feedback
resolution, target grace, combat linger) and the config/preset/server-list logic. They run in CI before the build.
Not covered by any automated test: rendering, key handling, and reading values from a live game. Those need a
real client; `.github/workflows/smoke-test.yml` is an optional crash check for startup (not yet run).

## Pinned versions
| Item | Version | Note |
|---|---|---|
| Minecraft | 1.21.11 | obfuscated: `net.fabricmc.fabric-loom-remap` + official Mojang mappings |
| Loom | 1.14-SNAPSHOT (built with 1.14.10) | |
| Fabric API | 0.141.6+1.21.11 | spec said 0.141.7; unconfirmed |
| YACL | 3.8.2+1.21.11-fabric | |
| Mod Menu | 17.0.1-beta.1 | spec said 17.1.0-beta.1; unconfirmed |
