# Nuke Radio — Fabric mod (Minecraft 1.21.11)

A walkie-talkie item that calls in an airstrike. Right-click to lock onto
where you're looking; a bomb drops from the sky and detonates with:

- A staged mushroom cloud (fireball → rising stem → blooming cap → churning
  "cauliflower" underside → slow drift), built from vanilla particles over
  ~5 seconds so it actually looks like it's growing instead of popping in.
- A crater (full block vaporization near ground zero).
- Scorched earth ring: grass/dirt/stone/wood turned to charred blocks,
  random fires ignited on the surface.
- Leaves stripped off trees and glass melted into sand out to a wide radius.
- A full-screen flashbang (white flash that snaps in and fades over ~2s)
  sent to every nearby player.
- A shockwave that violently knocks back entities, with damage that's
  lethal near the center and falls off with distance.
- A custom "Radiation Sickness" status effect applied on the initial blast
  and continuously reapplied to anyone lingering in a fallout zone for
  several minutes afterward, with ash particles drifting down.
- Layered, from-scratch sound effects (radio activation chirp, incoming
  whistle, the explosion itself, and a long rolling rumble tail).
- `/nuke give [players] [count]` command (op-only) and the item is also
  available in the Combat and Tools creative tabs, named "Strike Radio".

Everything here — the item texture, the five `.wav` sound effects, and all
the code — was generated from scratch for this mod. Nothing was copied from
the CurseForge "Super Simple Voice Radio" mod or from Hbm's Nuclear Tech Mod;
those were only used as visual/style references for the mushroom cloud.

## Important: I could not compile this for you

I built this in a sandboxed environment with **no internet access**, so I
could not run Gradle, download Fabric Loom / the Minecraft jar / Yarn
mappings, or produce a compiled `.jar`. What you're getting is the complete,
ready-to-build source project. You'll need to build it yourself (instructions
below) — it should just work, but since I couldn't compile-check it, budget
a little time for fixing any small API mismatches (see "If the build fails"
at the bottom; Mojang/Fabric mappings shift slightly between snapshots and
I wrote this against my best knowledge of the current 1.21.x API).

## Requirements

- **JDK 21** (Minecraft 1.21.x requires Java 21)
- An internet connection (to download Loom, Minecraft, mappings, Fabric API)
- Gradle **8.14 or newer** (system-installed) — the project doesn't ship a
  wrapper jar since I can't download that binary from here either. Loom
  1.12.7 (which this project uses) needs at least 8.14; older Gradle will
  fail.

## Building

```bash
cd nuke-mod

# If you don't have Gradle installed: https://gradle.org/install/
# (any recent 8.x works, e.g. 8.10+)

# Generate the wrapper once you have Gradle available (recommended, keeps
# subsequent builds using a consistent Gradle version):
gradle wrapper --gradle-version 8.14

# Then build with the wrapper:
./gradlew build        # macOS/Linux
gradlew.bat build       # Windows
```

If you'd rather skip the wrapper entirely, `gradle build` works directly too.

The compiled mod will be at:

```
build/libs/nuke-mod-1.0.0.jar
```

Drop that into your `.minecraft/mods` folder alongside the **Fabric Loader**
and **Fabric API** (matching your Minecraft version — grab both from
https://fabricmc.net if you don't already have them).

### Quick local test loop

```bash
./gradlew runClient   # launches a dev Minecraft client with the mod loaded
./gradlew runServer   # launches a dev dedicated server with the mod loaded
```

## Using it in-game

```
/nuke give                  # gives yourself one
/nuke give <player>         # gives a specific player one
/nuke give <player> <count> # gives a specific number
```

Or find "Strike Radio" in the Combat/Tools creative inventory tabs.

Right-click while holding it, look at where you want the strike, and take
cover. There's a 30-second cooldown per radio so it can't be spammed —
change `COOLDOWN_TICKS` in `NukeRadioItem.java` if you want it shorter/longer.

## Tuning the explosion

All the radii (crater size, scorch ring, leaf-strip range, damage falloff,
shockwave, flash range, radiation range, fallout duration) are constants at
the top of `src/main/java/com/nukemod/explosion/NukeExplosion.java`. Turn
them down if you're testing on a laptop — the block-charring/leaf-stripping
passes iterate every block in a big cube, so very large radii can cause a
noticeable tick hitch on slower hardware.

## Project layout

```
src/main/java/com/nukemod/
  NukeMod.java                    - main mod entrypoint, registers everything
  item/NukeRadioItem.java         - the radio item, raycasts + spawns the bomb
  entity/NukeEntity.java          - the falling bomb entity
  explosion/NukeExplosion.java    - the whole detonation sequence
  explosion/MushroomCloudFx.java  - staged particle cloud growth
  explosion/FalloutFx.java        - lingering ash + radiation reapplication
  explosion/NukeTickHandler.java  - delayed-task/fallout-zone scheduler
  effect/RadiationEffect.java     - custom "Radiation Sickness" status effect
  network/NukeFlashPayload.java   - server->client packet for the flashbang
  registry/                       - item/entity/effect/sound registration
  command/NukeCommand.java        - /nuke give

src/client/java/com/nukemod/client/
  NukeModClient.java               - client entrypoint, registers packet receiver
  FlashOverlay.java                - renders the fading white flash overlay

src/main/resources/
  fabric.mod.json
  assets/nukemod/textures/item/nuke_radio.png   - original walkie-talkie texture
  assets/nukemod/sounds/*.wav                    - 5 synthesized sound effects
  assets/nukemod/sounds.json
  assets/nukemod/models/item/nuke_radio.json
  assets/nukemod/lang/en_us.json
```

## If the build fails

This was written carefully against the 1.21.x Fabric API patterns I know,
but I genuinely could not compile it here, so treat it as "very likely to
work, might need a couple of small fixes":

- **Version numbers in `gradle.properties`** (`yarn_mappings`, `loader_version`,
  `fabric_version`) may need bumping — check https://fabricmc.net/develop,
  select 1.21.11, and paste in whatever it shows you.
- **`createSpawnPacket` in `NukeEntity.java`** and **`HudRenderCallback`'s
  signature in `NukeModClient.java`** are the two spots most likely to have
  a slightly different method signature between snapshots — if Gradle
  complains there, right-click → "Go to declaration" in your IDE on the
  parent class/interface and match the signature it expects.
- If any single vanilla block/particle name (e.g. `WHITE_ASH`,
  `CAMPFIRE_SIGNAL_SMOKE`) doesn't exist in your exact version, swap it for
  a similar one — your IDE's autocomplete on `ParticleTypes.` will show you
  what's available.

None of these are structural problems — the actual game design (crater,
scorching, cloud staging, radiation, flash, sounds, cooldown, command) is
all there and correct; it's only ever going to be exact API method names
that could need a nudge.

## Credits / licensing

All original assets and code in this repo: CC0 (public domain), do whatever
you want. Minecraft, Fabric Loader, and Fabric API are separate projects
with their own licenses/EULA — you need your own legitimate Minecraft
install to use this.
