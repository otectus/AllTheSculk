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

Replace the JAR. 0.1.1 needs no world or config changes. A world that crashed on entering the Otherside with "Feature
order cycle found" loads normally after the update, and a Dormant Shadow Core that refused further trophies accepts
the kinds it is missing.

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
