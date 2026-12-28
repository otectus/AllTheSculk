# Verification Evidence (`0.3.0`)

This page records the reproducible build, static verification, automated GameTest matrix, five-seed sampling, structure inspections, ore/performance controls, and known verification boundaries for All the Sculk **`0.3.0`**.

---

## 1. Release Artifact & Static Checks

- **Artifact:** `build/libs/allthesculk-1.20.1-0.3.0.jar` (`598,656` bytes, SHA-256 `ea09656a24c17cd6b9c4ea1eae01abf28a664cbfc93a6a7123d0960bb852910d`, `835` entries; `12` conditional built-in data packs under `builtin_packs/`).
- **Bundle cleanliness audit:** `0` `.nbt` files, `0` `.ogg` files, `0` upstream assets/classes, and `0` `*GameTests*` / `*Test.class` entries inside the production JAR.
- **Deterministic datagen:** `python3 -I tools/gen_data.py` ran twice consecutively (`wrote 457 files`, identical hashes, `0` unverified foreign IDs read dynamically).
- **Manifest regeneration:** `python3 -I tools/build_manifest.py` ran twice consecutively (`docs/MANIFEST.md` byte-identical).
- **Static check (`check_mod.py`):** `0 errors, 0 warnings, 3 INFO notes` (pre-existing dormant core item-model notes).
- **Upstream pin verification (`./gradlew verifyUpstreamPins build`):** Verified SHA-256 digests of `deeperdarker`, `callfromthedepth_`, and `sculks_of_arda`.

---

## 2. Reproducible Test Profiles & Matrix (`53` GameTests × `25` Profiles)

Every optional profile can be booted directly via Gradle `-PoptionalProfile=<profile>` (or `-PnoJei` for JEI-absent testing).

**53 GameTests (`src/gameTest`):**
- `33` core tests (dimension removal, relinking, legacy portal conversion, key recipe mirroring, key durability/heart toggle, all 7 independent boss renewals, Shadow Core multi-trophy reserve, double-summon guard, material equalization, `/allthesculk status`).
- `10` Priority Group 1 tests (`CompatGroup1GameTests`: `coreStatusAndVerboseDiagnostics`, `worldProfilePersistedAsCore`, `compatPacksStayInactiveWithoutOptionalMods`, `dungeonsAndVillagesCompat`, `resonantSynthesisCompat`, `spellbooksCompat` summon ownership/credit/exclusion/hints, `cataclysmProgressionCompat` including `cataclysm_tools` + `CataclysmWeaponery` bypass checks, `delightCompat` marrow distinction + pantry supplies, `soulElytraFusionCompat`, `emcGuardCompat` `PROTECTED` checks).
- `5` Priority Group 2 tests (`CompatGroup2GameTests`: `regrowthCompat`, `createDeepDarkCompat`, `deepDarkTraderCompat`, `sculkHordeCompat`, `wardenCompatSuite`).
- `5` Priority Group 3 tests (`CompatGroup3GameTests`: `beyondUnmergedLeavesUpstreamIntact`, `beyondMergedWorldgenAndStructures`, `beyondMergedPortalAndPrismRole`, `beyondMergedAncientFallenBossSafetyAndRematch`, `beyondProfileUpgradeAndRollbackSafety`).

### Matrix Results

Every run below booted a full Forge `1.20.1` (`47.4.23`) GameTest server with `allthesculk:53/53` passing (`All 53 required tests passed :)`), `otherside feature order: consistent`, and `/allthesculk status: no problems found` printed to server log:

