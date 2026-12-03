# FAQ and troubleshooting

## Getting in

**Where do I find reinforced deepslate?** You can't obtain it in survival. Use the frame at the centre of an Ancient
City. In the Otherside, exit portals come with their own frames.

**The key does nothing when I click the frame.** Click *inside* the frame (for example the top of its bottom row). The
inside must be completely empty and 2-21 blocks wide and tall. The action bar tells you what is wrong. Keys only work
in the Overworld and the Otherside.

**Clicking the frame with the Heart of the Deep does nothing.** The Heart is now an ingredient of the Depths key. Craft
the key. (Servers can re-enable `heartIgnites`.)

**I can't find a Heart of the Deep.** Every Warden drops one. Wardens appear in the Deep Dark when sculk shriekers are
triggered several times. Some Call from the Depths ancient towers in the Otherside also house a Warden.

**My echo shard won't make fragments.** Put a single echo shard in any crafting grid. If nothing appears, the server
has turned off `echoShardSplit`.

**Why did the game warn about "Experimental Settings"?** Every world with a modded dimension shows it. It is safe.

## In the Otherside

**I'm lost. How do I get home?** Walk back into the portal you arrived through. If you can't find it, relight any
reinforced deepslate frame in the Otherside with your key, or set your spawn with a bed so dying brings you back to the
Otherside rather than the Overworld (beds work there).

**I came out at the wrong Ancient City.** Your way home is tied to the portal you *arrived* at. Going back through a
different Otherside portal takes you to wherever that portal leads.

**"No safe exit near …"** The far side would put you in lava, acid or a boss arena's protected blocks. You stay where
you are. Use a different frame, or clear the area on the other side.

**Mobs keep spawning around my base.** Hostile mobs spawn at light level 7 or lower. Light the area well.

**A tree looks short.** Arda's trees are shortened to fit under low cave ceilings instead of being cut off by the roof.

## Bosses

**I used the key and nothing happened.** Hold the key in your *main* hand and click the altar block itself (Sacrificial
stone, Sorrow stone or Darkstone). If the boss is already alive nearby, the altar refuses and keeps your key.

**The arena's spawner is gone and there's no core.** Cores only appear after a fight that started in that arena with
All the Sculk installed. An operator can place the core item inside the matching arena.

**My Shadow or Radioactive core stopped progressing.** It only progresses while the arena is loaded, so stay nearby. A
Shadow core also needs to stay dark (block light 3 or less); right-click it to see its status.

**My Hollow Agony Key isn't filling.** Kills count only in the Otherside, only for hostile creatures, and only when you
made the kill. With several hollow keys, the first one in your inventory fills first.

**My Dim Abyss Key isn't attuning.** Both your feet and your eyes must be at block light 0: no torch, lantern or glowing
block nearby.

## Items and materials

**My Ancient World Portal Igniter disappeared.** It is retired: its dimension no longer exists. See [Materials](MATERIALS.md#retired-items).

**Why do I have two different "Sculk Bone" items?** They come from different mods and make different things. See
[Materials](MATERIALS.md#two-items-called-sculk-bone).

**Where did Call's and Arda's diamond ores go?** They no longer generate in the Otherside; Deeper and Darker's Sculk
Stone Diamond Ore takes their place. Blocks you already own still work.

## Existing worlds

**What happened to the Depths and Sculk World dimensions?** They are removed when the world loads. Their files stay on
disk and come back if a server sets `removeDonorDimensions = false`. See [Existing worlds](UPGRADING.md).

**Back up your world** before adding All the Sculk to a world in progress.

## Crashes and warnings

**The game crashed with "Feature order cycle found" when entering the Otherside.** Update to All the Sculk 0.1.1 or
newer. This happens when another mod or data pack adds world-generation features that make two features run in one
order in some Otherside biomes and in the opposite order in others; older versions could not resolve that. The world itself is not damaged:
after updating it loads and the Otherside generates.

**The log says "The Otherside's biomes list … pair(s) of placed features in opposite orders".** This is the same
conflict, handled: everything still generates. The lines that follow name the two features and the biomes involved;
`/allthesculk status` shows them too. You only need to act if a pack author wants the warning gone (see
[Pack authors](PACK_AUTHORS.md#feature-order)).

## Reporting a problem

Run `/allthesculk status` and include its output, your mod list and `logs/latest.log` in your report.
