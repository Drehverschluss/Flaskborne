<!-- Logo will be added later:
<p align="center">
  <img src="common/src/main/resources/flaskborne_logo.png" alt="Flaskborne" width="160">
</p>
-->

<h1 align="center">Flaskborne - RPG Potions</h1>

<p align="center">
  <img alt="Minecraft 1.21.1" src="https://img.shields.io/badge/Minecraft-1.21.1-5b8731">
  <img alt="NeoForge" src="https://img.shields.io/badge/NeoForge-21.1-e68c37">
  <img alt="License MIT" src="https://img.shields.io/badge/License-MIT-blue">
  <img alt="Requires Curios" src="https://img.shields.io/badge/Requires-Curios-c27a2e">
</p>

> **Work in progress.** Flaskborne is in early development. The current version is only the project base: it loads, but it adds no items, slots or keys yet. Everything marked as *planned* below describes where I am taking it, not what it does today.

Flaskborne is a NeoForge mod for Minecraft 1.21.1 (Java 21) that brings action-RPG style flasks to RPG modpacks. Life and mana flasks sit in their own Curios slots, are never used up and refill their charges as you kill monsters. Every flask slot has its own key, so drinking is one key press in the middle of a fight, without opening the inventory or switching the hotbar.

> **Client & Server required.** Flaskborne adds items and a Curios slot and runs its logic on the server, so it has to be installed on the server and on every client.
>
> **Curios required.** Flaskborne needs Curios. In packs that use Accessories, Curios slots work through the Accessories Compatibility Layer.

## Screenshots

<!-- Screenshots will be added later. -->

## How it works

All planned, none of this is in the current version yet:

- **Flask slots** (*planned*): Flaskborne adds its own Curios slot type with two places by default. The number of places comes from the datapack.
- **Charges** (*planned*): every flask has charges, and one sip costs a part of them. The flask itself is never consumed.
- **Refilling** (*planned*): when you kill a monster, all flasks you have equipped gain charges. Bosses and mini bosses give more, hitting a boss gives charges on a cooldown. Flasks in the inventory do not charge, and kills by fake players (mob farms) do not count. After respawning, your flasks are full (can be turned off).
- **Drinking** (*planned*): each slot has its own key (Ctrl+1 for slot 1, Ctrl+2 for slot 2, rebindable). The key sends the slot number to the server, which checks the flask and its charges and applies the effect. There is no drinking animation and no slowdown. Sips stack: every sip runs on its own.

<!-- Technical details (network, data components, HUD rendering) will be added later. -->

## Installation

1. Install NeoForge `21.1` for Minecraft `1.21.1`.
2. Install Curios (`9.5.1` or newer) on the server and on every client.
3. Put `flaskborne-neoforge-<version>+1.21.1.jar` into the `mods` folder of the **server and of every client**.
4. Optional: install RunelessRPG for mana flasks.

<!-- Table with tested versions will be added later. -->

## What it does

Planned building blocks (none of this is in the current version yet):

- **Life flasks** (*planned*): restore a fixed amount of health per tier, so a better flask is always worth it.
- **Mana flasks** (*planned*): restore mana, only with RunelessRPG installed. They do not cause mana sickness; the charges are the limit.
- **Two variants per flask** (*planned*): one that heals over time and an instant one. The instant variant has less total amount or costs more charges per sip, so neither is simply better.
- **Tiers** (*planned*): flask tiers follow the tiers of the RPG Series. Tier 1 can be crafted, higher tiers drop from loot and bosses.
- **HUD element** (*planned*): shows every flask slot with its flask, fill level and the actual key binding. It can be moved freely in the config screen.
- **API** (*planned*): other mods (for example an RPG HUD) can read the flask slots and draw them themselves.

## Configuration

<!-- Will be added later. -->

There is no config yet.

## Data-driven customization

<!-- Will be added later (planned: flask definitions, charge values, slot count, loot, recipes). -->

Nothing yet. The plan is to make everything data-driven: flask values per tier and variant, the number of slots, how many charges a kill gives, drop chances and recipes.

## Mod compatibility

| Mod | Needed | What it is for |
|---|---|---|
| Curios | required | The flask slots |
| Accessories + Accessories Compatibility Layer | optional | With these, the Curios flask slots show up in the Accessories screen |
| RunelessRPG | optional (*planned*) | Mana flasks |

Flaskborne compiles against Curios and never ships it.

<!-- Tested versions and more integrations will be added later. -->

## Project layout

The project uses the MultiLoader layout: shared code in `common`, loader-specific code in one module per loader. For now there is only a NeoForge module; a Fabric module can be added later.

| Module | Content |
|---|---|
| `common` | Shared code and all resources (assets, language files). Compiles against vanilla Minecraft only, no loader classes and no Curios. `platform/` holds the service interfaces for everything that differs between loaders |
| `neoforge` | The `@Mod` entry points (`FlaskborneNeoForge`, `FlaskborneNeoForgeClient`), the NeoForge implementations of the services, the Curios integration (*planned*) and `neoforge.mods.toml` |
| `buildSrc` | Shared Gradle setup of the modules (`multiloader-common`, `multiloader-loader`) |

## Development

Requires Java 21. Gradle 9.2.1 (wrapper), ModDevGradle, NeoForge 21.1.

- Curios comes from the Modrinth Maven (`maven.modrinth:curios`) and is present in the dev client and server, so no local jars are needed to build or run.
- For the dev runs, every jar in `libs/test/` (git-ignored) is added via `localRuntime`. Put the mod jars you want to test with there.

```
./gradlew build                  # jar in neoforge/build/libs (flaskborne-neoforge-<version>+1.21.1.jar)
./gradlew :neoforge:runClient    # dev client (game directory run/)
./gradlew :neoforge:runServer    # dev dedicated server (game directory run/, accept the EULA in run/eula.txt)
```

<!-- Testing steps will be added later. -->

## License and credits

MIT, see [LICENSE](LICENSE).

- The project is based on the [MultiLoader Template](https://github.com/jaredlll08/MultiLoader-Template) by Jared (CC0-1.0).
- Flaskborne is not affiliated with Curios or any of the mods it integrates with.
- Bug reports and suggestions: [issue tracker](https://github.com/Drehverschluss/Flaskborne/issues).
