package com.drehverschluss.flaskborne.registry;

import com.drehverschluss.flaskborne.Constants;
import com.drehverschluss.flaskborne.flask.FlaskComponents;
import com.drehverschluss.flaskborne.flask.FlaskDefinition;
import com.drehverschluss.flaskborne.flask.FlaskItem;
import com.drehverschluss.flaskborne.flask.Flasks;
import com.drehverschluss.flaskborne.drink.FlaskRecoveries;
import com.drehverschluss.flaskborne.drink.FlaskSounds;
import com.drehverschluss.flaskborne.flask.FlaskEffects;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import com.drehverschluss.flaskborne.loot.RandomFlaskFunction;
import com.drehverschluss.flaskborne.recycle.FlaskMaterials;
import com.drehverschluss.flaskborne.recycle.FlaskQualityRecipe;
import com.drehverschluss.flaskborne.recycle.FlaskSalvageRecipe;
import com.drehverschluss.flaskborne.recycle.MaterialItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registration on NeoForge: items, data components, the datapack registry of the definitions, creative tab, sounds, the
 * data attachment of the running effects, the display effects, the recipe types (salvage, quality), the loot function
 * {@code random_flask} and the global loot modifier {@code chest_loot}.
 */
public final class FlaskborneRegistries {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Constants.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Constants.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Constants.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceKey<FlaskDefinition>>> FLASK_COMPONENT =
            COMPONENTS.register("flask", () -> FlaskComponents.FLASK);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGES_COMPONENT =
            COMPONENTS.register("charges", () -> FlaskComponents.CHARGES);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> QUALITY_COMPONENT =
            COMPONENTS.register("quality", () -> FlaskComponents.QUALITY);

    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Constants.MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Constants.MOD_ID);

    private static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Constants.MOD_ID);

    /** Display effects of a running flask (ids from {@code RecoveryDisplay.keyOf}: {@code <effect>_recovery}). */
    public static final DeferredHolder<MobEffect, MobEffect> LIFE_RECOVERY = MOB_EFFECTS.register("life_recovery",
            () -> new RecoveryEffect(FlaskEffects.LIFE.color() & 0xFFFFFF));
    public static final DeferredHolder<MobEffect, MobEffect> MANA_RECOVERY = MOB_EFFECTS.register("mana_recovery",
            () -> new RecoveryEffect(FlaskEffects.MANA.color() & 0xFFFFFF));

    public static final DeferredHolder<SoundEvent, SoundEvent> DRINK_SOUND = SOUNDS.register("flask.drink", () -> FlaskSounds.DRINK);
    public static final DeferredHolder<SoundEvent, SoundEvent> EMPTY_SOUND = SOUNDS.register("flask.empty", () -> FlaskSounds.EMPTY);

    /**
     * {@code flaskborne:recoveries}: the running effects over time of a player (server only). No serializer (nothing
     * is saved on logout) and no copyOnDeath (everything ends on death).
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FlaskRecoveries>> RECOVERIES =
            ATTACHMENTS.register("recoveries", () -> AttachmentType.builder(() -> new FlaskRecoveries()).build());

    public static final DeferredItem<FlaskItem> FLASK =
            ITEMS.registerItem("flask", FlaskItem::new, new Item.Properties().stacksTo(1));

    /** Recycling items (concept 5.1), each with one tooltip line. Rarity fixed per item: the tempered bead is uncommon. */
    public static final DeferredItem<MaterialItem> FLASK_SHARD = ITEMS.registerItem("flask_shard",
            p -> new MaterialItem(p, "tooltip.flaskborne.flask_shard"), new Item.Properties().rarity(Rarity.COMMON));
    public static final DeferredItem<MaterialItem> UNFIRED_BEAD = ITEMS.registerItem("unfired_bead",
            p -> new MaterialItem(p, "tooltip.flaskborne.unfired_bead"), new Item.Properties().rarity(Rarity.COMMON));
    public static final DeferredItem<MaterialItem> TEMPERED_BEAD = ITEMS.registerItem("tempered_bead",
            p -> new MaterialItem(p, "tooltip.flaskborne.tempered_bead", FlaskQualityRecipe::shownArgs),
            new Item.Properties().rarity(Rarity.UNCOMMON));

    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Constants.MOD_ID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FlaskSalvageRecipe>> FLASK_SALVAGE =
            RECIPE_SERIALIZERS.register("flask_salvage", () -> FlaskSalvageRecipe.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FlaskQualityRecipe>> FLASK_QUALITY =
            RECIPE_SERIALIZERS.register("flask_quality", () -> FlaskQualityRecipe.SERIALIZER);

    private static final DeferredRegister<LootItemFunctionType<?>> LOOT_FUNCTIONS =
            DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, Constants.MOD_ID);
    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<RandomFlaskFunction>> RANDOM_FLASK =
            LOOT_FUNCTIONS.register("random_flask", () -> RandomFlaskFunction.TYPE);

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Constants.MOD_ID);
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<ChestLootModifier>> CHEST_LOOT =
            LOOT_MODIFIERS.register("chest_loot", () -> ChestLootModifier.CODEC);

    /** Tab icon: the gilded life flask (base model if a pack removed that definition). */
    private static final ResourceKey<FlaskDefinition> ICON =
            ResourceKey.create(FlaskComponents.REGISTRY, Constants.id("life_overtime_t4"));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("flaskborne",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.flaskborne"))
                    .icon(() -> Flasks.create(ICON))
                    // one full flask per valid definition, pack definitions included (registries of the level)
                    .displayItems((parameters, output) -> {
                        Flasks.allFlasks(parameters.holders()).forEach(output::accept);
                        output.accept(FLASK_SHARD.get());
                        output.accept(UNFIRED_BEAD.get());
                        output.accept(TEMPERED_BEAD.get());
                    })
                    .build());

    private FlaskborneRegistries() {}

    public static void register(IEventBus modBus) {
        Flasks.setItem(FLASK);
        FlaskMaterials.set(FLASK_SHARD, UNFIRED_BEAD, TEMPERED_BEAD);
        ITEMS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        LOOT_FUNCTIONS.register(modBus);
        LOOT_MODIFIERS.register(modBus);
        COMPONENTS.register(modBus);
        TABS.register(modBus);
        SOUNDS.register(modBus);
        ATTACHMENTS.register(modBus);
        MOB_EFFECTS.register(modBus);
        // synced to the client with the same codec (no own packet, also on a dedicated server)
        modBus.addListener(DataPackRegistryEvent.NewRegistry.class, e ->
                e.dataPackRegistry(FlaskComponents.REGISTRY, FlaskDefinition.CODEC, FlaskDefinition.CODEC));
    }
}
