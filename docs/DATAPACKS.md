# Flaskborne for pack makers: data packs

Everything about flasks that a pack may want to change is data: flask definitions, affixes, recipes, boss drops, chest loot, which kills give charges, and how other mods (RarityCore, Statscope, Accessories) show the flasks. This page shows the files Flaskborne ships and how to change or extend them with a data pack (or KubeJS, which writes the same files). All paths are inside a data pack (`data/<namespace>/...`).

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
| `effect` | `flaskborne:life` or `flaskborne:mana` (mana only works with RunelessRPG, Iron's Spells 'n Spellbooks or Ars Nouveau installed) |
| `tier` | 1 and up; used by breaking down, boss drops and chest loot |
| `max_charges`, `charges_per_use` | charges when full, charges one sip costs |
| `amount` | fixed amount one sip restores, 0 or more; for mana in the units of the first pool (see [Mana](#mana-which-pool-a-sip-fills)) |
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

A definition with a mistake does not stop the world from loading: it gets one WARN line in the log and its flasks show as "Unknown Flask". Mana definitions carry a `neoforge:conditions` entry of the type `neoforge:or` with `neoforge:mod_loaded` for `runelessrpg`, `irons_spellbooks` and `ars_nouveau`, so they are only loaded with one of these mods. If your pack has mana definitions of its own with a condition on `runelessrpg` only, they stay valid and still need RunelessRPG. The name of a definition comes from the language key `flask.<namespace>.<id>`.

### Mana: which pool a sip fills

*Changed in 0.3.0.* Before, mana flasks needed RunelessRPG.

| Installed | One sip fills |
|---|---|
| one of the three mods | its mana |
| several of them, nothing that joins them | every pool, each by the same share of its own maximum |
| several of them with RunelessRPG Mana Bridge | the shared pool, once; a mod the bridge does not connect gets the same share on its own |
| Iron's Spells and Ars Nouveau joined by another mod (Ars 'n Spells, Ars Mana Bridge, Mana Unifier, Unified Mana) | the shared pool, once |
| none of them | there are no mana flasks and no mana recipes |

With several separate pools, the first installed one in the order RunelessRPG, Iron's Spells, Ars Nouveau counts the sip: `amount_percent` is a share of its maximum and `amount` is in its units. Every other pool gets the same amount scaled by its own maximum (`amount × own maximum / maximum of the first pool`), so a sip of 25 % fills 25 % of each. The tooltip then shows only the share, without a number in brackets. If your pack uses a fixed `amount` for mana, it counts in the units of that first pool; a pack with several mana mods is better off with `amount_percent`.

With a mod that joins Iron's Spells and Ars Nouveau, Flaskborne writes the shared pool through Iron's mana. The switches of these mods are read while the game runs, so `separate` in Ars 'n Spells gives two separate pools. With Unified Mana the shared pool is bigger than Iron's own maximum, so the share of a sip is smaller there.

One line in the log at the start of the server (also in single player) says what was found:

```
Mana flasks restore: RunelessRPG
Mana flasks restore: Iron's Spells 'n Spellbooks and Ars Nouveau (separate pools, each gets the same share)
Mana flasks are off: none of the supported mana mods is installed (RunelessRPG, Iron's Spells 'n Spellbooks, Ars Nouveau)
```


## Recipes

All in `data/flaskborne/recipe/`. Override a file with the same path to change it, or remove a recipe with an empty `neoforge:conditions` that fails (for example `{"neoforge:conditions": [{"type": "neoforge:false"}]}`).

| File | What it does |
|---|---|
| `life_overtime_t1.json`, `life_instant_t1.json`, `mana_overtime_t1.json`, `mana_instant_t1.json` | Tier 1 flasks, shapeless: glass bottle + glistering melon slice (life) or lapis lazuli (mana) + redstone (flask) or sugar (vial). Mana only with RunelessRPG, Iron's Spells 'n Spellbooks or Ars Nouveau. The result is `flaskborne:flask` with the component `flaskborne:flask` set to the definition. |
| `flask_salvage.json` | Breaking down (see below) |
| `unfired_bead.json` | 9 Flask Shards make 1 Unfired Bead |
| `tempered_bead.json` | Unfired Bead in the furnace: Tempered Bead (200 ticks) |
| `flask_quality.json` | Quality in the smithing table (see below) |
| `flask_affix.json` | Affix templates in the smithing table (see below) |
| `template_salvage.json` | Breaking down an affix template (see below) |

**Recipe book:** like vanilla, the recipes are unlocked by recipe advancements in `data/flaskborne/advancement/recipes/misc/` (no toast of their own, only the vanilla "New Recipes Unlocked"): the four tier 1 recipes as soon as the player has a glass bottle, `unfired_bead` with a Flask Shard, `tempered_bead` with an Unfired Bead. The mana ones carry the same condition as their recipes. Breaking down (flasks and templates) and the smithing recipes never show in the recipe book: breaking down is a special recipe, and vanilla has no recipe book for the smithing table (JEI shows them all). They need no advancement. If you change a recipe's ingredients, change the trigger item in its advancement too; if you remove a recipe, remove its advancement with the same `neoforge:false` condition.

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

### Affixes in the smithing table: `flaskborne:flask_affix`

*Changed in 0.3.0:* the material is a Flask Shard, and random templates are rolled after smithing.

Smithing table with an affix template in the template slot, a flask in the base slot and the addition (a Flask Shard by default). What happens depends on the template:

| Template | Components | Result |
|---|---|---|
| Random (the normal case) | `flaskborne:affix_slot` = `prefix` or `suffix` | The flask with a mark (`flaskborne:pending_affix`). Affix and value are drawn when a player takes the flask out of the smithing table |
| Fixed affix | `flaskborne:affix` | The same, but the affix is fixed and only its value is drawn |
| Fixed affix and roll (templates found in 0.2.0) | `flaskborne:affix` and `flaskborne:affix_roll` | The flask with exactly this affix, at once |

**The roll:** the affix is drawn by `weight`, only from those that fit the flask (`applies_to`), the value evenly from 0 to 1. A new prefix replaces the prefix that is there, a suffix likewise, also when it is the same affix or a worse value; the other affix, quality, charges and everything else on the flask stay. Charges are never filled up: if the new affix lowers the highest number of charges (for example Generous replaces Bulging), they are cut to it. The template and one addition are used up. The recipe and its preview never draw a random number, and the client does not know the result before the server has rolled it, so taking the template out and putting it back changes nothing. Until the roll the flask's name shows `???` for that slot and the tooltip says that the affix is still open. A flask that still has the mark after that (smithed by a machine, given by a command) rolls in the first tick in a player's inventory or flask slot. *Changed in 0.3.1:* in 0.3.0 every flask was rolled only there. If a pack changed its files in between and nothing fits any more, the mark goes and the old affix stays.

There is no result (and vanilla shows its red arrow with "Item can't be upgraded this way") when no drawable affix of the kind fits the flask, when the flask still has an open roll, when the template has no data at all (`/give` without components; it becomes a prefix or suffix template in the inventory), when a fixed affix is unknown, invalid or does not fit, when the flask's definition is missing or invalid, and when the flask already has exactly this affix with exactly this roll. A fixed affix with `"weight": 0` still works here (it is only no longer drawn). The template slot must be filled, the quality recipe needs it empty, so the two never compete.

```json
{
  "type": "flaskborne:flask_affix",
  "template": { "item": "flaskborne:affix_template" },
  "base": { "item": "flaskborne:flask" },
  "addition": { "item": "flaskborne:flask_shard" }
}
```

All three fields are ingredients. To change the material, override the file and change `addition`; for example a diamond instead of a Flask Shard:

```json
{
  "type": "flaskborne:flask_affix",
  "template": { "item": "flaskborne:affix_template" },
  "base": { "item": "flaskborne:flask" },
  "addition": { "item": "minecraft:diamond" }
}
```

The template's tooltip ("Ingredients:") and the hint on the empty addition slot name the material of this recipe; only the outline drawn in the empty addition slot stays the shard. The quality recipe keeps its own `addition`. In JEI the real recipe is hidden; JEI shows one example per kind of random template instead (every flask, and as the result that flask with one possible affix after the other at a roll of 0.5).

### Breaking down a template: `flaskborne:template_salvage`

An affix template alone in the crafting grid breaks down into `shards` (default 2) of `result`. One craft uses one template of a stack. This works for every template, random or with a fixed affix, also for one whose affix is unknown or invalid, so no template is ever useless.

```json
{
  "type": "flaskborne:template_salvage",
  "category": "misc",
  "result": "flaskborne:flask_shard",
  "shards": 2
}
```

`shards` goes from 1 to 64.

## Number of slots

The slot type `flask` has 2 places by default. To change it, override **both** files (in a data pack with the same paths):

- `data/flaskborne/curios/slots/flask.json`: `{ "size": 3, "order": 50, "icon": "flaskborne:slot/empty_flask_slot" }`
- `data/flaskborne/accessories/slot/flask.json`: `{ "amount": 3, "operation": "set", "order": 50, "icon": "flaskborne:slot/empty_flask_slot" }`

With Accessories and the Accessories Compatibility Layer, the Curios file alone is not enough: the layer only takes the Curios size for slots Accessories already knows, and without `"operation": "set"` Accessories drops the amount. Curios alone ignores the Accessories file. The player is listed directly in `data/flaskborne/curios/entities/flask.json` (`"minecraft:player"`); do not replace it with an entity tag, because tag entries do not reach Accessories through the layer. There are keys for slots 1 to 5; a sixth slot works, but has no key. On login, Flaskborne writes the number of flask slots of the player to the log.

## Boss drops

Bosses drop flasks and affix templates through the **mob drop rules** (next section). Flaskborne's rule file `data/flaskborne/flaskborne/mob_drops/bosses.json` picks the bosses by three entity tags, one per flask tier:

| Tag | Default | Flask | Template |
|---|---|---|---|
| `flaskborne:drops/tier_2` | Elder Guardian | 25 %, tier 2 | 30 % |
| `flaskborne:drops/tier_3` | Wither, Ender Dragon | 30 %, tier 3 | 40 % |
| `flaskborne:drops/tier_4` | Warden | 35 %, tier 4 | 50 %, 2 templates |

A pack puts its own bosses into the tags (`data/flaskborne/tags/entity_type/drops/tier_N.json`):

```json
{ "replace": true, "values": ["#mypack:boss_tier_1", { "id": "somemod:big_boss", "required": false }] }
```

An empty tag (`{"replace": true, "values": []}`) switches that tier off. To change the chances, replace `bosses.json` with a file of the same path in your pack; for a new tier, add a rule (in your own file) with your own tag.

The loot function **`flaskborne:random_flask`** with `{"tier": N}` turns the item into a full flask of a random valid definition of tier N, all definitions equally likely, your pack's definitions included (without a mana mod there are no mana definitions). No valid definition of that tier: nothing drops. You can use it in any loot table; the mob drop rules and chest rules use the same rule.

### Moving from 0.1.0

*Changed in 0.2.0.* In 0.1.0 the boss drops were three global loot modifiers (`flaskborne:boss_drops_tier_2..4`, type `neoforge:add_table`) with the loot tables `flaskborne:boss_drops/tier_2..4`. They are gone; the rule file `bosses.json` replaces them.

- The tags `flaskborne:drops/tier_2..4` still pick the bosses. Tag files of your pack keep working as they are.
- If your pack **replaced** the tables `data/flaskborne/loot_table/boss_drops/tier_N.json` or the modifiers `data/flaskborne/loot_modifiers/boss_drops_tier_N.json`, those files are no longer used. Move your chances to a mob drop rule (replace `data/flaskborne/flaskborne/mob_drops/bosses.json`).
- If your pack wrote the ids `flaskborne:boss_drops_tier_N` into its own `data/neoforge/loot_modifiers/global_loot_modifiers.json`, take them out. Without the files NeoForge only logs a WARN line per id ("Could not decode GlobalLootModifier"); a pack that also kept its own copies of the modifier and table files rolls them **in addition** to the new rule, so bosses would drop twice.
- Bosses that place a chest instead of dropping their loot: see "Bosses that place a chest" below.

## Mob drops

*New in 0.2.0.* Rules in `data/<namespace>/flaskborne/mob_drops/<name>.json` give flasks, shards and affix templates when certain mobs die. They work like the chest loot rules: a file holds one rule or `{"rules": [ {...}, {...} ]}`, files of several data packs complement each other, a file with the same id in a pack higher up replaces the lower one, `neoforge:conditions` work (for example `neoforge:mod_loaded`), a broken file gets one WARN line and the others still load, unknown keys get a WARN line too.

**When it rolls:** once per death (NeoForge's `LivingDropsEvent`, which comes exactly once, also for the Ender Dragon and when other mods add loot to the mob), and only when a **player** killed the mob: by hand, with a projectile or a spell, through a tamed animal or summon, or by fire, falling and the like within 100 ticks after a player's hit (the same rule as for the charges). Kills by commands, lava, mobs or **fake players** (machines, MineColonies citizens) give nothing, whatever `charges.fakePlayers` says. Looting does not matter. The items drop where the mob died, like its normal drops (grave and loot mods see them too). If another mod cancels the drops, Flaskborne adds nothing.

### A rule

```json
{
  "priority": 0,
  "entities": ["#flaskborne:drops/tier_3", "somemod:big_golem"],
  "require": ["#flaskborne:minibosses"],
  "markers": ["apotheosis:invader"],
  "exclude": ["minecraft:wither"],
  "flasks": { "chance": 0.3, "tiers": { "3": 1 } },
  "shards": { "chance": 0.5, "min": 1, "max": 3 },
  "templates": { "chance": 0.4, "min": 1, "max": 2, "slot": "any" }
}
```

| Key | Meaning |
|---|---|
| `priority` | whole number, default 0. Per death only one rule counts (below) |
| `entities` | entity type ids and `#tags`; one match is enough. Ids of mods that are not installed simply never match |
| `markers` | marker ids (below); one match is enough |
| `require` | `#tags` only; the mob's type must be in **all** of them |
| `exclude` | ids and `#tags`; a mob of such a type never matches this rule (also not by marker) |
| `none` | `true` = these mobs get nothing from Flaskborne (cannot have `flasks`, `shards` or `templates`); use it with a high priority to take mobs out of another rule |
| `flasks` | `chance` 0 to 1 for one flask; `tiers` = tier and weight. The tier is picked by weight, then a random valid definition of that tier |
| `shards` | `chance` 0 to 1; then `min` to `max` Flask Shards (both included) |
| `templates` | `chance` 0 to 1; then `min` to `max` random affix templates (both included, *new in 0.3.0*, default 1 and 1); `slot` `prefix`, `suffix` or `any` (default: each template is either with the same chance). `roll_min` and `roll_max` from 0.2.0 have no effect any more ([below](#roll_min-and-roll_max-from-020)) |

A rule needs `entities` or `markers` (or both: then either one is enough). A rule without `flasks` rolls no flask, and so on.

**Which rule counts:** exactly one per death. The rule with the highest `priority`; on equal priority the more exact selection (a marker before an id before a tag); then the file id that sorts first, then the position in the file. So with the same priority a rule for `apotheosis:invader` wins over a rule for skeletons, and a rule for `minecraft:skeleton` wins over one for `#minecraft:skeletons`. To combine results for one mob, put them into one rule.

### Markers

Some mods turn normal mobs into bosses or elites, so no entity type or tag can find them. Flaskborne recognises them by their mark, only if the mod is installed and without depending on it (the same marks give boss charges, see "Markers: bosses without a type of their own"):

| Marker id | Mod | Mob |
|---|---|---|
| `apotheosis:invader` | Apotheosis | invaders (`apoth.boss` in the mob's data, e.g. from `/apoth spawn_boss`) |
| `apotheosis:elite` | Apotheosis | elites (`apoth.miniboss`), also those of gateways |
| `brutalbosses:boss` | Brutal Bosses | every Brutal Boss |

A rule with another marker id gets a WARN line (most likely a typo). `charges.markers` in the server config only switches the marks off for the charges; for the mob drop rules switch the rule file off instead.

### The rules Flaskborne ships (`data/flaskborne/flaskborne/mob_drops/`)

The file names are the ids you need to replace or switch off a file.

| File (id) | Only with | Mobs | Flask | Template |
|---|---|---|---|---|
| `bosses.json` (`flaskborne:bosses`) | – | `#flaskborne:drops/tier_2` / `tier_3` / `tier_4` | 25 % tier 2 / 30 % tier 3 / 35 % tier 4 | 30 % / 40 % / 50 %, 2 templates |
| `apotheosis.json` (`flaskborne:apotheosis`) | Apotheosis | marker `apotheosis:invader` | 25 %, tier 3 | 25 % |
| | | marker `apotheosis:elite` | 10 %, tier 2 | 4 % |
| `brutalbosses.json` (`flaskborne:brutalbosses`) | Brutal Bosses | marker `brutalbosses:boss` | 15 %, tier 3 | 25 % |
| `renegades.json` (`flaskborne:renegades`) | Renegades | the ten classes `renegades:warrior`, `rogue`, `paladin`, `archer`, `wizard`, `priest`, `elemental_wizard`, `berserker`, `bard`, `forcemaster` | 10 %, tier 2 | 3 % |

All rules have priority 0 and give no shards. Minibosses get no rule of their own: the Elder Guardian is a miniboss and stays at the full boss chance. A pack that wants half the chance for its minibosses adds a rule with the same `entities`, `"require": ["#flaskborne:minibosses"]` and a higher priority.

Switch one file off: put a file with the same path into your pack, for example `data/flaskborne/flaskborne/mob_drops/apotheosis.json` with `{"rules": []}`. With KubeJS: `kubejs/data/flaskborne/flaskborne/mob_drops/apotheosis.json`.

### Examples

Half the chances for minibosses among the tier 3 bosses:

```json
{ "priority": 10, "entities": ["#flaskborne:drops/tier_3"], "require": ["#flaskborne:minibosses"], "flasks": { "chance": 0.15, "tiers": { "3": 1 } }, "templates": { "chance": 0.2 } }
```

A mod's elite mobs give shards and a suffix template:

```json
{ "entities": ["#somemod:elites"], "shards": { "chance": 0.5, "min": 1, "max": 2 }, "templates": { "chance": 0.05, "slot": "suffix" } }
```

No drops from one boss that is in a tier tag:

```json
{ "priority": 100, "entities": ["somemod:training_dummy_boss"], "none": true }
```

### Bosses that place a chest

Some bosses do not drop their loot themselves but place a chest when they die. Some of them destroy the drops around them while they do so: the Gauntlet of Bosses of Mass Destruction explodes a moment after its death, and the explosion destroys every item on the ground, a flask from a mob drop rule included. For such bosses give the rule to the **chest** instead, with a chest loot rule on the chest's loot table, and leave the boss out of the mob drop rules:

```json
{
  "priority": 600,
  "tables": ["bosses_of_mass_destruction:chests/gauntlet"],
  "flasks": { "chance": 0.3, "tiers": { "3": 1 } },
  "templates": { "chance": 0.4 }
}
```

The chest is rolled when a player first opens it (with Lootr once per player), so a template or flask lands in the chest with the boss's other loot. The Gauntlet is in no tag of Flaskborne; if your pack put it into a tier tag, exclude it there or add a `none` rule for it.

## Which kills give charges

Equipped flasks get charges when their wearer kills something. Entity type tags decide what counts (the amounts are in `config/flaskborne/server.json`, keys `charges.*`):

| Tag | Default | Meaning |
|---|---|---|
| `flaskborne:no_charges` | empty | never gives charges, not even as a boss; wins over every other tag |
| `flaskborne:bosses` | `#c:bosses`, the Warden and a few mod bosses missing in `c:bosses` | `perBossKill` on death, `perBossHit` for hits |
| `flaskborne:minibosses` | Elder Guardian and minibosses of several mods | `perMinibossKill` (a type in both tags counts as a boss) |
| `flaskborne:grants_charges` | empty | counts as a monster although it is none (`perKill`) |
| `flaskborne:animals` | empty | counts as an animal although it is no `Animal` (for animals of mods) (`perAnimalKill`) |

The order: `no_charges`, markers (below), the data map `flaskborne:kill_charges` (below), boss tag, miniboss tag, monster (`Enemy`, category `monster` or `grants_charges`), animal. Animals are every vanilla `Animal` (pig, cow, sheep, chicken, horse, fox, bee, goat, axolotl ...) and the tag `flaskborne:animals`, but never one with an owner (tamed wolves, cats, parrots, horses). An animal that is also a monster (hoglin) counts as a monster. Villagers, fish, squids and bats are no animals. `charges.perAnimalKill` (default 1, 0 = animals give nothing) counts into the cap `charges.maxPerSecondFromKills` like monsters.

### Charges per mob type: data map `flaskborne:kill_charges`

*New in 0.2.0.* A data map on entity types sets the charges of a kill for single types or tags, instead of `perKill`, `perMinibossKill` or `perBossKill`. The file is always `data/flaskborne/data_maps/entity_type/kill_charges.json` (the path is the id of the data map), in as many data packs as you like:

```json
{
  "values": {
    "renegades:warrior": { "charges": 10 },
    "#minecraft:skeletons": { "charges": 3 }
  }
}
```

- `charges`: 0 to 10000 per kill; 0 = this type gives nothing.
- It works like every NeoForge data map: files of several packs add up, a pack higher in the list wins for the same type, `"remove": ["minecraft:husk"]` takes entries of lower packs out, `"replace": true` drops everything of the lower packs. KubeJS loads `kubejs/data/` as a data pack, so the same file works there.
- The data map comes after `flaskborne:no_charges` and the markers: a type in `no_charges` still gives nothing, a marked boss or elite (below) always gives `perBossKill` or `perMinibossKill`, and a type in the data map gives its value even if it is in the boss or miniboss tag or no monster at all (a villager with an entry gives its value).
- Whether the cap per second applies still depends on what the mob is: a boss or miniboss (by tag or marker) is never capped, everything else counts into `charges.maxPerSecondFromKills`. Boss hits stay at `perBossHit`.
- Server only; the mod ships no file of its own. Example for Renegades (10 charges per kill instead of the 15 of a miniboss): the ten classes `renegades:warrior`, `rogue`, `paladin`, `archer`, `wizard`, `priest`, `elemental_wizard`, `berserker`, `bard` and `forcemaster` with `{ "charges": 10 }`; take them out of `flaskborne:minibosses` if you put them there before.

### Markers: bosses without a type of their own

*New in 0.2.0.* Some mods turn normal mobs into bosses, so no entity tag can find them. Flaskborne recognises them by their mark, only if the mod is installed and without depending on it:

| Mod | Mob | Counts as |
|---|---|---|
| Apotheosis | invaders (`apoth.boss` in the mob's data, e.g. from `/apoth spawn_boss`) | boss: `perBossKill`, and `perBossHit` for hits with the boss cooldown |
| Apotheosis | elites (`apoth.miniboss`) | miniboss: `perMinibossKill` |
| Brutal Bosses | every Brutal Boss | boss: `perBossKill` and `perBossHit` |

Markers come right after `flaskborne:no_charges`, before the data map and the tags: an Apotheosis invader or a Brutal Boss always gives the boss charges (`perBossKill`, and `perBossHit` for hits), an Apotheosis elite the miniboss charges (`perMinibossKill`), also when its mob type is in the data map (an invader skeleton gives 30, not the data map value of skeletons). `charges.markers` in `config/flaskborne/server.json` (default `true`, `/flaskborne reload`) switches them off: those mobs then count like the mob they are. If Brutal Bosses changes its code, the log shows one WARN line and its bosses count as normal mobs. The same marks select mobs for the mob drop rules (marker ids `apotheosis:invader`, `apotheosis:elite`, `brutalbosses:boss`, see "Mob drops"); `charges.markers` does not change that.

## Chest loot

Flasks, shards and affix templates also lie in chests, **in chests of structure mods too**, without any work by the pack. A global loot modifier (`flaskborne:chest_loot`) reads rules from `data/<namespace>/flaskborne/chest_loot/<name>.json`.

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
  "shards": { "chance": 0.08, "min": 1, "max": 2 },
  "templates": { "chance": 0.06, "min": 1, "max": 1, "slot": "any" }
}
```

| Key | Meaning |
|---|---|
| `priority` | whole number, default 0. Per chest only the matching rule with the highest priority counts |
| `tables` | exact loot table ids; works for any kind of table (also vaults) |
| `patterns` | Java regular expressions, searched in the table id (use `^` and `$` to anchor); chests only |
| `dimensions` | dimension ids; empty or missing = every dimension. The dimension of the chest's level |
| `any_chest` | `true` = every chest |
| `none` | `true` = these chests get nothing from Flaskborne (cannot have `flasks`, `shards` or `templates`) |
| `flasks` | `chance` 0 to 1 for one flask; `tiers` = tier and weight. The tier is picked by weight, then a random valid definition of that tier (like `random_flask`) |
| `shards` | `chance` 0 to 1; then `min` to `max` Flask Shards (both included) |
| `templates` | *New in 0.2.0.* `chance` 0 to 1; then `min` to `max` random affix templates (both included, *new in 0.3.0*, default 1 and 1); `slot` `prefix`, `suffix` or `any` (default: each template is either with the same chance), with the chest's random numbers (Lootr rolls per player). `roll_min` and `roll_max` from 0.2.0 have no effect any more ([below](#roll_min-and-roll_max-from-020)) |

A rule needs at least one of `tables`, `patterns` or `any_chest`. A rule without `flasks` rolls no flask, one without `shards` no shards, one without `templates` no templates (rule files from 0.1.0 stay valid and give no templates). If several rules match with the same priority, the more exact match wins (`tables` before `patterns` before `any_chest`), then the file id that sorts first.

A file holds one rule or several: `{"rules": [ {...}, {...} ]}`. Files of several data packs **complement each other**; a file with the same id in a pack higher up **replaces** the lower one. Files may use `neoforge:conditions` (for example `neoforge:mod_loaded`). A broken file gets one WARN line in the log and is left out, the others still load; unknown keys get a WARN line too (most likely typos).

### The rules Flaskborne ships (`data/flaskborne/flaskborne/chest_loot/`)

| File | Priority | What | Flask | Shards | Template |
|---|---|---|---|---|---|
| `exclude.json` | 1000 | spawn bonus chest, jungle temple dispenser, village chests (`^minecraft:chests/village/`, `:chests/.*village`) | – | – | – |
| `vanilla_tier_2.json` | 500 | dungeon, mineshaft, desert and jungle temple, shipwreck treasure, buried treasure, pillager outpost | 8 %, tier 2 | 8 %, 1–2 | 6 % |
| `vanilla_tier_3.json` | 500 | stronghold, nether fortress, bastion (not the treasure room), woodland mansion, ancient city, trial chamber vault | 6 %, tier 3 | 15 %, 1–3 | 10 % |
| `vanilla_tier_4.json` | 500 | end city, bastion treasure room, ominous vault | 5 %, tier 4 | 15 %, 1–3 | 12 % |
| `any_chest_overworld.json` | 10 | every other chest in the Overworld | 4 %, tier 2 : 3 = 3 : 1 | 8 %, 1–2 | 3 % |
| `any_chest_the_nether.json` | 10 | Nether | 5 %, tier 3 : 4 = 7 : 3 | 15 %, 1–3 | 4 % |
| `any_chest_the_end.json` | 10 | End | 5 %, tier 4 | 15 %, 1–3 | 5 % |
| `any_chest_other_dimensions.json` | 0 | every other dimension (mods) | 5 %, tier 3 : 4 = 6 : 4 | 12 %, 1–3 | 4 % |

Only one rule counts per chest, so a rule of your pack that replaces one of these for some chests needs its own `templates` if those chests should still give templates.

### Examples

Higher tiers in the chests of a big structure mod:

```json
{ "priority": 600, "patterns": ["^dungeons_arise:"], "flasks": { "chance": 0.06, "tiers": { "3": 2, "4": 1 } }, "shards": { "chance": 0.15, "min": 1, "max": 3 } }
```

The reward chest a boss places (see also "Bosses that place a chest"):

```json
{ "priority": 600, "tables": ["somemod:chests/boss_reward"], "flasks": { "chance": 0.35, "tiers": { "4": 1 } }, "templates": { "chance": 0.5, "min": 2, "max": 2 } }
```

No flasks in one mod's chests:

```json
{ "priority": 900, "patterns": ["^somemod:"], "none": true }
```

Switch off one of Flaskborne's files: put a file with the same path into your pack, for example `data/flaskborne/flaskborne/chest_loot/any_chest_overworld.json` with `{"rules": []}`.

Lootr (one inventory per player) works as it is: every player's inventory is rolled on its own when that player first opens the chest, and Flaskborne's roll is part of it.

## Affixes

*New in 0.2.0.* A flask can carry one **prefix** and one **suffix**. Prefixes change recovery and charges, suffixes work for a short window after each sip. An affix comes from an **affix template** (`flaskborne:affix_template`), a smithing template you find: a prefix or a suffix template, which affix it gives and how strong it is is rolled after smithing. Every affix is a data pack file; only the affix **types** are code. A pack can change, switch off or remove the affixes of the mod and add its own from the existing types, without code.

Templates come from structure chests (result `templates` of the [chest loot rules](#chest-loot)), from bosses and other mobs ([mob drops](#mob-drops)) and from the loot function [`flaskborne:random_affix_template`](#loot-function-flaskbornerandom_affix_template); the smithing table uses them on a flask ([recipe](#affixes-in-the-smithing-table-flaskborneflask_affix)).

### An affix

One file per affix in `data/<namespace>/flaskborne/affix/<id>.json`:

```json
{
  "slot": "prefix",
  "type": "flaskborne:amount",
  "min": 10,
  "max": 20,
  "step": 1,
  "weight": 100
}
```

```json
{
  "slot": "suffix",
  "type": "flaskborne:cleanse",
  "cleanse": "#flaskborne:cleanse/poison",
  "immune": true,
  "weight": 100
}
```

| Field | Meaning |
|---|---|
| `slot` | `prefix` or `suffix`; must be the slot of the type (table below) |
| `type` | one of the types below |
| `min`, `max`, `step` | only for types with a value, then required: the range of the value and the step it is rounded to (`step` above 0, `max` at least `min`). Leave them out for types without a value |
| `weight` | required: how often the affix is drawn compared to the others (0 or more). **0 = never drawn**; templates and flasks that already have it keep it and it keeps working |
| `applies_to` | optional: `effects` (list of effect kinds, default all), `variants` (`overtime`, `instant`, default both), `min_tier` (default 1). A random template only gives affixes that fit the flask, and the smithing table only accepts a fixed one on a flask it fits. An affix that does not fit a flask it is already on (for example after a pack changed the definition) does nothing there; the tooltip shows "… does not work on this flask: …" in red |
| `color` | optional: `#RRGGBB`, an own color for the affix's tooltip lines and a template with this fixed affix. Without it all prefixes have one color and all suffixes another (gold `#E8B04A` and turquoise `#48D1C4` by default); every player can change these two in `config/flaskborne/client.json` (`tooltip.prefixColor`, `tooltip.suffixColor`) or the settings screen. A `color` in the file wins over the player's choice, so use it only where an affix needs its own color |
| `model` | optional: an own model for a template with this fixed affix (random templates always show the model of their kind), `<ns>:item/affix_template/<name>` (the file must be in `assets/<ns>/models/item/affix_template/`). Without it the template uses the prefix or suffix model of the mod; layer 1 of that model is tinted with the affix's color, a model without a tinted layer keeps its own colors |

**Values are written the way a player reads them:** percent as `10` to `20`, not `0.1` to `0.2`. The value of an affix is `min + roll × (max − min)`, rounded to `step`; the roll (0 to 1) is stored on the flask. If a pack changes the range later, existing flasks follow it (a good roll stays good).

### Types

| Type | Slot | Value (in the file) | Parameters | What it does |
|---|---|---|---|---|
| `flaskborne:amount` | prefix | percent more amount | – | more recovered per sip; adds to the quality: amount × (1 + (quality + value) / 100) |
| `flaskborne:recovery_rate` | prefix | percent faster | – | the same amount in a shorter time: duration = duration / (1 + value / 100), whole ticks, at least `recovery.stepTicks` |
| `flaskborne:instant_share` | prefix | percent instant | `amount_penalty` (percent less amount, 0–100) | part of the recovery at once: instant share = the higher of the definition's and the value; the whole amount × (1 − penalty / 100) |
| `flaskborne:max_charges` | prefix | more maximum charges | – | (max_charges + value) × (1 + quality / 100), rounded down. Changing or removing it keeps the charges, cut to the new maximum |
| `flaskborne:charges_per_use` | prefix | percent fewer charges per sip | – | charges per sip × (1 − value / 100), rounded, at least 1 (10 → 9 at 10 %, 10 → 8 at 25 %) |
| `flaskborne:charge_gain` | prefix | percent more charges from kills | – | charges from kills and boss hits × (1 + value / 100) for this flask, a fraction as a chance for one more; after the cap per second, not for charges from the API |
| `flaskborne:charge_regen` | prefix | charges per minute | – | charges on its own while equipped and working (not when full) |
| `flaskborne:low_life_instant` | prefix | – | `threshold` (share of max life, above 0 and below 1, e.g. `0.35`), `amount_penalty` (percent) | if life / max life is below the threshold at the moment of the sip, the whole sip comes at once, × (1 − penalty / 100) |
| `flaskborne:cleanse` | suffix | – | `cleanse` (mob effect tag, `#ns:path`), `immune` (default `true`) | removes the effects of the tag at the sip; with `immune` no new ones during the window |
| `flaskborne:extinguish` | suffix | – | – | puts out fire during the window, no burning; damage of fire blocks and lava stays |
| `flaskborne:attribute` | suffix | the bonus | `attribute` (attribute id), `operation` (`add_value`, `add_multiplied_base`, `add_multiplied_total`), `scale` (default `0.01`) | an attribute bonus during the window: modifier amount = value × `scale` (so `10` is +10 % or +0.1). For a flat amount (+2 armor) use `"scale": 1` |
| `flaskborne:damage_reduction` | suffix | percent less damage | `exclude` (damage type tag, default `#minecraft:bypasses_invulnerability`) | damage taken during the window × (1 − value / 100), except the damage types of `exclude` |

Attribute ids in Minecraft 1.21.1 carry `generic.`: `minecraft:generic.movement_speed`, `minecraft:generic.armor`, `minecraft:generic.knockback_resistance`, `minecraft:generic.attack_damage` and so on. Attributes of other mods work the same way (for example a spell power attribute on mana flasks with `"applies_to": {"effects": ["flaskborne:mana"]}`).

### How suffixes work: the effect window

A suffix acts in a short **effect window** after each sip from its flask, for life and mana flasks alike:

- **Length:** the duration of the part over time of this sip (5 s for the mod's flasks; shorter with Quickened). A sip that is instant as a whole (a vial, or a sip that Desperate made instant) opens the window for `affixes.instantWindowTicks` ticks of the server config (`config/flaskborne/server.json`, default `100` = 5 s, range 1–1200, `/flaskborne reload`).
- **One window per suffix:** a new sip with the same suffix (also from the other slot) ends the window at the later of both ends, and the higher of both values counts; values never add up. Different suffixes run side by side.
- **Ends** at the end of its time, on death, on logout and when the server stops (nothing is saved). A dimension change changes nothing; leaving the End keeps it.
- **What the types do in the window:**
  - `cleanse`: at the sip every effect of the tag is removed (a mod that protects an effect from removal keeps it). With `immune`, effects of the tag are refused while the window is open, whatever applies them (commands, potions, mobs, spells of other mods). Effects outside the tag arrive as usual.
  - `extinguish`: fire goes out within a tick, so burning does no damage and the flames vanish. Standing in fire or lava still hurts.
  - `damage_reduction`: works on the damage after armor and enchantments (and after the damage formulas of other mods). Different suffixes of this type multiply.
  - `attribute`: a temporary attribute modifier with the id `flaskborne:affix_window/<namespace>/<path>` of the suffix, only while the window is open. It is never saved: nothing is left after the window, a death, a relog or a server restart. A new sip with a higher value replaces it. Other mods that list attributes (for example Gearscope) show the bonus during the window, like the bonus of a potion.
- **What a suffix does not need:** code. Every affix of these four types works the same way, also an affix of a pack (for example `attribute` with a spell power attribute).
- **HUD:** the remaining-time bar at a slot shows the later end of the recovery over time and the window, so a vial with a suffix shows a bar too.

### The affixes Flaskborne ships (`data/flaskborne/flaskborne/affix/`)

| Id | Slot | Type | Value | Weight | Only for |
|---|---|---|---|---|---|
| `generous` | prefix | `amount` | 10–20 % | 100 | |
| `quickened` | prefix | `recovery_rate` | 25–50 % | 100 | over-time flasks |
| `sparkling` | prefix | `instant_share` (penalty 20) | 30–50 % | 80 | over-time flasks |
| `bulging` | prefix | `max_charges` | 10–20 | 100 | |
| `thrifty` | prefix | `charges_per_use` | 10–25 % | 100 | |
| `ravenous` | prefix | `charge_gain` | 20–40 % | 100 | |
| `welling` | prefix | `charge_regen` | 10–20 per minute | 60 | |
| `desperate` | prefix | `low_life_instant` (below 35 %, penalty 15) | – | 20 | life flasks over time |
| `clean_blood` | suffix | `cleanse` `#flaskborne:cleanse/poison` | – | 100 | |
| `bloom` | suffix | `cleanse` `#flaskborne:cleanse/wither` | – | 100 | |
| `rain` | suffix | `extinguish` | – | 100 | |
| `unbinding` | suffix | `cleanse` `#flaskborne:cleanse/slowing` | – | 100 | |
| `clear_sight` | suffix | `cleanse` `#flaskborne:cleanse/sight` | – | 100 | |
| `wind` | suffix | `attribute` movement speed, `add_multiplied_total` | 10–20 % | 80 | |
| `bulwark` | suffix | `attribute` armor, `add_multiplied_base` | 15–30 % | 80 | |
| `stone_skin` | suffix | `damage_reduction` | 6–12 % | 60 | |
| `anvil` | suffix | `attribute` knockback resistance, `add_value` | 30–60 % | 80 | |

### Effect tags

The cleanse suffixes read mob effect tags, so a pack adds effects of other mods (bleeding, a frost slow) without touching the affix: `data/flaskborne/tags/mob_effect/cleanse/poison.json` (`minecraft:poison`), `wither.json` (`minecraft:wither`), `slowing.json` (`minecraft:slowness`, `minecraft:weakness`, `minecraft:mining_fatigue`) and `sight.json` (`minecraft:blindness`, `minecraft:darkness`, `minecraft:nausea`). Use `"required": false` for effects of mods that may be missing:

```json
{ "values": [ { "id": "somemod:bleeding", "required": false } ] }
```

The tooltip lists the effects of the tag by their own names ("Removes Slowness, Weakness and Mining Fatigue"), so added effects show up there too.

### Changing, switching off, removing

- **Change** an affix of the mod: a file with the same path and id in your data pack (higher in the pack list), with all fields.
- **Switch off** (no longer drawn, still works where it is): the same file with `"weight": 0`.
- **Remove** completely: the same file with `"neoforge:conditions": [{"type": "neoforge:false"}]`. Templates and flasks that carry it keep the component (nothing is deleted, old worlds load), but the affix is gone: it disappears from the name, the tooltip shows "Unknown affix: …" in red, it does nothing and cannot be smithed. `neoforge:conditions` works in every affix file, for example `neoforge:mod_loaded` for an affix that needs another mod.
- **Mistakes** in a file do not stop the world from loading: the affix gets one WARN line in the log ("Affix … is invalid, it is never drawn and does nothing on a flask: …"), is never drawn and shows "Invalid affix: …" in red. Only broken JSON syntax still stops the world from loading, like every data pack registry.

### Names and texts

Every affix has two language keys (resource pack or KubeJS): `affix.<namespace>.<id>` is its word in names ("Generous", "of Clean Blood") and `affix.<namespace>.<id>.desc` its effect with `%s` for the value ("+%s%% amount recovered"). Names are built per language with the keys `item.flaskborne.flask.affixes.prefix` / `.suffix` / `.both` ("Generous Gilded Life Flask of Clean Blood") and `item.flaskborne.affix_template.prefix` / `.suffix` ("Generous Flask Template", only for templates with a fixed affix). Without its own keys an affix still works: its word is made from the id ("Clean Blood", for a suffix "of Clean Blood") and its effect uses the type's text `affix_type.flaskborne.<type>.desc`. Arguments of the texts: the value (`%1$s`); `instant_share` and `low_life_instant` also the penalty (`%2$s`, the threshold is `%1$s` for `low_life_instant`); `cleanse` the effect names; `attribute` the attribute name (`%2$s`).

Players can switch the affixes off in flask names (client config `tooltip.affixesInName`); a name given in an anvil always stays.

### Loot function `flaskborne:random_affix_template`

Turns the item into random templates of one kind, as many as the stack had, so a `minecraft:set_count` before it sets the number. The random numbers come from the loot context (Lootr rolls per player). No drawable affix of the kind: nothing drops. Chest loot rules and mob drop rules have the same roll built in (`templates`); the function is for your own loot tables and scripts.

```json
{
  "type": "minecraft:item",
  "name": "flaskborne:affix_template",
  "functions": [
    { "function": "flaskborne:random_affix_template", "slot": "any" }
  ]
}
```

| Field | Meaning |
|---|---|
| `slot` | `prefix`, `suffix` or `any` (default, either with the same chance) |

### `roll_min` and `roll_max` from 0.2.0

In 0.2.0 affix and value were rolled when a template was found, and `roll_min` and `roll_max` (in `templates` of chest and mob rules and in this loot function) set the range. Since 0.3.0 both are rolled after smithing, so the two keys do nothing. Files that still have them load as before; the log has one line per load with the number of rules and loot functions that still use them. Better places can give more templates instead: a higher `chance`, or `min` and `max`.

### Giving templates

`/give @s flaskborne:affix_template[flaskborne:affix_slot="prefix"] 4` gives four random prefix templates; they stack with those from loot. Without any component (`/give @s flaskborne:affix_template`, old quest rewards) the whole stack becomes prefix or suffix templates, with the same chance, in the first inventory tick. `[flaskborne:affix="flaskborne:wind"]` gives a template with a fixed affix whose value is rolled after smithing, `[flaskborne:affix="flaskborne:wind",flaskborne:affix_roll=0.8]` one with a fixed value. Admin commands (permission 2): `/flaskborne template <prefix|suffix> [count] [players]`, `/flaskborne template <affix> [roll] [players]`, `/flaskborne affix set <prefix|suffix> <affix> [roll]` and `/flaskborne affix clear [prefix|suffix]` for the flask in the main hand.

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
| `flaskborne_affix_effect` | the effect of an affix ("+14% amount recovered"), in the affix color (prefixes gold, suffixes turquoise, unless a player or an affix file sets another) | `effects`, after the charges |
| `flaskborne_affix_detail` | with Ctrl: "Prefix: Generous (10–20)" | `effects`, below its affix |
| `flaskborne_affix_pending` | "Random prefix, rolled when you take it out" (a flask from the smithing table before its roll) | `effects`, in the place of the affix |
| `flaskborne_affix_problem` | "Unknown affix: …" / "Invalid affix: …" / "… does not work on this flask: …" (red) | `effects` |
| `flaskborne_quality` | "Quality: +12%" | `effects` |
| `flaskborne_invalid` | "Unknown flask definition: …" (red) | `effects`, first |
| `flaskborne_definition_id` | "Definition: …" (definitions without a name) | `footer` |
| `flaskborne_drink_key` | "Drink: CTRL + 1" (equipped flasks) | `footer`, before the mod name |

The template `flask` has no core stat and no comparison partner, so Shift shows "Nothing comparable equipped" instead of comparing a flask with the flasks in the slots (flasks have no values Statscope could compare). The slot line ("Slot: Flask") comes from Curios or Accessories and stays in the type section. Flask Shards, beads and affix templates are no equipment and keep their normal tooltip.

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
