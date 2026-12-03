# Changelog

All notable changes to All the Sculk. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and versions follow [Semantic Versioning](https://semver.org/).

## [0.1.1] - 2026-12-02

### Fixed

- **Crash on entering the Otherside ("Feature order cycle found").** The Otherside places the biomes of three mods,
  and some of them share features. When another mod or a data pack added a feature to some Otherside biomes in a
  different position from where other Otherside biomes list it, no single feature order fitted every biome and the
  first Otherside chunk crashed the game. All the Sculk now builds an order that sets aside only the conflicting
  pair: every feature still generates, and the pair is named in the log and by `/allthesculk status`. Worlds without
  such a conflict generate exactly as before, and other dimensions are not affected. A world that crashed this way
  loads and generates normally after updating.
- **Dormant Shadow Core could become impossible to finish.** A full stack of one trophy kind filled every place, after
  which the core refused the other kinds it still needed. Each missing kind now keeps a place (with the default
  settings, one kind fills at most 13 of the 16), and a core already stuck this way accepts the missing kinds again.
- **JEI text was cut off.** The Otherside Portal page dropped its instruction ("Use the key on the frame. Reusable."),
  and longer descriptions on the Boss Encounters, Boss Renewal and Material Equalization pages ran past their box.
  Each page now grows to fit its text.
- The Echoing Lure's tooltip read a server setting without a fallback. Where server settings are not loaded it now
  shows the default ripening time, like the other renewal items.
- Pending portal crossings, pending dormant-core placements and the list of loaded Golem cores are cleared when a
  server stops, so nothing carries over from one single-player world to the next.

### Changed

- `/allthesculk status` also reports the Otherside's feature order: consistent, or the pairs that were set aside.
- A Dormant Shadow Core that is offered more of a kind it already has, while other kinds are missing, says how many
  more kinds it needs.

## [0.1.0] - 2026-12-02

First release, for Minecraft 1.20.1 and Forge 47.1.3+, with Deeper and Darker 1.3.3, Call from the Depths 1.22.1 and
Arda's Sculks 1.4.3.5_1.

### Added

- **One sculk dimension.** Deeper and Darker's Otherside hosts all 21 biomes of the three mods on a temperature and
  moisture grid, grouped into five habitats. Each biome covers 3.5-8.3% of the map.
- **Biome surfaces** for every donor biome (deepgrass, heated stone, rotted depth stone, lost-soul soil and sand,
  Arda's grasses, moss and sand) over sculk stone rock.
- **Cavern-floor landmarks.** All 23 Call from the Depths and Arda's Sculks structures (`allthesculk:cavern_jigsaw`)
  settle onto cave floors with headroom and carve a chamber where needed. Habitat host tags, arena spacing and
  exclusion zones between boss arenas.
- **Single entrance.** The Depths key lights Deeper and Darker's Otherside frame through its own frame validation.
  Reusable by default.
- **Linked returns.** Per-player and per-portal links, saved with the world; safe exit placement that avoids lava,
  acid, boss spawners, altars and chests.
- **Boss renewal for all seven bosses:** Echoing Lure (Stalker), Hollow Agony Key (Agony Soul), Unforged Sorrow Key and
  blast-furnace tempering (Injured Marble Guardian), Dim Abyss Key (Deep Darkest Spawn), and Dormant Golem, Shadow and
  Radioactive Cores that regrow Arda's single-use spawners.
- **Double-summon guard** on Call from the Depths' three altars.
- **Music director** (client): habitat playlists mixing all three mods and vanilla's Deep Dark music, loudness-matched
  gains, fades and border hysteresis, looping themes for every boss, jukebox ducking. Resource-pack configurable.
- **Ambient sound** for Arda's eight biomes, which ship none.
- **JEI plugin:** Otherside Portal, Boss Encounters, Boss Renewal and Material Equalization categories; information
  pages; retired items hidden.
- **Material records** (`data/<ns>/allthesculk/materials/`): versioned, validated at load, synced to clients;
  `/allthesculk material`.
- **Recipes:** echo shard split, alternative Soul lamp, mixed marble bricks, Echo Reliquary, Depths brick from cobbled
  sculk stone, and the renewal items.
- **Items:** Echo Reliquary, Hollow Agony Key, Unforged Sorrow Key, Dim Abyss Key, Echoing Lure, three Dormant Cores;
  an *All the Sculk* creative tab.
- **Advancement tab** from the first key ingredient to every boss and the *Encore* renewal.
- **Tooltips** on the key's ingredients, boss keys, look-alike materials and legacy ores.
- **Bonus loot:** modest cross-mod rolls in Call's high-tier and Marble Forge chests and Deeper and Darker's temple
  storage and fountain chests; supplies in the Sculk Golem hall's empty barrels.
- **Operator commands:** `/allthesculk status | material | arena | sample | scan | inventory`.
- **Configuration:** common (optional content, dimension removal), server (portal policy, every renewal amount) and
  client (music) configs.
- **Pack-author support:** data-pack overrides for the biome layout, structures, recipes, loot and materials, with a
  tested sample pack and an invalid-records demo.

### Changed (relative to the three mods on their own)

- The Depths key recipe (`callfromthedepth_:depthkeycraft`) is now Sculk Piece + Heart of the Deep + Echo Shard Fragment.
- The Heart of the Deep no longer lights portals on its own (`heartIgnites` restores this).
- Call from the Depths' *Strange Biomass*, *Ancients world* and *I see the sun again!* advancements follow the new
  route and the Otherside.
- In the Otherside, ordinary coal, iron, copper, gold, redstone, emerald, lapis and diamond generate as Deeper and
  Darker's sculk stone ores; Call's deepstone ores, Arda's granulite ore veins and vanilla ores no longer generate there.
- Arda's diamond, gold and emerald ore blocks in Ancient City chests are awarded as the matching sculk stone ore blocks.
- Call's and Arda's logs and planks count as `minecraft:logs` and `minecraft:planks`; cobbled sculk stone counts as a
  stone tool and crafting material.
- Deeper and Darker's Ancient Temple also appears in the other open-ground biomes.
- The Radioactive Warden's grove is placed on a denser grid (its host biome is rarer in the mixed map).

### Removed

- Call from the Depths' *Depths* and Arda's Sculks' *Sculk World* dimensions, from new and existing worlds (region
  files are kept; `removeDonorDimensions = false` restores them). Players saved there are moved to safety.
- Arda's Ancient World Portal Igniter: no recipe, hidden from creative tabs and JEI, deleted when found.
- Arda's `/teleportssculks` command.
- Vanilla mineshafts, buried treasure, nether fossils, ocean monuments and nether ruined portals from the Otherside
  (Arda's Sculks tags its biomes for them).

### Fixed (upstream data)

- Call's *Acid swamp* biome failed to load (trailing comma in its feature list).
- Call's *Deep amethyst forest* spawned an unregistered creeper (now Arda's sculk creeper) and named an unregistered
  music track.
- An unregistered `deep_hunter` spawn entry in Call's forests produced pigs.
- Call's and Arda's features that targeted their old dimensions' rock (marble ore, lost-soul sand, heated stone,
  granulite, sacred obsidian) generate in sculk stone.
- Arda's trees and plants placed by heightmap (the roof, in a cave dimension) are placed on cave floors.
- Three upstream features that applied to every biome stay in their own habitats in the Otherside.
- Vanilla's deep dark sculk patch no longer writes above the Otherside's ceiling.
