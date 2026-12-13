# Flaskborne API (experimental)

This is the API for HUD mods that want to draw the flask slots themselves, for example Hudscope, and for mods and pack scripts that give flasks charges. Everything is in `com.drehverschluss.flaskborne.api` (common module, plain Java and vanilla types, the same on every loader) and marked `@ApiStatus.Experimental`: it may still change in later versions.

## What you get

| Method | Side | What it does |
|---|---|---|
| `FlaskborneApi.setExternalFlaskDisplay(@Nullable String modId)` | client | Your mod shows the flask slots. Flaskborne's own HUD element is off, its layout editor only shows a note with your mod's name. `null` gives the display back. The last call wins. |
| `FlaskborneApi.getExternalFlaskDisplay()` | client | The id set above, or `null` while Flaskborne draws the slots itself. Always `null` on a dedicated server. |
| `FlaskborneApi.getSlotCount(Player)` | both | Number of flask slots of the player (0 = none). Ask again every frame or tick, data packs and other mods can change it. |
| `FlaskborneApi.getSlot(Player, int slot)` | both | A `FlaskView` of slot `slot` (0 = slot 1), `FlaskView.EMPTY` for an empty slot or a slot the player does not have. |
| `FlaskborneApi.getKeyLabel(int slot)` | client | Full text of the slot's key as the controls screen shows it ("CTRL + 1"). Empty without a key (there are keys for slots 1 to 5). |
| `FlaskborneApi.getShortKeyLabel(int slot)` | client | Short form as Flaskborne's HUD shows it, at most 3 characters ("C1" for Ctrl + 1). |
| `FlaskborneApi.addFeedbackListener(Consumer<FlaskFeedback>)` | client | Called on the client thread for every key press on a flask slot with the slot and a `DrinkResult`: `DRUNK`, `EMPTY_SLOT`, `NOT_ENOUGH_CHARGES`, `INVALID_FLASK`. |
| `FlaskborneApi.grantCharges(ServerPlayer, int amount, boolean capped)` | server | *New in 0.2.0.* Gives charges to the player's equipped flasks, by the same rules as a kill. Returns the charges the flasks really got. See [Giving charges](#giving-charges). |

`FlaskView` has everything already calculated, quality and affixes included: the stack itself (read it, never change it), `valid`, `definition`, `effect` (`flaskborne:life`, `flaskborne:mana`), `effectColor`, `charges`, `maxCharges`, `chargesPerUse`, `drinkable`, `blockedByOnePerEffect`, `effectActive`, `remainingTicks`, `totalTicks`, `remainingShare`, `amount` (what one sip would restore now: the fixed part plus the share of the player's current maximum, quality and affixes included; the server fixes the amount at the moment of the sip, and on a client only the fixed part counts for another player's mana) and `amountPercent` (the share of the maximum, quality and affixes included, as a fraction: 0.3 = 30 %), plus the helpers `chargeShare()`, `sips()` and `enoughCharges()`. Flaskborne's own HUD draws from the same values.

*New in 0.2.0:*

| Field or method | What it is |
|---|---|
| `durationTicks` | ticks over which the part of a sip that is not instant comes, affixes included (0 for an instant flask) |
| `instantShare` | share of a sip that comes at once, 0 to 1, affixes included (1 for an instant flask) |
| `affixes` | the affixes on the flask as `FlaskAffixView`, prefix first (empty without affixes) |
| `prefix()`, `suffix()` | the affix of one slot as `Optional<FlaskAffixView>` |
| `windowRemainingTicks` | ticks until the effect window of a suffix opened by a sip from this slot is over (0 if none is open). The suffix acts only while its window is open: after a sip for the duration of its part over time, after an instant sip for a time the server sets (`affixes.instantWindowTicks`) |
| `windowTotalTicks` | full length of that window in ticks (0 if none) |
| `windowActive()`, `windowRemainingShare()` | the window is open; its share still to come, 1 = just opened |
| `timerActive()`, `timerRemainingTicks()`, `timerRemainingShare()` | the later of effect over time and window, what Flaskborne's own HUD shows as remaining time (so a vial with a suffix shows a bar too) |

`FlaskAffixView` has `slot` (`PREFIX` or `SUFFIX`), `id` (`flaskborne:generous`), `value` (the rolled value as the tooltip shows it, 14 for "+14% amount recovered"; NaN for an affix without a value), `text` (the tooltip line as a `Component`), `color` (RGB of that line: the player's prefix or suffix color, or the affix's own color) and `active` (false for an affix that does nothing: removed by a data pack, invalid, or not fitting the flask; `text` is the red line then). `effectActive`, `remainingTicks`, `totalTicks` and `remainingShare` stay about the effect over time only, as in 0.1.0; the window has its own fields. The 0.1.0 constructor of `FlaskView` still exists (the new values are 0 and empty there).

