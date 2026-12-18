package com.baybars.terrariapotions.client.config;

import com.baybars.terrariapotions.config.Config;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class ClothConfigScreen {
    public static Screen create(Screen parent) {
        Config config = Config.get();

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.literal("Terraria Potions"));

        builder.setSavingRunnable(Config::save);
        ConfigEntryBuilder entry = builder.entryBuilder();

        ConfigCategory potions = builder.getOrCreateCategory(Component.literal("Potions"));
        potions.addEntry(entry.startBooleanToggle(Component.literal("Enable Recall Potion"), config.enableRecallPotion)
                .setDefaultValue(true)
                .setSaveConsumer(val -> config.enableRecallPotion = val)
                .build());
        potions.addEntry(entry.startBooleanToggle(Component.literal("Enable Wormhole Potion"), config.enableWormholePotion)
                .setDefaultValue(true)
                .setSaveConsumer(val -> config.enableWormholePotion = val)
                .build());
        potions.addEntry(entry.startBooleanToggle(Component.literal("Enable Teleportation Potion"), config.enableTeleportationPotion)
                .setDefaultValue(true)
                .setSaveConsumer(val -> config.enableTeleportationPotion = val)
                .build());
        potions.addEntry(entry.startIntField(Component.literal("Teleportation Min Radius"), config.teleportMinRadius)
                .setDefaultValue(500)
                .setMin(0)
                .setSaveConsumer(val -> config.teleportMinRadius = val)
                .build());
        potions.addEntry(entry.startIntField(Component.literal("Teleportation Max Radius"), config.teleportMaxRadius)
                .setDefaultValue(5000)
                .setMin(0)
                .setSaveConsumer(val -> config.teleportMaxRadius = val)
                .build());

        ConfigCategory brewing = builder.getOrCreateCategory(Component.literal("Brewing"));
        brewing.addEntry(entry.startBooleanToggle(Component.literal("Enable Brewing Recipes"), config.enableBrewingRecipes)
                .setDefaultValue(true)
                .setSaveConsumer(val -> config.enableBrewingRecipes = val)
                .build());
        brewing.addEntry(entry.startBooleanToggle(Component.literal("Enable Chained Brewing"), config.enableChainedBrewing)
                .setDefaultValue(true)
                .setTooltip(Component.literal("When disabled, all potions brew directly from Water Bottles"))
                .setSaveConsumer(val -> config.enableChainedBrewing = val)
                .build());
        brewing.addEntry(entry.startStrField(Component.literal("Recall Brewing Ingredient"), config.recallBrewingIngredient)
                .setDefaultValue("minecraft:prismarine_crystals")
                .setSaveConsumer(val -> config.recallBrewingIngredient = val)
                .build());
        brewing.addEntry(entry.startStrField(Component.literal("Wormhole Brewing Ingredient"), config.wormholeBrewingIngredient)
                .setDefaultValue("minecraft:ender_eye")
                .setSaveConsumer(val -> config.wormholeBrewingIngredient = val)
                .build());
        brewing.addEntry(entry.startStrField(Component.literal("Teleportation Brewing Ingredient"), config.teleportationBrewingIngredient)
                .setDefaultValue("minecraft:popped_chorus_fruit")
                .setSaveConsumer(val -> config.teleportationBrewingIngredient = val)
                .build());

        ConfigCategory gameplay = builder.getOrCreateCategory(Component.literal("Gameplay & Loot"));
        gameplay.addEntry(entry.startBooleanToggle(Component.literal("Enable Loot Table Spawning"), config.enableLootTableSpawning)
                .setDefaultValue(true)
                .setSaveConsumer(val -> config.enableLootTableSpawning = val)
                .build());
        gameplay.addEntry(entry.startBooleanToggle(Component.literal("Enable Modded Structure Loot"), config.enableModdedStructureLoot)
                .setDefaultValue(true)
                .setTooltip(Component.literal("Automatically add potions to chests from other structure mods"))
                .setSaveConsumer(val -> config.enableModdedStructureLoot = val)
                .build());
        gameplay.addEntry(entry.startStrList(Component.literal("Blacklisted Loot Tables"), config.blacklistedLootTables)
                .setDefaultValue(List.of())
                .setTooltip(Component.literal("Loot table IDs (modid:chests/name) that should never spawn potions"))
                .setSaveConsumer(val -> config.blacklistedLootTables = new ArrayList<>(val))
                .build());
        gameplay.addEntry(entry.startStrList(Component.literal("Custom Recall Loot Tables"), config.customRecallLootTables)
                .setDefaultValue(List.of())
                .setSaveConsumer(val -> config.customRecallLootTables = new ArrayList<>(val))
                .build());
        gameplay.addEntry(entry.startStrList(Component.literal("Custom Wormhole Loot Tables"), config.customWormholeLootTables)
                .setDefaultValue(List.of())
                .setSaveConsumer(val -> config.customWormholeLootTables = new ArrayList<>(val))
                .build());
        gameplay.addEntry(entry.startStrList(Component.literal("Custom Teleportation Loot Tables"), config.customTeleportationLootTables)
                .setDefaultValue(List.of())
                .setSaveConsumer(val -> config.customTeleportationLootTables = new ArrayList<>(val))
                .build());
        gameplay.addEntry(entry.startIntField(Component.literal("Potion Stack Size"), config.potionStackSize)
                .setDefaultValue(8)
                .setMin(1)
                .setMax(99)
                .setTooltip(Component.literal("Requires a game restart to take effect"))
                .setSaveConsumer(val -> config.potionStackSize = val)
                .build());
        gameplay.addEntry(entry.startBooleanToggle(Component.literal("Return Glass Bottle"), config.returnGlassBottle)
                .setDefaultValue(true)
                .setTooltip(Component.literal("Requires a game restart to take effect"))
                .setSaveConsumer(val -> config.returnGlassBottle = val)
                .build());
        gameplay.addEntry(entry.startBooleanToggle(Component.literal("Cancel on Damage"), config.cancelOnDamage)
                .setDefaultValue(true)
                .setSaveConsumer(val -> config.cancelOnDamage = val)
                .build());
        gameplay.addEntry(entry.startIntField(Component.literal("Cooldown Ticks"), config.cooldownTicks)
                .setDefaultValue(100)
                .setMin(0)
                .setTooltip(Component.literal("20 ticks = 1 second"))
                .setSaveConsumer(val -> config.cooldownTicks = val)
                .build());

        return builder.build();
    }
}