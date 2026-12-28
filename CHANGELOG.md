# Changelog

All notable changes to All the Sculk. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and versions follow [Semantic Versioning](https://semver.org/).

## [0.3.0] - 2026-12-16

### Added

- **Modular conditional integration system (`0.3.0`).** Added `Integrations`, `ConditionalPacks` (12 built-in data
  packs under `builtin_packs/` enabled strictly via `AddPackFindersEvent` when target mods and config toggles are
  active), `ATSMixinPlugin` (conditionally applying only required mixins), and `WorldProfileData` (`allthesculk_profile.dat`
  save profile lock). Players without optional mods see identical core behavior with zero new required dependencies.
- **Direct Deeper and Darker add-on bridges (Priority Group 1):**
  - *Dungeons And Villages (`pv_dav_darker_structures` 1.3):* Adapted all four structures (`pv:dungeon_deeperdarker_{sculk,hard,gloom}`,
    `pv:village_deeperdarker_echoing`) onto `allthesculk:cavern_jigsaw` (`beard_box`, cavern clearance, Call/Arda habitats)
    and added a configurable regional dungeon supply roll (`dungeonsRegionalSupplyChance`).
  - *Resonant Synthesis (`0.3.0 β`):* Extended Otherside sculk/fragment veins across eligible Call and Arda `sculk_stone`
    habitats once per step while keeping gloomslate veins local and preserving Overworld generation. Verified with Create
    `6.0.8` and without Create.
  - *Deeper and Darker: Spellbooks (`1.4.0 A` & `B`):* Added dedicated-server-only `WardenMageArmorServerMixin` so dedicated
    servers boot without crashing on `HumanoidModel`, adapted `darkermagic:forgotten_portal` via `cavern_jigsaw`, added Call
    Ancient Library exploration hint (`spellbooks_library_hint`), and guarded all four summons (`SpellbooksCompat`) for
    owner Agony Key credit, Heart drop exclusion, and arena protection.
  - *D&D to Cataclysm Progression (`1.2.0 β`):* Deterministic suppression (`cataclysmDeterministicNetheriteRemoval`) of
    verified direct Netherite -> Ignitium/Cursium bypass recipes (including `cataclysm_tools` and `CataclysmWeaponery`)
    while preserving explicit pack overrides and disabling broken `cataclysm_tools:ignitium_sword`.
  - *D&D Delight (`1.0.1`):* Preserved `deeperdarker:sculk_bone` marrow distinction vs Arda's `warden_claws`, added regional
    kitchen ingredient rolls (`delight_kitchen_supplies`) favoring basic supplies over finished Hushed II feasts, and added
    the `delight_marrow_trail` advancement hint.
  - *Soul Elytra & Ignitium Fusion (`1.1`):* Integrated and tested standalone and Cataclysm-upgraded Mechanical Fusion Anvil
    chestplate routes plus JEI info hints.
  - *EMC for D&D (`0.1.0`) + ProjectE:* Added default `PROTECTED` policy zeroing Hearts, keys, cores, spawners, templates,
    and boss keys after inheritance while keeping ordinary material EMC and `PASSTHROUGH` opt-out; `/allthesculk status verbose`
    detects active EMC bypasses.
- **Independent systems & Warden compatibility (Priority Group 2):**
  - *Deep Dark: Regrowth (`1.2.6.1`):* Kept Regrowth biomes Overworld-rooted, kept Regrowth Stalker isolated from D&D
    Stalker, stripped 51 `forge:any` Regrowth features from `#allthesculk:otherside`, and added config-gated
    (`regrowthEcologicalBridge`) non-spreading ecological collectibles in library/temple fountain loot.
  - *Create: Deep Dark (`1.7.0 β`):* Tested against Create `0.5.1.j` and Create `6.0.8`; added conditional lossless
    `9 callfromthedepth_:echoshardfragment -> 1 minecraft:echo_shard` Create compacting bridge (`echoShardSplit`).
  - *Deep Dark Trader (`1.0.2`):* Extended `deep_dark_trader_villager` via `VillagerTradesEvent` with capped local emerald
    trades for Call/Arda blocks, supplies, and Delight broth.
  - *Sculk Horde (`0.12.7`):* Kept dormant by default; added `SculkHordeAllyMixin` + `#allthesculk:sculk_horde_allies` to
    align D&D/Call/Arda sculk mobs while excluding `deepcitizen` and summons; protected portals, altars, dormant cores,
    and spawners in `#sculkhorde:not_infestable`.
  - *Super Warden (`20.13.0`), One Warden For Each Ancient City (`1.0`), Warden Reborn (`2.1.1`):* Protected summon &
    non-Overworld Warden deaths (`WardenCompat`) from locking Overworld city lists or replacing non-vanilla Wardens, verified
    Heart of the Deep drops, and flagged misconfigurations (`rollVanillaWardenLoot=false`) in `/allthesculk status`.
- **Opt-in Beyond Deepest Dark World Expansion (`enableBeyondDeepestDarkMerge = false`, Priority Group 3):**
  - Unmerged default keeps `beyond_deepest_dark:darkbeyond` separate while `compat_beyond_deepest_dark_recipes` resolves
    the Echo Shard Nugget recipe overlap cleanly (`1 echoshardfragment -> 1 echonugget`).
  - Opt-in `merged_bdd` expands the Otherside to a 6×5 climate grid covering all **27 biomes** (21 core + 6 Beyond),
    adapts all **8** Beyond structures onto `allthesculk:cavern_jigsaw`, retargets 9 features onto `sculk_stone`, converts
    Ancient Prism into an Ancient Tomb locator, protects legacy portal return/escape (`DarkbeyondPortalBlockMixin`,
    `/allthesculk escape`), guards Ancient Fallen double-summons, non-destructive death (`AncientfallenDeathMixin`), and
    one-time music disc drops (`WorldProfileData`), and refuses unpermitted profile changes on existing saves.
- **Documentation & Examples:** Added [docs/INTEGRATIONS.md](docs/INTEGRATIONS.md), [docs/VERIFICATION.md](docs/VERIFICATION.md),
  updated `docs/MANIFEST.md` (Section 9) via `tools/build_manifest.py`, updated guides/notices/CHANGELOG, and added
  `examples/allthesculk_compat_overrides/`.

### Changed

- `/allthesculk status [verbose]` now reports world integration profile, active integrations, inactive reasons, dependency
  mismatches, conditional built-in packs, ProjectE bypasses, and Warden key-route blockers.
- Extended `[integrations]` section in `config/allthesculk-common.toml` (18 switches & policy settings).

### Fixed

- Hardened `OthersidePortals.forcedPlatform()` to scan above sea-level liquid hazards (`y=16`) before abandoning safe exit
  portal placement on steep cavern seeds.
- Avoided Forge `CommentedFileConfig` NightConfig `FileWatcher` autosave races during runtime GameTest config checks via
  transient in-memory overrides in `ATSConfig`.

### Verification

- Verified `53` GameTests across all `25` reproducible Gradle profiles (`-PoptionalProfile=...` and `-PnoJei`), five-seed
  biome sampling (`1`, `42`, `20261202`, `8675309`, `1234567890123`, `r=8192 s=64`), 169-chunk `scan 0 0 6` performance/ore
  controls, live `@20:reload`, and structure `r=2` cavern footprint inspections. See [docs/VERIFICATION.md](docs/VERIFICATION.md).

## [0.1.1] - 2026-12-04

### Fixed

- **Structures generating embedded in stone in the Otherside.** Resolved six interlocking causes behind buried and stone-filled landmarks:
  - Stripped `minecraft:air` from `minecraft:block_ignore` processors on all 13 affected Call from the Depths and Arda's Sculks start template pools so interior rooms, doorways, and courtyards replace rock with air instead of leaving `deeperdarker:sculk_stone` / `gloomslate` inside.
  - Upgraded all 9 remaining `beard_thin` structures (`ancientaqueduct`, `ruined_ancientaqueduct`, `ancientgates`, `ruinedancientgates`, `ancientmotherstatue`, `ancientportal`, `b_house_spawn`, `sacred_obsidian_build`, `sculk_ruined_portal_1`) to `beard_box`.
  - Replaced single-column placement and the solid-rock `Y = 49` fallback in `CavernJigsawStructure` with 9-column noise-column cavern validation (`min_open_columns = 3`, `require_perimeter_open = true`, strictly air-only `isOpen`), horizontal chunk-centering before placement, and safe vertical clamping (`max_y = 114`) so bedrock is never reached and solid-rock chunks are skipped.
  - Replaced Overworld cave carvers on all 17 Call and Arda biomes in the Otherside with `deeperdarker:cave` and extended `#deeperdarker:otherside_carver_replaceables` with donor biome floor/rock blocks.
  - Adjusted `sculks_of_arda:sculk_outpost` `floor_offset` to `-2` to account for its all-air `y = 0` template layer.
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
- **Mod-wide v0.1.1 hardening:**
  - `AltarGuard` now checks `event.getItemStack()` (so off-hand boss keys cannot bypass the double-summon guard) and uses safe server-config accessors alongside `KeyIgnition`.
  - `StalkerLure` safely checks `ServerPlayer` before casting and rounds sub-minute ripening messages cleanly.
  - `DormantCoreBlockEntity.golemCores` returns `Set.of()` instead of allocating a `HashSet` per mob death, `DonorDimensions` clears `REMOVED_THIS_SESSION` on `ServerStoppedEvent`, and `PortalKey.tryLoad` / `PortalLinks.load` skip malformed NBT entries instead of throwing.
  - Wrapped all external biome tag entries with `{"id": "...", "required": false}` per Forge tag specification.

### Changed

- `/allthesculk status` also reports the Otherside's feature order: consistent, or the pairs that were set aside.
- `/allthesculk arena` also reports `min_open_columns` and `require_perimeter_open`.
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