| Profile | Gradle Command Flags | Duration | Edit Scope Note | Result |
|---|---|---|---|---|
| `baseline` | *(none; core + JEI)* | 49s | Post-final edit (`main` + `gameTest`) | **53 / 53 PASS** |
| `baseline_nojei` | `-PnoJei` | 48s | Post-final edit | **53 / 53 PASS** |
| `dungeons` | `-PoptionalProfile=dungeons` | 53s | Post-final edit | **53 / 53 PASS** |
| `resonant_nocreate` | `-PoptionalProfile=resonant_nocreate` | 53s | Post-final edit | **53 / 53 PASS** |
| `resonant_create6` | `-PoptionalProfile=resonant_create6` | 52s | Post-final edit | **53 / 53 PASS** |
| `spellbooks_a` | `-PoptionalProfile=spellbooks_a` | 63s | Post-final edit | **53 / 53 PASS** |
| `spellbooks_b` | `-PoptionalProfile=spellbooks_b` | 62s | Post-final edit | **53 / 53 PASS** |
| `cataclysm` | `-PoptionalProfile=cataclysm` | 53s | Post-final edit | **53 / 53 PASS** |
| `cataclysm_tools` | `-PoptionalProfile=cataclysm_tools` | 63s | Post-final edit | **53 / 53 PASS** |
| `delight` | `-PoptionalProfile=delight` | 79s | Post-final edit | **53 / 53 PASS** |
| `soul_elytra` | `-PoptionalProfile=soul_elytra` | 52s | Post-final edit | **53 / 53 PASS** |
| `emc` | `-PoptionalProfile=emc` | 47s | Post-final edit | **53 / 53 PASS** |
| `adventure_set` | `-PoptionalProfile=adventure_set` | 57s | Post-final edit | **53 / 53 PASS** |
| `full_expedition` | `-PoptionalProfile=full_expedition` | 87s | Post-final edit | **53 / 53 PASS** |
| `beyond_merged` | `-PoptionalProfile=beyond_merged` | 56s | Post-final edit (verified against persisted save) | **53 / 53 PASS** |
| `regrowth` | `-PoptionalProfile=regrowth` | 80s | Post-final `src/main` edit (`CompatGroup1/2` final; before `CompatGroup3` test-only idempotency edit) | **53 / 53 PASS** |
| `create_dd_05` | `-PoptionalProfile=create_dd_05` | 69s | Same as `regrowth` (`Create 0.5.1.j`) | **53 / 53 PASS** |
| `create_dd_60` | `-PoptionalProfile=create_dd_60` | 68s | Same as `regrowth` (`Create 6.0.8`) | **53 / 53 PASS** |
| `trader` | `-PoptionalProfile=trader` | 67s | Same as `regrowth` | **53 / 53 PASS** |
| `trader_delight` | `-PoptionalProfile=trader_delight` | 66s | Same as `regrowth` (`deep_dark_trader` + `deeperdelight`) | **53 / 53 PASS** |
| `sculk_horde` | `-PoptionalProfile=sculk_horde` | 88s | Same as `regrowth` | **53 / 53 PASS** |
| `super_warden` | `-PoptionalProfile=super_warden` | 86s | Same as `regrowth` (`epicfight 20.13.6` + `avalon`) | **53 / 53 PASS** |
| `one_warden` | `-PoptionalProfile=one_warden` | 64s | Same as `regrowth` (`blockwardens 1.0`) | **53 / 53 PASS** |
| `warden_reborn` | `-PoptionalProfile=warden_reborn` | 100s | Same as `regrowth` (verified against persisted `wardenreborn_cities.dat`) | **53 / 53 PASS** |
| `beyond_unmerged` | `-PoptionalProfile=beyond_unmerged` | 70s | Same as `regrowth` (`CompatGroup3` test-only idempotency edit skipped when merge OFF) | **53 / 53 PASS** |

---

## 3. Five-Seed Biome Sampling & Control Performance (`seed=20261202`)

### Matched 169-Chunk Otherside Scan (`scan 0 0 6`)

| Profile | World Profile | Biomes Seen (`r=6`) | Columns Scanned | Elapsed Time | `resonant_synthesis` Ores | Native D&D Sculk-Stone Ores (Coal / Iron / Gold / Diamond) |
|---|---|---|---|---|---|---|
| `baseline` | `core` | 9 | 43,264 | `15,215 ms` | *(absent)* | `7,803 / 5,824 / 2,284 / 668` |
| `full_expedition` | `core` | 9 | 43,264 | `17,435 ms` | `gloomslate_sculk_ore=418`, `sculk_stone_otherside_ore=93`, `sculk_stone_sculk_ore=591` | `7,810 / 5,824 / 2,284 / 668` |
| `beyond_merged` | `merged_bdd` | 13 | 43,264 | `14,145 ms` | *(absent)* | `11,756 / 8,828 / 3,898 / 997` |

### Five-Seed Biome Distribution (`sample biomes <seed> 8192 64`, `198,147` samples/seed)

