# Optional Integrations (`0.3.0`)

All the Sculk `0.3.0` supports **15 optional Forge 1.20.1 integrations** across three priority groups while keeping the core mod standalone with zero new mandatory dependencies.

- **Player without optional mods:** Installing only the core requirements gives the exact same progression, 21 biomes, 5 habitats, 7 independent bosses, and recipe set as before.
- **Auto-activation vs. opt-in:** Priority Groups 1 and 2 (`#1`–`#14`) activate automatically only when their target mods are loaded and their toggle in [Configuration](CONFIGURATION.md) (`config/allthesculk-common.toml`) is `true`. Priority Group 3 (`#15 Beyond Deepest Dark` merged profile) is **disabled by default** (`enableBeyondDeepestDarkMerge = false`) and leaves `beyond_deepest_dark:darkbeyond` independent unless explicitly opted in.
- **Non-Goals / Excluded:** Fabric-only *Warden Tools* (`2.5.0`, file `5578218`), competing Nether/End portal conversions, and alternate loader bridges are excluded.

---

## Quick compatibility overview

| # | Mod | Mod ID (Tested) | Side | Activation | Dependencies / Split Notes |
|---|---|---|---|---|---|
| 1 | Dungeons And Villages: Deeper and Darker | `pv_dav_darker_structures` `1.3` | Both | Auto (`enableDungeonsAndVillages`) | Data-only structure mod (0 classes) |
| 2 | Resonant Synthesis | `resonant_synthesis` `0.3.0` | Both | Auto (`enableResonantSynthesis`) | Requires `curios`; optional `blazinghot`; Create integration targets Create `6.0.8` + Flywheel `1.0` (does not load with Create `0.5.1.j`); runs fine without Create |
| 3 | Deeper and Darker: Spellbooks | `darkermagic` `1.4.0 A` & `B` | Both | Auto (`enableSpellbooks`) | Requires `irons_spellbooks` (`3.16.4`), `irons_lib` (`2.4.0` / `2.5.0`), `playeranimator`, `caelus`, `curios`; `A` (`0.05`) vs `B` (`0.10` Eldritch Spell Power) preserved |
| 4 | D&D to Cataclysm Progression | `deeper_and_darker_to_cataclysm` `1.0.0` (`1.2.0 β`) | Both | Auto (`enableCataclysmProgression`) | Requires `cataclysm` (`3.28` + `lionfishapi`); optional `cataclysm_tools` `2.0.0` & `CataclysmWeaponery` `2.0` |
| 5 | Deeper and Darker Delight | `deeperdelight` `1.0.1` | Both | Auto (`enableDelight`) | Requires `farmersdelight` (`1.3.4`), `komikans_pantry` (`1.0.0`) |
| 6 | Soul Elytra & Ignitium Fusion | `deeperenderelytra` `1.1` | Both | Auto (`enableSoulElytraFusion`) | Requires `cataclysm` (`3.28`) |
| 7 | EMC for Deeper and Darker | `deeperdarker_emc` `0.1.0` | Both | Auto (`enableEmcGuard`) | Requires `projecte` (`1.0.1`); policy `PROTECTED` (default) or `PASSTHROUGH` |
| 8 | Deep Dark: Regrowth | `deep_dark_regrowth` `1.2.6.1` | Both | Auto (`enableRegrowth`) | Optional `geckolib`; ecology loot toggle `regrowthEcologicalBridge` |
| 9 | Create: Deep Dark | `create_deep_dark` `1.7.0` | Both | Auto (`enableCreateDeepDark`) | Verified with both Create `0.5.1.j` and Create `6.0.8` |
| 10 | Deep Dark Trader | `deep_dark_trader` `1.0.2` | Both | Auto (`enableDeepDarkTrader`) | Standalone villager; enriched when Delight is also active |
| 11 | Sculk Horde | `sculkhorde` `0.12.7` | Both | Auto (`enableSculkHorde`) | Requires `geckolib`; remains dormant by default until upstream horde awakens |
| 12 | Epic Fight – Super Warden | `super_warden` `20.13.0` | Both | Auto (`enableWardenCompat`) | Requires `epicfight` (`20.13.6`), `epic_fight_avalon` (`20.12.6.3`) |
| 13 | One Warden For Each Ancient City | `blockwardens` `1.0` | Server/Both | Auto (`enableWardenCompat`) | Mixin uses empty refmap + hardcoded SRG symbols; full Shrieker behavior applies in obfuscated production JAR (Java event death-guard runs everywhere) |
| 14 | Warden Reborn | `wardenreborn` `2.0.1` (`2.1.1`) | Both | Auto (`enableWardenCompat`) | Requires `geckolib` |
| 15 | Beyond Deepest Dark | `beyond_deepest_dark` `1.271` | Both | Recipe bridge always; world merge **Opt-in OFF** (`enableBeyondDeepestDarkMerge`) | Leaving OFF keeps `beyond_deepest_dark:darkbeyond` separate; see backup/upgrade rules below |

