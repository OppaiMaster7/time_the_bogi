# Playtime Tracker

A client-side Minecraft **Fabric** mod for **Minecraft 26.2** that tracks how
long you actually play.

## What it tracks

Every millisecond falls into exactly one of four buckets, so they always add up:

| Bucket | Meaning |
|---|---|
| **Active** | In a world, playing |
| **AFK** | In a world, but no input for longer than the AFK threshold |
| **In menus** | In a world with a screen open (inventory, pause, a chest...) |
| **Title screen** | Not in a world at all — main menu, world list, options |

On top of that it keeps your session time, today's time, longest session,
session count, first/last played dates, and a **per-world breakdown** so you can
see which save or server ate your week.

Time is measured against the wall clock rather than by counting ticks, so lag
and a throttled background window don't skew it. Gaps longer than 10 seconds
(sleep, hibernate) are capped so a closed laptop doesn't count as playtime.

## Using it

- **Playtime button** on the title screen, the pause menu, and the options screen
- **F6** toggles the corner overlay (rebindable in Controls)
- **Open playtime stats** is a second, unbound keybind if you want a hotkey for the screen
- **Settings...** on the stats screen — three pages covering time format, overlay
  position/scale/opacity/contents, AFK threshold, autosave interval, and which
  menus get the button

Time format options: compact (`3d 4h 12m`), full (with seconds), verbose
(`3 days, 4 hours`), clock (`76:12:33`), hours+minutes, hours, minutes, or
seconds.

Data lives in `.minecraft/config/playtime/` as `stats.json` and `config.json`.
Writes go to a temp file and get moved into place, so a crash can't truncate
them; a corrupt file is renamed `.broken` rather than silently discarded.

## Versions

| Thing | Version |
|---|---|
| Minecraft | 26.2 |
| Fabric Loader | 0.19.3 |
| Fabric API | 0.157.0+26.2 |
| Loom (build plugin) | 1.17-SNAPSHOT |
| Gradle | 9.5.1 (via wrapper) |
| Java | **25** (required) |

All of these live in `gradle.properties` — change them there, not in `build.gradle`.

## Requirements

Java **25** JDK. Nothing else needs installing; the Gradle wrapper (`gradlew.bat`)
downloads Gradle itself on first run.

## Common commands

Run these from this folder in PowerShell:

```powershell
.\gradlew.bat build        # compile + produce the mod jar
.\gradlew.bat runClient    # launch Minecraft with the mod loaded
```

The built mod jar lands in `build\libs\`. The one **without** `-sources` is the
one you drop into a real `.minecraft\mods` folder. You also need Fabric API
installed alongside it.

There is no `runServer` worth using here — the mod is client-only
(`"environment": "client"`), so a dedicated server simply won't load it.

## Layout

```
src/client/java/com/bogdan/playtime/
  PlaytimeClient.java          <- entrypoint: config load, events, keybinds, registration
  tracking/PlaytimeTracker.java <- the per-tick state machine (the heart of the mod)
  tracking/PlaytimeStats.java   <- persisted numbers
  tracking/WorldStats.java      <- per-world numbers
  tracking/Activity.java        <- which bucket a tick counts toward
  config/PlaytimeConfig.java    <- every user setting
  config/TimeFormat.java        <- duration display styles
  config/HudCorner.java         <- overlay anchoring
  gui/PlaytimeScreen.java       <- the stats screen
  gui/PlaytimeSettingsScreen.java <- the settings pages
  gui/PlaytimeHud.java          <- the corner overlay
  gui/MenuButtons.java          <- injects the button into vanilla menus
  storage/JsonStore.java        <- atomic Gson read/write
  util/TimeFormatter.java       <- duration -> string
src/main/resources/fabric.mod.json          <- mod metadata
src/main/resources/assets/playtime/lang/    <- text shown in-game
```

Everything is in `src/client` because the mod is client-only. The split between
`src/main` and `src/client` is enforced at build time — that's deliberate, it
stops client-only code from crashing dedicated servers.

There are **no mixins**. Everything is done through Fabric API events, which is
far less likely to break on a Minecraft update.

## A note on mappings

Minecraft's code ships obfuscated, so modding needs "mappings" to get readable
names. Older Fabric tutorials tell you to use **Yarn** — that is now out of date.
Yarn was deprecated and stops at Minecraft 1.21.11. From 26.1 onward Fabric uses
**Mojang's official mappings**, which this project uses automatically. There is no
`mappings` line in `build.gradle` and that is correct.

This means most Fabric tutorials written before 2026 will not match this project.
See [`docs/api-notes-26.2.md`](docs/api-notes-26.2.md) for the specific renames
that bit during development.

## Docs

- Fabric docs: https://docs.fabricmc.net/
- Version reference: https://fabricmc.net/develop
- Fabric API sources: https://github.com/FabricMC/fabric
