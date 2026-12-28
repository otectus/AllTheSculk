# Configuration

All the Sculk has three config files. The defaults are the intended experience; everything can be tuned.

| File | Location | Applies to | Changes take effect |
|---|---|---|---|
| Common | `config/allthesculk-common.toml` | optional recipes, bonus loot, removed dimensions, integrations (`[integrations]`) | recipes/loot: `/reload`; chance/bridge values: live; compat packs & dimensions: restart / next world load |
| Server | `<world>/serverconfig/allthesculk-server.toml` | portal policy, boss renewal | while the world runs (the server's copy is authoritative in multiplayer) |
| Client | `config/allthesculk-client.toml` | music | immediately |

To give every new world the same server settings, put a copy of `allthesculk-server.toml` in the instance's
`defaultconfigs/` folder.

## Common config

### `[content]`

| Option | Default | Effect |
|---|---|---|
| `echoShardSplit` | `true` | Recipe: 1 echo shard → 9 Echo Shard Fragments. Turning it off makes fragments much harder to get before entering the Otherside. |
| `alternativeSoulLamp` | `true` | Alternative Soul lamp recipe. Call from the Depths' own recipe stays. |
| `mixedMasonry` | `true` | Marble block + Grime Brick → Marble bricks. |
| `echoReliquary` | `true` | Echo Reliquary recipe. |
| `bonusLoot` | `true` | Extra rolls in Call's high-tier and Marble Forge chests and Ancient Temple storage/fountain chests. Native loot is never affected. |

### `[world]`

| Option | Default | Effect |
|---|---|---|
| `removeDonorDimensions` | `true` | Removes Call from the Depths' and Arda's Sculks' own dimensions from every world when it loads. Region files stay on disk. Set `false` to keep them registered but sealed (no portal travel in; operators can still visit). Switching back restores or removes them on the next load. See [Existing worlds](UPGRADING.md). |

### `[integrations]` (`0.3.0`)

Most switches below apply at startup / pack-finder load (restart the server or reload world packs for pack changes; `dungeonsRegionalSupplyChance` and `regrowthEcologicalBridge` take effect immediately). Disabling an auto-activated integration restores upstream behavior within core All the Sculk rules.

| Option | Default | Effect |
|---|---|---|
| `enableDungeonsAndVillages` | `true` | Adapts `pv_dav_darker_structures` dungeons/village onto Otherside caverns (`compat_dungeons_dd`). |
| `dungeonsRegionalSupplyChance` | `0.35` (`0.0–1.0`) | Chance per qualifying dungeon supply chest for ATS's regional supply roll. |
| `enableResonantSynthesis` | `true` | Extends Resonant Synthesis sculk/otherside veins across eligible Call/Arda `sculk_stone` habitats (`compat_resonant_synthesis`). |
| `enableSpellbooks` | `true` | Enables `compat_spellbooks` (`forgotten_portal` cavern placement & Call library hint) and Spellbooks JEI info pages. Dedicated-server armor safety (`WardenMageArmorServerMixin`) and summon credit/Heart-drop guards (`SpellbooksCompat`) remain active whenever `darkermagic` / `irons_spellbooks` are loaded. |
| `enableCataclysmProgression` | `true` | Cataclysm progression compat + broken `ignitium_sword` suppression (`compat_cataclysm_progression`). |
| `cataclysmDeterministicNetheriteRemoval` | `true` | Deterministically suppresses verified direct Netherite → Ignitium/Cursium bypasses (`compat_cataclysm_netherite_removal`); `false` defers to upstream. |
| `enableDelight` | `true` | Regional Delight kitchen supply rolls, marrow trail advancement hint, and Hushed stealth coordination (`compat_delight`). |
| `enableSoulElytraFusion` | `true` | Mechanical Fusion Anvil Soul Elytra hints and upgrade verification (`deeperenderelytra`). |
| `enableEmcGuard` | `true` | Activates ProjectE progression protection when `deeperdarker_emc` is installed (`compat_emc_guard`). |
| `emcPolicy` | `"PROTECTED"` | `"PROTECTED"` keeps progression keys/Hearts/cores/spawners un-transmutable while keeping ordinary material EMC; `"PASSTHROUGH"` defers to upstream values. |
| `enableRegrowth` | `true` | Keeps Regrowth biomes/Stalker separated and strips 51 `forge:any` Regrowth features from `#allthesculk:otherside` (`compat_regrowth_ecology`). |
| `regrowthEcologicalBridge` | `true` | Includes a conservative 25% collectible roll (`ghost_flowers`, `phantasmal_flower`, `fluorescent_moss`, `mossy_fluorite`) in selected supply loot when Regrowth is active. |
| `enableCreateDeepDark` | `true` | Conditional lossless `9 echoshardfragment -> 1 echo_shard` Create compacting recipe (`compat_create_deep_dark`). |
| `enableDeepDarkTrader` | `true` | Weighted capped emerald trades on `deep_dark_trader_villager` for Call/Arda supplies (and Delight broth when active). |
| `enableSculkHorde` | `true` | Keeps Sculk Horde dormant by default, aligns Call/Arda sculk entities, and excludes portals/altars/cores from infection (`compat_sculk_horde`). |
| `enableWardenCompat` | `true` | Protects summon/non-Overworld Warden deaths (`blockwardens`, `wardenreborn`) and warns if `rollVanillaWardenLoot=false` blocks Hearts. |
| `enableBeyondDeepestDarkMerge` | `false` | **Opt-in world expansion:** merges Beyond Deepest Dark's 6 biomes (27-biome grid) and 8 structures into the Otherside (`compat_beyond_deepest_dark_merged`). Keep `false` on existing unmerged saves unless explicitly backed up and upgrading. Note: Echo Shard Nugget recipe conflict resolution (`compat_beyond_deepest_dark_recipes`) stays active automatically whenever `beyond_deepest_dark` is installed, even when this option is `false`. |
| `beyondDeepestDarkAllowProfileUpgrade` | `false` | Explicit opt-in allowing an existing `core` save (`allthesculk_profile.dat`) to upgrade to `merged_bdd` when `enableBeyondDeepestDarkMerge = true`. |

## Server config

### `[portal]`

| Option | Default | Effect |
|---|---|---|
| `keyConsumesDurability` | `false` | If `true`, each successful use costs the Depths key one point of durability (64 uses). |
| `heartIgnites` | `false` | If `true`, the Heart of the Deep can also light a frame by itself, as in Deeper and Darker (it is used up). |
| `sealDonorPortals` | `true` | Only matters when `removeDonorDimensions` is `false`: refuses portal travel into Call's and Arda's dimensions. |
| `convertLegacyPortals` | `true` | Relights old Depths and Sculk World portals as Otherside portals when they are touched or clicked with the key. |
| `linkedReturns` | `true` | Remembers which portal each player entered through, so the way back leads to the same Ancient City. |
| `logDiagnosticsOnStart` | `true` | Writes the `/allthesculk status` report to the server log on start. |

### `[renewal]`

See [Bosses](BOSSES.md) for what each step means.

| Option | Default | Range | Effect |
|---|---|---|---|
| `agonyKeyKills` | 40 | 1-10000 | Hostile kills in the Otherside to fill a Hollow Agony Key |
| `abyssKeyDarknessSeconds` | 900 | 1-86400 | Seconds at block light 0 in the Otherside to attune a Dim Abyss Key |
| `golemCatalysts` | 4 | 0-64 | Sculk catalysts that wake a Dormant Golem Core |
| `golemExperience` | 550 | 1-100000 | Experience points it must absorb |
| `golemAbsorbRadius` | 10 | 1-32 | Radius in blocks within which mob deaths feed it |
| `hunterTrophies` | 16 | 1-640 | Trophies offered to a Dormant Shadow Core |
| `hunterDistinctTrophies` | 4 | 1-12 | Different trophy kinds required among them |
| `hunterVigilSeconds` | 1200 | 1-86400 | Seconds the core must stay dark |
| `hunterMaxLight` | 3 | 0-15 | Highest block light that still counts as dark |
| `radioactiveFuel` | 8 | 0-640 | Radioactive Mushrooms fed to a Dormant Radioactive Core |
| `radioactiveMinBlocks` | 8 | 1-200 | Radioactive blocks needed within 4 blocks |
| `radioactiveSeconds` | 600 | 1-86400 | Seconds to charge at the minimum block count (up to 3x faster with more) |
| `lureRipenSeconds` | 300 | 0-86400 | Seconds an Echoing Lure takes to awaken a vase |
| `summonGuardRadius` | 96 | 0-512 | Refuses Call altar summons and Stalker Echoing Lures while that boss is alive within this range (0 disables for Call/Stalker); in merged Beyond Deepest Dark, also guards Ancient Fallen rituals (enforcing at least 16 blocks). |

## Client config

### `[music]`

| Option | Default | Range | Effect |
|---|---|---|---|
| `director` | `true` | `true` / `false` | All the Sculk's music director in the Otherside. `false` restores each biome's own music. |
| `gapScale` | `1.0` | `0.0` – `10.0` | Multiplies the silence between tracks (0.5 = half as long, 2.0 = twice as long). |

See [Music](MUSIC.md).

## Deeper and Darker's own config

Deeper and Darker's `othersidePortalWidth` and `othersidePortalHeight` (default 6 and 3) set the size of exit portals
built in the Otherside. Its vase and Stalker chances (`fakeVaseChance`, `stalkerSpawnChance`) set how often natural
temple vases hide a Stalker.