---

## Priority Group 1 — Direct Deeper and Darker Add-ons (`#1`–`#7`)

### 1. Dungeons And Villages: Deeper and Darker
- **Problem fixed:** Upstream places all four structures (`pv:dungeon_deeperdarker_sculk`, `pv:dungeon_deeperdarker_hard`, `pv:dungeon_deeperdarker_gloom`, `pv:village_deeperdarker_echoing`) with `WORLD_SURFACE_WG` heightmap offsets anchored relative to the Otherside bedrock roof (`Y=128`), `terrain_adaptation: none`, and `minecraft:empty` processors.
- **Integration (`compat_dungeons_dd`):** Adapts all four structures to `allthesculk:cavern_jigsaw` (`beard_box`, height clamping, cavern air checks, air carving) distributed across matching D&D, Call from the Depths, and Arda's Sculks habitats:
  - Large complexes (`gloom`, `sculk`) span open ground and deeper caverns; `hard` extends into crystal/fungal habitats; `village_deeperdarker_echoing` extends into temperate woods.
  - Adds **at most one** configurable regional supply roll (`dungeonsRegionalSupplyChance = 0.35` by default; range `0.0–1.0`) to ordinary dungeon containers (`pv:dungeon/{sculk,hard,gloom}_dungeon`) supplying Call marble / Jaws apple / Arda black birch planks without altering treasure chests or boss summoning.
  - Note: Downstream `pv:dungeon_deeperdarker_sculk` `boss_1` natively places a `minecraft:warden`; `WardenCompat` ensures it never interferes with Ancient City limits (`One Warden`).

### 2. Resonant Synthesis
- **Integration (`compat_resonant_synthesis`):** Extends `resonant_synthesis:otherside_sculk_ore` and `resonant_synthesis:sculk_stone_otherside_ore` via `z_compat/` biome modifiers (single addition per eligible biome and generation step, zero duplicate rolls or `FeatureOrder` cycles) to compatible Call and Arda biomes hosting `deeperdarker:sculk_stone`, while leaving gloomslate veins local to D&D biomes and keeping `resonant_synthesis:overworld_deepslate_sculk_ore` intact in Ancient Cities.
- **Material & Progression Integrity:** Preserves Netherite gating on `sculk_stone_otherside_ore` (`otherside_fragment`), crystal yields on `sculk_stone_sculk_ore` / `gloomslate_sculk_ore`, Ancient Temple loot scarcity, and distinction between Otherside Fragments and Call's `callfromthedepth_:echoshardfragment`.
- **Create Dependency Split:** Resonant Synthesis's Java code (`DeeperCogwheelVisual`) links against Create `6.0.x` / Flywheel `1.0`. All the Sculk already gates Resonant Synthesis's 7 Create crafting recipes (`deeper_alloy`, shafts, cogwheels, press, tank) on `forge:mod_loaded("create")`, and runs cleanly both **without Create** (`resonant_nocreate`) and with **Create `6.0.8`** (`resonant_create6`). With Create `0.5.1.j` + Resonant Synthesis, `Integrations#detectConflicts()` flags the upstream mismatch. Echo Wood remains distinct (`deeperdarker:echo_planks`).

