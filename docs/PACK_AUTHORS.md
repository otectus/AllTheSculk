# Pack author guide

All defaults ship as data in the mod JAR (`mod:allthesculk`, loaded above the three content mods). A server data pack
(`<world>/datapacks/<pack>`, or a pack-loading mod) has higher priority than every mod pack, so a file at the same
path replaces the default, and tags, biome modifiers and loot-modifier lists merge as usual. `pack_format` is 15.
`/allthesculk status` shows the effective result.

## What applies when

| Kind | Path | Merge | Takes effect |
|---|---|---|---|
| Otherside biome layout | `data/deeperdarker/dimension/otherside.json` | replace | next server start (dimensions are fixed at world load). New chunks only. |
| Surface rules | `data/deeperdarker/worldgen/noise_settings/otherside.json` | replace | next start; new chunks only |
| Features / spawns | `data/allthesculk/forge/biome_modifier/otherside/*.json` (or your own modifiers) | your own files add; same path replaces | next start; new chunks |
| Structures | `data/<ns>/worldgen/structure/<id>.json`, `.../structure_set/<id>.json`, `data/allthesculk/tags/worldgen/biome/has_structure/<ns>/<id>.json` | replace / tag merge | next start; new chunks |
| Structure exclusions | `data/allthesculk/tags/worldgen/structure/excluded_from_otherside.json` | tag merge (`"replace": true` to clear) | next start |
| Key recipe | `data/callfromthedepth_/recipes/depthkeycraft.json` | replace | `/reload` |
| Optional recipes | `data/allthesculk/recipes/*.json` | replace (a `forge:false` condition disables) | `/reload` |
| Bonus loot | `data/allthesculk/loot_tables/bonus/*.json`, `data/allthesculk/loot_modifiers/bonus/*.json` | replace | `/reload` |
| Award canonicalisation | `data/allthesculk/loot_modifiers/canonical/*.json` | replace | `/reload` |
| Material records | `data/<any ns>/allthesculk/materials/*.json` | replace by ID; new files add | `/reload` (a bad set is rejected, previous kept) |
| Advancements, tags | usual paths | usual | `/reload` |
| Retired items | `data/allthesculk/tags/items/retired.json` | tag merge | `/reload` (creative tabs and JEI on next rebuild) |
| Boss renewal inputs | `data/allthesculk/recipes/renewal/*.json`, `#allthesculk:hunter_trophies`, `#allthesculk:radioactive_fuel`, `#allthesculk:irradiating` | replace / tag merge | `/reload`; amounts and times in serverconfig `renewal` |
| Music | `assets/allthesculk/allthesculk_music/otherside.json` (resource pack) | replace; other names add profiles | F3+T |

Config switches (`allthesculk-common.toml`: `echoShardSplit`, `alternativeSoulLamp`, `mixedMasonry`, `echoReliquary`,
`bonusLoot`) are evaluated by recipe conditions and the bonus modifier at data load; `removeDonorDimensions` at world
load. Portal
policy is in the per-world server config. There is no live biome-weight setting: the biome source is fixed when the
world loads.

## Biome layout

Each entry is one rectangle on `temperature` × `humidity`; the other four parameters are constants in the Otherside
noise router and must stay `0.0`. The default grid uses measured quintile bounds
(`T: -0.3116, -0.0935, 0.0966, 0.3143`; `H: -0.2073, -0.0650, 0.0587, 0.2012`), so each cell holds about 4% of the
map. To change how common a biome is, give it more or fewer cells, or move the bounds. Measure the result with
`/allthesculk sample biomes <seed> 8192 64` rather than by counting entries. `/allthesculk sample climate <seed>`
prints the axis deciles.

## Feature order

