# The Otherside

Deeper and Darker's Otherside is the only sculk dimension. All the Sculk keeps its terrain, rock and rules and fills it
with 21 biomes from the three mods.

## Rules of the dimension

| | |
|---|---|
| Height | Y 0 to 127, with a bedrock floor and a bedrock ceiling. Deepslate thickens near both. |
| Rock | **Sculk stone** everywhere below the surface (drops cobbled sculk stone). The lowest open spaces, below Y 17, are packed with sculk grime. |
| Light | No sky, permanently dark. Hostile mobs spawn at light level 7 or lower, so torches and lamps keep areas safe. |
| Beds | **Beds work**: you can set your spawn point here. Respawn anchors do not. |
| Scale | 1:1 with the Overworld, so portals link to the same X and Z. |

## How the biomes are laid out

Biomes are placed by two climate values, temperature and moisture, that vary smoothly across the map. Neighbouring
biomes make ecological sense (cold dry soul plains next to deeplands, wet woods next to swamps), and they alternate
between the three authors, so a long walk crosses from one mod's biomes into another's many times.

Each of Deeper and Darker's four native biomes covers about 8% of the map; each of the other seventeen about 4%. On
every tested world, every biome was found within about 750 blocks of the origin. There are no continents, depth layers
or locked regions.

The biomes are grouped into five **habitats**. Habitats decide which landmarks appear and which music plays.

### Open ground: walking routes and exposed rock

| Biome | Mod | Floor | Notable |
|---|---|---|---|
| Deeplands | Deeper and Darker | sculk | sculk stone columns, sculk tendrils and vines; Ancient Temples; Sculk Snappers, Centipedes, Shattered, phantoms, plus Arda's sculk creepers and skeletons |
| Overcast Columns | Deeper and Darker | gloomy sculk over **gloomslate** | gloomslate columns and gloomslate ores, magma, soul sand and soil; Call's magma mushrooms and Arda's sculk ghosts |
| Deep depth | Call from the Depths | sculk stone with sculk | sculk veins and patches, Call's marble ore and immemorial debris |
| Sculk Plains | Arda's Sculks | sculk grass over sculk | Arda's sculk trees and plants, **sculk crystal clusters**, granulite deposits |
| Sculk Deserts | Arda's Sculks | ancient sand | sparse sculk cacti, withered shrubs, faded grass |

### Temperate woods: canopies and damp margins

| Biome | Mod | Floor | Notable |
|---|---|---|---|
| Echoing Forest | Deeper and Darker | echo soil | **echo trees**; Shattered, Snappers, Arda's sculk foxes, Call's sculk reapers |
| Silent forest | Call from the Depths | deepgrass | silent trees, deep flowers, lush silent vines; lost-soul sand pockets; sculk reapers and screamers |
| Forgotten forest | Call from the Depths | deepgrass | sparse and quiet; lost-soul sand pockets, lava lakes |
| Black Birch Forest | Arda's Sculks | sculk moss | dense **black birches** (shortened under low ceilings); sculk creakings |
| Sculk Woods | Arda's Sculks | sculk grass | tall sculk trees, **sculk crystal clusters** |
| Wisterya Forest | Arda's Sculks | wisterya grass | wisterya trees, wisterya rocks and great wisterya trees |

### Crystal and fungal caverns

| Biome | Mod | Floor | Notable |
|---|---|---|---|
| Blooming Caverns | Deeper and Darker | blooming sculk stone | blooming stems, glowing roots and vines, pools; angler fish, sludge, Arda's agile slimes |
| Deep amethyst forest | Call from the Depths | sculk over calcite | amethyst trees and geodes; Arda's sculk creepers |
| Mushroom Sculk Forest | Arda's Sculks | mycelium sculk grass | giant sculk mushrooms, agile slimes |

### Wet, decayed and contaminated ground

| Biome | Mod | Floor | Notable |
|---|---|---|---|
| Skulk swamp | Call from the Depths | sculk stone | **acid** (poison water) pools and lakes, light flowers; sculk seekers |
| Acid swamp | Call from the Depths | swamp block | larger acid lakes and swamp nests; sculk seekers |
| Rotten plains | Call from the Depths | rotted depth stone | bloodgore, rotten tentacles and bones; rot devourers and rotten hunters |
| Radioactive Balsa Forest | Arda's Sculks | radioactive sculk grass | **radioactive balsa trees**, radioactive mushrooms and bushes; the Radioactive Warden's grove |

