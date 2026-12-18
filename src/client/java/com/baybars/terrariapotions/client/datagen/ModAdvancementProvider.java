//package com.baybars.terrariapotions.client.datagen;
//
//import com.baybars.terrariapotions.ModItems;
//import com.baybars.terrariapotions.TerrariaPotions;
//import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
//import net.fabricmc.fabric.api.datagen.v1.provider.FabricAdvancementProvider;
//import net.minecraft.advancements.Advancement;
//import net.minecraft.advancements.AdvancementHolder;
//import net.minecraft.advancements.AdvancementRequirements;
//import net.minecraft.advancements.AdvancementType;
//import net.minecraft.advancements.triggers.ConsumeItemTrigger;
//import net.minecraft.advancements.triggers.InventoryChangeTrigger;
//import net.minecraft.core.HolderGetter;
//import net.minecraft.core.HolderLookup;
//import net.minecraft.core.registries.Registries;
//import net.minecraft.network.chat.Component;
//import net.minecraft.resources.Identifier;
//import net.minecraft.world.item.Item;
//import net.minecraft.world.item.Items;
//
//import java.util.concurrent.CompletableFuture;
//import java.util.function.Consumer;
//
//public class ModAdvancementProvider extends FabricAdvancementProvider {
//    public ModAdvancementProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registryLookup) {
//        super(output, registryLookup);
//    }
//
//    @Override
//    public void generateAdvancement(HolderLookup.Provider registryLookup, Consumer<AdvancementHolder> exporter) {
//        HolderGetter<Item> items = registryLookup.lookupOrThrow(Registries.ITEM);
//
//        // Pocket Dimensions: unlocks on obtaining one of the 3 pots
//        AdvancementHolder root = Advancement.Builder.advancement()
//                .rootDisplay(
//                        ModItems.RECALL_POT,
//                        Component.translatable("advancements.terrariapotions.root.title"),
//                        Component.translatable("advancements.terrariapotions.root.description"),
//                        Identifier.withDefaultNamespace("gui/advancements/backgrounds/adventure"),
//                        AdvancementType.TASK,
//                        true,
//                        false,
//                        false
//                )
//                .addCriterion("has_recall", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.RECALL_POT))
//                .addCriterion("has_wormhole", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.WORMHOLE_POT))
//                .addCriterion("has_teleportation", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.TELEPORTATION_POT))
//                .requirements(AdvancementRequirements.Strategy.OR)
//                .save(exporter, id("root"));
//
//        // (Recall Branch Root) Home Sweet Spawn: activates on consuming a recall pot
//        AdvancementHolder homeSweetSpawn = Advancement.Builder.advancement()
//                .parent(root)
//                .display(
//                        ModItems.RECALL_POT,
//                        Component.translatable("advancements.terrariapotions.home_sweet_spawn.title"),
//                        Component.translatable("advancements.terrariapotions.home_sweet_spawn.description"),
//                        AdvancementType.TASK,
//                        true,
//                        true,
//                        false
//                )
//                .addCriterion("drank_recall", ConsumeItemTrigger.TriggerInstance.usedItem(items, ModItems.RECALL_POT))
//                .save(exporter, id("home_sweet_spawn"));
//
//        // (Teleportation Branch Root) Roll the Dice: on consuming a teleportation pot
//        AdvancementHolder rollTheDice = Advancement.Builder.advancement()
//                .parent(root)
//                .display(
//                        ModItems.TELEPORTATION_POT,
//                        Component.translatable("advancements.terrariapotions.roll_the_dice.title"),
//                        Component.translatable("advancements.terrariapotions.roll_the_dice.description"),
//                        AdvancementType.TASK,
//                        true,
//                        true,
//                        false
//                )
//                .addCriterion("drank_teleportation", ConsumeItemTrigger.TriggerInstance.usedItem(items, ModItems.TELEPORTATION_POT))
//                .save(exporter, id("roll_the_dice"));
//
//        // Dimensional Alchemist: have all 3 potions at the same time
//        Advancement.Builder.advancement()
//                .parent(root)
//                .display(
//                        Items.ENDER_EYE,
//                        Component.translatable("advancements.terrariapotions.dimensional_alchemist.title"),
//                        Component.translatable("advancements.terrariapotions.dimensional_alchemist.description"),
//                        AdvancementType.GOAL,
//                        true,
//                        true,
//                        false
//                )
//                .addCriterion("has_all_potions", InventoryChangeTrigger.TriggerInstance.hasItems(
//                        ModItems.RECALL_POT,
//                        ModItems.WORMHOLE_POT,
//                        ModItems.TELEPORTATION_POT
//                ))
//                .save(exporter, id("dimensional_alchemist"));
//    }
//
//    private static Identifier id(String path) {
//        return Identifier.fromNamespaceAndPath(TerrariaPotions.MOD_ID, path);
//    }
//}