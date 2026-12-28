# Commands

All diagnostic commands below require operator permission level 2 (cheats enabled in single player); `/allthesculk escape`
(when enabled) is available to any player (permission level 0). None of them change your world unless noted.

| Command | What it does |
|---|---|
| `/allthesculk status [verbose]` | Reports versions, data pack order, world integration profile, active/inactive optional integrations, built-in compat packs, active Otherside biomes, key recipe, portal policy, feature order, material records, and any problems (with `verbose`: full inactive reasons, dependency conflicts, EMC bypass IDs, Warden key-route notes, and selected pack list). Run it first when something seems wrong. |
| `/allthesculk material <id>` | Shows the material record for an item or block: whether it is the canonical form, a merged duplicate or an exception, and why. Example: `/allthesculk material sculks_of_arda:diamond_sculk_ore` |
| `/allthesculk arena <structure>` | Shows a landmark's host biomes, terrain handling, cave placement (floor Y range, clearance, `floor_offset`, box Y bounds, `min_open_columns`, and `require_perimeter_open`), spacing, and start template sizes. Example: `/allthesculk arena sculks_of_arda:sculk_golem_boss_structure` |
| `/allthesculk sample biomes [seed] [radius] [step]` | Samples the Otherside's biome layout for any seed (default: this world's seed, radius `2048`, step `64`; valid ranges: radius `64–8192`, step `32–1024`) and reports which biomes occur and how near the origin. Writes `biomes-<seed>-r<radius>-s<step>.json`. Does not generate chunks. |
| `/allthesculk sample climate [seed]` | Reports the spread (deciles `0.0` to `1.0` across radius `8192`, step `64`) of the Otherside's temperature and moisture values. Writes `climate-<seed>.json`. |
| `/allthesculk scan <chunkX> <chunkZ> <radius>` | **Generates** chunks around a point in your current dimension if needed (radius `0–12`) and reports floors, headroom, ores, structures and boss markers. Writes `scan-<dim>-<chunkX>_<chunkZ>_r<radius>.json`. Use sparingly on a live server. |
| `/allthesculk inventory` | Writes `inventory.json` listing every registered block, item, entity, biome, feature and structure of the three mods. |

Reports are written to `<world>/allthesculk/reports/`.

When `removeDonorDimensions` is `false`, or when the optional Beyond Deepest Dark merge (`enableBeyondDeepestDarkMerge = true`) is active, one more command exists for every player:

| Command | What it does |
|---|---|
| `/allthesculk escape` | Leaves Call's or Arda's sealed dimension — or `beyond_deepest_dark:darkbeyond` when merged — for your respawn point or world spawn. |

## Finding things

Vanilla commands work with the Otherside:

```
/execute in deeperdarker:otherside run locate structure callfromthedepth_:depthstemple
/execute in deeperdarker:otherside run locate biome callfromthedepth_:lostsoulsbiome
/execute in deeperdarker:otherside run tp @s 0 64 0
```

Structure and biome IDs are listed in the [Manifest](MANIFEST.md).

Arda's Sculks' `/teleportssculks` command is removed together with its dimension.