Minecraft runs every feature of a dimension in one order per generation step, and that order has to agree with the
order of each biome's own list. If your biome modifiers make two features run in one order in some Otherside biomes
and in the opposite order in others (for example by appending a feature that other Otherside biomes already list
earlier), no such order exists; vanilla stops world generation with "Feature order cycle found". On the Otherside, All
the Sculk sets the conflicting pair aside instead, keeps every feature, and logs a warning naming the pair and the
biomes (also in `/allthesculk status`). To remove the warning, keep shared features in the same relative order in
every Otherside biome, or add a placed feature of your own instead of reusing one the biomes already have. Other
dimensions keep vanilla's behaviour.

## Cavern structure placement (`allthesculk:cavern_jigsaw`)

All 23 Call from the Depths and Arda's Sculks structures in the Otherside — plus optional `0.3.0` adapted structures
from Dungeons And Villages (4), Spellbooks (`darkermagic:forgotten_portal`, 1), and opt-in merged Beyond Deepest Dark
(8) — use `"type": "allthesculk:cavern_jigsaw"` with `"terrain_adaptation": "beard_box"` and an optional `"otherside"`
placement object:

| Field | Default | Range | Meaning |
|---|---|---|---|
| `min_floor_y` | `18` | integer | Lowest cavern floor Y scanned for placement. |
| `max_floor_y` | `80` | integer | Highest cavern floor Y scanned for placement. |
| `clearance` | `8` | `0`–`128` | Target open air headroom (in blocks) for full-headroom scoring. |
| `floor_offset` | `-1` | `-64`–`64` | Vertical offset applied relative to the detected cavern floor (`sculk_outpost` sets `-2`). |
| `min_y` | `6` | integer | Minimum allowed bottom Y of the placed structure bounding box. |
| `max_y` | `114` | integer | Maximum allowed top/cap Y bound below the Otherside roof. |
| `min_open_columns` | `3` | `0`–`9` | Minimum number of sampled columns (out of 9: center, 4 perimeter, 4 quadrants) that must have open air headroom. |
| `require_perimeter_open` | `true` | boolean | Require at least one exterior cardinal perimeter column outside the bounding box to have open cavern headroom. |

- **13 start template pools:** Start pools for Call and Arda landmarks strip `minecraft:air` from `minecraft:block_ignore`
  so interior rooms and corridors carve cleanly into surrounding cavern rock instead of inheriting solid rock blocks.
- **Carver replaceables (`#deeperdarker:otherside_carver_replaceables`):** `data/deeperdarker/tags/blocks/otherside_carver_replaceables.json`
  appends Call and Arda stone/surface blocks (`required: false`) so Otherside cave carvers cut cleanly through donor biome terrain.

## Material records

```json
{
  "version": 1,
  "family": "diamond_ore_in_sculk_rock",
  "canonical": "deeperdarker:sculk_stone_diamond_ore",
  "sources": ["sculks_of_arda:diamond_sculk_ore", "callfromthedepth_:deepdiamondore"],
  "contexts": ["worldgen", "chest_loot"],
  "exceptions": [],
  "treatment": "why, and what keeps working"
}
```

Validation: version 1; every ID registered; no source that is also its own canonical; no source claimed by two
records with different canonicals; no canonical that is mapped again (no chains or cycles). Errors name the file and
the ID (`examples/allthesculk_invalid_mapping_demo` demonstrates both kinds). Records document and validate the
mapping. The generation and award behaviour itself lives in the feature, recipe and loot-modifier files listed
above, so an exemption changes both (see the sample pack).

## Custom data-pack codecs and conditions

Pack authors can reuse All the Sculk's registered serializers directly:

- **Recipe / advancement condition (`allthesculk:config`):**
  `{"type": "allthesculk:config", "option": "<name>"}` where `<name>` is one of the five `[content]` booleans in
  `allthesculk-common.toml`: `echoShardSplit`, `alternativeSoulLamp`, `mixedMasonry`, `echoReliquary`, or `bonusLoot`.
