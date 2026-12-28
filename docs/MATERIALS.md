# Materials

Three mods means three sets of ores, rocks and woods, many of them doing the same job. All the Sculk keeps **one
ordinary form for each ordinary job** and keeps everything that is genuinely different. Nothing is deleted: every
block and item from the three mods still exists, still works in its old recipes and still drops what it always did.

Use `/allthesculk material <id>` (operators) or JEI's *Material Equalization* category to see the record for any item.

![JEI Material Equalization recipe tab normalizing overlapping sculk stone ores and ingots](/screenshots/docs/all-the-sculk/jei-material-equalization-guide.webp "JEI Material Equalization view showing duplicate ores mapped to Deeper and Darker's sculk stone ores.")

## Rock

- The Otherside is made of **Sculk Stone** (Deeper and Darker). Mining it gives **Cobbled Sculk Stone**.
- Cobbled Sculk Stone works like cobblestone: it makes stone tools and furnaces and counts for stone crafting recipes.
- Call from the Depths' **Depth stone** no longer forms the Otherside. You can still make it by smelting **Rotted depth
  stone** (the floor of the rotten plains), and it still drops itself. Call's **Depths brick** can also be smelted from
  Cobbled Sculk Stone.

## Ordinary ores: one kind per mineral

In the Otherside, coal, iron, copper, gold, redstone, emerald, lapis and diamond generate as **Deeper and Darker's
sculk stone ores** (and its gloomslate ores in the Overcast Columns). Their drops follow vanilla: Fortune multiplies
them, Silk Touch keeps the ore block, and they give experience.

These duplicates no longer **generate** in the Otherside:

| No longer generated | Mod | Kind |
|---|---|---|
| Depths stone coal, iron, gold, emerald, lapis and diamond ores | Call from the Depths | deepstone ores |
| Deep granulite diamond, gold and emerald ore veins | Arda's Sculks | granulite ores |
| Vanilla ores that Call's and Arda's biomes carried | Minecraft | stone/deepslate ores (they could not form in sculk stone) |

Blocks you already have, or that are built into old structures, keep working: Call's and Arda's ore blocks still drop
exactly one item each (they have no Fortune or Silk Touch handling, as their authors made them).

**Ancient City chests:** Arda's Sculks adds Diamond, Gold and Emerald Sculk Ore *blocks* to Ancient City loot. These are
now awarded as the matching Deeper and Darker sculk stone ore blocks, which stack with what you mine in the Otherside.

## Kept on purpose

| Material | Mod | Why it stays | Where |
|---|---|---|---|
| Heated stone and its coal, iron and gold ores | Call from the Depths | the hot rock of the magma fields; used in Call's recipes and the Sorrow key | Magma mushroom fields |
| Marble | Call from the Depths | Call's building stone and armour | Call's habitats |
| Lost souls sand | Call from the Depths | smelts into Soul shards, which make Soul gems and the Soul lamp | Lost souls valley, forest pockets |
| Immemorial debris | Call from the Depths | Call's top-tier material | Call's biomes, rare |
| Deep granulite, sculkerite ore, granulite amethyst and ancient debris ores, sacred obsidian | Arda's Sculks | Arda's building stone and gear | Arda's biomes, as deposits |
| Granulite diamond geodes | Arda's Sculks | a distinctive formation; its diamond lining stays | Arda's biomes |
| Gloomslate | Deeper and Darker | the Overcast Columns' rock | Overcast Columns |

## Woods

Every wood is kept, with its own planks and building set: **Echo** and **Bloom** (Deeper and Darker), **Silent tree**
(Call from the Depths), **Sculk**, **Black Birch**, **Wisterya** and **Radioactive Balsa** (Arda's Sculks).

Call's and Arda's logs and planks now count as ordinary logs and planks, so they make sticks, crafting tables, chests
and other general wooden recipes, and burn as fuel. Each log still makes its own planks, and recipes that ask for a
specific wood still need it.

Call from the Depths' *Silent tree stairs* has the internal name `silenttreeplanks`; it is a stairs block, not a plank,
and is not treated as one.

## Two items called "Sculk Bone"

| Item | Mod | Used for |
|---|---|---|
| Sculk Bone (`deeperdarker:sculk_bone`) | Deeper and Darker, dropped by the Shattered | Sonorous Staff, Soul Elytra, Echoing Lure (and with *D&D Delight*: cut on a cutting board for Sculk Marrow / Hush Stew) |
| Sculk Bone (`sculks_of_arda:warden_claws`) | Arda's Sculks, dropped by Arda's sculk creatures | sculk arms, sculk arrows, sculk bone blocks and glass, golden claws |

They are different items and do not stack. Each one's tooltip says which it is and what it makes. Both count as
trophies for the Shadow core.

## Retired items

Arda's **Ancient World Portal Igniter** opened a dimension that no longer exists. It cannot be crafted, it is hidden
from creative tabs and JEI, and any copy a player holds or finds is deleted.

## Optional integration material notes (`0.3.0`)

- **Beyond Deepest Dark:** Even without enabling the optional dimension merge, All the Sculk resolves the Echo Shard
  Nugget recipe conflict cleanly (`1 callfromthedepth_:echoshardfragment → 1 beyond_deepest_dark:echonugget` when
  `echoShardSplit = true`, or a fallback `1 minecraft:echo_shard → 9 echonugget` when `echoShardSplit = false`).
- **Create: Deep Dark:** Adds a lossless `9 callfromthedepth_:echoshardfragment → 1 minecraft:echo_shard` Create
  compacting bridge when `echoShardSplit = true`, without multiplying Echo Shards, Molten Echo, or Echo Cakes.
- **Resonant Synthesis:** `resonant_synthesis:otherside_fragment` remains distinct from Call's `echoshardfragment`, and
  Create's Echo Cake / Molten Echo remain distinct from Resonarium / Sculk Cake.
- **EMC for Deeper and Darker + ProjectE:** Under the default `PROTECTED` policy, ordinary materials keep their EMC
  values while progression items (Heart of the Deep, Depths key, Sculk Piece, Echo Shard Fragment, boss keys, renewal
  items, dormant cores, boss spawners, and Warden Upgrade Smithing Templates) stay un-transmutable. See
  [Optional integrations](INTEGRATIONS.md).
