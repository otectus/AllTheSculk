# Multiplayer and servers

## What each side needs

The server and every player need **Java 17** and the same core mod set: Forge 1.20.1 (47.1.3+; tested on 47.4.23),
Deeper and Darker 1.3.3, Call from the Depths 1.22.1, Arda's Sculks 1.4.3.5_1, GeckoLib 4.4+ (tested on 4.8.4), and
All the Sculk `0.3.0`. JEI is optional and client-only. All the Sculk registers network channel `allthesculk:main`
(protocol version `"1"`, syncing validated material records on join and `/reload`), so players without All the Sculk
cannot join a server that has it, and vice versa.

The dedicated server has been tested with the release JAR on an installer-built Forge 47.4.23 server and across all 25
reproducible `0.3.0` Gradle profiles.

## Optional integrations (`0.3.0`) on servers

- **Side parity:** If you install any of the 15 optional integrations, install the mod and its dependencies on **both**
  the client and the server (`One Warden For Each Ancient City` / `blockwardens` is server/both; JEI stays client-only).
- **Deeper and Darker: Spellbooks on dedicated servers:** All the Sculk's `ATSMixinPlugin` applies
  `WardenMageArmorServerMixin` on dedicated servers automatically when `darkermagic` is present, preventing the upstream
  client-only `HumanoidModel` crash on boot.
- **Keep `[integrations]` configs matched:** In particular, if you opt into `enableBeyondDeepestDarkMerge = true`, set
  it identically on the server and clients before connecting so built-in packs and registries match. Existing saves are
  locked in `<world>/data/allthesculk_profile.dat` against accidental profile switches.
- **Ancient Fallen in multiplayer (merged mode):** `BeyondDeepestDarkCompat` serializes Sacrificial Table rituals
  without `/stopsound @a`, guards against double summons, leaves the arena intact for rematches, and awards the *Soul
  and Flames* music disc once per world.

## Shared world, separate journeys

- **Portals:** each player's way home is remembered separately. Two players who entered from two different Ancient
  Cities each return to their own city, even through the same Otherside portal. Links are saved with the world.
- **Bosses:** a boss arena belongs to everyone. After any group defeats an Arda boss, a dormant core appears for anyone
  to renew. Call's keys can be crafted by anyone, as often as wanted, and every Ancient Temple answers an Echoing Lure.
- **No double fights:** a Call altar refuses a second key while its boss is alive within 96 blocks, so a second player
  cannot accidentally stack a second boss onto an ongoing fight.
- **Encore and boss advancements** are earned per player.

## Players saved in removed dimensions

If a player last logged out inside Call's or Arda's old dimension, they are moved to their respawn point (or the world
spawn) when they next log in, with a message. When `removeDonorDimensions = false` or the opt-in Beyond Deepest Dark
merge is active, players inside a legacy/sealed dimension can also run `/allthesculk escape` (permission level 0) to
return safely. See [Existing worlds](UPGRADING.md).

## Configuration

The server's `allthesculk-server.toml` (per world, in `serverconfig/`) is authoritative: portal policy and boss
renewal amounts follow it for every player. The common config's `removeDonorDimensions`, `[content]`, and `[integrations]`
switches are read by the server (and client for matching built-in packs/JEI). Each player's music settings are their own
(client config). See [Configuration](CONFIGURATION.md).

## Operators

`/allthesculk status` (or `/allthesculk status verbose` for full integration, ProjectE EMC, and Warden diagnostics) is
the first thing to run after installing or updating ([Commands](COMMANDS.md)). The same report is written to the server
log on every start (`logDiagnosticsOnStart`).

`/allthesculk scan` generates chunks; avoid large radii on a busy server. Sampling commands do not generate chunks.

## Performance

Generating Otherside chunks took about 12% longer with All the Sculk than with the three mods alone in the baseline
comparison (121 chunks, three runs each). In `0.3.0` matched 169-chunk Otherside scans (`scan 0 0 6`, seed `20261202`),
`baseline` completed in `15.2 s`, `full_expedition` (9 optional integrations + dependencies) in `17.4 s`, and
`beyond_merged` (27 biomes) in `14.1 s` (see [Verification Evidence](VERIFICATION.md)). Boss cores tick only while their
arena is loaded, and do a small block count every 5 seconds (Radioactive core) or a light check every second (Shadow
core). The music director runs only on the client.
