# JEI

With [Just Enough Items](https://www.curseforge.com/minecraft/mc-mods/jei) installed (optional, client side; tested
with 15.20.0.135), All the Sculk adds four recipe categories and a set of information pages. Press `R` on an item to see
how to get it and `U` to see what it is used for.

## Categories

![JEI Boss Renewal recipes showing core blocks and catalyst items for rematches](/screenshots/docs/all-the-sculk/jei-boss-renewal-recipes.webp "JEI Boss Renewal recipes for re-arming defeated boss arenas.")

| Category | Shows | Open it with `U` on |
|---|---|---|
| **Otherside Portal** | the Depths key, the reinforced deepslate frame and the frame's size rules | the Depths key, reinforced deepslate |
| **Boss Encounters** | for each of the seven bosses: its key (if any), its altar, spawner or vase, the boss, where it lives, how the fight starts and its rewards | a boss key, an altar, a spawner, an ancient vase; `R` on a boss reward |
| **Boss Renewal** | how each boss is fought again: the renewal item or core, what it consumes, and what it becomes | a renewal item, a dormant core, a blast furnace, sculk catalysts, trophies, radioactive mushrooms |
| **Material Equalization** | each material family: the duplicates, the single form that generates and is awarded, exceptions, and the reason | a merged ore (for example Diamond Sculk Ore) or its canonical form |

The renewal amounts shown in JEI match the server's config when you join. The material records come from the server,
so a server's data-pack overrides appear in JEI too.

Ordinary recipes (the Depths key, echo shard split, alternative Soul lamp, mixed marble bricks, Echo Reliquary, renewal
keys, Sorrow key tempering) appear in JEI's normal crafting, smelting and blasting categories.

## Information pages

Press `U` or `R` and open the information tab on: the Depths key, Heart of the Deep, Echo Shard Fragment, Sculk Piece,
the Agony, Sorrow and Abyss keys, every renewal item, every dormant core, the Echo Reliquary, and the ore blocks that no
longer generate in the Otherside.

![JEI Boss Encounters tab summarizing Stalker and Agony Soul summon conditions](/screenshots/docs/all-the-sculk/jei-boss-encounters-guide.webp "In-game JEI Boss Encounters page detailing boss locations and summon triggers.")

When corresponding `0.3.0` optional integrations are active, additional JEI information pages explain:
- **Spellbooks (`darkermagic`):** `darkermagic:mage_journal`, `sculk_rod`, `volume_of_the_deep` (including Call Ancient Library discovery hint toward Otherside Forgotten Portals).
- **Delight (`deeperdelight`):** `deeperdelight:sculk_marrow` (`deeperdarker:sculk_bone` source distinction) and `hush_stew`.
- **Soul Elytra Fusion (`deeperenderelytra`):** `deeperenderelytra:ignitium_soul_elytra_chestplate` and `cataclysm:mechanical_fusion_anvil`.
- **Create: Deep Dark (`create_deep_dark`):** `create_deep_dark:echo_ingot` and `echo_cake` (distinct from Resonarium & Sculk Cake).
- **Beyond Deepest Dark (merged profile):** `beyond_deepest_dark:darkbeyond` (Ancient Prism tomb locator role), `purgedsacrifice`, and `sacrificialtable`.

## Hidden items

Arda's Ancient World Portal Igniter is retired and does not appear in JEI's item list.
