# Bosses

The Otherside holds seven encounters from the three mods. **Any of them can be your first**: each one's key or
trigger lies in its own landmark, and none needs another boss's drop, advancement or death. The fights themselves
(attacks, phases, music cues, rewards) are exactly as their authors made them.

After a boss is defeated, it can be **fought again, as often as you like**. Each renewal asks for time, effort and
materials from the boss's own region, and each works differently.

| Boss | Mod | Where | First fight | Fight again |
|---|---|---|---|---|
| [Stalker](#stalker) | Deeper and Darker | Ancient Temple | break ancient vases | Echoing Lure on a temple vase |
| [Agony Soul](#agony-soul) | Call from the Depths | Ancient Sacrificial Bastion | Agony key on the Sacrificial stone | Hollow Agony Key, filled with kills |
| [Injured Marble Guardian](#injured-marble-guardian) | Call from the Depths | Marble Forge | Sorrow key on the Sorrow stone | Unforged Sorrow Key, tempered in a blast furnace |
| [Deep Darkest Spawn](#deep-darkest-spawn) | Call from the Depths | Depths Temple | Abyss key on the Darkstone | Dim Abyss Key, attuned in darkness |
| [Sculk Golem](#sculk-golem) | Arda's Sculks | Sculk Golem's hall | its spawner wakes | Dormant Golem Core: catalysts and experience |
| [Shadow Hunter](#shadow-hunter) | Arda's Sculks | Shadow Hunter's arena | its spawner wakes | Dormant Shadow Core: trophies and a vigil |
| [Radioactive Warden](#radioactive-warden) | Arda's Sculks | Radioactive Warden's grove | its spawner wakes | Dormant Radioactive Core: fuel and irradiation |

Where to find each landmark: [Landmarks](LANDMARKS.md). All amounts below are defaults; a server can change them
([Configuration](CONFIGURATION.md#server-config)).

---

## Stalker

**Where:** Deeper and Darker's Ancient Temple (open ground, especially the Deeplands).

![Stalker boss emerging near an ancient vase pedestal inside a dark temple room](/screenshots/docs/all-the-sculk/stalker-boss-encounter.webp "Breaking natural ancient vases triggers the Stalker ambush encounter.")

**First fight:** break the ancient vases that generated in the temple. About one vase in six is a trap; of those,
about one in three releases a **Stalker** (the rest release sculk leeches). Vases you place yourself are always safe.
No Stalkers on Peaceful.

**Rewards:** Soul Crystal.

**Fight again: Echoing Lure.**

```
 D B D      D = Soul Dust      (Sculk Snappers, Sculk Leeches)
 B E B      B = Sculk Bone      (Shattered; Deeper and Darker's bone, not Arda's)
 D B D      E = echo shard
```

1. Use the lure on **any ancient vase inside an Ancient Temple**.
2. The vase echoes for **5 minutes**. Sculk particles rise from it; breaking it early does nothing (the lure is kept).
3. When the particles change, break the vase: a Stalker always comes out.

Limits: one echoing vase within 32 blocks at a time, and not while a Stalker is already nearby. A lure used outside a
temple is refused and not consumed.

---

## Agony Soul

**Where:** Call from the Depths' Ancient Sacrificial Bastion (soul ground and woods).

![Agony Soul winged boss floating above an amethyst-tiled bastion arena](/screenshots/docs/all-the-sculk/agony-soul-boss-arena.webp "The winged Agony Soul boss summoned with the Hollow Agony Key.")

**First fight:** a chest in the bastion holds the **Agony key** (with golden apples and a transmutation note). Hold
the key in your main hand and use it on the **Sacrificial stone**. The key is consumed. (`AltarGuard` inspects `event.getItemStack()`, so off-hand key clicks are also guarded against duplicate summons.)

**Rewards:** Soul of agony, Great soul essence.

**Fight again: Hollow Agony Key.**

```
 F G F      F = Echo Shard Fragment
 S M S      G = gold ingot
 . S .      S = Soul shard   (smelt lost souls sand)
            M = Soul gem      (9 Soul shards)
```

Carry the hollow key anywhere in your inventory and **kill 40 hostile creatures in the Otherside** yourself. Each
kill adds a soul; the item bar and tooltip show progress, with an action-bar message every quarter. At 40 it turns
into an **Agony key** in the same slot. If you carry several hollow keys, they fill one at a time. When *Deeper and
Darker: Spellbooks* (or other ownable summons) is installed, kills made by your own summons credit you, while killing
friendly player summons never grants souls.

---

## Injured Marble Guardian

**Where:** Call from the Depths' Marble Forge (soul ground).

![Injured Marble Guardian construct boss standing inside a sculk-overgrown amethyst sanctuary](/screenshots/docs/all-the-sculk/marble-guardian-boss-arena.webp "The Injured Marble Guardian inside its Marble Forge sanctuary.")

**First fight:** a chest high in the forge holds the **Sorrow key** (with golden apples and a marble guard note). Use
it on the **Sorrow stone** at the heart of the forge. The key is consumed.

**Rewards:** Soul of sorrow, Great soul essence, Energy inferno powder.

**Fight again: Unforged Sorrow Key.**

```
 . M .      M = Marble           (mine depths marble ore)
 M I M      I = Immemorial scrap (from rare immemorial debris)
 . H .      H = Heated stone     (magma mushroom fields)
```

Smelt it in a **blast furnace for 10 minutes** (about 15 coal or 1.5 coal blocks of fuel). Out comes a **Sorrow key**
and 5 experience.

---

## Deep Darkest Spawn

**Where:** Call from the Depths' Depths Temple (soul ground; usually the lost souls valley).

**First fight:** a chest in the temple's corridor holds the **Abyss key** (with enchanted golden apples and a darkest
spawn note). Use it on the **Darkstone** altar. The key is consumed. The fight has two phases; bring a **Soul lamp**
for the tentacles.

Soul lamp: a Soul gem surrounded by 8 iron nuggets (Call from the Depths' recipe), or the alternative recipe in
[Items and recipes](ITEMS_AND_RECIPES.md#alternative-soul-lamp). Soul gems come from Soul shards, which come from
smelting lost souls sand, so the lamp never needs a boss drop.

**Rewards:** Soul of abyss, Great soul essence, and Call from the Depths' *Lost Harmony* music disc.

**Fight again: Dim Abyss Key.**

```
 R S R      R = Soul rose     (lost souls valley)
 . E .      S = Soul shard
 . S .      E = echo shard
```

Carry it through **total darkness in the Otherside for 15 minutes** in total: block light 0 at both your feet and your
eyes, so no torch, lantern or glowing block nearby. Time adds up across visits and does not need to be continuous.
Hostile mobs spawn in the dark, which is the point. When attuned, it becomes an **Abyss key**.

---

## Sculk Golem

**Where:** Arda's Sculks' Sculk Golem's hall (open ground, woods and Arda's biomes).

![Sculk Golem towering inside a subterranean sculk stone hall](/screenshots/docs/all-the-sculk/sculk-golem-boss-fight.webp "The armored Sculk Golem boss guarding its sunken hall.")

**First fight:** the **Sculk Golem Spawner** in the hall wakes when a player comes within about 24 blocks, or when
right-clicked (with a 15-second *Critical Awakening* countdown). The spawner is used up.

**Rewards:** Deep Dark Upgrade Template.

**Fight again: Dormant Golem Core.** When the Golem dies (or is removed), a **Dormant Golem Core** appears where the
spawner stood.

1. **Wake it:** right-click it with **4 sculk catalysts**, one at a time.
2. **Feed it 550 experience**, the way a sculk catalyst drinks it:
   - creatures that die within **10 blocks** of the core give it their experience instead of dropping orbs, or
   - sneak and right-click it **empty-handed** to give 50 points of your own experience at a time.
3. When full, it becomes the **Sculk Golem Spawner** again, and wakes exactly as it did the first time.

Right-click the core at any time to see its progress.

---

## Shadow Hunter

**Where:** Arda's Sculks' Shadow Hunter's arena (woods, caverns and Arda's biomes).

![Shadow Hunter boss stalking across a caged sculk grate arena](/screenshots/docs/all-the-sculk/shadow-hunter-boss-arena.webp "Shadow Hunter boss encounter inside its caged sculk arena.")

**First fight:** the **Shadow Hunter Spawner** wakes when a player comes near, or on right-click. It is used up.

**Rewards:** Sculkerite Long Sword, Deep Dark Upgrade Template.

**Fight again: Dormant Shadow Core.** It appears where the spawner stood after the Hunter is gone.

![Shadow Core renewal pedestal installed inside the cleared Shadow Hunter arena courtyard](/screenshots/docs/all-the-sculk/shadow-core-renewal-altar.webp "A Dormant Shadow Core waiting for trophy offerings and a dark vigil in the cleared arena.")

1. **Offer 16 trophies of at least 4 kinds.** Right-click the core holding a stack; it takes what it needs and
   always keeps one place for each kind still missing, so one kind fills at most 13 places. Once that kind is in,
   offer a different one. Trophies are the spoils of the Otherside's hunted creatures, from all three mods:

   | Deeper and Darker | Arda's Sculks | Call from the Depths |
   |---|---|---|
   | Sculk Bone, Soul Dust, Resonarium | Sculk Bone (warden claws), Sculk Sensor Part, Agile Slime Ball, Sacred Obsidian Shard, Rotten Creaking Shell | Soul shard, Pile of bones with meat, Sculk heart, Jaws apple |

2. **Keep a vigil.** The core must stay **dark (block light 3 or less) for a full Minecraft day** (20 minutes).
   Remove torches and glowing blocks around it.
3. It becomes the **Shadow Hunter Spawner** again.

---

## Radioactive Warden

**Where:** Arda's Sculks' Radioactive Warden's grove, in the Radioactive Balsa Forest.

![Glowing green Radioactive Warden standing inside a toxic sculk ruins chamber](/screenshots/docs/all-the-sculk/radioactive-warden-boss.webp "The Radioactive Warden boss variant inside a wasteland chamber.")

**First fight:** the **Radioactive Warden Spawner** wakes when a player comes near, or on right-click. It is used up.

**Rewards:** Radioactive Sculk Piece, Radioactive Sculk Sensor Part, Radioactive Sculk Bone, Radioactive Sculk Arm.

**Fight again: Dormant Radioactive Core.** It appears where the spawner stood.

1. **Feed it 8 Radioactive Mushrooms** (they grow in the Radioactive Balsa Forest).
2. **Surround it with radioactive blocks:** at least **8** within 4 blocks in any direction. Radioactive Sculk,
   Radioactive Sculk Grass Block, Radioactive Balsa Log or Wood, Radioactive Deep Granulite Bricks and Radioactive
   Sculk Sensors all count.
3. It **charges for 10 minutes** with 8 blocks, faster with more (16 blocks: 5 minutes; 24 or more: about 3 minutes
   20 seconds), and becomes the **Radioactive Warden Spawner** again.

---

## Rules that apply to every boss

- **Local.** Each renewal uses the boss's own landmark and its region's materials. Arena cores only appear where the
  boss first appeared inside its own arena: a Golem from a spawn egg or command never leaves a core.
- **For everyone, forever.** Keys can be crafted again without limit, cores come back after every fight, lures work
  in every temple. A later group never depends on the first.
- **No double summons.** A Call from the Depths altar refuses its key while that boss (any phase) is alive within
  96 blocks (`summonGuardRadius`); the key is kept. Echoing Lures also check this radius for an active Stalker, and in
  the optional Beyond Deepest Dark merged profile the Ancient Fallen's Sacrificial Table enforces the same guard (minimum
  16 blocks) plus an active-ritual lock.
- **Cores are permanent.** They cannot be broken in survival, blown up or pushed. Their item forms exist for server operators and
  can only be placed inside the matching arena.
- **Progress needs a loaded area.** The Shadow core's vigil, the Radioactive core's charge and the Golem core's
  experience only advance while someone is close enough for the arena to be loaded.
- **Feedback.** Item bars and tooltips on keys, right-click status on cores, a message when a boss can be fought again,
  and the *Encore* advancement the first time you renew any boss. JEI's *Boss Renewal* category shows every method.

## Balance

The first fight of each boss costs only exploration. A renewal is tuned to cost about as much as one more trip to that
landmark: roughly 15 to 25 minutes of play plus materials from the same region, never another boss's drop.

| Boss | Time | Materials |
|---|---|---|
| Stalker | 5 min wait in the temple | 4 Soul Dust, 4 Sculk Bones, 1 echo shard |
| Agony Soul | 40 kills (15-25 min of hunting) | 12 Soul shards (12 lost souls sand), 2 fragments, 1 gold ingot |
| Injured Marble Guardian | 10 min blasting | 3 Marble, 1 Immemorial scrap, 1 Heated stone, ~15 coal |
| Deep Darkest Spawn | 15 min of darkness | 2 Soul roses, 2 Soul shards, 1 echo shard |
| Sculk Golem | 550 experience (about 110 mob kills, or levels 0 to 20) | 4 sculk catalysts |
| Shadow Hunter | 20 min vigil | 16 trophies of 4+ kinds |
| Radioactive Warden | 3-10 min | 8 Radioactive Mushrooms, 8-24 radioactive blocks (kept) |

Server owners can change every amount in `allthesculk-server.toml`, and pack makers can change the recipes and trophy,
fuel and block tags ([Pack authors](PACK_AUTHORS.md)).

---

## Optional encounter: Ancient Fallen (`0.3.0`, Beyond Deepest Dark merged)

When *Beyond Deepest Dark* is installed and the opt-in merged profile (`enableBeyondDeepestDarkMerge = true`) is active,
the **Ancient Fallen** (`beyond_deepest_dark:ancientfallen`) joins the Otherside inside cavern-adapted **Ancient Tombs**
(locatable with the repurposed Ancient Prism):

- **Summon & rematch:** Use a **Purged Sacrifice** (`beyond_deepest_dark:purgedsacrifice`) on the tomb's **Sacrificial
  Table** (`beyond_deepest_dark:sacrificialtable`). All the Sculk serializes the 10-second ritual, prevents double
  summons while an Ancient Fallen or ritual is active within `max(16, summonGuardRadius)` blocks, and avoids server-wide
  `/stopsound @a`.
- **Non-destructive death & rewards:** Defeating the Ancient Fallen leaves the tomb arena intact for future rematches
  (instead of overwriting blocks with `fallen_sword_death`) and drops 3 Liberated Souls, 3 Sculk Hearts, 2 Wardinium
  Scraps, 2 Darkness Essences, and 500 experience, plus the *Soul and Flames* music disc once per world (tracked in
  `WorldProfileData`). See [Optional integrations](INTEGRATIONS.md).
