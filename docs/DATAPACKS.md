# Flaskborne for pack makers: data packs

Everything about flasks that a pack may want to change is data: flask definitions, recipes, boss drops, chest loot, which kills give charges, and how other mods (RarityCore, Statscope, Accessories) show the flasks. This page shows the files Flaskborne ships and how to change or extend them with a data pack (or KubeJS, which writes the same files). All paths are inside a data pack (`data/<namespace>/...`).

## Flask definitions

One file per flask in `data/<namespace>/flaskborne/flask/<id>.json`. The flask item is always `flaskborne:flask`; the component `flaskborne:flask` says which definition it uses.

```json
{
  "effect": "flaskborne:life",
  "tier": 1,
  "max_charges": 30,
  "charges_per_use": 10,
  "amount": 0.0,
  "amount_percent": 0.25,
  "duration_ticks": 100,
  "instant_share": 0.0,
  "model": "flaskborne:item/flask/life_overtime_t1"
}
```

| Field | Meaning |
|---|---|
| `effect` | `flaskborne:life` or `flaskborne:mana` (mana only works with RunelessRPG installed) |
| `tier` | 1 and up; used by breaking down, boss drops and chest loot |
| `max_charges`, `charges_per_use` | charges when full, charges one sip costs |
| `amount` | fixed amount one sip restores, 0 or more |
| `amount_percent` | share of the player's maximum (max life, max mana) one sip restores, 0 to 1 (0.25 = 25 %) |
| `duration_ticks` | ticks over which the part that is not instant is given; 0 = everything instant |
| `instant_share` | share given at once: 0 = all over time, 1 = all instant |
| `model` | item model, `assets/<ns>/models/item/flask/<id>.json` |
| `rarity` | optional: the item rarity (color of the name): `common`, `uncommon`, `rare`, `epic` or a rarity another mod adds. Without it: tier 1 common, 2 uncommon, 3 rare, 4 and up epic. An unknown name gives one WARN line and the rarity by tier; the definition stays valid |

**How much a sip restores:** `(amount + amount_percent × maximum) × (1 + quality / 100)`. The maximum is read at the moment of the sip and the amount stays fixed after that. Both `amount` and `amount_percent` must be there, both 0 or more, and at least one above 0. The 16 flasks of the mod only use `amount_percent`:

| Tier | Flask (over 5 s) | Vial (instant) | Charges | Per sip |
|---|---|---|---|---|
| 1 | 25 % | 15 % | 30 | 10 |
| 2 | 30 % | 18 % | 30 | 10 |
| 3 | 35 % | 21 % | 40 | 10 |
| 4 | 40 % | 24 % | 40 | 10 |

**Rarity:** the definition is the only source. Every flask gets the rarity of its definition (component `minecraft:rarity`), wherever it comes from: recipes, loot (also tables that set the definition with `minecraft:set_components`), the smithing table, the creative tab, JEI, `/give` with only the definition, and flasks saved in worlds before Flaskborne set the rarity. A different `minecraft:rarity` on a flask is overwritten; a flask without a valid definition is common. Flask definitions are world data like dimensions: a change to a definition takes effect when the world is loaded again, not with `/reload`; then every flask follows it. The Flask Shard and the Unfired Bead are common, the Tempered Bead is uncommon.

A definition with a mistake does not stop the world from loading: it gets one WARN line in the log and its flasks show as "Unknown Flask". Mana definitions carry `"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "runelessrpg"}]`, so they are not loaded without RunelessRPG. The name of a definition comes from the language key `flask.<namespace>.<id>`.

## Recipes

All in `data/flaskborne/recipe/`. Override a file with the same path to change it, or remove a recipe with an empty `neoforge:conditions` that fails (for example `{"neoforge:conditions": [{"type": "neoforge:false"}]}`).

| File | What it does |
|---|---|
| `life_overtime_t1.json`, `life_instant_t1.json`, `mana_overtime_t1.json`, `mana_instant_t1.json` | Tier 1 flasks, shapeless: glass bottle + glistering melon slice (life) or lapis lazuli (mana) + redstone (flask) or sugar (vial). Mana only with RunelessRPG. The result is `flaskborne:flask` with the component `flaskborne:flask` set to the definition. |
| `flask_salvage.json` | Breaking down (see below) |
| `unfired_bead.json` | 9 Flask Shards make 1 Unfired Bead |
| `tempered_bead.json` | Unfired Bead in the furnace: Tempered Bead (200 ticks) |
| `flask_quality.json` | Quality in the smithing table (see below) |

