# Changelog

## 0.3.1 - Rolled when you take it out

### Fixed

- **The affix is rolled the moment you take the flask out of the smithing table.** You can put it straight back in and roll again; before, it had to go into your inventory first.

## 0.3.0 - Random templates, mana flasks for Iron's Spells and Ars Nouveau

### Added

- **Mana flasks for Iron's Spells 'n Spellbooks and Ars Nouveau,** with or without RunelessRPG, with the same tiers, values and recipes. With several mana mods, every separate pool gets the same share of its maximum. A shared pool is filled exactly once, also with RunelessRPG Mana Bridge and with mods that join Iron's Spells and Ars Nouveau (Ars 'n Spells, Ars Mana Bridge, Mana Unifier, Unified Mana). One line in the log at the start of the server says which mana the flasks fill.
- **Hold Ctrl over a Flask Template** to see every affix it can give, with effect and range, the most frequent first.
- `min` and `max` (number of templates, default 1) in the `templates` of chest and mob drop rules.
- `/flaskborne template <prefix|suffix> [count] [players]` gives random templates.

### Changed

- **Flask Templates are random now.** There are only two kinds, prefix and suffix, and they stack up to 16. Affix and value are rolled after smithing, as soon as the flask is in your inventory, by weight and only from the affixes that fit the flask. Not happy with it? Use the next template: the new affix replaces the old one in the same slot, better or worse. The other affix, the quality and the charges stay.
- **Smithing costs one Flask Shard** instead of a Tempered Bead. Tempered Beads are only for quality now.
- The Warden drops 2 templates instead of 1 (still 50 %). All other chances stay; better places no longer give better rolls.
- The loot function `flaskborne:random_affix_template` keeps the count of the stack, so `set_count` before it works.
- JEI shows two templates with one example each instead of 17.

### Fixed

- **JEI, smithing recipes:** when you look up a certain flask or vial, the flask and the result always belong together now, both for its uses and for how to get it. Before, the quality recipe could show the result of a different flask.

### Migration

