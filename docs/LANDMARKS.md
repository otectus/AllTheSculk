# Landmarks

All of the three mods' structures generate in the Otherside, using their authors' own buildings. Because the
Otherside has a ceiling, All the Sculk (`0.1.1`+) evaluates a 9-column noise grid (chunk center, 4 exterior perimeter
points, and 4 interior quadrants; checking air-only headroom with `min_open_columns = 3` and
`require_perimeter_open = true`), centers each Call or Arda landmark horizontally on its start chunk, places it on a
**cave floor** below `max_y = 114`—skipping solid rock instead of burying it—and applies `beard_box` terrain adaptation
(with `minecraft:air` stripped from `minecraft:block_ignore` on 13 start pools, and `sculk_outpost` using
`floor_offset = -2`) to carve a clean chamber around the structure. Ruins and decorative structures share the map with
the boss arenas, which are spaced apart from each other.

"Hosts" lists the habitats a landmark appears in (see [The Otherside](OTHERSIDE.md)). Every landmark also keeps the
biomes its author chose. Spacing is the average grid size in chunks (1 chunk = 16 blocks); "Nearest" is the distance
from the world origin on the test world (seed 20261202), to give a sense of how common each is.

## Deeper and Darker

| Landmark | Hosts | What you find | Nearest |
|---|---|---|---|
| **Ancient Temple** | open ground | a buried temple of many rooms: storage, fountain, aisle, apex and secret chests, ancient vases (some hide a **Stalker**), portal rooms | 451 |

## Call from the Depths

![Tall ruined Ancient Tower rising out of dark Otherside sculk plains](/screenshots/docs/all-the-sculk/ancient-tower-landmark.webp "Cavern-placed Ancient Tower landmark rising from Otherside sculk plains.")

![Pillared Ancient Temple ruins surrounded by sculk growth inside the Otherside](/screenshots/docs/all-the-sculk/ancient-temple-landmark.webp "Generated Ancient Temple landmarks housing ancient vases and Stalker encounters.")

| Landmark | Hosts | What you find | Spacing | Nearest |
|---|---|---|---|---|
| Ancient aqueduct | woods, wet ground | a tall aqueduct span | 40 | 852 |
| Ruined ancient aqueduct | woods, wet ground | a broken span | 45 | 178 |
| **Ancient citadel** | open ground, woods, soul ground | walls, towers, altars and ways around a central keep; citadel guardians; high-tier chests | 56 | 468 |
| Ancient gates / ruined gates | open ground | monumental gateways | 45 / 35 | 562 / 1264 |
| Ancient library | open ground, wet ground, soul ground | long halls of shelves; library chests | 48 | 293 |
| Ancient mother statue | open ground, woods | a colossal statue | 42 | 1315 |
| Ancient portal | open ground, wet ground | an ancient (decorative) portal ruin | 50 | 1061 |
| Ancient prison | open ground, soul ground, wet ground | a huge prison; citadel guardians, marble extruders and their spawners, many chests | 83 | 754 |
| Ancient shrine | open ground, woods, wet ground | a small shrine, sometimes guarded | 25 | 323 |
| Ancient tower | open ground, woods | a belfry tower with a **Warden** inside; tower chests | 35 | 387 |
| Deep village | open ground, woods | a settlement of deep citizens | 50 | 923 |
| **Ancient Sacrificial Bastion** | soul ground, woods | the **Agony Soul** arena: a chest with the **Agony key** and the **Sacrificial stone** | 40 | 323 |
| **Marble Forge** | soul ground | the **Injured Marble Guardian** arena: a chest with the **Sorrow key** and the **Sorrow stone**; marble extruder spawners; marble chests | 40 | 896 |
| **Depths Temple** | soul ground | the **Deep Darkest Spawn** arena: a corridor chest with the **Abyss key** and the **Darkstone** altar; towers and hall | 40 | 1097 |

## Arda's Sculks

![Fortified Sacrificial Bastion courtyard lit with soul flames in the Otherside](/screenshots/docs/all-the-sculk/sacrificial-bastion-landmark.webp "Ancient Sacrificial Bastion structure hosting altar summons and bastion loot.")