**Recipe book:** like vanilla, the recipes are unlocked by recipe advancements in `data/flaskborne/advancement/recipes/misc/` (no toast of their own, only the vanilla "New Recipes Unlocked"): the four tier 1 recipes as soon as the player has a glass bottle, `unfired_bead` with a Flask Shard, `tempered_bead` with an Unfired Bead. The mana ones carry the same `neoforge:mod_loaded` condition as their recipes. Breaking down and the smithing upgrade are special recipes and never show in the recipe book (JEI shows them). If you change a recipe's ingredients, change the trigger item in its advancement too; if you remove a recipe, remove its advancement with the same `neoforge:false` condition.

### Breaking down: `flaskborne:flask_salvage`

A flask alone in the crafting grid breaks down into shards. How many depends only on the tier of its definition; charges and quality do not count. A tier that is not in the map gives nothing, and so does an unknown flask. If your pack adds tiers, add them to the map.

```json
{
  "type": "flaskborne:flask_salvage",
  "category": "misc",
  "result": "flaskborne:flask_shard",
  "shards_per_tier": { "2": 1, "3": 3, "4": 5 }
}
```

Tier 1 gives no shards on purpose: tier 1 can be crafted, so quality could be farmed otherwise.

### Quality: `flaskborne:flask_quality`

Smithing table with an **empty** template slot, a flask in the base slot and a Tempered Bead in the addition slot: the flask's quality goes up by `quality_step`, up to `max_quality` (at most 100). Everything else on the flask stays (definition, charges). At full quality there is no result. Quality raises the amount of a sip and the highest number of charges by the same percentage.

```json
{
  "type": "flaskborne:flask_quality",
  "base": { "item": "flaskborne:flask" },
  "addition": { "item": "flaskborne:tempered_bead" },
  "quality_step": 1,
  "max_quality": 20
}
```

## Number of slots

The slot type `flask` has 2 places by default. To change it, override **both** files (in a data pack with the same paths):

- `data/flaskborne/curios/slots/flask.json`: `{ "size": 3, "order": 50, "icon": "flaskborne:slot/empty_flask_slot" }`
- `data/flaskborne/accessories/slot/flask.json`: `{ "amount": 3, "operation": "set", "order": 50, "icon": "flaskborne:slot/empty_flask_slot" }`

With Accessories and the Accessories Compatibility Layer, the Curios file alone is not enough: the layer only takes the Curios size for slots Accessories already knows, and without `"operation": "set"` Accessories drops the amount. Curios alone ignores the Accessories file. The player is listed directly in `data/flaskborne/curios/entities/flask.json` (`"minecraft:player"`); do not replace it with an entity tag, because tag entries do not reach Accessories through the layer. There are keys for slots 1 to 5; a sixth slot works, but has no key. On login, Flaskborne writes the number of flask slots of the player to the log.

## Boss drops

Three parts per flask tier N (the mod ships tiers 2, 3 and 4):

1. **Entity tag** `data/flaskborne/tags/entity_type/drops/tier_N.json`: the bosses that drop a flask of tier N. By default: tier 2 Elder Guardian, tier 3 Wither and Ender Dragon, tier 4 Warden. A pack replaces the tag with its own bosses:

   ```json
   { "replace": true, "values": ["#mypack:boss_tier_1", { "id": "somemod:big_boss", "required": false }] }
   ```

2. **Global loot modifier** `data/flaskborne/loot_modifiers/boss_drops_tier_N.json` (`neoforge:add_table`): when an entity in the tag is killed by a player, it rolls the table below. Looting does not matter.
3. **Loot table** `data/flaskborne/loot_table/boss_drops/tier_N.json`: the chance (25 %, 30 %, 35 % for tiers 2, 3, 4) and one flask:

   ```json
   {
     "type": "minecraft:entity",
     "pools": [{
       "rolls": 1,
       "conditions": [{ "condition": "minecraft:random_chance", "chance": 0.25 }],
       "entries": [{ "type": "minecraft:item", "name": "flaskborne:flask",
                     "functions": [{ "function": "flaskborne:random_flask", "tier": 2 }] }]
     }]
   }
   ```