| Profile | Seed | Sample Time | Biomes Placed | Min Share (`y=24`) | Max Share (`y=24`) | Max Nearest Distance (Blocks) |
|---|---|---|---|---|---|---|
| `baseline` (21 biomes) | `1` | `589 ms` | 21 / 21 | 3.80% | 8.33% | 580 |
| `baseline` (21 biomes) | `42` | `755 ms` | 21 / 21 | 3.62% | 7.99% | 730 |
| `baseline` (21 biomes) | `20261202` | `560 ms` | 21 / 21 | 3.67% | 8.20% | 326 |
| `baseline` (21 biomes) | `8675309` | `468 ms` | 21 / 21 | 3.69% | 8.27% | 572 |
| `baseline` (21 biomes) | `1234567890123` | `476 ms` | 21 / 21 | 3.51% | 8.28% | 716 |
| `beyond_merged` (27 biomes) | `1` | `547 ms` | 27 / 27 | 3.18% | 6.97% | 730 |
| `beyond_merged` (27 biomes) | `42` | `458 ms` | 27 / 27 | 2.95% | 6.69% | 773 |
| `beyond_merged` (27 biomes) | `20261202` | `406 ms` | 27 / 27 | 2.98% | 7.10% | 362 |
| `beyond_merged` (27 biomes) | `8675309` | `386 ms` | 27 / 27 | 3.06% | 6.87% | 572 |
| `beyond_merged` (27 biomes) | `1234567890123` | `400 ms` | 27 / 27 | 2.86% | 7.12% | 768 |

---

## 4. Live Dedicated-Server Structure Inspections (`seed=20261202`)

| Profile | Structure ID | Located Position | Scan Chunk | Pieces | Bounding Box | Verified Biome Hosts & Open `>=4` Headroom Columns |
|---|---|---|---|---|---|---|
| `full_expedition` | `pv:dungeon_deeperdarker_sculk` | `[560, ~, 704]` (861m) | `35,44` | 46 | `[514, 27, 638 .. 621, 77, 786]` | `blooming_caverns`, `wisterya_forest` (12,125 open columns) |
| `full_expedition` | `pv:dungeon_deeperdarker_hard` | `[-208, ~, 160]` (515m) | `-13,10` | 91 | `[-252, 23, 89 .. -148, 82, 247]` | `deepamethistforest`, `blooming_caverns`, `deeplands`, `black_birch_forest`, `mushroom_sculk_forest`, `wisterya_forest` (11,898 open) |
| `full_expedition` | `pv:dungeon_deeperdarker_gloom` | `[512, ~, 944]` (1074m) | `32,59` | 184 | `[426, 14, 865 .. 614, 77, 1038]` | `deepamethistforest`, `deepdepth`, `blooming_caverns`, `deeplands`, `echoing_forest`, `black_birch_forest`, `sculk_deserts` (18,710 open) |
| `full_expedition` | `pv:village_deeperdarker_echoing` | `[1056, ~, -2288]` (2338m) | `66,-143` | 79 | `[1012, 19, -2332 .. 1115, 54, -2229]` | `deepamethistforest`, `skulkswamp`, `echoing_forest`, `wisterya_forest` (14,809 open) |
| `full_expedition` | `darkermagic:forgotten_portal` | `[-224, ~, -720]` (777m) | `-14,-45` | 1 | `[-235, 36, -732 .. -198, 67, -693]` | `deepdepth`, `lostsoulsbiome`, `deeplands`, `soul_sculk_plains` (9,424 open) |
| `full_expedition` | `callfromthedepth_:ancientlibrary` | `[384, ~, -352]` (293m) | `24,-22` | 1 | `[345, 62, -386 .. 439, 100, -302]` | `deepdepth`, `lostsoulsbiome`, `blooming_caverns`, `deeplands`, `black_birch_forest`, `soul_sculk_plains` (17,494 open) |
| `full_expedition` | `darkermagic:old_mage_house` | `[1200, ~, -976]` (1302m, Overworld) | - | - | - | Preserved intact in Overworld (`104 ms` locate) |
| `full_expedition` | `minecraft:ancient_city` | `[-1760, ~, -2096]` (2828m, Overworld) | - | - | - | Matches baseline coordinate cleanly (`114 ms` vs `133 ms`) |
| `beyond_merged` | `beyond_deepest_dark:ancienttomb` | `[-1984, ~, -1840]` (2826m) | `-124,-115` | 1 | `[-2033, 30, -1889 .. -1919, 103, -1775]` | `echocaverns`, `deeplands` (8,271 open) |
| `beyond_merged` | `beyond_deepest_dark:ancient_citadel` | `[-1360, ~, -608]` (1679m) | `-85,-38` | 33 | `[-1438, 17, -700 .. -1267, 107, -501]` | `echocaverns`, `deepmagma`, `deeprot` (13,841 open) |
| `beyond_merged` | `beyond_deepest_dark:ancientruins` | `[-352, ~, -304]` (627m) | `-22,-19` | 2 | `[-362, 53, -313 .. -327, 86, -280]` | `forgottenvalley`, `deepforest`, `echoing_forest`, `sculk_woods` (9,814 open) |
| `beyond_merged` | Remaining 5 Beyond structures | `abondedancientcity` (`[2688, ~, 960]`), `abondedancientvillage` (`[-560, ~, 1632]`), `ancientcatacombs` (`[272, ~, -3104]`), `ancientportal` (`[1408, ~, 48]`), `crystallcave` (`[-1504, ~, 0]`) | - | - | - | All locate cleanly in `7–3,099 ms` |

