# Architecture

All the Sculk is mostly data (a generated data pack inside the mod) plus Java for the parts data cannot express:
portal policy and the removal of the two donor dimensions, a cavern-floor placement for jigsaw structures, a structure
exclusion hook, a feature-order guard for the Otherside, boss renewal, retired items, two loot-modifier types, a structure processor, the material records,
the client music director, the JEI plugin and the diagnostics.

## Data pack (generated)

`tools/gen_data.py` writes everything under `src/main/resources/data/` and `assets/allthesculk/` from tables in that
file, reproducing an upstream file only where the integration has to replace it, and validates every referenced ID
against the resolved registries (`evidence/inventory/*_inventory.json`). Because Forge loads mod data packs in mod
order and this mod loads `AFTER` the three content mods, a file here with the same path as an upstream file replaces
it; tags, biome modifiers and loot modifiers add to the upstream ones.

| Area | Files | Notes |
|---|---|---|
| Otherside dimension | `data/deeperdarker/dimension/otherside.json` | same type and noise settings; `minecraft:multi_noise` with 25 rectangular cells on the two climate axes the Otherside router varies (temperature, vegetation). Cell bounds are measured quintiles (`/allthesculk sample climate`, five seeds), so each cell covers about 4% of the map; D&D's four native biomes hold two cells each. Continentalness, erosion, depth and weirdness are constant (0) in the router, so they are 0 in every entry. |
| Surface rules | `data/deeperdarker/worldgen/noise_settings/otherside.json` | D&D's rules plus one floor rule per donor biome (top block, and the few blocks below where the donor had them), inserted after bedrock and before D&D's own floor rules. Rock below stays `deeperdarker:sculk_stone`. Lost-soul biome floors are lost-soul soil with lost-soul sand patches. |
| Biome repairs | `data/callfromthedepth_/worldgen/biome/{strongsculkswamp,deepamethistforest}.json` | trailing comma removed; unregistered spawn and music IDs replaced. |
| Biome tags | `data/allthesculk/tags/worldgen/biome/{otherside,otherside/*,habitat/*,has_structure/**}.json` | the 21 biomes, per author, five habitats, per-structure host tags. |
| Feature changes | `data/allthesculk/forge/biome_modifier/otherside/*.json` | scoped to Otherside biomes only. Removes redundant generic ores, deepstone/deepslate-targeted deposits and roof-placed vegetation; adds D&D's sculk stone ores, Call deposits retargeted onto sculk stone, Arda granulite and sacred obsidian deposits, cavern-placed copies of Arda trees (clipped to cave headroom) and surface plants, Arda's wisterya rocks and tree as vegetation, and confines three upstream `forge:any` features to their own habitats. |
| Spawns | `.../otherside/spawns_*.json` | additive: common D&D mobs at low weight everywhere; a few compatible neighbours in D&D biomes. |
| Structures | `data/{callfromthedepth_,sculks_of_arda}/worldgen/structure/*.json` | same IDs; type `allthesculk:cavern_jigsaw`; habitat host tags; beard terrain adaptation. Spacing and exclusion zones in the matching `structure_set` files where changed. |
| Recipes | `data/callfromthedepth_/recipes/depthkeycraft.json`, `data/allthesculk/recipes/**` | the key at its upstream ID (Sculk Piece, Heart of the Deep, Echo Shard Fragment); optional recipes gated by `allthesculk:config` conditions; boss renewal items and the Sorrow Key tempering (`renewal/`); Arda's igniter recipe disabled (`forge:false`). |
| Arda biome ambience | `data/sculks_of_arda/worldgen/biome/*.json` | Arda's eight biomes with ambient loops, mood sounds and fallback music borrowed from neighbouring biomes (Arda ships no audio). |
| Renewal tags | `#allthesculk:retired`, `#allthesculk:hunter_trophies`, `#allthesculk:radioactive_fuel` (items), `#allthesculk:irradiating`, `#allthesculk:boss_altars` (blocks) | data-driven inputs of the renewal and retirement code. |
| Music profile | `assets/allthesculk/allthesculk_music/otherside.json` | habitat pools, per-track gains from measured loudness, timing, boss themes (docs/MUSIC.md). |
| Advancements | `data/callfromthedepth_/advancements/{key,depthsentrance,sunlight}.json`, `data/allthesculk/advancements/**` | same upstream IDs with updated triggers; the `allthesculk` tab; recipe-book unlocks. |
| Loot | `data/allthesculk/loot_modifiers/**`, `data/allthesculk/loot_tables/**`, `data/forge/loot_modifiers/global_loot_modifiers.json` | additive, table-scoped. |
| Material records | `data/allthesculk/allthesculk/materials/*.json` | versioned records, validated at load. |

## Java