For a new tier, add the tag, the modifier (and list it in `data/neoforge/loot_modifiers/global_loot_modifiers.json`) and the table.

The loot function **`flaskborne:random_flask`** with `{"tier": N}` turns the item into a full flask of a random valid definition of tier N, all definitions equally likely, your pack's definitions included (without RunelessRPG there are no mana definitions). No valid definition of that tier: nothing drops. You can use it in any loot table.

Bosses that do not drop their loot themselves but place a chest (for example a boss that spawns a reward chest) are handled with a chest loot rule on that chest's loot table.

## Which kills give charges

Equipped flasks get charges when their wearer kills something. Entity type tags decide what counts (the amounts are in `config/flaskborne/server.json`, keys `charges.*`):

| Tag | Default | Meaning |
|---|---|---|
| `flaskborne:no_charges` | empty | never gives charges, not even as a boss; wins over every other tag |
| `flaskborne:bosses` | `#c:bosses`, the Warden and a few mod bosses missing in `c:bosses` | `perBossKill` on death, `perBossHit` for hits |
| `flaskborne:minibosses` | Elder Guardian and minibosses of several mods | `perMinibossKill` (a type in both tags counts as a boss) |
| `flaskborne:grants_charges` | empty | counts as a monster although it is none (`perKill`) |
| `flaskborne:animals` | empty | counts as an animal although it is no `Animal` (for animals of mods) (`perAnimalKill`) |

The order: `no_charges`, boss, miniboss, monster (`Enemy`, category `monster` or `grants_charges`), animal. Animals are every vanilla `Animal` (pig, cow, sheep, chicken, horse, fox, bee, goat, axolotl ...) and the tag `flaskborne:animals`, but never one with an owner (tamed wolves, cats, parrots, horses). An animal that is also a monster (hoglin) counts as a monster. Villagers, fish, squids and bats are no animals. `charges.perAnimalKill` (default 1, 0 = animals give nothing) counts into the cap `charges.maxPerSecondFromKills` like monsters.

## Chest loot

Flasks and shards also lie in chests, **in chests of structure mods too**, without any work by the pack. A global loot modifier (`flaskborne:chest_loot`) reads rules from `data/<namespace>/flaskborne/chest_loot/<name>.json`.

**What counts as a chest**, checked every time a loot table is rolled:

1. The table is of type `minecraft:chest` (what vanilla and most structure mods use), or it has no specific type (`minecraft:generic` or no type) and its id contains `chests/`. Entity, block, fishing, archaeology, bartering, gift and shearing tables have their own type and never count.
2. But tables whose path starts with `pots/` (decorated pots) or `dispensers/` never count: vanilla gives them the chest type too.
3. And it does not count when the block the loot is rolled for is a vault, a decorated pot or a dispenser/dropper. Vanilla's trial chamber vault tables are of the chest type as well, and only the block tells a vault from a chest.

A trial chamber vault (or any other table) only gets something through a rule that lists its id in `tables`. One opening rolls once: a chest table that includes another table, or a mod that rolls a second table for the same chest, does not give a second result.

Some mods use chest-type loot tables for things that are not chests (rewards, trades, spawner drops). If you see flasks where they do not belong, exclude those tables with a `none` rule (see the examples).

Mods that change chest loot after it was rolled also change Flaskborne's part: for example Loot Integrations cuts every chest down to a number of stacks and removes random stacks, flasks and shards included. Raise the chances for such chests with your own rule if you want the same rate as without that mod.

### A rule

```json
{
  "priority": 500,
  "tables": ["minecraft:chests/simple_dungeon"],
  "patterns": ["^betterdungeons:"],
  "dimensions": ["minecraft:overworld"],
  "any_chest": false,
  "flasks": { "chance": 0.08, "tiers": { "2": 3, "3": 1 } },
  "shards": { "chance": 0.08, "min": 1, "max": 2 }
}
```

