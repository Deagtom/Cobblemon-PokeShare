# Changelog

## 0.4.2-alpha — Unreleased

### Native Alpha Pokémon support

- Alpha Pokémon have red chat links. Shiny Alphas have a red α prefix and a gold link with ★. Both parts open the same snapshot.
- The hover preview shows Cobblemon’s Alpha size icon alongside the existing Shiny indicator. The Info tab continues to use Cobblemon’s native size display.
- The read-only view shows the Alpha Mark when present and preserves the original mark selection. A large Pokémon or a Pokémon with only the mark keeps its usual link color.
- The server uses Cobblemon’s Alpha flag. The snapshot format and `snapshot_v2` channel are unchanged.

## 0.4.1-alpha — Submitted for Modrinth review

First planned public release of **Cobblemon: PokeShare** for Minecraft 1.21.1 and Cobblemon 1.8.4+1.21.1.

### Sharing and inspection

- Share a Pokémon in chat from its Summary screen or your personal PC.
- Hover over a shared Pokémon to preview its portrait, IVs and stats.
- Click its name to inspect a read-only snapshot with Info, Moves and Stats tabs. Select a move to see its details.

### Multiplayer

- The server checks ownership and limits each player to one share every three seconds.
- Shared links refer to temporary snapshots. They expire after 24 hours at most and may expire earlier after cache eviction or a server restart.
- Players without PokeShare receive a text message with a basic hover tooltip. Interactive previews and inspection require the add-on on both the client and the server.

### Platforms and languages

- Separate Fabric and NeoForge builds for Java 21.
- English and Russian translations.