### 3. Deeper and Darker: Spellbooks (`1.4.0 A & B`)
- **Dedicated-Server Guard:** Upstream `WardenMageArmorItem#supplyRenderer()` lacks `@OnlyIn(Dist.CLIENT)` and attempts to load `HumanoidModel` on dedicated servers. All the Sculk's `ATSMixinPlugin` applies `WardenMageArmorServerMixin` **only on `Dist.DEDICATED_SERVER`** whenever `darkermagic` is loaded, allowing dedicated servers to boot safely without modifying client rendering or either armor balance variant (`0.05` vs `0.10` Eldritch Spell Power).
- **Worldgen & Lore (`compat_spellbooks`, gated by `enableSpellbooks`):**
  - Keeps `darkermagic:old_mage_house` intact in the Overworld (`underground` chest with Abyssal Codex / `mage_journal` + `sculk_rod`).
  - Adapts `darkermagic:forgotten_portal` in the Otherside via `allthesculk:cavern_jigsaw` (`beard_box`, cavern clearance) across compatible Otherside hosts while preserving Abyssal Codex, Sculk Rod, The Whispers (`whisper_staff`), and Volume of the Deep (`volume_of_the_deep`).
  - Discovering a Call Ancient Library triggers an optional exploration advancement hint (`allthesculk:compat/spellbooks_library_hint`) guiding players to look for the Forgotten Portal in the Otherside without giving free rewards there.
- **Summon Safety & Ownership (`SpellbooksCompat`):** Always active whenever `darkermagic` or `irons_spellbooks` is loaded; recognizes all four `darkermagic` summons (`summoned_warden`, `summoned_shattered`, `summoned_sculk_snapper`, `summoned_sculk_centipede`):
  - Summons cannot fill a `Hollow Agony Key`, trigger arena/altar conflicts, or drop a `Heart of the Deep`.
  - When an owned summon kills a hostile Otherside mob, ownership resolves back to the summoner for `Hollow Agony Key` progress.

### 4. Deeper and Darker to Cataclysm Progression
- **Bypass Repair (`compat_cataclysm_progression` + `compat_cataclysm_netherite_removal`):** Upstream beta `1.2.0` inconsistently removes Netherite → Ignitium / Cursium bypasses depending on mod load ordering. When `cataclysmDeterministicNetheriteRemoval = true` (default), All the Sculk deterministically suppresses the verified direct bypass recipes (`cataclysm:recipes/smithing/{ignitium,cursium}_{helmet,chestplate,leggings,boots}.json` plus direct Netherite upgrades for loaded `cataclysm_tools` / `CataclysmWeaponery` axes, hoes, pickaxes, shovels, swords) so D&D Warden Armor is the required smithing path into Ignitium / Cursium.
- **Pack Safety & Broken Upstream Item Fix:** `compat_cataclysm_progression` gates the 9 optional `cataclysm_tools` / `cataclysm_weaponery` smithing recipes behind `forge:mod_loaded` conditions and suppresses `deeper_and_darker_to_cataclysm:ignitiumsword.json` (`cataclysm_tools:ignitium_sword` does not exist in `cataclysm_tools 2.0.0`). Set `cataclysmDeterministicNetheriteRemoval = false` to defer completely to upstream. Higher-priority world datapacks at the same recipe path always win over built-in packs. Resonant Synthesis's Otherside armor stays a parallel progression branch.

### 5. Deeper and Darker Delight
- **Material & Pantry Role (`compat_delight`):** Keeps `deeperdelight:cutting/sculk_bone` scoped exclusively to `deeperdarker:sculk_bone` (never `sculks_of_arda:warden_claws`). Adds modest regional kitchen ingredient rolls (`allthesculk:compat/delight_kitchen_supplies` — favoring ordinary ingredients and basic prep rather than finished Hushed II feasts like `hush_stew` or `hushed_banquet`) to Call rare village chests and Dungeons chests, plus advancement hint `allthesculk:compat/delight_marrow_trail` guiding from Shattered drops to Hush Stew.

### 6. Soul Elytra and Ignitium Chestplate Fusion
- **Integration (`deeperenderelytra`):** Verifies the native `cataclysm:weapon_infusion/ignitium_soul_elytra_chestplate_fusion` Mechanical Fusion Anvil path works both standalone and chained with Cataclysm Progression's Warden → Ignitium upgrade, adding client JEI info hints on `ignitium_soul_elytra_chestplate` and `mechanical_fusion_anvil`.

