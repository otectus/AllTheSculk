# Commands

All commands need operator permission level 2 (cheats enabled in single player). None of them change your world
unless noted.

| Command | What it does |
|---|---|
| `/allthesculk status` | Reports versions, data pack order, the Otherside's biome source and how many of the 21 biomes it can place, the key recipe, optional recipes, portal policy, removed dimensions, the Otherside's feature order, structure handling and material records, then lists any problems. Run it first when something seems wrong. |
| `/allthesculk material <id>` | Shows the material record for an item or block: whether it is the canonical form, a merged duplicate or an exception, and why. Example: `/allthesculk material sculks_of_arda:diamond_sculk_ore` |
| `/allthesculk arena <structure>` | Shows a landmark's host biomes, terrain handling, cave placement, spacing and building size. Example: `/allthesculk arena sculks_of_arda:sculk_golem_boss_structure` |
| `/allthesculk sample biomes [seed] [radius] [step]` | Samples the Otherside's biome layout for any seed (default: this world's seed, radius 2048, step 64; radius up to 8192, step at least 32) and reports which biomes occur and how near the origin. Writes a JSON report. Does not generate chunks. |
| `/allthesculk sample climate [seed]` | Reports the spread of the Otherside's temperature and moisture values. Writes a JSON report. |
| `/allthesculk scan <chunkX> <chunkZ> <radius>` | **Generates** chunks around a point in your current dimension if needed (radius up to 12) and reports floors, headroom, ores, structures and boss markers. Writes a JSON report. Use sparingly on a live server. |
| `/allthesculk inventory` | Writes a list of every registered block, item, entity, biome, feature and structure of the three mods. |

Reports are written to `<world>/allthesculk/reports/`.

When `removeDonorDimensions` is `false`, one more command exists for every player:

| Command | What it does |
|---|---|
| `/allthesculk escape` | Leaves Call's or Arda's sealed dimension for your respawn point or the world spawn. |

## Finding things

Vanilla commands work with the Otherside:

```
/execute in deeperdarker:otherside run locate structure callfromthedepth_:depthstemple
/execute in deeperdarker:otherside run locate biome callfromthedepth_:lostsoulsbiome
/execute in deeperdarker:otherside run tp @s 0 64 0
```

Structure and biome IDs are listed in the [Manifest](MANIFEST.md).

Arda's Sculks' `/teleportssculks` command is removed together with its dimension.