- **Worlds from 0.2.0 load without changes.** Templates you already found keep their affix and value and give exactly that in the smithing table, now with a Flask Shard. Flasks stay as they are.
- **Pack makers, `roll_min` and `roll_max`:** rules and loot tables with these keys still load, but the keys have no effect any more. The log has one line per load if a pack still uses them.
- **Pack makers, recipes:** the material in `data/flaskborne/recipe/flask_affix.json` is `flaskborne:flask_shard`. A pack that replaced this file keeps its own material.
- **Pack makers, quests:** `/give` or a reward with a plain `flaskborne:affix_template` becomes a random prefix or suffix template. Tasks that check for a template with a certain affix only match templates from 0.2.0, commands or your own loot.
- **Pack makers, mana:** the mana definitions and recipes now load with any of the three mana mods. A fixed `amount` counts in the units of the first installed one (RunelessRPG, Iron's Spells, Ars Nouveau).

## 0.2.0 - Flask affixes

### Added

- **Affixes on flasks:** a flask can carry one prefix and one suffix. 17 affixes ship with the mod: 8 prefixes change the recovery and the charges, 9 suffixes work for a short effect window after each sip. All prefixes are gold, all suffixes turquoise.
- **Prefixes:** Generous (more amount, adds up with quality), Quickened (the same amount in less time), Sparkling (a part of the sip at once, less amount), Bulging (more maximum charges), Thrifty (fewer charges per sip), Ravenous (more charges from kills and boss hits), Welling (charges on its own while equipped) and Desperate (the whole sip at once below 35 % life, less amount; the rarest affix).
- **Suffixes:** Clean Blood, Bloom, Unbinding and Clear Sight remove poison, wither, slowing effects or blinding effects at the sip and keep them away during the window; Rain puts out fire; Stone Skin lowers the damage you take; Wind, Bulwark and Anvil raise movement speed, armor and knockback resistance during the window.
- **The effect window** lasts as long as the part over time of the sip (shorter with Quickened). An instant sip (a vial, or Desperate) opens it for `affixes.instantWindowTicks` of the server config (default 100 ticks = 5 seconds). A new sip with the same suffix extends the window and keeps the higher value; different suffixes run side by side. Attribute bonuses are temporary and never saved.
- **Flask Templates:** smithing templates with one affix. They can't be crafted, only found; the value is rolled when the template is found and stands on it with its range. In the smithing table, template + flask + Tempered Bead puts the affix on the flask. A new template replaces the affix in the same slot; the other affix, the quality and the charges stay (charges are cut to a lower maximum, never filled up). There is no rerolling. A template alone in the crafting grid breaks down into 2 Flask Shards.
- **Where templates come from:** structure chests (6 to 12 % in vanilla structures, 3 to 5 % in other chests, better places roll higher), bosses (30, 40 and 50 % for the tier 2, 3 and 4 bosses), and with Apotheosis, Brutal Bosses or Renegades installed, their invaders, elites, bosses and renegades, which drop flasks too.
- **Names and tooltips:** a flask shows its affixes in its name ("Generous Gilded Life Flask of Clean Blood"), the tooltip shows what each affix does in its color, and holding Ctrl adds slot, name and range of each affix. Client settings `tooltip.affixesInName`, `tooltip.prefixColor` and `tooltip.suffixColor`, with a live preview in the settings screen.
- **HUD:** the remaining time bar of a slot shows the later end of the recovery and the effect window, so a vial with a suffix shows a bar too.
- **Mob drop rules** in `data/<namespace>/flaskborne/mob_drops/`: flasks, shards and templates from chosen mobs, rolled once per death and only for kills by a player (never fake players). Rules pick mobs by entity ids and tags, required tags, excluded types and markers (`apotheosis:invader`, `apotheosis:elite`, `brutalbosses:boss`).
- **Charges per mob type:** data map `flaskborne:kill_charges` for single entity types or tags, with `remove` and `replace` like every NeoForge data map.
- **Bosses without a type of their own:** Apotheosis invaders and Brutal Bosses count as bosses for the charges (kills and hits), Apotheosis elites as minibosses, without a dependency on those mods. A marked boss always gives boss charges, also when its mob type is in the data map. Server option `charges.markers` switches this off.
- **Everything about affixes is data:** affix files in `data/<namespace>/flaskborne/affix/`, built from 12 affix types, so a pack can change, switch off (`weight: 0`), remove or add affixes without code, for example a spell power bonus on mana flasks; own `color` and `model` per affix. Effect tags `flaskborne:cleanse/*` decide which effects the cleansing suffixes remove. Loot function `flaskborne:random_affix_template` for loot tables and pack scripts. Recipe types `flaskborne:flask_affix` and `flaskborne:template_salvage` with the material and the number of shards in the recipe files. Chest loot rules have the new result `templates`. A mistake in an affix file gives one warning line in the log; the other files still load. All of it is described in `docs/DATAPACKS.md`.
- **API:** `FlaskborneApi.grantCharges(player, amount, capped)` gives charges to a player's equipped flasks by the rules of a kill, for other mods and pack scripts (KubeJS example in `docs/API.md`). `FlaskView` has the duration, the instant share, the affixes and the effect window, with helpers for the later end of recovery and window (`timerRemainingShare()` and others).
- **JEI:** one entry per affix template, one smithing example per affix, breaking down a template and an info page about where templates come from.
- Admin commands `/flaskborne affix set|clear` and `/flaskborne template`.

### Changed

- Boss drops moved from loot modifiers to the mob drop rule file `data/flaskborne/flaskborne/mob_drops/bosses.json`. The tags `flaskborne:drops/tier_2..4` still pick the bosses, with the same flask chances as before.
- Shorter JEI info pages for flasks and templates.
- Unknown keys inside `flasks`, `shards` and `templates` of a chest loot or mob drop rule now get a warning line too.

### Fixed

- Boss drops are rolled exactly once per death. Before, mods that roll more loot tables with the boss as the looted entity (for example Loot Integrations) could make a boss drop flasks several times.

### Migration

- **Worlds from 0.1.0 load without changes.** Flasks, slots, charges and quality stay as they are, and a flask without affixes works exactly as before.
- **Pack makers, boss drops:** the loot modifiers `flaskborne:boss_drops_tier_2..4` and the tables `flaskborne:boss_drops/tier_2..4` are gone. If your pack replaced them, move your chances to a mob drop rule (replace `data/flaskborne/flaskborne/mob_drops/bosses.json`); the old files are no longer used. If your pack lists `flaskborne:boss_drops_tier_N` in its own `global_loot_modifiers.json`, take those entries out, otherwise bosses can drop twice. Tag files for `flaskborne:drops/tier_N` keep working.
- **Pack makers, chest loot:** a chest loot rule of your pack replaces the mod's rule for its chests. Add `templates` to your rules if those chests should give templates.
- **Pack makers, Apotheosis, Brutal Bosses and Renegades:** with these mods installed, their mobs now drop flasks and templates from the mod's own rule files. If your pack already does this with scripts, switch the files off with `{"rules": []}` (ids `flaskborne:apotheosis`, `flaskborne:brutalbosses`, `flaskborne:renegades`).

## 0.1.0 - First release

- Life and mana flasks that are never used up: every flask has charges, one sip costs a part of them, and the charges come back as you kill monsters.
- Two kinds: a Flask restores its amount over 5 seconds, a Vial restores less, but at once. Mana flasks need RunelessRPG and never cause mana sickness.
- Four tiers (Corked, Silvered, Blacksteel, Gilded) with the item rarity of their tier, from common to epic. A sip restores a share of your maximum life or mana (25 to 40 % for flasks, 15 to 24 % for vials); the tooltip shows what that means for you right now.
- Own flask slots (Curios slot type `flask`, 2 places) with an empty slot icon. With Accessories, the slots have their own group "Flasks".
- One key per slot: Ctrl+1 to Ctrl+5, rebindable. No drinking animation, no slowdown, sips stack.
- Charges from kills of monsters (2), animals without an owner (1), minibosses (15) and bosses (30), and from hits on bosses (2, at most every 2 seconds). Kills by arrows, spells, tamed animals and summons count. At most 10 charges per second from normal kills, nothing from fake players. Only equipped flasks get charges.
- Flasks stay in their slots on death and are full again after a respawn (both can be switched off).
- Tier 1 flasks are crafted; the recipes appear in the recipe book as soon as you have a glass bottle. Higher tiers drop from bosses killed by a player (Elder Guardian, Wither, Ender Dragon, Warden by default) and lie in chests, also in chests of structure mods, by data pack rules.
- Recycling: a flask of tier 2 or higher breaks down into Flask Shards, 9 shards make an Unfired Bead, the furnace turns it into a Tempered Bead, and in the smithing table a Tempered Bead raises a flask's quality by 1 %, up to 20 %. Quality raises the amount and the charges.
- HUD element for the flask slots with keys, charges and the remaining time of a running sip, greyed when a flask cannot be drunk. Frame in the style of Hudscope or a vanilla hotbar cell, charges as fill level, number of sips or bar, remaining time as bar or text. It can be moved anywhere with a layout editor.
- Status effects Life Recovery and Mana Recovery while a sip over time runs, for HUD mods and the vanilla HUD; they do nothing themselves and milk does not remove them.
- Server config (`config/flaskborne/server.json`) for charges, caps, death, respawn, "at most one flask per effect" and more, reloaded with `/flaskborne reload`; client config (`config/flaskborne/client.json`) with a settings screen.
- Everything is data: flask definitions, recipes, breaking down and quality, boss drops with the loot function `flaskborne:random_flask`, chest rules, entity tags for which kills give charges, the number of slots. Guide in `docs/DATAPACKS.md`.
- Integrations: JEI (every flask as its own entry, recipes, breaking down, smithing, info page), Lootr, Statscope, RarityCore, Accessories, Spell Engine summons. Experimental API for HUD mods (`docs/API.md`).
- Admin commands `/flaskborne fill`, `charges`, `info` and `reload`.
- English and German.
