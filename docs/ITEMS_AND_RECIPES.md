# Items and recipes

Everything All the Sculk adds or changes. Upstream recipes not listed here are unchanged. All new items are in the
**All the Sculk** creative tab. With JEI, press `R` on an item to see how it is made and `U` to see what it is used for.

## New items and blocks

| Item | Stack | What it is |
|---|---|---|
| Echo Reliquary | 16 | A commemorative display item for a spare Sculk Crystal. It has no other use. |
| Hollow Agony Key | 1 | Renews the Agony Soul. Fills with kills in the Otherside. |
| Unforged Sorrow Key | 1 | Renews the Injured Marble Guardian. Tempered in a blast furnace. |
| Dim Abyss Key | 1 | Renews the Deep Darkest Spawn. Attuned in total darkness. |
| Echoing Lure | 16 | Renews the Stalker. Used on an Ancient Temple vase. |
| Dormant Golem Core | block (item stacks to 64, operator recovery) | Appears in the Sculk Golem's hall after each fight. |
| Dormant Shadow Core | block (item stacks to 64, operator recovery) | Appears in the Shadow Hunter's arena after each fight. |
| Dormant Radioactive Core | block (item stacks to 64, operator recovery) | Appears in the Radioactive Warden's grove after each fight. |

How the renewal items and cores work: [Bosses](BOSSES.md).

## Changed recipes

### Depths key

`callfromthedepth_:depthkeycraft`, crafting table, shaped (the mirrored form also works):

```
 .  .  P      P = Sculk Piece
 .  H  .      H = Heart of the Deep
 F  .  .      F = Echo Shard Fragment
```

Result: 1 Depths key. Call from the Depths' original recipe (sculk catalyst, bones, echo shard) no longer exists.

### Ancient World Portal Igniter (removed)

Arda's Sculks' recipe for its igniter (`sculks_of_arda:ancient_world_portal_igniter_craft`) is disabled: the igniter
is retired.

## New recipes

![JEI crafting grid recipe for the Hollow Agony Key using Echo Shards and gold ingots](/screenshots/docs/all-the-sculk/jei-hollow-agony-key-recipe.webp "Unified Hollow Agony Key crafting recipe shown in JEI.")

### Echo shard split

Shapeless: 1 echo shard → **9 Echo Shard Fragments**. Call from the Depths' own recipe turns 9 fragments back into
1 shard, so nothing is gained or lost. Config: `echoShardSplit`.

### Alternative Soul lamp

![JEI crafting recipes displaying balanced multi-mod paths for the Soul Lamp](/screenshots/docs/all-the-sculk/jei-soul-lamp-crafting.webp "Unified ingredient recipes keep crafting consistent across the three sculk mods.")

```
 N  P  N      N = iron nugget
 D  G  D      P = Sculk Piece
 N  P  N      D = Soul Dust
              G = Soul gem
```

Result: 1 Soul lamp, the same item as Call from the Depths' recipe (a Soul gem surrounded by 8 iron nuggets), which
still works. Config: `alternativeSoulLamp`.

### Mixed marble bricks

```
 M  G         M = Marble block
 G  M         G = Grime Brick
```

Result: 1 Marble bricks. Call from the Depths' own recipe uses 4 Marble blocks. Nothing turns marble bricks back into
marble or grime, so it cannot be used to duplicate either. Config: `mixedMasonry`.

### Echo Reliquary

Shapeless: Sculk Crystal + Soul Dust + Echo Shard Fragment → 1 Echo Reliquary. Config: `echoReliquary`.

### Depths brick from sculk stone