On a client the slot data is about the local player, and a client only knows the running effect and window of the local player (`effectActive` and `windowActive()` are false for other players). On the server both come from the server's own list.

## How to use it in a HUD mod

1. **Check the version.** The API is new in Flaskborne 0.1.0; the affix and window fields of `FlaskView`, `FlaskAffixView` and `grantCharges` are new in 0.2.0. Only use it if Flaskborne is installed in the version you need or newer, for example with a helper like Hudscope's `IPlatformHelper.isModAtLeast("flaskborne", "0.2.0")`.
2. **Keep all Flaskborne types in one class** of your mod that is only loaded when Flaskborne is there. Catch `RuntimeException` and `LinkageError` around the calls, switch your integration off after the first error and fall back to Flaskborne's own display.
3. **Take over the display** when your HUD shows the flasks, and compare once per tick, not only once at start: another mod may have set its own id in the meantime.

   ```java
   // client tick, in the class that holds all Flaskborne types
   boolean wanted = myHudIsOn && integrationWorks;
   String current = FlaskborneApi.getExternalFlaskDisplay();
   if (wanted && !MOD_ID.equals(current)) {
       FlaskborneApi.setExternalFlaskDisplay(MOD_ID);
   } else if (!wanted && MOD_ID.equals(current)) {
       FlaskborneApi.setExternalFlaskDisplay(null);   // give it back
   }
   ```

4. **Give it back** whenever your HUD is off or your integration failed, but only if `getExternalFlaskDisplay()` is still your id. The id stays set until it is changed or the game is closed, also across worlds and servers.
5. **Draw** with `getSlotCount` and `getSlot` every frame. Grey a slot when `drinkable` is false, show `remainingShare` as the remaining time of a running effect (or `timerRemainingShare()` to include the effect window of a suffix, as Flaskborne's own HUD does), and use `getShortKeyLabel` for the key hints. `addFeedbackListener` tells you when a key press did nothing, if you want to flash the slot.

## Giving charges

`FlaskborneApi.grantCharges(ServerPlayer player, int amount, boolean capped)` gives charges to a player's flasks, for example for a quest, a shrine or a mob your mod adds in its own way. It follows the rules of a kill:

- only flasks in the flask slots get charges, every working flask the same amount, kept at its maximum (flasks in the inventory get nothing);
- with the server option "one flask per effect" only the flask in the lower slot of each effect works;
- nothing for dead or spectating players, and nothing for fake players unless the server allows them (`charges.fakePlayers`);
- `capped = true`: the amount counts into the cap for normal kills (`charges.maxPerSecondFromKills`, the same one-second window as this player's kills) and is cut to what is left; `capped = false`: no cap;
- the prefix that raises charges from kills (Ravenous) does not count for charges from the API.

It returns the charges the flasks really got, added up over all flasks (a full flask adds 0, two flasks that both get 5 give 10). Call it on the server thread; it throws an `IllegalStateException` anywhere else. As with the HUD methods, check that Flaskborne 0.2.0 or newer is installed and keep the call in a class that is only loaded with Flaskborne.

### From a KubeJS script

KubeJS can call the method directly. An example for `kubejs/server_scripts/` (KubeJS for Minecraft 1.21.1): mining a diamond ore gives every equipped flask 5 charges, counted into the cap like a kill.

```js
const $FlaskborneApi = Java.loadClass('com.drehverschluss.flaskborne.api.FlaskborneApi')

BlockEvents.broken('minecraft:diamond_ore', event => {
  const player = event.player
  if (!player) return
  const given = $FlaskborneApi.grantCharges(player, 5, true)
  if (given > 0) player.tell(`Your flasks got ${given} charges`)
})
```

## Display effect

While an effect over time runs, the player also has a status effect without any effect of its own: `flaskborne:life_recovery` or `flaskborne:mana_recovery`, with the remaining time of the sip that ends last. It is meant for HUD mods that show status effects. A server can switch it off (`display.mobEffect` in `config/flaskborne/server.json`). A player can hide its icon (`effect.showIcon` in `config/flaskborne/client.json`), which Flaskborne does through NeoForge's `IClientMobEffectExtensions.isVisibleInGui` and `isVisibleInInventory`. A HUD mod that draws effects itself should respect these two methods.
