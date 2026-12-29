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

Since 0.2.0, flasks can carry **affixes**: one prefix that changes the recovery and the charges, and one suffix that works for a short window after every sip. You find Flask Templates in chests and as boss drops and use them on a flask in the smithing table. Since 0.3.0, which affix you get and how strong it is is rolled after smithing, templates stack, and you can go on with the next one until you like the result. Mana flasks also work with Iron's Spells 'n Spellbooks and Ars Nouveau now.

I built Flaskborne mainly for my modpack [ImmersiveRPG & MineColonies](https://www.curseforge.com/minecraft/modpacks/immersiverpg-minecolonies), but it works in any pack with Curios. Every other integration is optional. The flask mechanics are inspired by the flasks in Path of Exile.

> **Client and server.** Flaskborne adds items and a slot type and runs its logic on the server, so it has to be installed on the server and on every client.
>
> **Curios required.** The flask slots are Curios slots. In packs with Accessories, they work through the Accessories Compatibility Layer.
>
> **Data-driven.** Flask definitions, affixes, recipes, mob drops, chest loot and which kills give charges are data pack files; the numbers are in two JSON configs.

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

**Affixes.** A template goes into the smithing table with a flask and a Flask Shard; the moment you take the flask out, it rolls its affix and takes its name, and you can put it straight back in for the next roll. Holding Ctrl shows slot, name and range of each affix:

![A Prefix Flask Template, a flask and a Flask Shard in the smithing table: the flask is taken out, gets its affix on the cursor, goes straight back in and rolls again, then the tooltip with Ctrl](docs/images/affix-smithing.gif)

| Flask Templates in the inventory | A flask with prefix and suffix, normal and with Ctrl |
|---|---|
| ![Stacks of prefix and suffix templates with their tooltip](docs/images/affix-templates.png) | ![Tooltip of a Generous Gilded Life Flask of Stone Skin, normal and with Ctrl](docs/images/affix-tooltips.png) |

| Smithing table: the affix is still open | The empty slots with a template in it |
|---|---|
| ![Smithing table with prefix templates, a flask with a suffix and Flask Shards, result with tooltip](docs/images/affix-smithing.png) | ![Smithing table with a template: flask outline in the base slot, shard outline in the addition slot](docs/images/affix-smithing-slots.png) |

| A template in a jungle pyramid | The bar of an effect window |
|---|---|
| ![Chest of a jungle pyramid with a Flask Template](docs/images/chest-template.png) | ![HUD: a vial with a suffix shows the remaining effect window as a bar](docs/images/hud-window.png) |

![JEI: both templates in the list, their smithing examples and breaking down a template](docs/images/jei-affixes.png)

| HUD looks | Recycling in JEI |
|---|---|
| ![Frames and charge styles of the HUD element](docs/images/hud-looks.png) | ![Tier 1 recipe, breaking down, beads and smithing in JEI](docs/images/jei-recipes.png) |

| Smithing table: +1% quality | Flasks and shards in a desert pyramid |
|---|---|
| ![Smithing table with a flask and a Tempered Bead](docs/images/smithing-table.png) | ![Chest of a desert pyramid with a Silvered Mana Vial and a Flask Shard](docs/images/chest-loot.png) |

| Accessories: the group "Flasks" | Curios alone |
|---|---|
| ![Accessories screen with the flask slots and the group filter "Flasks"](docs/images/accessories.png) | ![Curios screen with the two flask slots](docs/images/curios.png) |

In my modpack, with Hudscope, Statscope and Gearscope:

![Hudscope's orbs with Flaskborne's slots and the Life Recovery effect](docs/images/pack-hudscope.png)

| Statscope: a flask with affixes | Gearscope: armor during the window of "of the Bulwark" |
|---|---|
| ![Statscope tooltip of a flask with a prefix and a suffix](docs/images/pack-statscope-affixes.png) | ![Gearscope with the armor raised for a few seconds](docs/images/pack-gearscope-window.png) |

![Statscope tooltip of an equipped flask](docs/images/pack-statscope.png)

## How it works

Every flask is one item, `flaskborne:flask`, with a component that names its **definition**. A definition is a data pack file: effect (life or mana), tier, charges, charges per sip, amount, duration, share that works at once, model and rarity. The definitions come to the client with the data packs, so a pack adds a new flask with one JSON file, a model and a texture.

The flasks sit in a Curios slot type `flask` with 2 places. Each place has a key; the key sends only the slot number to the server, which checks the flask and its charges and applies the sip. Effects over time are kept per sip in a list on the player and paid out every 5 ticks; sips stack, and nothing is lost to rounding. There is no drinking animation and no slowdown.

When a player kills something, Flaskborne finds who gets the credit (the player, the owner of a tamed animal or a summon, the shooter of an arrow, the caster of a spell) and gives all equipped flasks of that player the same number of charges. Charges are changed on the stack in the slot; Curios and Accessories send the change to the client by themselves.

Affixes are entries of a data pack registry (`flaskborne:affix`), each built from one of 12 affix types in the code. A flask stores its prefix and suffix with their rolls in a component; a Flask Template (`flaskborne:affix_template`) only says whether it is a prefix or a suffix template. The smithing table marks the flask, and the server draws affix and roll when a player takes the flask out, so neither the preview nor the client knows the result before. All numbers of a flask (amount, duration, instant share, charges, costs) come from one calculation of definition, quality and affixes, which drinking, charging, the tooltip, the HUD and the API all read. A suffix opens an effect window after the sip; the windows are kept on the player next to the running sips and end on death.

Optional mods are only touched from Flaskborne's own compat classes, which are loaded only when the mod is there. A missing optional mod never stops the game.

## Installation

1. Install NeoForge `21.1.265` or newer for Minecraft `1.21.1`.
2. Install [Curios API](https://www.curseforge.com/minecraft/mc-mods/curios) `9.5.1` or newer on the server and on every client.
3. Put `flaskborne-neoforge-0.3.1+1.21.1.jar` into the `mods` folder of the **server and of every client**.
4. Optional: any of the mods below; Flaskborne picks them up automatically.

| Mod | Lowest version | What it adds |
|---|---|---|
| RunelessRPG | `0.5.0` | mana flasks |
| Iron's Spells 'n Spellbooks | `1.21.1-3.16.4` (tested) | mana flasks |
| Ars Nouveau | `5.13.5` (tested) | mana flasks |
| Accessories + Accessories Compatibility Layer | `1.1.0-beta.54` / `0.1.13` (tested) | the flask slots in the Accessories screen, group "Flasks" |
| JEI | `19.76.1.484` | every flask as its own entry, recipes, breaking down, smithing, info page |
| RarityCore | `1211.14.9` | RarityCore tiers 1 to 4 for the flask tiers |
| Statscope | `0.1.2` (tested) | Statscope's tooltip layout for flasks |
| Lootr | `1.21.1-1.11.38.127` (tested) | works as it is: every player gets their own roll |
| Apotheosis | `8.9.0` (tested) | invaders and elites give boss and miniboss charges and drop flasks and templates |
| Brutal Bosses | `8.7` (tested) | its bosses give boss charges and drop flasks and templates |
| Renegades | `0.1.0` (tested) | the ten renegade classes drop flasks and templates |
| Gearscope | `0.5.1` (tested) | works as it is: shows the attribute bonuses of a suffix while its window runs |

Versions in the `mods.toml` (Curios, RunelessRPG, JEI, RarityCore) are checked by NeoForge; the others are the versions I tested with. Iron's Spells, Ars Nouveau, Apotheosis and Brutal Bosses are on purpose not in the `mods.toml`, so another version never stops the game: if a call to Iron's Spells or Ars Nouveau fails, Flaskborne writes one warning to the log and leaves only that mod's mana out, it only reads the data Apotheosis saves on its invaders and elites, and if it cannot find the boss check of Brutal Bosses, it writes one warning to the log and treats those bosses as normal mobs.

## What it does

### Flasks

- **Two kinds:** a **Flask** restores its amount over 5 seconds, a **Vial** restores less, but at once. Both for **life** and, with RunelessRPG, Iron's Spells 'n Spellbooks or Ars Nouveau, for **mana**.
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
- **Bosses without a type of their own:** Apotheosis invaders and Brutal Bosses count as bosses (30 per kill, 2 per hit), Apotheosis elites as minibosses (15), only if those mods are installed. The server option `charges.markers` switches this off.
- **Charges per mob type:** a pack can give single mob types their own number of charges with the data map `flaskborne:kill_charges` (for example 10 for every renegade).
- What counts, in this order: the tag `flaskborne:no_charges` (never anything), the boss marks of Apotheosis and Brutal Bosses, the data map, the boss tag, the miniboss tag, monsters, animals. A marked boss always gives boss charges, also when its mob type is in the data map.

### Where flasks and templates come from

- **Crafting (tier 1 flasks):** glass bottle + glistering melon slice (life) or lapis lazuli (mana) + redstone (Flask) or sugar (Vial). The recipes show up in the recipe book as soon as you have a glass bottle. Flask Templates can't be crafted.
- **Bosses,** when a player kills them, rolled once per death:

| Boss (tag) | Flask | Flask Template |
|---|---|---|
| Elder Guardian (`flaskborne:drops/tier_2`) | 25 %, tier 2 | 30 % |
| Wither, Ender Dragon (`flaskborne:drops/tier_3`) | 30 %, tier 3 | 40 % |
| Warden (`flaskborne:drops/tier_4`) | 35 %, tier 4 | 50 %, 2 templates |
| Apotheosis invader (with Apotheosis) | 25 %, tier 3 | 25 % |
| Apotheosis elite | 10 %, tier 2 | 4 % |
| Brutal Boss (with Brutal Bosses) | 15 %, tier 3 | 25 % |
| Renegade, all ten classes (with Renegades) | 10 %, tier 2 | 3 % |

  Packs give each of their bosses a tier with one tag, and can add rules for any other mob (see Data-driven customization).
- **Chests,** also in structures of other mods, without anything to do for a pack. Vanilla structures have fixed tiers; every other chest gets a chance by dimension. Trial chamber vaults have their own rules (tier 3, ominous vaults tier 4). Never in village chests, the bonus chest, decorated pots or dispensers. Each opening rolls once, and with Lootr every player rolls their own.

| Chests | Flask | Flask Template |
|---|---|---|
| Dungeon, mineshaft, desert and jungle pyramid, shipwreck treasure, buried treasure, pillager outpost | 8 %, tier 2 | 6 % |
| Stronghold, Nether fortress, bastion, woodland mansion, ancient city, trial chamber vault | 6 %, tier 3 | 10 % |
| End city, bastion treasure, ominous vault | 5 %, tier 4 | 12 % |
| any other chest in the Overworld | 4 %, tier 2 or 3 | 3 % |
| any other chest in the Nether | 5 %, tier 3 or 4 | 4 % |
| any other chest in the End | 5 %, tier 4 | 5 % |
| any other chest in other dimensions | 5 %, tier 3 or 4 | 4 % |

### Recycling

- A flask of tier 2 or higher alone in the crafting grid **breaks down** into Flask Shards: 1, 3 or 5 by tier.
- **9 shards** make an Unfired Bead, the **furnace** turns it into a Tempered Bead.
- **Smithing table** with an empty template slot: flask + Tempered Bead = **+1 % quality**, up to +20 %. Charges and everything else on the flask stay.
- A **Flask Template** alone in the crafting grid breaks down into **2 Flask Shards**. A flask with affixes gives the same shards as one without.

![Smithing table](docs/images/smithing-table.png)

### Affixes

A flask can carry **one prefix and one suffix**. **Prefixes** change the recovery and the charges; **suffixes** work for a short **effect window** after each sip. All prefixes are gold, all suffixes turquoise; you can change both colors in the settings (`tooltip.prefixColor`, `tooltip.suffixColor`), and an affix of a data pack can bring its own color.

- **Flask Templates** come in two kinds, **prefix** and **suffix**, and stack up to 16. You have to **find** them (see above); they can't be crafted. You don't see beforehand what you get; **hold Ctrl** over a template to see everything it can give, with the ranges, the most frequent first.
- **Smithing table:** template + flask + **Flask Shard**. Template and shard are used up, and **affix and value are rolled the moment you take the flask out**, by weight and only from the affixes that fit the flask. The new prefix replaces the flask's prefix, a new suffix its suffix, **also when it is worse**; the other affix, the quality and the charges stay (charges are cut to a lower maximum, never filled up). Not happy with it? Put the flask straight back in with the next template.
- **The effect window** of a suffix lasts as long as the part over time of the sip (5 seconds for a Flask, shorter with Quickened). An instant sip (a Vial, or a sip that Desperate made instant) opens it for `affixes.instantWindowTicks` of the server config (default 100 ticks = 5 seconds). Another sip with the same suffix extends the window and keeps the higher value; different suffixes run side by side. The window ends when you die. Attribute bonuses (Wind, Bulwark, Anvil) are temporary and never saved.
- **Names and tooltips:** the name of a flask shows its affixes, for example "Generous Gilded Life Flask of Stone Skin" (switch off with `tooltip.affixesInName`; a name from an anvil always stays). The tooltip shows what each affix does in its color; **hold Ctrl** to see slot, name and range of each affix.
- **HUD:** the remaining time bar of a slot shows the later end of the recovery and the effect window, so a Vial with a suffix shows a bar too.
- **Templates from 0.2.0** keep their affix and value and give exactly that; they only need a Flask Shard instead of a Tempered Bead now. A template from `/give` without any data becomes a prefix or a suffix template in your inventory.

The 17 affixes of the mod ("X" is the rolled value from the range; the weight decides how often an affix is drawn):

| Affix | Slot | What it does | Range | Weight | Only for |
|---|---|---|---|---|---|
| **Bulging** (`bulging`) | Prefix | +X maximum charges | 10-20 | 100 | all flasks |
| **Desperate** (`desperate`) | Prefix | Instant recovery below 35% life, but 15% less amount | - | 20 (rarest) | over-time flasks, life flasks |
| **Generous** (`generous`) | Prefix | +X% amount recovered | 10-20 | 100 | all flasks |
| **Quickened** (`quickened`) | Prefix | +X% recovery rate | 25-50 | 100 | over-time flasks |
| **Ravenous** (`ravenous`) | Prefix | +X% charges gained | 20-40 | 100 | all flasks |
| **Sparkling** (`sparkling`) | Prefix | X% of the recovery is instant, 20% less amount | 30-50 | 80 | over-time flasks |
| **Thrifty** (`thrifty`) | Prefix | X% fewer charges per use | 10-25 | 100 | all flasks |
| **Welling** (`welling`) | Prefix | +X charges per minute while equipped | 10-20 | 60 | all flasks |
| **of the Anvil** (`anvil`) | Suffix | +X% knockback resistance during the effect | 30-60 | 80 | all flasks |
| **of Bloom** (`bloom`) | Suffix | Removes Wither, immune during the effect | - | 100 | all flasks |
| **of the Bulwark** (`bulwark`) | Suffix | +X% armor during the effect | 15-30 | 80 | all flasks |
| **of Clean Blood** (`clean_blood`) | Suffix | Removes Poison, immune during the effect | - | 100 | all flasks |
| **of Clear Sight** (`clear_sight`) | Suffix | Removes Blindness, Darkness and Nausea, immune during the effect | - | 100 | all flasks |
| **of Rain** (`rain`) | Suffix | Puts out fire, can't burn during the effect | - | 100 | all flasks |
| **of Stone Skin** (`stone_skin`) | Suffix | X% less damage taken during the effect | 6-12 | 60 | all flasks |
| **of Unbinding** (`unbinding`) | Suffix | Removes Slowness, Weakness and Mining Fatigue, immune during the effect | - | 100 | all flasks |
| **of the Wind** (`wind`) | Suffix | +X% movement speed during the effect | 10-20 | 80 | all flasks |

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

For affixes: `/flaskborne affix set <prefix|suffix> <affix> [roll]` and `/flaskborne affix clear [prefix|suffix]` change the flask in your main hand (the charges stay), `/flaskborne template <prefix|suffix> [count] [players]` gives random Flask Templates, `/flaskborne template <affix> [roll] [players]` one with a fixed affix. The roll goes from 0 (lowest value) to 1 (highest); without it, `affix set` rolls at random and the value of the template is rolled after smithing.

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
| `charges.markers` | `true` | | Apotheosis invaders and Brutal Bosses count as bosses, Apotheosis elites as minibosses (charges only) |
| `flasks.refillOnRespawn` | `true` | | equipped flasks are full after a respawn |
| `flasks.keepOnDeath` | `true` | | flasks stay in their slots on death (`false`: the slot mod and game rules decide) |
| `flasks.onePerEffect` | `false` | | at most one flask per effect; with two equipped only the lower slot works |
| `recovery.stepTicks` | `5` | 1 to 200 | an effect over time pays out every this many ticks |
| `recovery.maxEntries` | `32` | 1 to 1024 | running sips per player |
| `drink.particles` | `6` | 0 to 100 | particles of a sip |
| `affixes.instantWindowTicks` | `100` | 1 to 1200 | length of a suffix's effect window after an instant sip (a Vial, or a sip that Desperate made instant), in ticks |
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
| `tooltip.affixesInName` | `true` | the name of a flask shows its affixes |
| `tooltip.prefixColor` | `#E8B04A` | color of all prefixes (tooltip lines, lines and icon of prefix templates); `#RRGGBB` |
| `tooltip.suffixColor` | `#48D1C4` | color of all suffixes; an affix with its own `color` in its file keeps that color |

## Data-driven customization

Everything a pack may want to change is a data pack file (or KubeJS, which writes the same files). The full guide with all fields and examples is [docs/DATAPACKS.md](docs/DATAPACKS.md):

- **Flask definitions** `data/<ns>/flaskborne/flask/<id>.json`: new flasks, other values, new tiers, own rarity. Changes take effect when the world is loaded again, not with `/reload`.
- **Affixes** `data/<ns>/flaskborne/affix/<id>.json` (registry `flaskborne:affix`): slot, one of 12 types, range, step, weight, which flasks they fit (`applies_to`), and optionally their own `color` and `model`. Change the mod's affixes, switch one off with `"weight": 0`, remove it, or build new ones without code (for example spell power on mana flasks with the type `attribute`). Names and texts come from the language files. Like the definitions, changes take effect when the world is loaded again.
- **Effect tags** `flaskborne:cleanse/poison`, `wither`, `slowing` and `sight` decide which effects the cleansing suffixes remove and keep away; add effects of other mods (bleeding, for example) to them.
- **Recipes** in `data/flaskborne/recipe/`, with recipe book unlocks in `data/flaskborne/advancement/recipes/`. Breaking down (`flaskborne:flask_salvage`) maps tiers to shards in one file; quality (`flaskborne:flask_quality`) sets step and maximum; the affix recipe (`flaskborne:flask_affix`) names template, base and material; breaking down a template (`flaskborne:template_salvage`) sets the number of shards.
- **Mob drops** `data/<ns>/flaskborne/mob_drops/*.json`: flasks, shards and templates from chosen mobs by entity ids and tags, required tags, excluded types and the markers `apotheosis:invader`, `apotheosis:elite` and `brutalbosses:boss`, with priority. The boss drops are the file `bosses.json`, which picks the bosses by the entity tags `flaskborne:drops/tier_2..4`; the files `apotheosis.json`, `brutalbosses.json` and `renegades.json` only load with their mod. Switch a file off with `{"rules": []}`.
- **Chest rules** `data/<ns>/flaskborne/chest_loot/*.json`: by table id, regular expression or dimension, with priority; results `flasks`, `shards` and `templates`. A rule of your pack replaces the mod's rule for its chests, so give it `templates` if those chests should give templates. Switch off one of the shipped files with `{"rules": []}`.
- **Loot functions** `flaskborne:random_flask {"tier": N}` and `flaskborne:random_affix_template {"slot": "prefix|suffix|any"}` for any loot table or pack script.
- **Which kills give charges:** entity tags `flaskborne:bosses`, `minibosses`, `grants_charges`, `animals`, `no_charges`, and the data map `flaskborne:kill_charges` (`data/flaskborne/data_maps/entity_type/kill_charges.json`, `{"charges": N}` per type or tag).
- **Number of slots:** change **both** `data/flaskborne/curios/slots/flask.json` (`size`) and `data/flaskborne/accessories/slot/flask.json` (`amount`, with `"operation": "set"`); with Accessories, the Curios file alone is not enough. There are keys for slots 1 to 5.
- **Accessories group** "Flasks": `data/flaskborne/accessories/group/flasks.json`, switch it off with `{"replace": true, "slots": []}`.
- **Statscope** and **RarityCore** rules ship with the mod and can be overridden in `config/statscope/rules/` and `config/raritycore/`.

HUD mods can draw the flask slots themselves through the experimental API in `com.drehverschluss.flaskborne.api`: `FlaskView` has the charges, the running sip, the prefix and suffix (id, value, text, color) and the effect window. Other mods and pack scripts give charges with `FlaskborneApi.grantCharges(player, amount, capped)`, by the same rules as a kill. See [docs/API.md](docs/API.md).

## Mod compatibility

- **Curios** (required): the slot type `flask` with its own empty slot icon.
- **Accessories + Accessories Compatibility Layer:** the slots show up in the Accessories screen in their own group "Flasks" (also a tab in Gearscope). Right-click with a flask while both slots are full swaps it with slot 1, like armor.
- **Mana flasks** need one of RunelessRPG, Iron's Spells 'n Spellbooks or Ars Nouveau. RunelessRPG is used through its API (`giveMana`: pays mana debt back first, no mana sickness), the other two through their own mana, so their limits and bars stay in charge. Which pool a sip fills:

  | Installed | One sip fills |
  |---|---|
  | one of the three mods | its mana |
  | several of them, nothing that joins them | every pool, each by the same share of its own maximum |
  | several of them with RunelessRPG Mana Bridge | the shared pool, once; a mod the bridge does not connect gets the same share on its own |
  | Iron's Spells and Ars Nouveau joined by another mod (Ars 'n Spells, Ars Mana Bridge, Mana Unifier, Unified Mana) | the shared pool, once |
  | none of them | there are no mana flasks and no mana recipes |

  When the server (or a single player world) starts, one line in the log says what the mana flasks fill, for example `Mana flasks restore: RunelessRPG`.
- **JEI:** every definition is its own entry; recipes, breaking down with examples, the bead chain, the smithing upgrade and an info page about where flasks come from.
- **Lootr:** every player rolls their own Flaskborne loot in a Lootr chest, nothing is rolled twice.
- **Statscope:** flasks get Statscope's item card with tier, slot, effect, charges, quality, the affix lines and the drink key.
- **RarityCore:** the RarityCore tier follows the flask tier (Common to Epic); a pack's own rules win.
- **Spell Engine:** kills by summons count for their owner; Ctrl+number does not cast spells. Spells that give poison, wither or slowness are kept away by the cleansing suffixes like any other effect.
- **Apotheosis:** invaders count as bosses, elites as minibosses (charges and mob drops, rule file `apotheosis.json`). Flaskborne's affixes have nothing to do with Apotheosis affixes and never go on gear.
- **Brutal Bosses:** every Brutal Boss counts as a boss (charges and mob drops, rule file `brutalbosses.json`).
- **Renegades:** the ten renegade classes drop flasks and templates (rule file `renegades.json`). Their charges are those of a normal monster unless a pack sets them (data map or miniboss tag).
- **Gearscope:** counts the attribute bonuses of Wind, Bulwark and Anvil while the effect window runs, like those of a potion.
- **Hudscope:** shows Life Recovery and Mana Recovery with its other effects; Flaskborne's slots sit left of its belt. Drawing the flasks inside Hudscope's HUD through the API is *planned*.
- **Loot Integrations:** cuts every chest down to a number of stacks after the loot is rolled, which makes flasks and shards rarer in those chests.

### Known limitations

- Only NeoForge 1.21.1 for now; Curios is required.
- Ctrl is also the sprint key (see Keys).
- Changes to flask definitions and affix files take effect after the world is loaded again, not with `/reload`.
- If the smithing table can't use a template (one with a fixed affix that does not fit the flask), it only shows vanilla's red arrow, without a text of its own.
- If a pack changes the material of the affix recipe, the empty addition slot still shows the shard outline (the hint text names the new material).
- A flask that no player takes out of the smithing table (a machine that smiths, for example) rolls its new affix as soon as it is in a player's inventory or flask slot; until then its name shows "???".
- With Unified Mana, a sip fills a smaller share of its shared pool: the share counts on Iron's own maximum, and that pool is bigger.
- The JEI info pages of flasks and templates are longer than JEI's box; scroll them.
- To change the number of slots, both slot files have to be changed.
- Mods that cut chest loot afterwards (Loot Integrations) make flasks rarer in those chests.
- RarityCore 1211.14.9 drops rules from data packs; Flaskborne sets the tier itself, and a pack's own rules go into `config/raritycore/`.

## Planned for later versions

I want to keep working on Flaskborne. These are the next ideas, in no fixed order and without dates:

- **Hudscope:** the flask slots, with their charges and the effect window, drawn right inside [Hudscope](https://www.curseforge.com/minecraft/mc-mods/hudscope)'s HUD through the API.
- **A status effect for the effect window:** maybe a display effect while a suffix works, so HUD mods and the inventory show it too. I want to play with the affixes first before I decide.
- **Balance:** the ranges, weights and chances of the affixes after more playtesting.
- **Utility flasks or charms:** flasks with other effects than life and mana, and charms that trigger on their own without a key.
- **Unique flasks:** maybe a few flasks with their own special effect.
- **Own sounds** for drinking and for an empty flask.
- **Other loaders:** maybe Forge, or Fabric if people ask for it.

Ideas and wishes are welcome in the [issues](https://github.com/Drehverschluss/Flaskborne/issues).

## Project layout

The project uses the MultiLoader layout: shared code in `common`, loader-specific code in one module per loader. There is only a NeoForge module; a Fabric module can be added later.

| Module / package | Content |
|---|---|
| `common` | Shared code and all resources (assets, data, language files); compiles against vanilla Minecraft only, no loader classes and no Curios |
| `common` → `flask`, `drink`, `charge` | Definitions, components, flask values (`FlaskStats`), drinking, effects over time and effect windows, charging rules, markers |
| `common` → `affix` | Affix registry and types, templates, the affix recipe, the roll after smithing, names and tooltip texts |
| `common` → `loot`, `recycle` | Mob drop and chest rules, loot functions, recycling recipes |
| `common` → `hud`, `screen`, `config` | HUD element, layout editor, settings screen, JSON configs |
| `common` → `api`, `platform` | API for HUD mods, service interfaces for everything that differs between loaders |
| `neoforge` | Entry points, Curios slots, keys, network, events, commands, registration, compat (JEI, RunelessRPG, Iron's Spells, Ars Nouveau, RarityCore, Apotheosis, Brutal Bosses) |
| `buildSrc` | Shared Gradle setup of the modules |

## Development

Requires Java 21. Gradle 9.2.1 (wrapper), ModDevGradle, NeoForge 21.1.

- Curios comes from the Modrinth Maven and is in the dev client and server; RunelessRPG (CurseMaven), Iron's Spells, Iron's Lib and Ars Nouveau (Modrinth Maven) and JEI are compile-only, RarityCore is used by reflection. No local jars are needed to build.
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
6. `/flaskborne template prefix 16` and `/flaskborne template suffix 16`, use a few of both on a flask in the smithing table, hold Ctrl over it, drink: with a suffix, the bar shows the effect window.
7. `runServer` and a client: slots, keys, charges and affixes work on a dedicated server.

## License and credits

MIT, see [LICENSE](LICENSE). Details on all mods Flaskborne works with are in [CREDITS.md](CREDITS.md).

- The flask mechanics (charges from kills, flask slots with their own keys, a prefix and a suffix on a flask) are inspired by the flasks in Path of Exile by Grinding Gear Games. Flaskborne is not affiliated with Grinding Gear Games, uses no names, texts, graphics or logos of the game, and all trademarks belong to their owners.
- The project is based on the [MultiLoader Template](https://github.com/jaredlll08/MultiLoader-Template) by Jared (CC0-1.0).
- Bug reports and suggestions: [issue tracker](https://github.com/Drehverschluss/Flaskborne/issues).
