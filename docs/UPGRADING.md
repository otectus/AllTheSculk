# Existing worlds, upgrades and uninstalling

**Back up the world folder first.** Nothing below deletes, regenerates or rewrites existing chunks, inventories or
builds, but new chunks will generate differently.

## Installing into an existing world

The world's `level.dat` stores each dimension's generator. On load, Minecraft 1.20.1 uses a dimension definition
from the active data packs in preference to the stored one (`WorldDimensions#bake`). With All the Sculk installed,
the Otherside therefore uses the integrated 21-biome source for **new chunks** automatically. No adoption step is
needed. This was tested on a world created without the integration (seed 20261202): its `level.dat` held Deeper and
Darker's 4-biome source, and after installation `/allthesculk status` reported 21/21 habitats and newly generated
chunks contained Call and Arda biomes.

| What | After installation |
|---|---|
| Already-generated Otherside chunks | unchanged (original biomes, blocks, structures) |
| New Otherside chunks | integrated biomes, surfaces, ores, landmarks |
| Seams | where old and new chunks meet, terrain shape matches (same noise) but biome, surface block and decoration can change abruptly at the chunk edge |
| Items, chests, builds, legacy blocks | unchanged; every upstream ID stays registered |
| Call's and Arda's dimensions | **removed** when the world loads (the next save drops them from level.dat). Their region folders under `dimensions/callfromthedepth_/` and `dimensions/sculks_of_arda/` stay on disk, untouched, but nothing there is reachable: items, builds and entities in those dimensions are out of play |
| Players saved in those dimensions | moved on login to their respawn point, or the world spawn on solid ground, with a message |
| Old lit portals into those dimensions | in the Overworld or the Otherside, touching one or using the key on it relights the frame as an Otherside portal; anywhere else it is cleared |
| Arda's Ancient World Portal Igniter | deleted from any inventory or opened container that holds one; no longer craftable |
| Arda boss arenas whose spawner was already used | get a dormant core after the next fight there; arenas emptied before installation have none (an operator can place the core item inside the arena) |
| Existing Otherside portals | unchanged; links are recorded from the first crossing after installation |

To keep Call's and Arda's dimensions (sealed, operator access only), set `world.removeDonorDimensions = false` in
`config/allthesculk-common.toml` before loading the world; a world already saved without them gets them back on its
next load, with the region files that were left in place.

To keep the old Otherside layout instead, put a data pack with Deeper and Darker's original
`data/deeperdarker/dimension/otherside.json` above the mod (see `docs/PACK_AUTHORS.md`).

## Updating All the Sculk

Replace the JAR. Updating `0.1.x` → `0.3.0` needs no world or config changes unless you want to customize `[integrations]` in `config/allthesculk-common.toml`:
- Without optional add-ons, existing `core` worlds continue identically (`21` biomes, `5` habitats).
- Adding Groups 1–2 optional mods (`#1`–`#14`) later activates their compatibility bridges automatically on the next load (newly explored Otherside chunks receive adapted dungeons, veins, or Spellbooks ruins while already-generated chunks remain untouched).
- ProjectE knowledge already stored in a world is never wiped (`compat_emc_guard` blocks transmutation of protected progression items under `PROTECTED`).
- World profile metadata is saved in `<world>/data/allthesculk_profile.dat`.

## Opt-in Beyond Deepest Dark Merge (`merged_bdd`): Backup, Upgrade, Recovery & Rollback

By default (`enableBeyondDeepestDarkMerge = false`), `beyond_deepest_dark` stays completely unmerged (`beyond_deepest_dark:darkbeyond` remains an independent dimension) while All the Sculk resolves only the Echo Nugget recipe overlap.

### Enabling `merged_bdd` on a world
- **New worlds:** Set `enableBeyondDeepestDarkMerge = true` in `config/allthesculk-common.toml` before creating the world. The Otherside spawns with all **27 biomes** (`6×5` climate grid) and `world/data/allthesculk_profile.dat` records `merged_bdd`.
- **Upgrading an existing `core` world:**
  1. **Shut down the server and back up the entire world folder** (`world/`). Do not delete `dimensions/beyond_deepest_dark/darkbeyond/` region files.
  2. Set both `enableBeyondDeepestDarkMerge = true` and `beyondDeepestDarkAllowProfileUpgrade = true` in `config/allthesculk-common.toml`. Without `beyondDeepestDarkAllowProfileUpgrade = true`, All the Sculk refuses a silent profile rewrite, warns operators on start, and leaves the world on `core`.
  3. On load, newly generated Otherside chunks use the 27-biome grid (explored chunks remain untouched). Existing Overworld/Otherside `darkbeyond_portal` frames relight into `deeperdarker:otherside_portal` when touched or clicked with The Depths key.
  4. `beyond_deepest_dark:darkbeyond` stays registered on disk so items, builds, and players saved there remain recoverable via legacy portals or `/allthesculk escape`.

### Rollback / disabling `merged_bdd`
- Switching `enableBeyondDeepestDarkMerge` back to `false` on an existing `merged_bdd` save triggers a warning (`refusing silent profile rewrite`) rather than corrupting saved chunk registries.
- Chunks already explored under `merged_bdd` contain `beyond_deepest_dark:*` blocks and biomes; removing `beyond_deepest_dark` itself from a save where chunks were already explored is not reversible without restoring the pre-upgrade backup. To roll back cleanly, restore the backup made prior to enabling `merged_bdd`.

## Upgrading the content mods

The version ranges in `mods.toml` only accept the pinned lines. A different content-mod version needs a re-check:
`/allthesculk status` lists missing IDs, and `tools/gen_data.py` validates against a fresh `/allthesculk inventory`.

## Uninstalling All the Sculk

1. Restore the pre-installation backup if you want the old world back exactly.
2. Otherwise remove the JAR. Deeper and Darker's own dimension definition applies again: new Otherside chunks are
   generated with its four biomes. Chunks generated meanwhile keep the donor biomes, blocks and structures.
3. This mod's items and blocks disappear (Echo Reliquary, renewal keys, Echoing Lures, dormant cores; an arena whose
   core is gone stays empty). Call's and Arda's dimensions come back with their saved region files. `data/allthesculk_portal_links.dat`
   is ignored. Call's and Arda's own portals and dimensions work again as their authors designed.