- **Additive loot modifier (`allthesculk:add_table`):**
  `{"type": "allthesculk:add_table", "conditions": [...], "table": "<loot_table_id>", "chance_config": ""}` — rolls
  `table` via `getRandomItemsRaw` (no re-entry) and appends drops. Optional `chance_config` accepts `""` (gated by
  `bonusLoot`), `"dungeons_regional_supply"` (gated by `enableDungeonsAndVillages` + `dungeonsRegionalSupplyChance`), or
  `"regrowth_ecological_bridge"` (gated by `enableRegrowth` + `regrowthEcologicalBridge`).
- **Award canonicalization modifier (`allthesculk:canonical_award`):**
  `{"type": "allthesculk:canonical_award", "conditions": [...], "mapping": {"<source_item>": "<canonical_item>"}}` —
  replaces non-NBT stacks in matching non-block-drop loot tables while preserving counts; chains/cycles are rejected at
  load.
- **Empty-container structure processor (`allthesculk:fill_empty_container`):**
  `{"processor_type": "allthesculk:fill_empty_container", "block": "<block_id>", "loot_table": "<loot_table_id>"}` —
  assigns `loot_table` only to template containers of `block` that have no `LootTable` and no fixed `Items`.

## Conditional built-in compatibility packs (`0.3.0`)

In addition to `mod:allthesculk`, All the Sculk registers **12 modular built-in data packs** (`builtin_packs/compat_*`)
via `AddPackFindersEvent` whenever their target mods and `config/allthesculk-common.toml` switches are active (`allthesculk:compat_dungeons_dd`, `compat_resonant_synthesis`, `compat_spellbooks`, `compat_cataclysm_progression`, `compat_cataclysm_netherite_removal`, `compat_delight`, `compat_emc_guard`, `compat_regrowth_ecology`, `compat_create_deep_dark`, `compat_sculk_horde`, `compat_beyond_deepest_dark_recipes`, `compat_beyond_deepest_dark_merged`).

- User/server datapacks under `<world>/datapacks/` always load **above** every built-in `allthesculk:compat_*` pack and win on identical file paths.
- **Cataclysm Netherite bypass overrides:** If your pack intentionally customizes `cataclysm:recipes/smithing/*.json` or tool upgrades, place your datapack override at the same path or set `cataclysmDeterministicNetheriteRemoval = false`.
- **ProjectE overrides:** Place custom `pe_custom_conversions/*.json` in a world datapack (or set `emcPolicy = "PASSTHROUGH"`). `/allthesculk status verbose` automatically detects and reports any progression item receiving positive EMC under `PROTECTED`.
- **Sculk Horde tags:** Extend or override `data/allthesculk/tags/entity_types/sculk_horde_allies.json` and `data/sculkhorde/tags/blocks/not_infestable.json` cleanly via standard tag merges.

## Sample packs

`examples/allthesculk_compat_overrides/` demonstrates overriding 0.3.0 compat dungeon supplies, Regrowth collectibles, and Sculk Horde ally entity tags.

`examples/allthesculk_sample_overrides` (tested on a fresh world, seed 20261202):

| Override | File | Observed |
|---|---|---|
| Biome prevalence: one Deeplands cell becomes Echoing Forest | `data/deeperdarker/dimension/otherside.json` | Echoing Forest 8.1% → 12.4%, Deeplands 8.2% → 3.9% |
| Landmark spacing: Shadow Hunter 72 → 48 chunks | `data/sculks_of_arda/worldgen/structure_set/shadow_hunter_structure.json` | nearest arena 1305 → 474 blocks |
| Material exemption: Arda emerald ore awarded as itself | `data/allthesculk/loot_modifiers/canonical/ancient_city_ores.json` + its material record | `/allthesculk material` shows it as an exception |
| Disabled bonus recipe | `data/allthesculk/recipes/mixed_marble_bricks.json` (`forge:false`) | status: `mixed_marble_bricks=off` |
| Disabled bonus loot roll | `data/allthesculk/loot_tables/bonus/temple_building_stone.json` (empty pools) | table rolls nothing |
| Key inputs: echo shard as the handle | `data/callfromthedepth_/recipes/depthkeycraft.json` | status shows the new inputs |