### 7. EMC for Deeper and Darker (`deeperdarker_emc` + `projecte`)
- **Progression Protection (`compat_emc_guard`, `emcPolicy`):** Under default `emcPolicy = "PROTECTED"` (with `enableEmcGuard = true`), All the Sculk overrides `deeperdarker_default.json` and adds `allthesculk:pe_custom_conversions/progression_guard.json` (`"after"` inheritance `"free"` zeroing) so ProjectE cannot transmute `heart_of_the_deep`, `callfromthedepth_:depth`, `sculks_of_arda:sculk_world`, `sculk_piece`, `echoshardfragment`, `warden_upgrade_smithing_template`, `ancient_vase`, boss keys, renewal items, dormant cores, or boss spawners, while keeping ordinary material values (`sculk_bone`, `soul_dust`, `echo_log`, `resonarium`, `warden_carapace`). Existing player transmutation knowledge is never wiped. `/allthesculk status verbose` inspects `ProjectECompat` at runtime and flags any positive bypass (such as a deliberate pack override or stale cache). Set `emcPolicy = "PASSTHROUGH"` for an unmodified pack experience.

---

## Priority Group 2 — Independent Systems & Warden Compatibility (`#8`–`#14`)

### 8. Deep Dark: Regrowth
- **Dimension & Biome Safety (`compat_regrowth_ecology`):** Keeps `deep_dark_regrowth:deep_light` and `rotten_caverns` rooted in the Overworld (`deeperdarker:otherside` stays at 21 biomes, or 27 in `merged_bdd`). Strips all **51** of Regrowth's `forge:any`-injected Overworld features (`12` underground ores, `5` underground structures, `34` vegetal decorations) from `#allthesculk:otherside` so no infection spreaders, statues, or mismatched structures enter the Otherside while Overworld generation stays intact.
- **Boss & Ecological Bridge:** Keeps `deep_dark_regrowth:stalker` separate from `deeperdarker:stalker`. When `regrowthEcologicalBridge = true` (default), adds a conservative 25%-chance collectible roll (`ghost_flowers`, `phantasmal_flower`, `fluorescent_moss`, `mossy_fluorite`) in library and Ancient Temple fountain containers — zero infection spreaders or statues. Vanilla `minecraft:entities/warden` Heart drops remain verified alongside Regrowth.

### 9. Create: Deep Dark
- **Bridge & Version Compatibility (`compat_create_deep_dark`):** Tested against **both** Create `0.5.1.j` and Create `6.0.8`. When `echoShardSplit = true` (default), adds one conditional lossless Create compacting recipe (`allthesculk:compat/compact_echo_shard_from_fragments`: `9 callfromthedepth_:echoshardfragment → 1 minecraft:echo_shard`), pairing with `echo_shard_split` without multiplying shards, fragments, Molten Echo, or Echo Cakes. Resonarium fluid and Sculk Cake stay distinct.

### 10. Deep Dark Trader
- **Capped Local Exchanges (`DeepDarkTraderCompat`):** Hooks `VillagerTradesEvent` on `deep_dark_trader:deep_dark_trader_villager` to add capped, scarcity-balanced emerald offers (buying `callfromthedepth_:marble_block`, `sculks_of_arda:black_birch_log`; selling `callfromthedepth_:jawsappleeat`, `callfromthedepth_:marble_bricks`, and `deeperdelight:silent_bone_broth` if Delight is loaded) without modifying native Overworld houses, native armor offers, saved trades on existing villagers, or passing trader Warden gear into D&D smithing routes.

