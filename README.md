# All the Sculk

**One sculk dimension for three sculk mods.** All the Sculk is a Forge 1.20.1 compatibility mod that makes Deeper and
Darker's **Otherside** the single sculk dimension of survival, shared by **Deeper and Darker**, **Call from the Depths**
and **Arda's Sculks**. Install it alongside them and create a normal world: no data pack, commands, config edits or
world preset needed.

## Features

- **One entrance.** Call from the Depths' **Depths key** is crafted from one ingredient of each mod: a **Sculk Piece**
  (Ancient City chests), the **Heart of the Deep** (every Warden drops one) and an **Echo Shard Fragment** (split an
  echo shard). It lights an Ancient City's reinforced deepslate frame and is not used up. Call's and Arda's own
  dimensions are removed, and Arda's portal igniter is retired.
- **Reliable returns.** Each player goes home through the portal they came in by, to the city they left from, even
  when another city is closer. Exits are never built in lava, acid or a boss arena.
- **One landscape.** All 21 biomes of the three mods share the Otherside, interleaved by temperature and moisture, so
  every expedition crosses between authors. Each biome covers 3.5-8.3% of the map, and on every tested seed all of
  them were found within about 750 blocks of the origin.
- **Landmarks from all three authors**, settled onto cave floors: Deeper and Darker's Ancient Temple; Call's
  citadels, libraries, prisons, aqueducts, towers, villages and boss arenas; Arda's temples, outposts and boss arenas.
- **Seven independent bosses.** Any one can be your first. None needs another's drop.
- **Renewable bosses.** Fight every boss again, as often as you like, each in its own way: refill a key with kills,
  temper one in a blast furnace, attune one in darkness, regrow an arena core with catalysts and experience, with
  trophies and a vigil, or with radioactive fuel, or lure a Stalker into a temple vase.
- **One soundtrack.** A music director mixes Deeper and Darker, Call from the Depths and vanilla's Deep Dark music into
  habitat playlists, levels their loudness, fades at borders, and gives every boss a theme.
- **Fewer duplicates.** One kind of ore per mineral in ordinary Otherside rock; distinct materials and every wood are
  kept. Tooltips explain look-alikes such as the two "Sculk Bone" items.
- **JEI support** (optional): portal, boss encounter, boss renewal and material equalization categories, and info pages.
- **An advancement tab** that walks you from the first ingredient through every boss.
- **Server-friendly.** Per-player portal links, double-summon protection, every amount configurable, operator
  diagnostics (`/allthesculk status`), and data-pack overrides for pack makers.
- **Optional integrations (`0.3.0`).** Auto-activating compatibility bridges for 14 Forge 1.20.1 Deeper and Darker
  add-ons and independent Deep Dark / Warden systems (Dungeons And Villages, Resonant Synthesis, Spellbooks,
  Cataclysm Progression, Delight, Soul Elytra Fusion, ProjectE EMC guard, Deep Dark: Regrowth, Create: Deep Dark, Deep
  Dark Trader, Sculk Horde, Super Warden, One Warden For Each Ancient City, and Warden Reborn), plus a 15th integration
  for **Beyond Deepest Dark** (automatic Echo Shard Nugget recipe conflict resolution, plus an explicitly opt-in
  27-biome merged world expansion with `enableBeyondDeepestDarkMerge = false` by default). See
  [docs/INTEGRATIONS.md](docs/INTEGRATIONS.md).

## Requirements

| Mod / Runtime | Version | Side |
|---|---|---|
| Java | Java 17 (required by Minecraft 1.20.1 / Forge) | both |
| Minecraft Forge | 1.20.1, 47.1.3 or newer (tested on 47.4.23) | both |
| Deeper and Darker | 1.3.3 | both |
| Call from the Depths | 1.22.1 | both |
| Arda's Sculks | 1.4.3.5_1 | both |
| GeckoLib | 4.4 or newer (tested on 4.8.4) | both |
| JEI | optional, 15.0+ (tested on 15.20.0.135) | client |

Exact files and hashes: [docs/DEPENDENCIES.md](docs/DEPENDENCIES.md).

## Documentation

Start with **[Getting started](docs/GETTING_STARTED.md)**. The full index is in [docs/README.md](docs/README.md).

| Players | Servers and pack makers | Reference |
|---|---|---|
| [Getting started](docs/GETTING_STARTED.md) | [Configuration](docs/CONFIGURATION.md) | [Manifest](docs/MANIFEST.md) |
| [The Depths key and portals](docs/DEPTHS_KEY.md) | [Commands](docs/COMMANDS.md) | [Dependencies](docs/DEPENDENCIES.md) |
| [The Otherside](docs/OTHERSIDE.md) | [Multiplayer and servers](docs/MULTIPLAYER.md) | [Changelog](CHANGELOG.md) |
| [Landmarks](docs/LANDMARKS.md) | [Existing worlds and uninstalling](docs/UPGRADING.md) | |
| [Bosses](docs/BOSSES.md) | [Pack authors](docs/PACK_AUTHORS.md) | [Verification](docs/VERIFICATION.md) |
| [Materials](docs/MATERIALS.md) | [Optional integrations](docs/INTEGRATIONS.md) | |
| [Items and recipes](docs/ITEMS_AND_RECIPES.md) | | |
| [Advancements](docs/ADVANCEMENTS.md) | | |
| [Music](docs/MUSIC.md) | | |
| [JEI](docs/JEI.md) | | |
| [FAQ and troubleshooting](docs/FAQ.md) | | |

## Existing worlds

All the Sculk can be added to a world in progress: new Otherside chunks use the integrated layout, explored chunks stay
as they were. **Back up first.** Call's and Arda's dimensions are removed (their files stay on disk), and players saved
there are moved to safety. Details: [docs/UPGRADING.md](docs/UPGRADING.md).

## Status

Version 0.3.0. Built and verified with automated tests (`53` GameTests across `25` reproducible Gradle profiles,
dedicated server boot/reload, five-seed sampling, cavern footprint scans, and static checks). See
[docs/VERIFICATION.md](docs/VERIFICATION.md) and [docs/README.md](docs/README.md).

## Building from source

```
./gradlew verifyUpstreamPins build                     # build/libs/allthesculk-1.20.1-0.3.0.jar
./gradlew runGameTestServer                            # Core 53 GameTests
./gradlew runGameTestServer -PoptionalProfile=emc      # Any of the 25 optional test profiles
python3 -I tools/gen_data.py                           # regenerate data + compat packs and validate every ID
python3 -I tools/build_manifest.py                     # regenerate docs/MANIFEST.md
```

The build downloads the three pinned upstream mods and checks their SHA-256. The generated data needs the upstream
archives extracted under `.extract/`; see [docs/DEPENDENCIES.md](docs/DEPENDENCIES.md).

## Credits and licence

All the Sculk is by Otectus and licensed under GPL-3.0-only. It builds on Deeper and Darker (Kyanite Team),
Call from the Depths (RN6) and Arda's Sculks (Arda), which it requires but does not include. See [NOTICE.md](NOTICE.md).
