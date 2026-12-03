# Multiplayer and servers

## What each side needs

The server and every player need the same set: Forge 1.20.1, Deeper and Darker 1.3.3, Call from the Depths 1.22.1,
Arda's Sculks 1.4.3.5_1, GeckoLib and All the Sculk. JEI is optional and client-only. Players without All the Sculk
cannot join a server that has it, and vice versa.

The dedicated server has been tested with the release JAR on an installer-built Forge 47.4.23 server.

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
spawn) when they next log in, with a message. See [Existing worlds](UPGRADING.md).

## Configuration

The server's `allthesculk-server.toml` (per world, in `serverconfig/`) is authoritative: portal policy and boss
renewal amounts follow it for every player. The common config's `removeDonorDimensions` and content switches are read
by the server. Each player's music settings are their own (client config). See [Configuration](CONFIGURATION.md).

## Operators

`/allthesculk status` is the first thing to run after installing or updating ([Commands](COMMANDS.md)). The same
report is written to the server log on every start (`logDiagnosticsOnStart`).

`/allthesculk scan` generates chunks; avoid large radii on a busy server. Sampling commands do not generate chunks.

## Performance

Generating Otherside chunks took about 12% longer with All the Sculk than with the three mods alone in a measured
comparison (121 chunks, three runs each). Boss cores tick only while their arena is loaded, and do a small block
count every 5 seconds (Radioactive core) or a light check every second (Shadow core). The music director runs only on
the client.
