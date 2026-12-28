# The Depths key and portals

The **Depths key** (from Call from the Depths) is the only way into the Otherside.

## The three ingredients

| Ingredient | From | Where to get it before entering |
|---|---|---|
| **Sculk Piece** | Arda's Sculks | Ancient City chests (Arda's Sculks adds 1-3 extra rolls to every Ancient City chest; about one roll in three is 1-4 Sculk Pieces). Also dropped by Arda's sculk creepers, endermen and foxes, which spawn in the Overworld's Deep Dark, and by Wardens. |
| **Heart of the Deep** | Deeper and Darker | Every Warden drops one. (If *Warden Reborn* is installed with `replaceVanillaWarden = true`, keep `rollVanillaWardenLoot = true` in `config/wardenreborn-common.toml`; `/allthesculk status` warns if this blocks Hearts.) |
| **Echo Shard Fragment** | Call from the Depths | Split one **echo shard** (Ancient City chests) into nine fragments in a crafting grid. Nine fragments make a shard again. |

The Warden Carapace is no longer part of the key. It still comes from Ancient City chests and Wardens and is still
used for Deeper and Darker's warden gear.

## Crafting

![JEI crafting grid showing the unified Depths Key recipe for unlocking the Otherside portal](/screenshots/docs/all-the-sculk/jei-depths-key-crafting.webp "Unified Depths Key recipe combining Sculk Piece, Heart of the Deep, and Echo Shard Fragment.")

```
 .  .  P      P = Sculk Piece (tooth)
 .  H  .      H = Heart of the Deep (heart)
 F  .  .      F = Echo Shard Fragment (handle)
```

Any 3x3 crafting grid works, and the mirrored diagonal (Piece top left, Fragment bottom right) works too. The recipe
keeps Call from the Depths' own ID (`callfromthedepth_:depthkeycraft`) and makes exactly one key.

Picking up any of the three ingredients, or an echo shard, unlocks the key, shard-split and fragment recipes in your
recipe book. This works even with the `doLimitedCrafting` game rule on.

## Lighting a portal

![JEI category explaining how the unified Depths Key ignites the reinforced deepslate Otherside portal](/screenshots/docs/all-the-sculk/jei-otherside-portal-guide.webp "JEI integration documents the single unified Depths Key entrance to the Otherside.")

1. Find a **reinforced deepslate frame**. Every Ancient City has a large one at its centre. Reinforced deepslate cannot
   be obtained in survival, so in the Overworld you will use these frames.
2. The inside of the frame must be empty: 2 to 21 blocks wide and 2 to 21 blocks tall.
3. Hold the key in either hand and right-click inside the frame (for example, the top of the frame's bottom row).

The frame fills with an Otherside portal and you hear a sculk catalyst bloom. **The key is not used up.**

Messages you may see:

| Message | Meaning |
|---|---|
| *The Depths key opens the way to the Otherside.* | Done. |
| *Not a complete reinforced deepslate frame…* | A frame block is missing or the inside is too big or too small. |
| *Something blocks the inside of the frame.* | Clear the block you clicked into. |
| *This frame is already open.* | It is already a portal. |
| *The Depths key only opens frames in the Overworld or the Otherside.* | Keys do nothing in the Nether, the End or other dimensions. |

## Travelling

Step into the portal. You arrive at the same X and Z in the Otherside (the two dimensions are on the same scale). If
there is already an Otherside portal within 64 blocks, you come out of it. Otherwise a new 6x3 portal with a
reinforced deepslate frame is built on the nearest safe floor. A standing platform is added only if there is no floor.

Exits are never built inside lava or Call from the Depths' acid, and never by clearing a boss spawner, altar or
chest. If no safe spot exists, you stay where you are and see *No safe exit near x y z…*. Try another frame, or clear
the far side.

## Getting home

**Walk back through the portal you arrived at.** All the Sculk remembers, for each player, which Overworld portal they
entered through and where they arrived. Going back takes you to *your* portal, even when another Ancient City's portal
is closer, or another player has used your arrival portal since. These links survive server restarts.

If your arrival portal goes out, relight the same frame with the key (it is reusable). It is the same portal, so it
still takes you home. A portal in a *different* frame has no link yet: it leads to the nearest Overworld portal
within 64 blocks of the same coordinates, or a new one is built there.

## The Heart of the Deep and old igniters

- Clicking a frame with the **Heart of the Deep** does nothing (*The Heart of the Deep is the heart of the Depths
  key…*). The Heart is still used in Deeper and Darker's own recipes. A server can let the Heart open frames again with
  `heartIgnites` ([Configuration](CONFIGURATION.md)).
- Arda's **Ancient World Portal Igniter** is retired: it can no longer be crafted, and any copy in a world is deleted
  when a player holds or finds it.

## Old portals in existing worlds

Portals to Call from the Depths' or Arda's own dimensions can still be standing in worlds that played without
All the Sculk. Those dimensions no longer exist, so:

- In the Overworld or the Otherside, touching an old portal (or using the key on it) **relights its frame as an
  Otherside portal** (*This old portal has been relit…*). Step out and back in.
- Anywhere else the old portal simply fades.

## Beyond Deepest Dark (optional merged profile, `0.3.0`)

By default (`enableBeyondDeepestDarkMerge = false`), *Beyond Deepest Dark*'s own dimension and Ancient Prism stay
untouched. When the opt-in merged profile (`merged_bdd`) is enabled:

- The **Depths key** remains the single entrance to the integrated Otherside.
- Existing `beyond_deepest_dark:darkbeyond_portal` frames in the Overworld or the Otherside relight into Otherside
  portals when touched or clicked with the Depths key (frames inside `beyond_deepest_dark:darkbeyond` stay open so
  players saved there can leave, alongside `/allthesculk escape`).
- The **Ancient Prism** (`beyond_deepest_dark:darkbeyond`) stops lighting portals and instead acts inside the Otherside
  as a reusable locator pointing to the nearest **Ancient Tomb** (`#allthesculk:beyond_ancient_tomb`, 3-second cooldown).
  See [Optional integrations](INTEGRATIONS.md) and [Existing worlds and upgrading](UPGRADING.md).