### 11. Sculk Horde
- **Dormant-by-Default Safety & Faction Alignment (`compat_sculk_horde` + `SculkHordeCompat` + `SculkHordeAllyMixin`):**
  - Never awakens Sculk Horde on world creation, travel, Warden death, or boss renewal, and adds zero Sculk Horde spreaders to the Otherside.
  - Repairs Sculk Horde's `ModColaborationHelper#doesEntityBelongToDeeperAndDarkerMod` (whose upstream string `"deeper_and_darker"` never matches `deeperdarker`!) via `SculkHordeAllyMixin` + `#allthesculk:sculk_horde_allies`, aligning integrated Call/Arda sculk mobs while keeping `callfromthedepth_:deepcitizen` and `Spellbooks` player summons excluded (`ModConfig.SERVER.target_deeper_and_darker_entities` respected for D&D, Call, and Arda alike).
  - Protects reinforced deepslate, Otherside & legacy donor portals, ancient vases, `stone_of_sacrificial`, `corruptedstone`, `darkstone`, all three dormant cores, all three Arda boss spawners, and (when `merged_bdd` is active) Beyond Deepest Dark's `sacrificialtable` and ancient stone triggers via `#sculkhorde:not_infestable`.

### 12–14. Warden Compatibility (`Super Warden`, `One Warden For Each Ancient City`, `Warden Reborn`)
- **`super_warden` (`20.13.0` + `epicfight` `20.13.6` + `epic_fight_avalon`):** Preserves 1 `Heart of the Deep` drop per qualifying Warden kill; notes in `/allthesculk status verbose` when loaded alongside `resonant_synthesis` (because Super Warden's `SWPatch` replaces vanilla `SonicBoom` AI tick, bypassing Resonant's amethyst-catalyst conversion) or `wardenreborn` (competing Warden replacements).
- **`blockwardens` (`1.0`):** `WardenCompat#onLivingDeath` prevents player-summoned Wardens or non-Overworld Wardens (such as Dungeons sculk rooms in the Otherside) from polluting Overworld `killedWardens` city tracking. In production obfuscated Forge, BlockWardens' shrieker mixin also limits Overworld Ancient City summons cleanly.
- **`wardenreborn` (`2.1.1` / `2.0.1`):** Automatically tags non-vanilla Wardens (`Radioactive Warden`) and `Spellbooks` summoned Wardens with `wardenreborn_keep = true` so Warden Reborn leaves them intact, verifies `AbyssalWarden` drops 1 `Heart of the Deep` when `rollVanillaWardenLoot = true`, and surfaces an explicit operator problem warning in `/allthesculk status` if `replaceVanillaWarden = true` and `rollVanillaWardenLoot = false` blocks key acquisition.

---

## Priority Group 3 — Opt-in World Expansion (`#15 Beyond Deepest Dark`)

### Default OFF (`enableBeyondDeepestDarkMerge = false`)
- `beyond_deepest_dark:darkbeyond` stays independent (`world profile: core`).
- `compat_beyond_deepest_dark_recipes` stays active automatically so `1 callfromthedepth_:echoshardfragment -> 1 beyond_deepest_dark:echonugget` resolves cleanly when `echoShardSplit = true` (with a fallback `1 minecraft:echo_shard -> 9 echonugget` recipe when `echoShardSplit = false`), without breaking All the Sculk's `1 echo_shard -> 9 echoshardfragment` recipe (`9 nuggets -> 1 shard` remains intact).

