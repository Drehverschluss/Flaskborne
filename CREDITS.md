# Credits

## Flaskborne

Flaskborne - RPG Potions by Drehverschluss, licensed under the [MIT License](LICENSE). The license text is also in the root of the mod jar.

## Assets

- The 16 flask icons were made for Flaskborne with Dream Lab and brought down to 16 x 16 pixels with a script of my own. The cap shows the tier: cork, silver, dark iron, gold with a stone.
- The Flask Shard, the Unfired Bead, the Tempered Bead and the empty flask slot icon were made for Flaskborne with PixelLab.
- The two Flask Template icons (prefix: a flask, suffix: a drop) were made for Flaskborne with PixelLab. The shard outline in the smithing table is derived from the Flask Shard icon with a script of my own. The templates use the same plate as the smithing templates of my mods Stormcaller and Blightcaller. The light area that takes the affix color was split off each image with a script of my own; nothing is painted by hand.
- The mod logo is put together from three of the flask icons (tier 4), nothing else is added.
- The HUD frame in the style of Hudscope comes from my own mod [Hudscope](https://github.com/Drehverschluss/Hudscope) (MIT). The pixel font of the key hints is drawn in Flaskborne's own code, taken from Hudscope as well.
- The layout editor is adapted from my own mod Perilscope (MIT).
- The vanilla frame of the HUD is drawn at runtime from the game's own hotbar sprite, so resource packs change it too. The sounds point to vanilla sounds.
- Flaskborne ships no textures, fonts, sounds or other files of other mods, resource packs or games.

## Inspiration

The flask mechanics (flasks that are never used up, charges from kills, flask slots with their own keys, a prefix and a suffix on a flask) are inspired by the flasks in Path of Exile by Grinding Gear Games. Only the idea of the mechanics is used: no names, texts, logos, fonts or graphics of the game. Flaskborne is not made by or affiliated with Grinding Gear Games; Path of Exile is a trademark of Grinding Gear Games, and all trademarks belong to their owners.

## Mods Flaskborne works with (not bundled)

Curios is required, all others are optional. Flaskborne is compiled against some of them (`compileOnly`, from public Maven repositories) and only touches them when they are installed; RarityCore, Brutal Bosses and the mods that join mana pools are used by reflection, Apotheosis only through the data it saves on its mobs, and Accessories, Statscope and RarityCore also read data files that ship in Flaskborne's jar. Renegades is only named by its entity ids in a rule file. No code of these mods is copied or bundled, and Flaskborne is not made by or affiliated with their authors.

| Mod | Author | License (from the jar) | What Flaskborne uses |
|---|---|---|---|
| Curios API | C4 | LGPL-3.0-or-later | API: the slot type `flask` (data files), reading the slots, drop rule, equip checks |
| Accessories | Blodhgarm, chyzman, Dr.Zeal | MIT | data files: slot amount and the group "Flasks" |
| Accessories Compatibility Layer | blodhgarm | MIT | nothing directly; it shows Curios slots in Accessories |
| RunelessRPG | Drehverschluss | MIT | API: give mana, max mana, display factor |
| Iron's Spells 'n Spellbooks (with Iron's Lib) | Iron431, Lab3 | All Rights Reserved | its public API and mana packet: read max mana, add mana, tell the client; nothing else |
| Ars Nouveau | Bailey Hollingsworth | GNU GPL (from the jar) | its mana capability: read max mana, add mana, tell the client; nothing else |
| RunelessRPG Mana Bridge | Drehverschluss | MIT | reflection: which mana mods it connects |
| Ars 'n Spells | Otectus | GNU GPLv3 | reflection: whether it joins the mana of Iron's Spells and Ars Nouveau |
| Unified Mana | Unified Mana Team | All Rights Reserved | reflection: the same question |
| Ars Mana Bridge, Mana Unifier | see their pages | MIT | nothing but their mod ids |
| Just Enough Items (JEI) | mezz | MIT | API: subtypes, recipe examples, smithing extension, info page |
| Lootr | Noobanidus | linked in its jar (LICENSE in its GitHub repository) | nothing; Flaskborne's chest loot is rolled inside Lootr's per-player roll |
| Statscope | Drehverschluss | MIT | data files: item tags and a rule file for its tooltip layout |
| RarityCore | Yanbwe | GNU GPL 3.0 | reflection: its rarity query event; data files: item data rules |
| Spell Engine | Daedelus | GPL-3.0 | nothing directly; its summons are vanilla owned entities, so their kills count for the owner |
| Hudscope | Drehverschluss | MIT | nothing; the frame graphic of my own mod (see Assets) |
| Apotheosis | Shadows_of_Fire | MIT License (code) / All Rights Reserved (assets) | the saved entity data of its mobs (`apoth.boss`, `apoth.miniboss`) to find invaders and elites; nothing else |
| Brutal Bosses | Someaddon | ARR | method handles on its boss capability (`BossCapEntity#getBossCap`, `isBoss`) to find its bosses; nothing else |
| Renegades | Drehverschluss | MIT | entity ids of its ten classes in a mob drop rule file |
| Gearscope | Drehverschluss | MIT | nothing; it shows the temporary attribute bonuses of the suffixes by itself |

## How it's made

I'm a solo dev. I come up with the ideas, design how everything looks and plays, and test and balance it myself. For the code and parts of the art I work with AI tools (Claude, Dream Lab, PixelLab). The flask icons are made with Dream Lab and brought down to 16 x 16 with a script; the shards, beads, the slot icon and the two Flask Templates are made with PixelLab (the templates in the same shape as the templates of my mods Stormcaller and Blightcaller, the tintable layer split off with a script, nothing painted by hand); the shard outline is made from the shard icon with a script; the logo is put together from my own flask icons.

## Project template

The project is based on the [MultiLoader Template](https://github.com/jaredlll08/MultiLoader-Template) by Jared (CC0-1.0).

## License

Flaskborne is licensed under the [MIT License](LICENSE).
