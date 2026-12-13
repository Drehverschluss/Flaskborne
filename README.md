<p align="center">
  <img src="docs/images/banner.png" alt="Flaskborne - RPG Potions">
</p>

<h1 align="center">Flaskborne - RPG Potions</h1>

<p align="center">
  <img alt="Minecraft 1.21.1" src="https://img.shields.io/badge/Minecraft-1.21.1-5b8731">
  <img alt="NeoForge" src="https://img.shields.io/badge/NeoForge-21.1-e68c37">
  <img alt="License MIT" src="https://img.shields.io/badge/License-MIT-blue">
  <img alt="Requires Curios" src="https://img.shields.io/badge/Requires-Curios-c27a2e">
  <img alt="Client and server" src="https://img.shields.io/badge/Side-Client%20%26%20Server-8a5cc2">
</p>

🧪 **Flasks that are never used up.** Flaskborne is a NeoForge mod for Minecraft 1.21.1 (Java 21) that brings action-RPG style life and mana flasks to RPG modpacks. Your flasks sit in their own slots, every slot has its own key (Ctrl+1, Ctrl+2), and one sip costs a part of the flask's charges. The charges come back as you kill monsters. So you drink in the middle of a fight with one key press, without opening your inventory or switching the hotbar, and the limit is how much you fight, not how many potions you carry.

