package com.baybars.terrariapotions.config;

import com.baybars.terrariapotions.ModItems;
import com.baybars.terrariapotions.TerrariaPotions;

import com.google.gson.Gson;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir()
            .resolve(TerrariaPotions.MOD_ID + ".json");

    private static Config instance = new Config();

    public boolean enableRecallPotion = true;
    public boolean enableWormholePotion = true;
    public boolean enableTeleportationPotion = true;

    public boolean enableBrewingRecipes = true;
    public boolean enableChainedBrewing = true;

    public String recallBrewingIngredient = "minecraft:prismarine_crystals";
    public String wormholeBrewingIngredient = "minecraft:ender_eye";
    public String teleportationBrewingIngredient = "minecraft:popped_chorus_fruit";

    public boolean enableLootTableSpawning = true;
    public boolean enableModdedStructureLoot = true;
    public List<String> blacklistedLootTables = new ArrayList<>();
    public List<String> customRecallLootTables = new ArrayList<>();
    public List<String> customWormholeLootTables = new ArrayList<>();
    public List<String> customTeleportationLootTables = new ArrayList<>();

    public int potionStackSize = 8;
    public boolean returnGlassBottle = true;
    public boolean cancelOnDamage = true;
    public int cooldownTicks = 100;

    public int teleportMinRadius = 500;
    public int teleportMaxRadius = 5000;

    public static Config get() {
        return instance;
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try (JsonReader reader = new JsonReader(Files.newBufferedReader(CONFIG_PATH))) {
                reader.setStrictness(Strictness.LENIENT);
                Config loaded = GSON.fromJson(reader, Config.class);
                if (loaded != null) {
                    instance = loaded;
                }
            } catch (Exception e) {
                TerrariaPotions.LOGGER.error("Failed to read config file, using defaults", e);
            }
        }
        instance.validate();
        save();
    }

    public static void save() {
        String content = """
                {
                  // Enable or disable potions, DEFAULT VALUE = true
                  "enableRecallPotion": %b,
                  "enableWormholePotion": %b,
                  "enableTeleportationPotion": %b,

                  // Brewing toggles (set enableChainedBrewing to false to brew all potions directly from Water Bottles), DEFAULT VALUE = true
                  "enableBrewingRecipes": %b,
                  "enableChainedBrewing": %b,

                  // Brewing reagent item IDs
                  // DEFAULT VALUE = "minecraft:prismarine_crystals"
                  "recallBrewingIngredient": %s,
                  // DEFAULT VALUE = "minecraft:ender_eye"
                  "wormholeBrewingIngredient": %s,
                  // DEFAULT VALUE = "minecraft:popped_chorus_fruit"
                  "teleportationBrewingIngredient": %s,

                  // Allow potions to spawn in structure loot chests, DEFAULT VALUE = true
                  "enableLootTableSpawning": %b,
                  "enableModdedStructureLoot": %b,
                  "blacklistedLootTables": %s,
                  "customRecallLootTables": %s,
                  "customWormholeLootTables": %s,
                  "customTeleportationLootTables": %s,

                  // General potion behavior
                  // DEFAULT VALUE = 8
                  "potionStackSize": %d,
                  // DEFAULT VALUE = true
                  "returnGlassBottle": %b,
                  // DEFAULT VALUE = true
                  "cancelOnDamage": %b,
                  // DEFAULT VALUE = 100
                  "cooldownTicks": %d,

                  // Teleportation Potion random search radius in blocks
                  // DEFAULT VALUE = 500
                  "teleportMinRadius": %d,
                  // DEFAULT VALUE = 5000
                  "teleportMaxRadius": %d
                }
                """.formatted(
                instance.enableRecallPotion,
                instance.enableWormholePotion,
                instance.enableTeleportationPotion,
                instance.enableBrewingRecipes,
                instance.enableChainedBrewing,
                GSON.toJson(instance.recallBrewingIngredient),
                GSON.toJson(instance.wormholeBrewingIngredient),
                GSON.toJson(instance.teleportationBrewingIngredient),
                instance.enableLootTableSpawning,
                instance.enableModdedStructureLoot,
                GSON.toJson(instance.blacklistedLootTables),
                GSON.toJson(instance.customRecallLootTables),
                GSON.toJson(instance.customWormholeLootTables),
                GSON.toJson(instance.customTeleportationLootTables),
                instance.potionStackSize,
                instance.returnGlassBottle,
                instance.cancelOnDamage,
                instance.cooldownTicks,
                instance.teleportMinRadius,
                instance.teleportMaxRadius
        );

        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, content);
        } catch (IOException e) {
            TerrariaPotions.LOGGER.error("Failed to save config file", e);
        }
    }

    public void validate() {
        potionStackSize = Math.clamp(potionStackSize, 1, 99);
        cooldownTicks = Math.max(0, cooldownTicks);
        teleportMinRadius = Math.max(0, teleportMinRadius);
        if (teleportMaxRadius < teleportMinRadius) {
            teleportMaxRadius = teleportMinRadius;
        }
        if (blacklistedLootTables == null) blacklistedLootTables = new ArrayList<>();
        if (customRecallLootTables == null) customRecallLootTables = new ArrayList<>();
        if (customWormholeLootTables == null) customWormholeLootTables = new ArrayList<>();
        if (customTeleportationLootTables == null) customTeleportationLootTables = new ArrayList<>();
    }

    public boolean isPotionEnabled(Item item) {
        if (item == ModItems.RECALL_POT) return enableRecallPotion;
        if (item == ModItems.WORMHOLE_POT) return enableWormholePotion;
        if (item == ModItems.TELEPORTATION_POT) return enableTeleportationPotion;
        return true;
    }

    public static Item resolveIngredient(String itemId, Item fallback) {
        if (itemId == null || itemId.isBlank()) {
            return fallback;
        }
        Identifier id = Identifier.tryParse(itemId);
        if (id == null) {
            TerrariaPotions.LOGGER.warn("Invalid item ID '{}' in config, falling back to default", itemId);
            return fallback;
        }
        Item resolved = BuiltInRegistries.ITEM.getValue(id);
        if (resolved == Items.AIR) {
            TerrariaPotions.LOGGER.warn("Invalid item ID '{}' in config, falling back to default", itemId);
            return fallback;
        }
        return resolved;
    }
}