| Class | Role |
|---|---|
| `portal/KeyIgnition` | Forge-bus `RightClickBlock` at HIGH priority. Key: cancels the event and calls `OthersidePortalBlock#spawnPortal` (D&D's own frame validation and creation); relights legacy donor portals; one portal and one message per successful use; durability only if configured. Heart of the Deep: refused only when the click would light a valid frame. Arda igniter: refused. The upstream method descriptors are listed in the class comment. |
| `portal/PortalTravel` | `EntityTravelToDimensionEvent` at HIGHEST, acting only for entities touching one of the three mods' portal blocks. Otherside crossings between the Overworld and the Otherside are deferred one tick and re-run through a link-aware teleporter: the player's own origin first, then the portal's last link, then D&D's 64-block POI search, then a new exit. Travel into Call's or Arda's dimension is refused and the frame relit. |
| `portal/PortalLinks` | `SavedData` (`data/allthesculk_portal_links.dat` in the Overworld): portal-to-portal links both ways, plus each player's origin and arrival portal. Stale entries are dropped on use. |
| `portal/OthersidePortals` | portal rectangles, arrival safety (no lava or Call acid in or beside the portal), and a safe exit builder ported from `OthersideTeleporter#makePortal` that never clears `#allthesculk:portal_protected` blocks or block entities. |
| `portal/LegacyPortals`, `portal/DonorDimensions` | relight old donor portals; notify players in a donor dimension; `/allthesculk escape`. |
| `world/CavernJigsawStructure` | `allthesculk:cavern_jigsaw`: identical to `minecraft:jigsaw` except on the Otherside generator, where the assembled structure is moved so its box bottom sits on the lowest cave floor with the configured clearance at the chunk centre (read from the generator's base noise column, so no neighbour chunks are generated), clamped below `max_y`. The pieces are assembled once with the same random a vanilla start uses and then translated, so jigsaw completion is unchanged. |
| `mixin/StructureMixin` | `Structure#findValidGenerationPoint` returns empty for structures in `#allthesculk:excluded_from_otherside` on the Otherside generator. This is needed because Arda adds its biomes to vanilla `has_structure/*` tags, and biome tags are additive. |
| `world/FeatureOrder`, `mixin/ChunkGeneratorMixin` | wraps every chunk generator's feature order. Vanilla's order is used whenever it exists; only when vanilla reports a feature order cycle on the Otherside generator (another mod or data pack added a feature that some Otherside biomes list in a different position) is the order rebuilt with vanilla's traversal minus the edges that close a cycle. Every feature is still placed; the relaxed pairs are logged and shown by `/allthesculk status`. Other dimensions keep vanilla's behaviour. |
| `mixin/WorldDimensionsMixin` | filters `callfromthedepth_:depth` and `sculks_of_arda:sculk_world` out of `WorldDimensions#bake` (new worlds, loaded worlds, integrated and dedicated servers). The next save drops them from level.dat; region folders are untouched. Config `removeDonorDimensions`. |
| `mixin/compat/DepthPortalBlockMixin`, `SculkWorldPortalBlockMixin` | HEAD of the two upstream portal blocks' `entityInside` (`entityInside`/`m_7892_`, remap off): upstream would call `changeDimension(null)` once the dimension is gone. Contact relights the frame as an Otherside portal (Overworld/Otherside) or clears it. |
| `portal/DonorDimensions` | on login, reads the player's saved dimension from playerdata (or level.dat for the single-player host); if it names a removed dimension the player is moved to their respawn point or the world spawn. Unregisters Arda's `/teleportssculks`. |
| `content/RetiredItems` | `#allthesculk:retired` (Arda's igniter): removed from creative tabs (mod bus), deleted from player inventories, open containers, the cursor and item entities. The item stays registered because Arda's own code looks it up. |
| `boss/*` | `Boss` (the seven encounters), `RenewalItem` + `KeyAttunement` (Call keys refilled by kills or darkness; tempering is a blasting recipe), `DormantCoreBlock`/`BlockEntity`/`Item` (Arda arenas: catalysts + experience, trophies + vigil, fuel + irradiation; completion places Arda's own spawner), `ArenaRegrowth` (anchors an Arda boss that first appears inside its arena and places a core when it is killed or discarded; golem cores drink nearby mob experience), `AltarGuard` (no second key while that boss is alive), `StalkerLure` (awakened temple vases in per-level saved data). |
| `client/music/*` | `MusicDirector` (Forge bus, client): cancels other MUSIC sounds in profile dimensions and plays `DirectedMusic` instances (non-positional, faded, gain-matched); `MusicProfiles` loads profiles on resource reload. |
| `client/compat/jei/*` | `@JeiPlugin`: Otherside Portal, Boss Encounters, Boss Renewal and Material Equalization categories; info pages; catalysts; hides retired items; updates material recipes when the server's records arrive. |
| `Network` | one clientbound packet with the validated material records, sent on `OnDatapackSyncEvent` (before recipe/tag packets, so JEI rebuilds with them). |
| `world/FillEmptyContainerProcessor` | gives a loot table to template containers of one block type that have no `LootTable` and no items. |
| `loot/AddTableModifier`, `loot/CanonicalAwardModifier` | bonus rolls (gated by `bonusLoot`); award-time replacement of mapped duplicates (never block drops, never stacks with NBT; chains rejected at load). |
| `material/MaterialRecords` | reload listener for material records; rejects a bad reload as a whole and keeps the previous set. |
| `diag/*`, `command/ATSCommand` | status, sampling, scan, inventory, material and arena lookups. |
| `client/ClientTooltips` | lang-driven hint lines on upstream items; registered only on the client. |

Generator identity: "the Otherside generator" means a `NoiseBasedChunkGenerator` whose settings are
`deeperdarker:otherside`, so a pack-defined dimension on those settings behaves the same way.