### Merged Profile (`enableBeyondDeepestDarkMerge = true`, `merged_bdd`)
1. **27-Biome Climate Grid (`compat_beyond_deepest_dark_merged`):** Expands the `5×5` climate grid to `6×5` (`30` cells) to place all **21 core biomes + 6 Beyond biomes** (`darkwaters`, `deepabyss`, `echocaverns`, `forgottenvalley`, `frozendepths`, `quietwoods`), verified across all 5 test seeds (`2.86%–7.12%` per-biome shares, max nearest distance `773` blocks). Replaces Overworld carvers with `deeperdarker:cave`, maps surface rules, and retargets 9 deposits/decorations onto `sculk_stone`.
2. **8 Cavern-Safe Structures:** Adapts all 8 Beyond structures (`abondedancientcity`, `abondedancientvillage`, `ancient_citadel`, `ancientcatacombs`, `ancientportal`, `ancientruins`, `ancienttomb`, `crystallcave`) via `allthesculk:cavern_jigsaw` (`beard_box`, `min_y>=6`, `max_y<=114`).
3. **Single Depths Key & Legacy Recovery:** Suppresses Overworld/Otherside frame ignition from Ancient Prism (`beyond_deepest_dark:darkbeyond`); repurposes Ancient Prism inside the Otherside into a reusable locator for `#allthesculk:beyond_ancient_tomb` (`ancienttomb`, `60`-tick / `3s` cooldown). Legacy `darkbeyond_portal` frames in the Overworld or Otherside relight into `deeperdarker:otherside_portal`, while `beyond_deepest_dark:darkbeyond` itself stays loaded for safe extraction via legacy portals or `/allthesculk escape`.
4. **Ancient Fallen Boss Safety & Rematch:** Serializes `sacrificialtable` + `purgedsacrifice` rituals with double-summon protection (`1` sacrifice consumed only when valid), plays `beyond_deepest_dark:ancient_fallen_boss_music` via the client `MusicDirector` (72-block range), intercepts death cleanly without `/stopsound @a` or overwriting arena terrain with `fallen_sword_death`, awards renewable drops (`3` Liberated Souls, `3` Sculk Hearts, `2` Wardinium Scraps, `2` Darkness Essences, `500` XP), and persists `ancientFallenDefeated` in `WorldProfileData` so `soulandflamesmusicdisc` drops once per world while rematch summons remain repeatable.
5. **Save-State Lock:** `WorldProfileData` (`allthesculk_profile.dat`) locks existing saves to their creation profile unless explicitly backed up and opted in (`beyondDeepestDarkAllowProfileUpgrade = true`). See [Existing worlds and upgrading](UPGRADING.md) before enabling on an existing world.

---

## Cohesive Expedition Walkthrough (Recommended Adventure Set)

Recommended adventure set: core mods + **Dungeons And Villages**, **Resonant Synthesis**, and **Deeper and Darker: Spellbooks** (optionally add **D&D Delight**, **Cataclysm Progression**, **Create: Deep Dark**, and **Deep Dark Trader**).

1. **Deep Dark Preparation (Overworld):** Find an Ancient City (or visit a `darkermagic:old_mage_house` shrine first for early iron-tier Spellbooks gear, Abyssal Codex, and Sculk Rod). Gather a **Sculk Piece** from Ancient City chests, earn a **Heart of the Deep** from a natural Warden fight (avoiding non-loot blockers), craft **Echo Shard Fragments** (or crystallize Echo Shards via Resonant amethyst + catalyst sonic resonance or Create), and craft **The Depths** key (`callfromthedepth_:depth`). If Deep Dark Trader is present, trade extra stone/wood for travel provisions or Delight broth.
2. **Crossing & Orienting in the Otherside:** Light any reinforced deepslate Ancient City frame with The Depths key (reusable by default). Across the 21-biome landscape, look for regional habitats:
   - **Dungeons & Provisions (`#1` + `#5`):** Explore a `pv:dungeon_deeperdarker_*` dungeon in open ground, gloom, or crystal habitats to restock regional marble/planks, Jaws apples, or Delight kitchen supplies before pushing deeper.
   - **Libraries & Spell Ruins (`#3`):** Locate a Call Ancient Library (`callfromthedepth_:ancientlibrary`) to unlock the Spellbooks exploration hint (`spellbooks_library_hint`), then track down a cavern-adapted `darkermagic:forgotten_portal` ruin for spellbooks and The Whispers.
   - **Vein Mining & Parallel Upgrades (`#2` + `#4` + `#6`):** Mine Resonant Synthesis veins (`sculk_stone_otherside_ore` with Netherite pickaxes, `sculk_stone_sculk_ore` for Sculk Crystals) in Call/Arda `sculk_stone` habitats alongside D&D/Call/Arda minerals to fund parallel upgrade paths: keep Otherside Armor / Ring of Silence for stealth alongside D&D Delight potions/stew (`hush_stew`), or upgrade Warden Armor toward Cataclysm Ignitium/Cursium and Soul Elytra fusion without cross-wiring branches.
3. **Bosses & Linked Return:** Confront any of the 7 independent Otherside bosses in any order (your Spellbooks summons fight beside you without filling keys or posing as Wardens/Stalkers), renew any boss cleanly via its item/core/lure when ready, and step back through your linked portal to the exact Ancient City where you began.
