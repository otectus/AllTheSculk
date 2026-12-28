# Advancements

All the Sculk adds an **All the Sculk** tab that follows the journey, and updates three of Call from the Depths'
advancements so they match the single entrance. The three mods' other advancements are unchanged.

## The All the Sculk tab

![All the Sculk Advancements screen displaying progression nodes from Otherside entry to boss mastery](/screenshots/docs/all-the-sculk/otherside-advancements-tree.webp "The All the Sculk advancement tree tracking key crafting, exploration, and all seven bosses.")

```
All the Sculk                         pick up a Sculk Piece, Heart of the Deep, Echo Shard Fragment or echo shard
└─ Tooth, Heart and Handle            craft the Depths key
   └─ Open the Way                    light a frame with the key
      └─ The Only Sculk Dimension     enter the Otherside                               (goal)
         ├─ Deeplands and Echoes      visit any Deeper and Darker biome
         ├─ The Call Answered         visit any Call from the Depths biome
         ├─ Arda's Woods              visit any Arda's Sculks biome
         │  ├─ All the Sculk          visit all 21 Otherside biomes                     (challenge)
         │  └─ Worth Bringing Home    craft an Echo Reliquary
         ├─ Something in the Vases    defeat a Stalker                                  (challenge)
         ├─ Agony Laid to Rest        defeat the Agony Soul                             (challenge)
         ├─ Sorrow in Marble          defeat the Injured Marble Guardian                (challenge)
         ├─ Over the Abyss            defeat the Deep Darkest Spawn                     (challenge)
         ├─ Critical Awakening        defeat the Sculk Golem                            (challenge)
         ├─ Hunter Hunted             defeat the Shadow Hunter                          (challenge)
         ├─ Half-Life                 defeat the Radioactive Warden                     (challenge)
         └─ Encore                    renew any boss (refill a key, regrow a core, lure a Stalker)  (goal)
```

- The first advancement also unlocks the Depths key, echo shard split and fragment-to-shard recipes in your recipe book.
- Every boss advancement depends only on entering the Otherside, so they can be earned in any order.
- The descriptions tell you where each boss lives and how its fight starts.
- Biome visits count only inside the Otherside.

## Call from the Depths' advancements

| Advancement | Change |
|---|---|
| *Strange Biomass* (`callfromthedepth_:key`) | Now earned by picking up any Depths key ingredient (it used to need a sculk catalyst). It still unlocks the key recipe. |
| *Ancients world* (`callfromthedepth_:depthsentrance`) | Now earned by entering the Otherside. |
| *I see the sun again!* (`callfromthedepth_:sunlight`) | Now earned by leaving the Otherside. |

Call from the Depths' biome advancements (for example *Poisonous swamps? I've seen them somewhere...*) are earned by
visiting those biomes in the Otherside.

## Optional integration advancements (`0.3.0`)

When supported optional mods are installed and enabled, their conditional built-in packs append exploration and boss
nodes to the **All the Sculk** tab:

| Advancement | ID | Frame | Parent | How to earn (compat pack) |
|---|---|---|---|---|
| *Whispers in the Stacks* | `allthesculk:compat/spellbooks_library_hint` | goal | `route/enter_otherside` | Enter a Call from the Depths Ancient Library (`callfromthedepth_:ancientlibrary`) in the Otherside (`compat_spellbooks`). Guides you toward cavern-adapted Forgotten Portals. |
| *Hollowed Marrow* | `allthesculk:compat/delight_marrow_trail` | task | `route/enter_otherside` | Obtain Deeper and Darker's Sculk Bone (`deeperdarker:sculk_bone`) (`compat_delight`). Points to cutting it for Sculk Marrow and Hush Stew. |
| *Beyond the Integrated Dark* | `allthesculk:compat/explore_beyond_deepest_dark` | goal | `route/enter_otherside` | Visit any of the 6 Beyond Deepest Dark biomes woven into the Otherside (`compat_beyond_deepest_dark_merged`, opt-in). |
| *Fallen Sovereign* | `allthesculk:compat/boss_ancient_fallen` | challenge | `compat/explore_beyond_deepest_dark` | Defeat the Ancient Fallen (`beyond_deepest_dark:ancientfallen`) (`compat_beyond_deepest_dark_merged`, opt-in). |
