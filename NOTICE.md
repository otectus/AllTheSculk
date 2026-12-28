# Notice

All the Sculk is licensed under GPL-3.0-only (see LICENSE). It integrates, and requires, three mods by other authors.
None of their JARs, structure templates, models, textures or sounds are included in this mod's release.

## Core required mods

| Mod | Authors | Licence |
|---|---|---|
| Deeper and Darker | Kyanite Team | AGPL-3.0 |
| Call from the Depths | RN6 (made with MCreator) | Academic Free License 3.0 |
| Arda's Sculks | Arda | LGPL-2.1 |

## Optional integration targets (`0.3.0`)

All the Sculk `0.3.0` supports optional compatibility with the Forge 1.20.1 third-party mods below via event handlers,
reflection hooks, mixins, and generated compatibility packs. None of their JARs, code, templates, textures, or audio
are required or distributed with All the Sculk.

| Optional Mod | Mod ID | Authors (from `mods.toml`) | Declared Licence |
|---|---|---|---|
| Dungeons And Villages: Deeper and Darker | `pv_dav_darker_structures` | Kononets | MIT |
| Resonant Synthesis | `resonant_synthesis` | Ringoway | All Rights Reserved |
| Deeper and Darker: Spellbooks | `darkermagic` | RevTheSprout, MilkStache | All Rights Reserved |
| D&D to Cataclysm Progression | `deeper_and_darker_to_cataclysm` | armya | Not specified |
| Deeper and Darker Delight | `deeperdelight` | Komikan | All Rights Reserved |
| Ignitium Soul Elytra Chestplate Addon | `deeperenderelytra` | iamfeitan | All Rights Reserved |
| Deeper and Darker ProjectE EMC | `deeperdarker_emc` | KURONAMI | All Rights Reserved |
| Deep Dark: Regrowth | `deep_dark_regrowth` | Clorofite | Academic Free License v3.0 |
| Create: Deep Dark | `create_deep_dark` | robinfrt | All Rights Reserved |
| Deep Dark Trader | `deep_dark_trader` | Leonxkingx | Not specified |
| Sculk Horde | `sculkhorde` | Team Peril | Apache License 2.0 |
| Epic Fight – Super Warden | `super_warden` | Merlin204 | All Rights Reserved |
| One Warden For Each Ancient City | `blockwardens` | PreciseModpacker | All rights reserved |
| Warden Reborn | `wardenreborn` | Jastkub | MIT |
| Beyond Deepest Dark | `beyond_deepest_dark` | steve | Not specified |

To repair or extend upstream definitions, the core generated data pack and optional `builtin_packs/` contain modified
JSON data files targeting the Mods listed above (generated deterministically by `tools/gen_data.py`). Structures always
place each mod's own installed templates by ID.

The Echo Reliquary and renewal item textures are original work drawn in `tools/gen_assets.py`.