Furnace: Cobbled Sculk Stone → Depths brick (Call from the Depths' brick ingot), 0.1 experience. Call's own recipe
from Depth stone still works.

### Boss renewal

![Golem Core renewal pedestal mounted atop a central altar in the cleared hall](/screenshots/docs/all-the-sculk/golem-core-boss-renewal.webp "Renewal pedestals let players resummon defeated sculk bosses for rematches.")

| Result | Recipe |
|---|---|
| Hollow Agony Key | `F G F / S M S / . S .` with F = Echo Shard Fragment, G = gold ingot, S = Soul shard, M = Soul gem |
| Unforged Sorrow Key | `. M . / M I M / . H .` with M = Marble, I = Immemorial scrap, H = Heated stone |
| Sorrow key | Blast furnace: Unforged Sorrow Key, 10 minutes, 5 experience |
| Dim Abyss Key | `R S R / . E . / . S .` with R = Soul rose, S = Soul shard, E = echo shard |
| Echoing Lure | `D B D / B E B / D B D` with D = Soul Dust, B = Sculk Bone (Deeper and Darker's), E = echo shard |

The Agony and Abyss keys are finished by use, not crafting: see [Bosses](BOSSES.md).

## Recipe book

These recipes are unlocked in the recipe book when you first pick up one of their ingredients:

| Recipes | Unlocked by |
|---|---|
| Depths key, echo shard split, 9 fragments → echo shard | a Sculk Piece, Heart of the Deep, Echo Shard Fragment or echo shard |
| Alternative Soul lamp | a Soul gem or Soul Dust |
| Mixed marble bricks | a Marble block or Grime Brick |
| Echo Reliquary | a Sculk Crystal |
| Depths brick from sculk stone | Cobbled Sculk Stone |
| Hollow Agony Key | an Agony key or Soul gem |
| Unforged Sorrow Key | a Sorrow key or Marble |
| Sorrow key tempering | an Unforged Sorrow Key |
| Dim Abyss Key | an Abyss key or Soul rose |
| Echoing Lure | a Soul Crystal or Sculk Bone |

This also makes them craftable on servers using the `doLimitedCrafting` game rule.

## Optional integration recipes (`0.3.0`)

When matching optional mods are installed and enabled, conditional built-in packs add or guard these recipes (see
[Optional integrations](INTEGRATIONS.md)):

| Optional mod | Built-in pack | Recipe change |
|---|---|---|
| **Create: Deep Dark** + Create | `compat_create_deep_dark` | Adds lossless Create compacting (`allthesculk:compat/compact_echo_shard_from_fragments`): 9 Echo Shard Fragments → 1 echo shard (when `echoShardSplit = true`). |
| **Beyond Deepest Dark** | `compat_beyond_deepest_dark_recipes` | Replaces `beyond_deepest_dark:echonuggetcraft` with shapeless 1 Echo Shard Fragment → 1 Echo Nugget when `echoShardSplit = true`, or adds fallback shapeless 1 echo shard → 9 Echo Nuggets when `echoShardSplit = false`. Active in both unmerged and merged modes. |
| **D&D to Cataclysm Progression** | `compat_cataclysm_progression`, `compat_cataclysm_netherite_removal` | Gates optional `cataclysm_tools` / `cataclysm_weaponery` smithing recipes on `forge:mod_loaded`, disables broken `ignitiumsword.json`, and deterministically removes direct Netherite → Ignitium/Cursium bypass recipes (`cataclysmDeterministicNetheriteRemoval = true`). |
| **Resonant Synthesis** | `compat_resonant_synthesis` | Gates 7 Create-dependent crafting recipes (`deeper_alloy`, `deeper_shaft`, `deeper_cogwheel`, `deeper_large_cogwheel`, `deeper_large_cogwheel_from_shaft`, `deeper_press`, `otherside_tank`) on `forge:mod_loaded("create")` so packs without Create load cleanly. |

## Tags you can use

| Tag | Kind | Contents |
|---|---|---|
| `minecraft:logs`, `minecraft:planks`, `minecraft:logs_that_burn` | block & item | now include Call's and Arda's logs and planks |
| `minecraft:stone_tool_materials`, `minecraft:stone_crafting_materials` | item | now include Cobbled Sculk Stone |
| `#allthesculk:deep_rock` | item | Cobbled Sculk Stone, Sculk Stone, Depth stone |
| `#allthesculk:hunter_trophies` | item | Shadow core offerings (12 trophies across all three mods) |
| `#allthesculk:radioactive_fuel` | item | Radioactive core fuel (`sculks_of_arda:radioactive_mushroom`) |
| `#allthesculk:retired` | item | items removed from play (`sculks_of_arda:sculk_world`) |
| `#allthesculk:irradiating` | block | blocks within 4 blocks that charge a Dormant Radioactive Core |
| `#allthesculk:boss_altars` | block | Call's three boss altar blocks (`stone_of_sacrificial`, `corruptedstone`, `darkstone`) |
| `#allthesculk:portal_protected` | block | blocks that safe exit portals never overwrite (spawners, containers, altars, dormant cores, reinforced deepslate) |
| `#allthesculk:portal_hazard` | fluid | fluids avoided by safe exit portals (`callfromthedepth_:poisonwater` / flowing) |
| `#allthesculk:sculk_horde_allies` | entity type (`compat_sculk_horde`) | integrated sculk mobs treated as Sculk Horde allies (excludes `deepcitizen` and player summons) |
| `#sculkhorde:not_infestable` | block (`compat_sculk_horde`, `compat_beyond_deepest_dark_merged`) | portals, vases, altars, dormant cores, boss spawners, and (when merged) Beyond tomb altar/stone blocks |
| `#allthesculk:beyond_ancient_tomb` | structure (`compat_beyond_deepest_dark_merged`) | structure tag located by the repurposed Ancient Prism (`beyond_deepest_dark:ancienttomb`) |