I built Flaskborne mainly for my modpack [ImmersiveRPG & MineColonies](https://www.curseforge.com/minecraft/modpacks/immersiverpg-minecolonies), but it works in any pack with Curios. Every other integration is optional. The flask mechanics are inspired by the flasks in Path of Exile.

> **Client and server.** Flaskborne adds items and a slot type and runs its logic on the server, so it has to be installed on the server and on every client.
>
> **Curios required.** The flask slots are Curios slots. In packs with Accessories, they work through the Accessories Compatibility Layer.
>
> **Data-driven.** Flask definitions, recipes, boss drops, chest loot and which kills give charges are data pack files; the numbers are in two JSON configs.

- CurseForge: [curseforge.com/minecraft/mc-mods/flaskborne-rpg-potions](https://www.curseforge.com/minecraft/mc-mods/flaskborne-rpg-potions)
- Wiki: [github.com/Drehverschluss/Flaskborne/wiki](https://github.com/Drehverschluss/Flaskborne/wiki)
- For pack makers: [docs/DATAPACKS.md](docs/DATAPACKS.md), for HUD mods: [docs/API.md](docs/API.md)
- Bug reports and suggestions: [issue tracker](https://github.com/Drehverschluss/Flaskborne/issues)

## Screenshots

![A sip of a Gilded Life Flask in a fight: both flask slots bottom left, the remaining time as a red bar in slot 1](docs/images/flaskborne-title.png)

Kill, charges, sip: three kills make the flask drinkable, one sip fills your life over five seconds.

![Charges after kills, then a sip](docs/images/charge-and-drink.gif)

All 16 flasks of the mod by tier, with the color of their rarity, and the three recycling items:

![All flasks by tier](docs/images/flasks.png)

![Tooltips: Corked Life Flask, Gilded Life Vial, an equipped flask with quality](docs/images/tooltips.png)

| HUD looks | Recycling in JEI |
|---|---|
| ![Frames and charge styles of the HUD element](docs/images/hud-looks.png) | ![Tier 1 recipe, breaking down, beads and smithing in JEI](docs/images/jei-recipes.png) |

| Smithing table: +1% quality | Flasks and shards in a desert pyramid |
|---|---|
| ![Smithing table with a flask and a Tempered Bead](docs/images/smithing-table.png) | ![Chest of a desert pyramid with a Silvered Mana Vial and a Flask Shard](docs/images/chest-loot.png) |

| Accessories: the group "Flasks" | Curios alone |
|---|---|
| ![Accessories screen with the flask slots and the group filter "Flasks"](docs/images/accessories.png) | ![Curios screen with the two flask slots](docs/images/curios.png) |

In my modpack, with Hudscope and Statscope:

![Hudscope's orbs with Flaskborne's slots and the Life Recovery effect](docs/images/pack-hudscope.png)

![Statscope tooltip of an equipped flask](docs/images/pack-statscope.png)

## How it works

Every flask is one item, `flaskborne:flask`, with a component that names its **definition**. A definition is a data pack file: effect (life or mana), tier, charges, charges per sip, amount, duration, share that works at once, model and rarity. The definitions come to the client with the data packs, so a pack adds a new flask with one JSON file, a model and a texture.

The flasks sit in a Curios slot type `flask` with 2 places. Each place has a key; the key sends only the slot number to the server, which checks the flask and its charges and applies the sip. Effects over time are kept per sip in a list on the player and paid out every 5 ticks; sips stack, and nothing is lost to rounding. There is no drinking animation and no slowdown.

When a player kills something, Flaskborne finds who gets the credit (the player, the owner of a tamed animal or a summon, the shooter of an arrow, the caster of a spell) and gives all equipped flasks of that player the same number of charges. Charges are changed on the stack in the slot; Curios and Accessories send the change to the client by themselves.

Optional mods are only touched from Flaskborne's own compat classes, which are loaded only when the mod is there. A missing optional mod never stops the game.

## Installation

1. Install NeoForge `21.1.265` or newer for Minecraft `1.21.1`.
2. Install [Curios API](https://www.curseforge.com/minecraft/mc-mods/curios) `9.5.1` or newer on the server and on every client.
3. Put `flaskborne-neoforge-0.1.0+1.21.1.jar` into the `mods` folder of the **server and of every client**.
4. Optional: any of the mods below; Flaskborne picks them up automatically.

| Mod | Lowest version | What it adds |
|---|---|---|
| RunelessRPG | `0.5.0` | mana flasks |
| Accessories + Accessories Compatibility Layer | `1.1.0-beta.54` / `0.1.13` (tested) | the flask slots in the Accessories screen, group "Flasks" |
| JEI | `19.76.1.484` | every flask as its own entry, recipes, breaking down, smithing, info page |
| RarityCore | `1211.14.9` | RarityCore tiers 1 to 4 for the flask tiers |
| Statscope | `0.1.2` (tested) | Statscope's tooltip layout for flasks |
| Lootr | `1.21.1-1.11.38.127` (tested) | works as it is: every player gets their own roll |

Versions in the `mods.toml` (Curios, RunelessRPG, JEI, RarityCore) are checked by NeoForge; the others are the versions I tested with.

## What it does

### Flasks

- **Two kinds:** a **Flask** restores its amount over 5 seconds, a **Vial** restores less, but at once. Both for **life** and, with RunelessRPG, for **mana**.
- **Four tiers,** shown by the cap of the flask: Corked, Silvered, Blacksteel and Gilded. Tier 1 is common, 2 uncommon, 3 rare, 4 epic (the color of the name).
- **A share of your maximum:** a sip restores a part of your max life or max mana, so a flask stays useful from the first day to the end of a pack. The tooltip shows what that means for you right now, for example "Restores 25% of max Life (5) over 5 s".

| Tier | Flask (over 5 s) | Vial (instant) | Charges | Per sip | Sips |
|---|---|---|---|---|---|
| 1 Corked | 25 % | 15 % | 30 | 10 | 3 |
| 2 Silvered | 30 % | 18 % | 30 | 10 | 3 |
| 3 Blacksteel | 35 % | 21 % | 40 | 10 | 4 |
| 4 Gilded | 40 % | 24 % | 40 | 10 | 4 |

- **Sips stack:** every sip runs on its own; the limit is the charges. Drinking at full life is allowed and costs charges.
- Healing goes through the normal healing of the game, so healing bonuses and anti-heal effects of bosses and other mods apply. Mana flasks never cause mana sickness.
- **Quality** (up to +20 %) raises the amount of a sip and the highest number of charges by the same percentage.

### Charges

Only **equipped** flasks get charges, all of them the same amount:

| Kill | Charges (default) |
|---|---|
| Monster | 2 |
| Animal without an owner | 1 |
| Miniboss | 15 |
| Boss | 30 (+2 for the killing blow) |
| Hit on a boss that deals damage | 2, at most every 2 seconds |

- Kills by your arrows, spells, tamed animals and summons (also Spell Engine summons) count, and so does a death by fire or falling right after your hit.
- Normal kills give at most 10 charges per second, so one area spell does not fill all flasks at once. Bosses and minibosses are never capped.
- Fake players (deployers, colony workers, mob farms) give nothing by default.
- After a respawn all equipped flasks are full. They stay in their slots when you die.

### Where flasks come from

- **Crafting (tier 1):** glass bottle + glistering melon slice (life) or lapis lazuli (mana) + redstone (Flask) or sugar (Vial). The recipes show up in the recipe book as soon as you have a glass bottle.
- **Bosses (tiers 2 to 4),** when a player kills them: Elder Guardian tier 2 (25 %), Wither and Ender Dragon tier 3 (30 %), Warden tier 4 (35 %). Packs give each of their bosses a tier with one tag.
- **Chests,** also in structures of other mods, without anything to do for a pack: vanilla structures have fixed tiers (dungeons tier 2, strongholds and fortresses tier 3, End cities tier 4), every other chest gets a chance by dimension. Trial chamber vaults have their own rules (tier 3, ominous vaults tier 4). Never in village chests, the bonus chest, decorated pots or dispensers.

### Recycling

- A flask of tier 2 or higher alone in the crafting grid **breaks down** into Flask Shards: 1, 3 or 5 by tier.
- **9 shards** make an Unfired Bead, the **furnace** turns it into a Tempered Bead.
- **Smithing table** with an empty template slot: flask + Tempered Bead = **+1 % quality**, up to +20 %. Charges and everything else on the flask stay.

![Smithing table](docs/images/smithing-table.png)

### Keys

- **Ctrl+1 to Ctrl+5** drink from slots 1 to 5 (two slots by default). Rebind them in *Options → Controls → Flaskborne*, for example to Alt+1.
- Ctrl+1 does not select hotbar slot 1, and no spell of Spell Engine is cast.
- **Ctrl is also the sprint key.** With *Sprint: Toggle* every sip switches sprinting on or off. The controls screen shows the five keys in red because Ctrl and the number keys are used twice; that is only the display, in game everything works.
- An empty slot or too few charges give a short dull sound.
- Right-click with a flask in your hand puts it into a free slot.

### HUD

- One element bottom left shows every slot with its flask, its key ("C1" for Ctrl+1), the charges and the remaining time of a running sip. A flask that cannot be drunk is grey.
- Frame in the style of Hudscope or a vanilla hotbar cell (follows resource packs). Charges as fill level, number of sips, bar or not at all; remaining time as a bar in the slot, as text below it or not at all.
- **Move it anywhere:** mod list → Flaskborne → Config → *Edit layout* (drag, snap to edges and the middle, arrow keys, reset).
- While a sip over time runs, you have the status effect **Life Recovery** or **Mana Recovery** with the remaining time. It does nothing itself, and milk does not remove it. Servers can switch it off, players can hide its icon.
- The tooltip of an equipped flask names its key ("Drink: CTRL + 1").

| Layout editor | Settings |
|---|---|
| ![Layout editor](docs/images/layout-editor.png) | ![Settings screen](docs/images/config-screen.png) |

### Commands

`/flaskborne fill [players]` (all equipped flasks full), `/flaskborne charges <players> <slot> <value>`, `/flaskborne info [player]` and `/flaskborne reload` (reads `server.json` again), all with permission level 2.

## Configuration

Two JSON files with a comment for every value. Missing values are added, unknown ones removed; an invalid value falls back to its default with a warning in the log, and a broken file is saved as `.bak` and replaced by the defaults.

**Server:** `config/flaskborne/server.json`, read at server start and with `/flaskborne reload`.

| Key | Default | Range | Meaning |
|---|---|---|---|
| `charges.perKill` | `2` | 0 to 10000 | charges per monster |
| `charges.perAnimalKill` | `1` | 0 to 10000 | per animal without an owner (0 = off) |
| `charges.perMinibossKill` | `15` | 0 to 10000 | per miniboss (`flaskborne:minibosses`) |
| `charges.perBossKill` | `30` | 0 to 10000 | per boss (`flaskborne:bosses`) |
| `charges.perBossHit` | `2` | 0 to 10000 | per boss hit that deals damage |
| `charges.bossHitCooldownTicks` | `40` | 0 to 72000 | ticks between boss hits that give charges, per player |
| `charges.maxPerSecondFromKills` | `10` | 0 to 10000 | cap for monsters and animals per player and second (0 = no cap) |
| `charges.fakePlayers` | `false` | | kills of fake players give charges |
| `flasks.refillOnRespawn` | `true` | | equipped flasks are full after a respawn |
| `flasks.keepOnDeath` | `true` | | flasks stay in their slots on death (`false`: the slot mod and game rules decide) |
| `flasks.onePerEffect` | `false` | | at most one flask per effect; with two equipped only the lower slot works |
| `recovery.stepTicks` | `5` | 1 to 200 | an effect over time pays out every this many ticks |
| `recovery.maxEntries` | `32` | 1 to 1024 | running sips per player |
| `drink.particles` | `6` | 0 to 100 | particles of a sip |
| `display.mobEffect` | `true` | | set the status effects Life Recovery and Mana Recovery |

**Client:** `config/flaskborne/client.json`, changed with the settings screen (mod list → Flaskborne → Config → *Settings*); every change shows at once.

| Key | Default | Values |
|---|---|---|
| `hud.enabled` | `true` | show the flask slots |
| `hud.anchor` | `BOTTOM_LEFT` | corner, edge or center the position is measured from |
| `hud.offsetX`, `hud.offsetY` | `2`, `0` | -10000 to 10000 GUI pixels |
| `hud.frameStyle` | `HUDSCOPE` | `HUDSCOPE`, `VANILLA` |
| `hud.chargeStyle` | `FILL` | `FILL`, `COUNT`, `BAR`, `NONE` |
| `hud.durationStyle` | `BAR` | `BAR`, `TEXT`, `NONE` |
| `hud.keyHint` | `true` | key above every slot |
| `hud.hideWithoutFlask` | `false` | hide the element while no flask is equipped |
| `effect.showIcon` | `true` | icon of Life Recovery and Mana Recovery |
| `sound.emptySlot` | `true` | dull sound for an empty slot or too few charges |

## Data-driven customization

Everything a pack may want to change is a data pack file (or KubeJS, which writes the same files). The full guide with all fields and examples is [docs/DATAPACKS.md](docs/DATAPACKS.md):

- **Flask definitions** `data/<ns>/flaskborne/flask/<id>.json`: new flasks, other values, new tiers, own rarity. Changes take effect when the world is loaded again, not with `/reload`.
- **Recipes** in `data/flaskborne/recipe/`, with recipe book unlocks in `data/flaskborne/advancement/recipes/`. Breaking down (`flaskborne:flask_salvage`) maps tiers to shards in one file; quality (`flaskborne:flask_quality`) sets step and maximum.
- **Boss drops:** entity tags `flaskborne:drops/tier_N` plus a loot modifier and table per tier; loot function `flaskborne:random_flask {"tier": N}` for any loot table.
- **Chest rules** `data/<ns>/flaskborne/chest_loot/*.json`: by table id, regular expression or dimension, with priority; switch off one of the shipped files with `{"rules": []}`.
- **Which kills give charges:** entity tags `flaskborne:bosses`, `minibosses`, `grants_charges`, `animals`, `no_charges`.
- **Number of slots:** change **both** `data/flaskborne/curios/slots/flask.json` (`size`) and `data/flaskborne/accessories/slot/flask.json` (`amount`, with `"operation": "set"`); with Accessories, the Curios file alone is not enough. There are keys for slots 1 to 5.
- **Accessories group** "Flasks": `data/flaskborne/accessories/group/flasks.json`, switch it off with `{"replace": true, "slots": []}`.
- **Statscope** and **RarityCore** rules ship with the mod and can be overridden in `config/statscope/rules/` and `config/raritycore/`.

HUD mods can draw the flask slots themselves through the experimental API in `com.drehverschluss.flaskborne.api`, see [docs/API.md](docs/API.md).

## Mod compatibility

- **Curios** (required): the slot type `flask` with its own empty slot icon.
- **Accessories + Accessories Compatibility Layer:** the slots show up in the Accessories screen in their own group "Flasks" (also a tab in Gearscope). Right-click with a flask while both slots are full swaps it with slot 1, like armor.
- **RunelessRPG:** mana flasks, through its API (`giveMana`: pays mana debt back first, no mana sickness). Without RunelessRPG there are no mana flasks and no mana recipes.
- **JEI:** every definition is its own entry; recipes, breaking down with examples, the bead chain, the smithing upgrade and an info page about where flasks come from.
- **Lootr:** every player rolls their own Flaskborne loot in a Lootr chest, nothing is rolled twice.
- **Statscope:** flasks get Statscope's item card with tier, slot, effect, charges, quality and the drink key.
- **RarityCore:** the RarityCore tier follows the flask tier (Common to Epic); a pack's own rules win.
- **Spell Engine:** kills by summons count for their owner; Ctrl+number does not cast spells.
- **Hudscope:** shows Life Recovery and Mana Recovery with its other effects; Flaskborne's slots sit left of its belt. Drawing the flasks inside Hudscope's HUD through the API is *planned*.
- **Loot Integrations:** cuts every chest down to a number of stacks after the loot is rolled, which makes flasks and shards rarer in those chests.

### Known limitations

- Only NeoForge 1.21.1 for now; Curios is required.
- Ctrl is also the sprint key (see Keys).
- Changes to flask definitions take effect after the world is loaded again, not with `/reload`.
- To change the number of slots, both slot files have to be changed.
- Mods that cut chest loot afterwards (Loot Integrations) make flasks rarer in those chests.
- RarityCore 1211.14.9 drops rules from data packs; Flaskborne sets the tier itself, and a pack's own rules go into `config/raritycore/`.

## Planned for later versions

I want to keep working on Flaskborne. These are the next ideas, in no fixed order and without dates:

- **Affixes on flasks:** smithing templates that you find in structures and get from bosses give a flask a prefix and a suffix. Prefixes change the recovery (amount, speed, the instant share, charges), suffixes add an effect while a sip runs, for example removing negative effects. The values are rolled when you find the template.
- **Utility flasks or charms:** flasks with other effects than life and mana, and charms that trigger on their own without a key.
- **Unique flasks:** maybe a few flasks with their own special effect.
- **Hudscope:** the flask slots drawn right inside [Hudscope](https://www.curseforge.com/minecraft/mc-mods/hudscope)'s HUD.
- **More bosses:** bosses of Apotheosis and Brutal Bosses as a source of charges and flask drops.
- **Own sounds** for drinking and for an empty flask.
- **Other loaders:** maybe Forge or Fabric later.

Ideas and wishes are welcome in the [issues](https://github.com/Drehverschluss/Flaskborne/issues).

## Project layout

The project uses the MultiLoader layout: shared code in `common`, loader-specific code in one module per loader. There is only a NeoForge module; a Fabric module can be added later.

| Module / package | Content |
|---|---|
| `common` | Shared code and all resources (assets, data, language files); compiles against vanilla Minecraft only, no loader classes and no Curios |
| `common` → `flask`, `drink`, `charge` | Definitions, components, drinking, effects over time, charging rules |
| `common` → `loot`, `recycle` | Boss and chest loot, recycling recipes |
| `common` → `hud`, `screen`, `config` | HUD element, layout editor, settings screen, JSON configs |
| `common` → `api`, `platform` | API for HUD mods, service interfaces for everything that differs between loaders |
| `neoforge` | Entry points, Curios slots, keys, network, events, commands, registration, compat (JEI, RunelessRPG, RarityCore) |
| `buildSrc` | Shared Gradle setup of the modules |

## Development

Requires Java 21. Gradle 9.2.1 (wrapper), ModDevGradle, NeoForge 21.1.

- Curios comes from the Modrinth Maven and is in the dev client and server; RunelessRPG (CurseMaven) and JEI are compile-only, RarityCore is used by reflection. No local jars are needed to build.
- For the dev runs, every jar in `libs/test/` (git-ignored) is added via `localRuntime`. Put the mods you want to test with there.

```
./gradlew build                  # jar in neoforge/build/libs (flaskborne-neoforge-<version>+1.21.1.jar)
./gradlew :neoforge:runClient    # dev client (game directory run/)
./gradlew :neoforge:runServer    # dev dedicated server (game directory run/, accept the EULA in run/eula.txt)
```

### Testing

1. `runClient` with only Curios: two flask slots in the Curios screen, a Corked Life Flask from the recipe book, Ctrl+1 drinks.
2. Kill a few monsters: charges rise in the HUD; a boss gives 30 at once.
3. Break a tier 2 flask down, make a bead, smelt it, raise the quality in the smithing table.
4. With Accessories, RunelessRPG and JEI in `libs/test/`: group "Flasks", mana flasks, the JEI pages.
5. Mod list → Flaskborne → Config: move the HUD element, try the frame and charge styles.
6. `runServer` and a client: slots, keys and charges work on a dedicated server.

## License and credits

MIT, see [LICENSE](LICENSE). Details on all mods Flaskborne works with are in [CREDITS.md](CREDITS.md).

- The flask mechanics (charges from kills, flask slots with their own keys) are inspired by the flasks in Path of Exile by Grinding Gear Games. Flaskborne is not affiliated with Grinding Gear Games, uses no names, texts, graphics or logos of the game, and all trademarks belong to their owners.
- The project is based on the [MultiLoader Template](https://github.com/jaredlll08/MultiLoader-Template) by Jared (CC0-1.0).
- Bug reports and suggestions: [issue tracker](https://github.com/Drehverschluss/Flaskborne/issues).