| Key | Meaning |
|---|---|
| `priority` | whole number, default 0. Per chest only the matching rule with the highest priority counts |
| `tables` | exact loot table ids; works for any kind of table (also vaults) |
| `patterns` | Java regular expressions, searched in the table id (use `^` and `$` to anchor); chests only |
| `dimensions` | dimension ids; empty or missing = every dimension. The dimension of the chest's level |
| `any_chest` | `true` = every chest |
| `none` | `true` = these chests get nothing from Flaskborne (cannot have `flasks` or `shards`) |
| `flasks` | `chance` 0 to 1 for one flask; `tiers` = tier and weight. The tier is picked by weight, then a random valid definition of that tier (like `random_flask`) |
| `shards` | `chance` 0 to 1; then `min` to `max` Flask Shards (both included) |

A rule needs at least one of `tables`, `patterns` or `any_chest`. A rule without `flasks` rolls no flask, one without `shards` no shards. If several rules match with the same priority, the more exact match wins (`tables` before `patterns` before `any_chest`), then the file id that sorts first.

A file holds one rule or several: `{"rules": [ {...}, {...} ]}`. Files of several data packs **complement each other**; a file with the same id in a pack higher up **replaces** the lower one. Files may use `neoforge:conditions` (for example `neoforge:mod_loaded`). A broken file gets one WARN line in the log and is left out, the others still load; unknown keys get a WARN line too (most likely typos).

### The rules Flaskborne ships (`data/flaskborne/flaskborne/chest_loot/`)

| File | Priority | What |
|---|---|---|
| `exclude.json` | 1000 | nothing in the spawn bonus chest, the jungle temple dispenser and village chests (`^minecraft:chests/village/`, `:chests/.*village`) |
| `vanilla_tier_2.json` | 500 | flask tier 2 with 8 %, shards 8 % (1–2): dungeon, mineshaft, desert and jungle temple, shipwreck treasure, buried treasure, pillager outpost |
| `vanilla_tier_3.json` | 500 | flask tier 3 with 6 %, shards 15 % (1–3): stronghold, nether fortress, bastion (not the treasure room), woodland mansion, ancient city, trial chamber vault |
| `vanilla_tier_4.json` | 500 | flask tier 4 with 5 %, shards 15 % (1–3): end city, bastion treasure room, ominous vault |
| `any_chest_overworld.json` | 10 | every other chest in the Overworld: 4 % (tier 2 : 3 = 3 : 1), shards 8 % (1–2) |
| `any_chest_the_nether.json` | 10 | Nether: 5 % (tier 3 : 4 = 7 : 3), shards 15 % (1–3) |
| `any_chest_the_end.json` | 10 | End: 5 % (tier 4), shards 15 % (1–3) |
| `any_chest_other_dimensions.json` | 0 | every other dimension (mods): 5 % (tier 3 : 4 = 6 : 4), shards 12 % (1–3) |

### Examples

Higher tiers in the chests of a big structure mod:

```json
{ "priority": 600, "patterns": ["^dungeons_arise:"], "flasks": { "chance": 0.06, "tiers": { "3": 2, "4": 1 } }, "shards": { "chance": 0.15, "min": 1, "max": 3 } }
```

The reward chest a boss places:

```json
{ "priority": 600, "tables": ["somemod:chests/boss_reward"], "flasks": { "chance": 0.35, "tiers": { "4": 1 } } }
```

No flasks in one mod's chests:

```json
{ "priority": 900, "patterns": ["^somemod:"], "none": true }
```

Switch off one of Flaskborne's files: put a file with the same path into your pack, for example `data/flaskborne/flaskborne/chest_loot/any_chest_overworld.json` with `{"rules": []}`.

Lootr (one inventory per player) works as it is: every player's inventory is rolled on its own when that player first opens the chest, and Flaskborne's roll is part of it.

## RarityCore

