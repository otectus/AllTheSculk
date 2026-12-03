# Verification report: All the Sculk 0.1.0

Environment: Linux, OpenJDK 17.0.21, Forge 47.4.23, the three pinned content mods (hashes in DEPENDENCIES.md),
GeckoLib 4.8.4. Test seed 20261202 unless stated; five-seed suite: 1, 42, 20261202, 8675309, 1234567890123. Dates:
2026-12-02. Evidence files are under `evidence/`.

Each result is labelled **static** (from the archives or the code), **automated** (GameTests or scripted server
runs), or **in-game** (a person playing). **No in-game play test has been run.** Everything below is static or
automated. Rows marked *not verified* are outstanding.

## 1. Build and installation

| Check | Kind | Result |
|---|---|---|
| Upstream pins | automated | `verifyUpstreamPins`: all three SHA-256 match on every build |
| Compile, `check_mod.py` | automated | pass; 0 errors, 0 warnings |
| Release JAR contents | static | 468 entries: this mod's classes, refmap, generated data, lang, models and original textures, the music profile. No upstream templates, sounds, models or textures (0 `.nbt`/`.ogg`). SHA-256 `7b6b2900edcd6dac897ce44274986669f6521ff8e7badb023c95b2adab6f6c00` |
| Dev dedicated server boot | automated | no integration errors; status "no problems found". Remaining log errors are upstream (Call tag references to unregistered items, Arda's `deepslate_light_craft` recipe, Arda `ardas_vanilla` tag entries) and occur identically without this mod |
| Production dedicated server (installer-built Forge 47.4.23, release JAR, pinned upstream files) | automated | boots; all four mixins apply in the SRG environment (`Structure`, `WorldDimensions`, Call's `DepthPortalBlock`, Arda's `SculkWorldPortalBlock`; debug log), both donor dimensions removed, status clean, 0 errors, save and stop clean |
| Dev client (headless gamescope, JEI 15.20.0.135) | automated | Quick Play into a generated world; JEI registered the plugin's recipes ("Registering recipes: allthesculk:jei took 11 ms"), no plugin errors; the retired igniter was removed from Arda's creative tab; music director run below. Two-player join/reconnect: *not verified* |
| Dedicated-server client-class load | automated | client tooltip class registered only on `Dist.CLIENT`; dedicated server boots |

## 2. Entry without cheats

| Check | Kind | Result |
|---|---|---|
| Ingredient sources | automated | GT `keyIngredientSourcesWithoutCheats`: Warden loot yields the Heart of the Deep; 400 rolls of `minecraft:chests/ancient_city` produce Sculk Pieces, Warden Carapaces and echo shards |
| Key recipe | automated | GT `keyRecipeExactInputsAndMirroring`: Sculk Piece, Heart of the Deep, Echo Shard Fragment at `callfromthedepth_:depthkeycraft`, one key out, mirrored form works, the Warden Carapace no longer fits, two-of-three does not, old catalyst/bone recipe gone |
| Shard split | automated | GT `echoShardSplitConservesValueBothWays`: 1 → 9 → 1; exactly one single-ingredient echo shard recipe exists |
| Discovery | static + automated | `callfromthedepth_:key` (same ID) completes on any ingredient and grants the key, split and fragment recipes (GT `advancementsTeachTheRoute`). `doLimitedCrafting` unlocks: static only |
| Ignition | automated | GTs: frame lit once with main or off hand; key kept and undamaged; second click no-op; obstructed and broken frames stay unlit; Heart of the Deep and Arda igniter refused without being consumed; legacy Depth portal relit by the key |
| Round trip, two nearby cities | automated | GT `linkedReturnsForTwoNearbyCities`: two players, portals 12 blocks apart, both cross, both return to their own portal |
| Unsafe destination | automated | GT `unsafeDestinationLeavesPlayerAtSource`: lava beside the linked exit → player stays at the source |
| Persistence | automated | GT `portalLinksSurviveSaveAndLoad`. Return after a real server restart: *not verified in-game* |
| Removed donor dimensions | automated | GT `donorDimensionsAreRemoved`, `steppingIntoLegacyPortalIsSealedAndRelit` (contact through the upstream block's `entityInside`, no crash), `playerSavedInRemovedDimensionIsRelocated`; dev, production and existing-world boots: both removed, region folders left on disk; `removeDonorDimensions=false` restores them on the next load and `true` removes them again (level.dat checked each time) |
| Retired igniter | automated | GT `ardaIgniterIsRetired`: recipe gone, held stack deleted, dropped stack never spawns; creative tab removal seen in the client log |
| Full survival route by a player | in-game | *not verified* |

## 2b. Boss renewal (automated, GameTests)

| Boss | Test | Result |
|---|---|---|
| Stalker | `lureNeedsATempleAndAwakenedVaseReleasesAStalker` | lure refused outside a temple and not consumed; ripening vase cannot be broken; ripe vase releases a Stalker |
| Agony Soul | `hollowAgonyKeyFillsWithOthersideKills` | the last kill in the Otherside turns the key into Call's Agony Key in the same slot |
| Marble Guardian | `sorrowKeyIsTemperedInABlastFurnace` | blasting recipe, 12000 ticks, outputs Call's Sorrow Key; all four renewal items craftable |
| Deep Darkest Spawn | `dimAbyssKeyAttunesInTotalDarkness` | in a sealed dark pocket in the Otherside the key becomes Call's Abyss Key |
| Sculk Golem | `golemCoreWakesWithCatalystsAndDrinksExperience` | asleep core takes no XP; catalysts wake it; full XP regrows Arda's spawner |
| Shadow Hunter | `shadowCoreNeedsTrophiesThenAVigil` | trophies taken, four kinds required; vigil completes in the dark into Arda's spawner |
| Radioactive Warden | `radioactiveCoreChargesAmongRadioactiveBlocks` | fuel plus eight radioactive blocks completes into Arda's spawner |
| Arenas | `coresArePlacedOnceAndOnlyAtArenas` | one core per anchor; a boss spawned outside its arena gets no anchor |
| Double summons | `altarRefusesSecondSummonWhileBossIsAwake` | key kept while the Agony Soul is awake nearby |

Full fights after a renewal (the upstream fight itself, rewards, multiplayer): *not verified in-game*.

## 2c. Music director (automated, dev client with sound)

Scripted Quick Play run, trace in `evidence/client/music_director_trace.log` (opt-in `-PmusicTrace`). Observed in order:
profile active on entering the Otherside; first ambient track 13-14 s later (vanilla *Ancestry*, Call *Memory* in two
runs) at its measured gain; after a teleport into a soul habitat the playing track faded 20 s later (not in that pool);
a Shadow Hunter brought in its theme, `/stopsound @a` stopped it and the director restarted it, killing the boss faded
it after the linger; ambient resumed after 10-20 s (*Hymn for the Lost Souls* at gain 0.468, D&D *Deeplands* at 0.785);
a Stalker faded music to silence; a `record` sound ducked ambient music; leaving for the Overworld switched the
director off. Whether it *sounds* good to a listener: *not verified*.

## 3. Biome mix (automated, engine sampler)

`/allthesculk sample biomes <seed> 8192 64`: ±8,192 blocks, 64-block grid, y = 24, 56, 88 (198,147 samples per seed).
Reports: `evidence/biomes/integrated/`. Baseline (unmodified Otherside): `evidence/biomes/baseline/`.

| Seed | Biomes present | Share range (per biome) | Farthest "nearest occurrence" from 0,0 |
|---|---|---|---|
| 1 | 21 | 3.8–8.3% | 580 |
| 42 | 21 | 3.6–8.0% | 730 |
| 20261202 | 21 | 3.7–8.2% | 326 |
| 8675309 | 21 | 3.7–8.3% | 572 |
| 1234567890123 | 21 | 3.5–8.3% | 716 |

The source is 2D (identical counts at all three heights). Every family occurs within 2,048 blocks of the origin on
5/5 seeds. Baseline for comparison: 4 biomes (blooming caverns ~35%, deeplands ~28%, overcast columns ~24%,
echoing forest ~12%). Arrival points other than the origin, cross-mod boundaries inspected visually, and generation
order reproducibility: *not verified*.

## 4. Terrain, features and materials

| Check | Kind | Result |
|---|---|---|
| Feature-order cycles | automated | `tools/feature_cycles.py` on resolved lists: 0 (one cycle was found and fixed during development: upstream `forge:any` features ordered on both sides of the shared ores) |
| Generation errors | automated | fresh worlds, 3 × 121 + 81 chunks generated, saved and reloaded: no exceptions, 0 out-of-range block entities (an unclamped vanilla sculk patch writing at y=128 was found and fixed), 0 far-chunk writes (the rotated 16-wide Arda wisterya tree template wrote outside the generation window; it is now placed unrotated) |
| Surfaces | automated | scan floors per biome: Call and Arda biomes show their topsoil (deepgrass, heated stone, rotted depth stone, sculk grass, moss, ancient sand…); rock below is sculk stone |
| Ores | automated | scans: sculk stone and gloomslate ores of all eight minerals generate; Call/Arda generic ore veins absent; the only remaining granulite diamond ore lines Arda's granulite geodes (kept as a distinctive formation) |
| Distinct deposits | automated | marble ore, heated stone (+ its ores), lost-soul sand, rotted depth stone, bloodgore, immemorial debris, granulite and sacred obsidian present in their habitats |
| Trees | automated | Arda trees clipped to cave headroom. Black birch went from ~1 tree to ~8–10 per 3,600 columns; the rest is limited by headroom (88% of black-birch floors have < 8 blocks clearance on the sample). Balsa: 141 logs in its sample |
| Canonical awards | automated | GT: Arda's diamond/gold/emerald ore blocks never awarded from Ancient City chests; canonical sculk stone ores are |
| Optional recipes | automated | GT `optionalRecipesAndNoRecoveryLoops`: alt Soul Lamp, native lamp kept, mixed masonry 2+2 → 1 with no recovery recipe, Echo Reliquary crafts and is used by no recipe |
| Harvest tests (Fortune, Silk Touch, XP, tool tier) on canonical vs legacy ores | in-game | *not verified* (static: legacy Call/Arda ore loot tables drop exactly 1 item with no Fortune/Silk Touch; canonical uses vanilla ore drops) |

## 5. Landmarks and encounters

Locate on seed 20261202 (`evidence/locate_seed20261202.txt`): all 24 integrated structures found in the Otherside.
`minecraft:mineshaft` and Arda's wisterya structures are not found (excluded as intended). Arena scans
(`evidence/scans/`):

| Arena | Pieces | Key / activator found | Real box (y, after removing the 12-block beard margin) |
|---|---|---|---|
| D&D Ancient Temple | 31 | (vase encounter) | 24–58 |
| Call Sacrificial Bastion | 1 | agonykey chest, stone_of_sacrificial | 39–116 |
| Call Marble Forge | 1 | sorrowkey chest, corruptedstone | 27–116 |
| Call Depths Temple | 5 (complete) | abysskey chest, darkstone altar | 46–116 |
| Arda Sculk Golem | 1 | sculk_golem_spawner | 48–90 |
| Arda Shadow Hunter | 1 | shadow_hunter_spawner | 76–107 |
| Arda Radioactive Warden | 1 | radioactive_warden_spawner (balsa forest) | 77–113 |

Nearest arena distances on that seed: Golem 676, Bastion 323, Marble Forge 896, Depths Temple 1,097, Shadow
Hunter 1,305, Radioactive Warden 2,114 (3,664 before its spacing was reduced to 36 chunks). No arena depends on
another boss (static trace of every activation procedure). Walkable approaches, floor and ceiling clearance seen in
person, fights, phase transitions, rewards, multiplayer credit and repeats: *not verified in-game*.

## 6. Mobs and audio

Static/automated: resolved spawn lists per biome (manifest §5) contain no boss, phase, summon, shelter or
projectile entity; the unregistered `callfromthedepth_:sculkcreeper` is replaced by Arda's sculk creeper. Music
handover is now owned by the director (§2c, automated). Arda's biomes have ambient loops and mood sounds (data).
Spawn cycles, light and fluid checks, how the music sounds to a listener and effect cleanup: *not verified in-game*.

## 7. Pack overrides and save compatibility

| Check | Kind | Result |
|---|---|---|
| Sample pack (new world) | automated | every override observed (PACK_AUTHORS.md table) |
| Invalid records | automated | named by file and ID at startup and in `/allthesculk status`; bad live reload rejected with the previous 9 records kept (`evidence/overrides/invalid_reload.log`) |
| Existing world | automated | world created without the integration: level.dat held the 4-biome source; after installation 21/21 placeable, new chunks mixed, old chunks unchanged |
| Player saved in a removed dimension, uninstall with restore | in-game | *not verified* by a real login (relocation from the saved file covered by GT `playerSavedInRemovedDimensionIsRelocated`) |

## 8. Performance

`evidence/perf_scan_timing.txt`: generating and scanning 121 Otherside chunks takes on average 8,421 ms integrated vs
7,495 ms baseline (+12.4%, 6 samples each). Tick-time percentiles on a populated server, peak memory and large-area
pregeneration: *not measured*.

## Outstanding limitations

- No in-game play test. Fights, rewards, ambient spawns, audio and the full survival route have not been observed by a player.
- Boss renewals are covered by GameTests, not by playing a full renewed fight; their costs are design estimates (docs/BOSSES.md).
- Arda boss arenas emptied *before* installation have no core until an operator places one (inside the arena only).
- Items, builds and players' ender-chest contents are not affected by the dimension removal, but anything stored *inside* Call's or Arda's dimensions is out of play until the dimensions are restored.
- Some Call tracks are mastered 14-24 dB quieter than the rest and cannot be raised (docs/MUSIC.md).
- Black birch and other tall Arda trees are sparse where caves are low (they are clipped, never cut by the roof).
- Large Call landmarks (Marble Forge, Sacrificial Bastion, Depths Temple) occupy most of the 128-block height; their
  `beard_box` terrain adaptation carves them a chamber. How their approaches look and play in person is unverified.