Also verified on live dedicated servers:
- **Live `/reload` (`full_expedition`):** `@20:reload` completed cleanly (`loaded 9 material records`), zero errors added by All the Sculk.
- **ProjectE Override Diagnostics (`emc`):** Tested both default `PROTECTED` boot (`emc policy: PROTECTED (progression items guarded)`) and explicit higher-priority datapack override (`world/datapacks/override_test` setting custom EMC values); `/allthesculk status verbose` accurately detected and reported the bypass IDs and values (`deeperdarker:heart_of_the_deep=4096`, `callfromthedepth_:echoshardfragment=21`, `allthesculk:echoing_lure=1536`).
- **Save Profile Protection (`beyond_merged` upgrade guard):** Loaded an existing unmerged `world/data/allthesculk_profile.dat` (`"core"`) with `enableBeyondDeepestDarkMerge=true` and `beyondDeepestDarkAllowProfileUpgrade=false`; server refused silent profile rewrite (`world profile: core`) and preserved `world/dimensions/beyond_deepest_dark/darkbeyond/` untouched.

---

## 5. Methodology & Coverage Boundaries

- **Verified by runtime execution (GameTests + live dedicated server runs):** Dimension removal/recovery, key recipe & portal links, summon/credit/Stalker/arena isolation, Cataclysm recipe suppression (`cataclysm_tools` + `CataclysmWeaponery`), Delight marrow cutting & chest supplies, Soul Elytra fusion recipe resolution, ProjectE EMC derivation + override detection, Regrowth feature stripping + collectible toggle, Create `0.5.1.j` & `6.0.8` 9:1 compacting recipes, Deep Dark Trader trades, Sculk Horde ally/protection tags, Warden/AbyssalWarden Heart drop attribution, Beyond Deepest Dark unmerged/merged grid + `AncientFallen` safety + profile lock, 5-seed sampling, structure locating/chunk scanning, and `/reload`.
- **Verified by static / decompiled bytecode inspection:** `blockwardens` (`1.0`) empty refmap / hardcoded SRG shrieker mixin behavior, `resonant_synthesis` Create `6.0` Flywheel `VisualizationContext` linkage, `super_warden` `SWPatch` sonic boom replacement, and third-party license/dependency metadata across all archives.
- **Upstream defects observed outside ATS:** Upstream `sculks_of_arda:deepslate_light_craft` recipe JSON error and missing `ardas_vanilla` / `callfromthedepth_` tag entries exist in baseline; `beyond_deepest_dark:epd_1` and `beyond_deepest_dark:sv` features emit vanilla `Detected setBlock in a far chunk`, and `beyond_deepest_dark:abondedancientvillage` contains empty upstream jigsaw pool names.
- **Not verified in this headless build environment:** Interactive graphical client rendering (entity animations/shaders with GeckoLib/Epic Fight/Iron's Spellbooks) and manual two-player graphical LAN/dedicated-server login with live audio playback remain unexecuted in this headless Linux environment (core client/sound checks ran in `0.1.x`).
