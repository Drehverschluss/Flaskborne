# Flaskborne API (experimental)

This is the API for HUD mods that want to draw the flask slots themselves, for example Hudscope. Everything is in `com.drehverschluss.flaskborne.api` (common module, plain Java and vanilla types, the same on every loader) and marked `@ApiStatus.Experimental`: it may still change in later versions.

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

`FlaskView` has everything already calculated, quality included: the stack itself (read it, never change it), `valid`, `definition`, `effect` (`flaskborne:life`, `flaskborne:mana`), `effectColor`, `charges`, `maxCharges`, `chargesPerUse`, `drinkable`, `blockedByOnePerEffect`, `effectActive`, `remainingTicks`, `totalTicks`, `remainingShare`, `amount` (what one sip would restore now: the fixed part plus the share of the player's current maximum, quality included; the server fixes the amount at the moment of the sip, and on a client only the fixed part counts for another player's mana) and `amountPercent` (the share of the maximum, quality included, as a fraction: 0.3 = 30 %), plus the helpers `chargeShare()`, `sips()` and `enoughCharges()`. Flaskborne's own HUD draws from the same values.

On a client the slot data is about the local player, and a client only knows the running effect of the local player (`effectActive` is false for other players). On the server the running effect comes from the server's own list.

## How to use it in a HUD mod

1. **Check the version.** The API is new in Flaskborne 0.1.0. Only use it if Flaskborne is installed in that version or newer, for example with a helper like Hudscope's `IPlatformHelper.isModAtLeast("flaskborne", "0.1.0")`.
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
5. **Draw** with `getSlotCount` and `getSlot` every frame. Grey a slot when `drinkable` is false, show `remainingShare` as the remaining time of a running effect, and use `getShortKeyLabel` for the key hints. `addFeedbackListener` tells you when a key press did nothing, if you want to flash the slot.

## Display effect

While an effect over time runs, the player also has a status effect without any effect of its own: `flaskborne:life_recovery` or `flaskborne:mana_recovery`, with the remaining time of the sip that ends last. It is meant for HUD mods that show status effects. A server can switch it off (`display.mobEffect` in `config/flaskborne/server.json`). A player can hide its icon (`effect.showIcon` in `config/flaskborne/client.json`), which Flaskborne does through NeoForge's `IClientMobEffectExtensions.isVisibleInGui` and `isVisibleInInventory`. A HUD mod that draws effects itself should respect these two methods.
