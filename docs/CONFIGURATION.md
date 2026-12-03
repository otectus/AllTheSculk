# Configuration

All the Sculk has three config files. The defaults are the intended experience; everything can be tuned.

| File | Location | Applies to | Changes take effect |
|---|---|---|---|
| Common | `config/allthesculk-common.toml` | optional recipes, bonus loot, removed dimensions | recipes and loot: `/reload`; dimensions: next world load |
| Server | `<world>/serverconfig/allthesculk-server.toml` | portal policy, boss renewal | while the world runs (the server's copy is authoritative in multiplayer) |
| Client | `config/allthesculk-client.toml` | music | immediately |

To give every new world the same server settings, put a copy of `allthesculk-server.toml` in the instance's
`defaultconfigs/` folder.

## Common config

### `[content]`

| Option | Default | Effect |
|---|---|---|
| `echoShardSplit` | `true` | Recipe: 1 echo shard → 9 Echo Shard Fragments. Turning it off makes fragments much harder to get before entering the Otherside. |
| `alternativeSoulLamp` | `true` | Alternative Soul lamp recipe. Call from the Depths' own recipe stays. |
| `mixedMasonry` | `true` | Marble block + Grime Brick → Marble bricks. |
| `echoReliquary` | `true` | Echo Reliquary recipe. |
| `bonusLoot` | `true` | Extra rolls in Call's high-tier and Marble Forge chests and Ancient Temple storage/fountain chests. Native loot is never affected. |

### `[world]`

| Option | Default | Effect |
|---|---|---|
| `removeDonorDimensions` | `true` | Removes Call from the Depths' and Arda's Sculks' own dimensions from every world when it loads. Region files stay on disk. Set `false` to keep them registered but sealed (no portal travel in; operators can still visit). Switching back restores or removes them on the next load. See [Existing worlds](UPGRADING.md). |

## Server config

### `[portal]`

| Option | Default | Effect |
|---|---|---|
| `keyConsumesDurability` | `false` | If `true`, each successful use costs the Depths key one point of durability (64 uses). |
| `heartIgnites` | `false` | If `true`, the Heart of the Deep can also light a frame by itself, as in Deeper and Darker (it is used up). |
| `sealDonorPortals` | `true` | Only matters when `removeDonorDimensions` is `false`: refuses portal travel into Call's and Arda's dimensions. |
| `convertLegacyPortals` | `true` | Relights old Depths and Sculk World portals as Otherside portals when they are touched or clicked with the key. |
| `linkedReturns` | `true` | Remembers which portal each player entered through, so the way back leads to the same Ancient City. |
| `logDiagnosticsOnStart` | `true` | Writes the `/allthesculk status` report to the server log on start. |

### `[renewal]`

See [Bosses](BOSSES.md) for what each step means.

| Option | Default | Range | Effect |
|---|---|---|---|
| `agonyKeyKills` | 40 | 1-10000 | Hostile kills in the Otherside to fill a Hollow Agony Key |
| `abyssKeyDarknessSeconds` | 900 | 1-86400 | Seconds at block light 0 in the Otherside to attune a Dim Abyss Key |
| `golemCatalysts` | 4 | 0-64 | Sculk catalysts that wake a Dormant Golem Core |
| `golemExperience` | 550 | 1-100000 | Experience points it must absorb |
| `golemAbsorbRadius` | 10 | 1-32 | Radius in blocks within which mob deaths feed it |
| `hunterTrophies` | 16 | 1-640 | Trophies offered to a Dormant Shadow Core |
| `hunterDistinctTrophies` | 4 | 1-12 | Different trophy kinds required among them |
| `hunterVigilSeconds` | 1200 | 1-86400 | Seconds the core must stay dark |
| `hunterMaxLight` | 3 | 0-15 | Highest block light that still counts as dark |
| `radioactiveFuel` | 8 | 0-640 | Radioactive Mushrooms fed to a Dormant Radioactive Core |
| `radioactiveMinBlocks` | 8 | 1-200 | Radioactive blocks needed within 4 blocks |
| `radioactiveSeconds` | 600 | 1-86400 | Seconds to charge at the minimum block count (up to 3x faster with more) |
| `lureRipenSeconds` | 300 | 0-86400 | Seconds an Echoing Lure takes to awaken a vase |
| `summonGuardRadius` | 96 | 0-512 | A Call altar refuses its key while that boss is alive within this range (0 disables) |

## Client config

### `[music]`

| Option | Default | Effect |
|---|---|---|
| `director` | `true` | All the Sculk's music director in the Otherside. `false` restores each biome's own music. |
| `gapScale` | `1.0` | Multiplies the silence between tracks (0.5 = half as long, 2.0 = twice as long). |

See [Music](MUSIC.md).

## Deeper and Darker's own config

Deeper and Darker's `othersidePortalWidth` and `othersidePortalHeight` (default 6 and 3) set the size of exit portals
built in the Otherside. Its vase and Stalker chances (`fakeVaseChance`, `stalkerSpawnChance`) set how often natural
temple vases hide a Stalker.