Acid (Call from the Depths' poison water) is dangerous. Swamp shores have walkable ground around the pools, and portal exits are never built in acid.

### Soul-bearing ground and hot pockets

| Biome | Mod | Floor | Notable |
|---|---|---|---|
| Lost souls valley | Call from the Depths | lost-soul soil with **lost souls sand** patches | soul trees, **soul roses**, lava lakes |
| Magma mushroom fields | Call from the Depths | **heated stone** | magma mushrooms, geysers, magma deltas, heated stone coal/iron/gold ores, jaws apples |
| Soul Sculk Plains | Arda's Sculks | soul sculk grass | bone trees; skeletons and wither skeletons among Arda's sculk mobs |

## Resources

| Resource | Where |
|---|---|
| Coal, iron, copper, gold, redstone, emerald, lapis, diamond | **Sculk stone ores** everywhere (gloomslate ores in Overcast Columns). Heated stone coal, iron and gold ores in the magma mushroom fields. See [Materials](MATERIALS.md). |
| Marble ore | Call's habitats: deep depth, silent forest, magma fields, rotten plains, both swamps |
| Immemorial debris | Call's biomes (rare, low) |
| Lost souls sand | lost souls valley floor; pockets in the silent and forgotten forests |
| Soul roses | lost souls valley |
| Heated stone | magma mushroom fields |
| Deep granulite, sculkerite, sacred obsidian | Arda's biomes, as deposits in sculk stone; granulite diamond geodes |
| Sculk crystal | mine sculk crystal clusters (Sculk Plains, Sculk Woods) |
| Radioactive mushrooms | Radioactive Balsa Forest |
| Woods | echo (Echoing Forest), silent tree (Call forests), black birch, sculk, wisterya, radioactive balsa (Arda forests) |

## Creatures

Deeper and Darker's common Otherside creatures (Shattered, Sculk Snappers, Sculk Centipedes) appear across the whole
landscape at low weight, next to each biome's own residents, so every author's biomes stay recognisable. Boss
entities, boss phases, summoned tentacles, shelters and projectiles never spawn naturally.

Arda's sculk creatures also still spawn in the Overworld's Deep Dark, as Arda's Sculks intends.

## Sound

Each biome keeps its own ambient loop and mood sounds; Arda's biomes, which ship none, borrow their neighbours'.
Music is played by All the Sculk's director: see [Music](MUSIC.md).

## Optional integration worldgen (`0.3.0`)

Without optional add-ons, the Otherside uses the 21 biomes above. When supported optional mods are installed:

- **Beyond Deepest Dark (opt-in `enableBeyondDeepestDarkMerge = true`):** expands the Otherside from a 5×5 to a 6×5
  climate grid covering **27 biomes** (`2.86%–7.12%` per-biome shares across tested seeds, max nearest distance 773
  blocks). The 6 added biomes join the existing habitats for landmarks and music:
  - *Open ground:* `beyond_deepest_dark:deepabyss`
  - *Temperate woods:* `beyond_deepest_dark:quietwoods`
  - *Crystal and fungal caverns:* `beyond_deepest_dark:echocaverns`, `beyond_deepest_dark:frozendepths`
  - *Wet, decayed and contaminated ground:* `beyond_deepest_dark:darkwaters`, `beyond_deepest_dark:forgottenvalley`
  Nine Beyond deposits and decorations are retargeted onto `sculk_stone`, and Overworld carvers are replaced with
  `deeperdarker:cave`. Keep `enableBeyondDeepestDarkMerge = false` (default) to leave `beyond_deepest_dark:darkbeyond`
  separate.
- **Resonant Synthesis (`enableResonantSynthesis = true`):** extends `resonant_synthesis:otherside_sculk_ore` and
  `sculk_stone_otherside_ore` into compatible Call and Arda `sculk_stone` habitats while leaving gloomslate veins local
  to Deeper and Darker biomes.
- **Deep Dark: Regrowth (`enableRegrowth = true`):** keeps Regrowth's biomes Overworld-only and strips its 51
  `forge:any`-injected Overworld features from `#allthesculk:otherside`.

See [Optional integrations](INTEGRATIONS.md) for the full compatibility matrix.
