<img src="common/src/main/resources/icon.png" alt="PokeShare chat bubble in a Cobblemon add-on frame" width="128" height="128" align="right">

# Cobblemon: PokeShare

Share a Pokémon from your party or personal PC in Minecraft chat. Other players can hover over the message for a quick look or click the Pokémon’s name to inspect it in more detail.

PokeShare is an independent, unofficial add-on for [Cobblemon](https://cobblemon.com/), developed by Deagtom.

[Modrinth](https://modrinth.com/mod/cobblemon-pokeshare) · [Report an issue](https://github.com/Deagtom/Cobblemon-PokeShare/issues) · [Changelog](CHANGELOG.md)

## How to share

1. Open a Pokémon’s **Summary** or select a Pokémon in your personal **PC**.
2. Click **Share**. The server sends a message with your player name and the Pokémon’s name and level to everyone online.
3. Open chat and hover over the Pokémon’s name to preview its portrait, IVs and stats. Click the name to open the **Info**, **Moves** and **Stats** tabs.

The shared view is read-only. It shows a snapshot taken when you clicked **Share**. Later changes to the Pokémon do not update the snapshot. Sharing never transfers the Pokémon or gives anyone access to your storage.

### Reading a shared Pokémon

| Pokémon | Chat link |
| --- | --- |
| Regular | Aqua |
| Shiny | Gold with ★ |
| Alpha | Red |
| Alpha + Shiny | Red α followed by a gold link with ★ |

Hover over either the α or the name to see the same preview. The preview and the **Info** tab use Cobblemon’s Alpha size icon. The detailed view also shows the Alpha Mark when the Pokémon has earned it. The server reads Alpha status directly from Cobblemon. Size and marks alone do not make a Pokémon an Alpha.

## Installation

Version **0.4.2-alpha** targets **Minecraft Java Edition 1.21.1**, **Java 21** and **Cobblemon 1.8.4+1.21.1**. The interface is available in English and Russian.

| Requirement | Fabric | NeoForge |
| --- | --- | --- |
| Loader | Fabric Loader 0.17.2 or newer | NeoForge 21.1.195 or newer in the 21.1 series |
| Cobblemon | Fabric build for 1.21.1 | NeoForge build for 1.21.1 |
| Additional requirements | Fabric API 0.116.6+1.21.1 or newer and Fabric Language Kotlin 1.13.6+kotlin.2.2.20 or newer | Kotlin for Forge 5.10.0 or newer |
| PokeShare file | `pokeshare-fabric-0.4.2-alpha.jar` | `pokeshare-neoforge-0.4.2-alpha.jar` |

1. Install one loader and the matching build of [Cobblemon](https://modrinth.com/mod/cobblemon).
2. Check that the requirements in that loader’s column are present. Use builds for Minecraft 1.21.1. On Fabric, check [Fabric API](https://modrinth.com/mod/fabric-api) and [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin). On NeoForge, install [Kotlin for Forge](https://modrinth.com/mod/kotlin-for-forge).
3. Put the matching PokeShare JAR in the instance’s `mods` folder and start Minecraft. For multiplayer, install the matching setup on the server as well.

## Multiplayer

The server checks that the Pokémon belongs to the sender and is in their party or personal PC. Each player can share once every three seconds.

Players with PokeShare installed on a compatible server can share, preview and inspect Pokémon. Players without PokeShare receive a text message with a basic hover tooltip instead of an interactive link. They still need to meet the server’s other mod requirements.

The server holds up to 256 snapshots in memory for up to 24 hours. An older link can expire sooner if the cache fills up or the server restarts. Share the Pokémon again to create a fresh link.

## Build from source

Install JDK 21 and run the Gradle Wrapper from the project root. The first build needs internet access to download dependencies.

**Linux and macOS**

```sh
sh gradlew test build
```

**Windows PowerShell**

```powershell
.\gradlew.bat test build
```

The production JARs are written to `fabric/build/libs/` and `neoforge/build/libs/`. The `common` module contains shared code, resources and automated tests.

## Credits and licensing

Copyright © 2026 Deagtom. PokeShare’s code, translations and configuration are licensed under the [Mozilla Public License 2.0](LICENSE). See the [distribution notice](gradle/NOTICE.txt.in) for source and attribution details.

- **Cobblemon integration.** The evolution check adapts logic from [Cobblemon 1.8.4](https://gitlab.com/cable-mc/cobblemon/-/tree/1.8.4). The inspection screens follow its Summary and move layouts. Copyright © 2023 Cobblemon Contributors, [MPL-2.0](https://gitlab.com/cable-mc/cobblemon/-/blob/1.8.4/LICENSE). Cobblemon supplies its widgets, models and game textures at runtime.
- **Project icon.** The PokeShare illustration uses the official [Cobblemon MOD frame](https://gitlab.com/cable-mc/cobblemon-assets/-/blob/master/graphics/frames/mod.png) from Cobblemon Assets, with contributions by Village and Veraxiel. The [frame license](https://gitlab.com/cable-mc/cobblemon-assets/-/blob/master/graphics/frames/LICENSE) is [CC BY-NC 3.0](https://creativecommons.org/licenses/by-nc/3.0/). Its noncommercial restriction applies to the frame. The project’s MPL grant excludes third-party artwork.
- **Build tools.** The Gradle Wrapper scripts and JAR are distributed under the [Apache License 2.0](gradle/wrapper/LICENSE-2.0.txt).
- **AI assistance.** AI tools assisted with writing and reviewing code, preparing tests, and drafting and editing the project documentation.
