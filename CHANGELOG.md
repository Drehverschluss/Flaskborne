# Changelog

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