With [RarityCore](https://www.curseforge.com/minecraft/mc-mods/raritycore) installed, the tier in the tooltip head follows the item rarity of Flaskborne's items: common 1 (Common), uncommon 2 (Uncommon), rare 3 (Rare), epic 4 (Epic); the Tempered Bead is 2. Nothing to do for a pack.

- Flaskborne ships the rules as data pack files in `data/flaskborne/item_data_matches/` (`flask_uncommon.json`, `flask_rare.json`, `flask_epic.json`, `tempered_bead.json`, priority -100, matching `components.minecraft:rarity`). RarityCore 1211.14.9 drops rules from data packs right after loading them, so Flaskborne also sets the tier itself while RarityCore only guesses (its automatic rarity, the vanilla fallback or the default).
- **Your own rules win:** anything in `config/raritycore/` (item data matches, item map, tag rules) and RarityCore's `raritycore` custom data on a stack are kept as they are. To give flasks other tiers, copy the files above into `config/raritycore/item_data_matches/` and change `rarity`, or write rules with a higher `priority`.
- Without Apotheosis or Iron's Spells, RarityCore caches the tier per item instead of per stack unless there are item data rules for that item: then put the four files into `config/raritycore/item_data_matches/` so every flask gets its own tier.

## Statscope

With Statscope installed, flasks get Statscope's tooltip layout. Flaskborne ships:

- Item tags `data/statscope/tags/item/include.json` and `data/statscope/tags/item/template/flask.json` with `flaskborne:flask`.
- The rule file `assets/flaskborne/statscope/rules/flaskborne.json`: the template `flask` (`categories.tags`) and these line rules:

| Rule id | Line | Section |
|---|---|---|
| `flaskborne_tier` | "Tier 1" | `type`, joined into the type line |
| `flaskborne_effect` | "Restores 25% of max Life (5) over 5 s" | `effects` |
| `flaskborne_charges` | "Charges: 30 / 30 (10 per use)" | `effects`, right below |
| `flaskborne_quality` | "Quality: +12%" | `effects` |
| `flaskborne_invalid` | "Unknown flask definition: …" (red) | `effects`, first |
| `flaskborne_definition_id` | "Definition: …" (definitions without a name) | `footer` |
| `flaskborne_drink_key` | "Drink: CTRL + 1" (equipped flasks) | `footer`, before the mod name |

The template `flask` has no core stat and no comparison partner, so Shift shows "Nothing comparable equipped" instead of comparing a flask with the flasks in the slots (flasks have no values Statscope could compare). The slot line ("Slot: Flask") comes from Curios or Accessories and stays in the type section. Flask Shards and beads are no equipment and keep their normal tooltip.

To change it, put a rule file into `config/statscope/rules/` (Statscope merges rules by `id`), for example to move the charges into the core section and give flasks a comparison with the other flask slots:

```json
{
  "format": 1,
  "line_rules": [
    { "id": "flaskborne_charges", "source": "flaskborne",
      "match": { "key": "tooltip.flaskborne.charges", "scope": "outer" }, "section": "core" }
  ],
  "compare": { "partners": { "flask": { "slots": ["curios"], "match": "slot" } } }
}
```

`"disabled": true` with a rule id switches one of Flaskborne's rules off; to let Statscope leave flasks alone, add `flaskborne:flask` to `statscope:exclude`.

## Accessories group

With Accessories, Flaskborne puts its slot `flask` into its own group **Flasks** (`data/flaskborne/accessories/group/flasks.json`, order 110: after Accessories' "Misc", before "Head"), with the empty flask slot as its icon (`flaskborne:slot/empty_flask_slot`, added to the GUI atlas by `assets/minecraft/atlases/gui.json`). Accessories' group filter and Gearscope's slot tabs show it as its own tab. Curios alone ignores the file.

- **Switch the group off** (the flask slots go back to "Unsorted"/"Other"): a data pack file with the same path, `data/flaskborne/accessories/group/flasks.json`, with `{ "replace": true, "slots": [] }`. Without `"replace": true` Accessories ignores a second file of the same id.
- **Put the slots into another group,** for example "Misc": switch the group off as above and list `flask` in your group file (`{ "replace": false, "slots": ["flask"] }` in any `data/<ns>/accessories/group/misc.json`).
- A slot can only be in one group. If a pack lists `flask` in another group without switching Flaskborne's group off, Accessories keeps the slot in the group it reads first and logs a WARN ("SlotType added to a given group without being in the main map for slots! [Name: flask]") for the other one; in tests Flaskborne's group won both with a pack namespace before and after `flaskborne`.