| Landmark | Hosts | What you find | Spacing | Nearest |
|---|---|---|---|---|
| **Sculk Golem's hall** | open ground, woods, Arda biomes | a vast sacred obsidian and mossy deepslate hall with the **Sculk Golem Spawner**, sculk mob spawners, many sculk chests and four supply barrels (filled by All the Sculk) | 72 | 676 |
| **Shadow Hunter's arena** | woods, caverns, Arda biomes | a sculk crystal and bone-brick arena with the **Shadow Hunter Spawner** | 72 | 1305 |
| **Radioactive Warden's grove** | Radioactive Balsa Forest | a granulite and balsa ruin with the **Radioactive Warden Spawner** and well-stocked sculk chests | 36 | 3664 |
| B-house | open ground, woods, caverns, Arda biomes | a small house with a chest | 24 | 602 |
| Sacred obsidian build | same | a small sacred obsidian ruin | 16 | 551 |
| Sculk outpost | same | a watch outpost with two chests | 32 | 426 |
| Sculk ruined portal | same | a ruined (decorative) portal with a chest | 22 | 80 |
| Sculk temple | same | a small temple with sculk chests, trap bricks and tipped-arrow dispensers | 34 | 115 |
| Wisterya rocks and great wisterya trees | Wisterya Forest | placed as vegetation, everywhere in the forest | | |

Decorative portal ruins are just ruins: they never lead anywhere.

## Spacing between arenas

The six boss arenas each have their own placement grid and keep at least six chunks away from another arena type
(Bastion ↔ Depths Temple, Marble Forge ↔ Bastion, Depths Temple ↔ Golem hall, Golem hall ↔ Shadow Hunter,
Shadow Hunter ↔ Radioactive Warden, Radioactive Warden ↔ Marble Forge), so two fights never share one space.

## Finding landmarks

- Explore along habitats: boss arenas of Call from the Depths sit in **soul and heat** ground (lost souls valley,
  magma fields, soul sculk plains); Arda's arenas in its own biomes and in open ground and woods.
- Operators can use `/locate structure <id>` in the Otherside, for example
  `/execute in deeperdarker:otherside run locate structure callfromthedepth_:marbleforge`. IDs are listed in
  [Manifest](MANIFEST.md#4-structures-sets-and-template-pools).
- Vanilla structures that Arda's Sculks lets into its biomes (mineshafts, buried treasure, nether fossils, ocean
  monuments, nether ruined portals) never generate in the Otherside.

## Loot

Every chest keeps its author's loot. All the Sculk adds a few modest extras, never replacing anything:

| Chests | Extra |
|---|---|
| Call's citadel, bastion and prison high-tier chests, Marble Forge chests | 45% chance of 1-3 Sculk Pieces or 1-2 Soul Dust |
| Ancient Temple storage and fountain chests | 12% chance of 2-6 marble blocks, 1-3 carved marble, 2-6 deep granulite bricks or 1-4 sculk crystal tiles |
| The Sculk Golem hall's four empty barrels | 2-4 rolls of echo planks, sculk stone bricks, marble bricks, jaws apples, magma mushroom stew or torches |

## Optional integration landmarks (`0.3.0`)

When supported optional mods are installed, All the Sculk adapts their Otherside structures onto `allthesculk:cavern_jigsaw`
(`beard_box`, cavern clearance, `min_y >= 6`, `max_y <= 114`) so they sit cleanly on cave floors instead of near the
bedrock roof:

| Optional mod | Adapted structures | Spacing / sep (excl. zone) | Notes |
|---|---|---|---|
| **Dungeons And Villages: D&D** (`pv_dav_darker_structures`) | `pv:dungeon_deeperdarker_sculk`, `_hard`, `_gloom`, `pv:village_deeperdarker_echoing` | Sculk `32/16` (excl. Ancient Temple 6ch), Hard `26/12` (excl. Sculk dungeon 6ch), Gloom `28/14` (excl. Ancient Temple 6ch), Echoing Village `56/28` (excl. Deep Village 6ch) | Spread across matching D&D, Call, and Arda habitats; qualifying dungeon chests also get a configurable regional supply roll (`dungeonsRegionalSupplyChance = 0.35`). |
| **D&D: Spellbooks** (`darkermagic`) | `darkermagic:forgotten_portal` | `30/12` (excl. Ancient Temple 6ch) | Placed across open and crystal-fungal Otherside caverns; `darkermagic:old_mage_house` stays in the Overworld. Visiting Call's Ancient Library grants an exploration hint toward Forgotten Portals. |
| **Beyond Deepest Dark** (`beyond_deepest_dark`, opt-in `merged_bdd` only) | `abondedancientcity`, `abondedancientvillage`, `ancient_citadel`, `ancientcatacombs`, `ancientportal`, `ancientruins`, `ancienttomb`, `crystallcave` | Cavern-adapted in 27-biome grid | Active only when `enableBeyondDeepestDarkMerge = true`; use the Ancient Prism inside the Otherside to locate `beyond_deepest_dark:ancienttomb`. |

See [Optional integrations](INTEGRATIONS.md) and [Verification Evidence](VERIFICATION.md) for full details.
