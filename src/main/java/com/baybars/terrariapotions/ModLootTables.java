package com.baybars.terrariapotions;

import com.baybars.terrariapotions.config.Config;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ModLootTables {
    // following values may need adjusting, but itll require long survival mode testing to balance it
    private static final float HIGH_SPAWNING_CHANCE = 0.90F;
    private static final float MID_SPAWNING_CHANCE = 0.60F;
    private static final float LOW_SPAWNING_CHANCE = 0.20F;
    private static final int MIN_COUNT = 1;
    private static final int MAX_COUNT_HIGH = 4;
    private static final int MAX_COUNT_LOW = 2;

    private record LootRule(Item potion, float chance, int minCount, int maxCount, Set<ResourceKey<LootTable>> chests) {
        @SafeVarargs
        LootRule(Item potion, float chance, int minCount, int maxCount, ResourceKey<LootTable>... chests) {
            this(potion, chance, minCount, maxCount, Set.of(chests));
        }
    }

    private static final List<LootRule> VANILLA_RULES = List.of(
            // higher spawning chance
            new LootRule(ModItems.RECALL_POT, HIGH_SPAWNING_CHANCE, MIN_COUNT, MAX_COUNT_HIGH,
                    BuiltInLootTables.SIMPLE_DUNGEON,
                    BuiltInLootTables.SHIPWRECK_TREASURE,
                    BuiltInLootTables.WOODLAND_MANSION),
            new LootRule(ModItems.WORMHOLE_POT, HIGH_SPAWNING_CHANCE, MIN_COUNT, MAX_COUNT_HIGH,
                    BuiltInLootTables.BASTION_TREASURE),
            new LootRule(ModItems.TELEPORTATION_POT, HIGH_SPAWNING_CHANCE, MIN_COUNT, MAX_COUNT_HIGH,
                    BuiltInLootTables.END_CITY_TREASURE,
                    BuiltInLootTables.STRONGHOLD_LIBRARY),

            // lower spawning chance
            new LootRule(ModItems.RECALL_POT, LOW_SPAWNING_CHANCE, MIN_COUNT, MAX_COUNT_LOW,
                    BuiltInLootTables.ABANDONED_MINESHAFT,
                    BuiltInLootTables.RUINED_PORTAL,
                    BuiltInLootTables.DESERT_PYRAMID,
                    BuiltInLootTables.TRIAL_CHAMBERS_REWARD_COMMON),
            new LootRule(ModItems.WORMHOLE_POT, LOW_SPAWNING_CHANCE, MIN_COUNT, MAX_COUNT_LOW,
                    BuiltInLootTables.NETHER_BRIDGE,
                    BuiltInLootTables.BASTION_BRIDGE),
            new LootRule(ModItems.TELEPORTATION_POT, LOW_SPAWNING_CHANCE, MIN_COUNT, MAX_COUNT_LOW,
                    BuiltInLootTables.STRONGHOLD_CORRIDOR,
                    BuiltInLootTables.STRONGHOLD_CROSSING)
    );

    private static final Map<ResourceKey<LootTable>, LootRule> VANILLA_CHEST_TO_RULE = buildLookupMap();

    private static final List<String> EXCLUDED_MODDED_KEYWORDS = List.of(
            "village", "bonus", "starter", "fishing", "archaeology",
            "entities/", "blocks/", "gameplay/", "dispensers/",
            "barter", "gift", "equipment", "shearing"
    );

    private static final List<String> END_TIER_KEYWORDS = List.of(
            "end_city", "end/", "outer_end", "stronghold", "library",
            "ancient_city", "citadel", "sanctum", "observatory", "void", "abyss"
    );

    private static final List<String> NETHER_TIER_KEYWORDS = List.of(
            "nether", "bastion", "fortress", "infernal", "hell",
            "crimson", "warped", "piglin", "blaze"
    );

    private static final List<String> HIGH_TIER_MODIFIERS = List.of(
            "treasure", "boss", "epic", "rare", "vault", "master", "royal", "legendary"
    );

    private static Map<ResourceKey<LootTable>, LootRule> buildLookupMap() {
        Map<ResourceKey<LootTable>, LootRule> map = new HashMap<>();
        for (LootRule rule : VANILLA_RULES) {
            for (ResourceKey<LootTable> chest : rule.chests) {
                if (map.put(chest, rule) != null) {
                    throw new IllegalStateException("Duplicate loot table entry for " + chest.identifier());
                }
            }
        }
        return Map.copyOf(map);
    }

    public static void initialize() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            Config config = Config.get();
            if (!source.isBuiltin() || !config.enableLootTableSpawning) {
                return;
            }

            Identifier id = key.identifier();
            String fullId = id.toString();

            if (config.blacklistedLootTables.contains(fullId)) {
                return;
            }

            if ("minecraft".equals(id.getNamespace())) {
                LootRule rule = VANILLA_CHEST_TO_RULE.get(key);
                if (rule != null && config.isPotionEnabled(rule.potion)) {
                    addPotionPool(tableBuilder, rule.potion, rule.chance, rule.minCount, rule.maxCount);
                }
                return;
            }

            if (!config.enableModdedStructureLoot) {
                return;
            }

            if (config.customTeleportationLootTables.contains(fullId) && config.isPotionEnabled(ModItems.TELEPORTATION_POT)) {
                addPotionPool(tableBuilder, ModItems.TELEPORTATION_POT, MID_SPAWNING_CHANCE, MIN_COUNT, MAX_COUNT_LOW);
                return;
            }
            if (config.customWormholeLootTables.contains(fullId) && config.isPotionEnabled(ModItems.WORMHOLE_POT)) {
                addPotionPool(tableBuilder, ModItems.WORMHOLE_POT, MID_SPAWNING_CHANCE, MIN_COUNT, MAX_COUNT_LOW);
                return;
            }
            if (config.customRecallLootTables.contains(fullId) && config.isPotionEnabled(ModItems.RECALL_POT)) {
                addPotionPool(tableBuilder, ModItems.RECALL_POT, MID_SPAWNING_CHANCE, MIN_COUNT, MAX_COUNT_LOW);
                return;
            }

            applyModdedChestHeuristic(tableBuilder, config, id);
        });
    }

    private static void applyModdedChestHeuristic(LootTable.Builder tableBuilder, Config config, Identifier id) {
        String path = id.getPath().toLowerCase(Locale.ROOT);
        String combined = (id.getNamespace() + ":" + path).toLowerCase(Locale.ROOT);

        // needs more in game testing with different mods to check the correct namings for chest loot tables
        boolean looksLikeChest = path.contains("chest") || path.contains("treasure");
        if (!looksLikeChest || containsAny(path, EXCLUDED_MODDED_KEYWORDS)) {
            return;
        }

        boolean isHighTier = containsAny(path, HIGH_TIER_MODIFIERS);

        if (containsAny(combined, END_TIER_KEYWORDS)) {
            if (config.isPotionEnabled(ModItems.TELEPORTATION_POT)) {
                addPotionPool(tableBuilder, ModItems.TELEPORTATION_POT, isHighTier ? HIGH_SPAWNING_CHANCE : LOW_SPAWNING_CHANCE, MIN_COUNT, isHighTier ? MAX_COUNT_HIGH : MAX_COUNT_LOW);
            }
        } else if (containsAny(combined, NETHER_TIER_KEYWORDS)) {
            if (config.isPotionEnabled(ModItems.WORMHOLE_POT)) {
                addPotionPool(tableBuilder, ModItems.WORMHOLE_POT, isHighTier ? HIGH_SPAWNING_CHANCE : LOW_SPAWNING_CHANCE, MIN_COUNT, isHighTier ? MAX_COUNT_HIGH : MAX_COUNT_LOW);
            }
        } else {
            if (config.isPotionEnabled(ModItems.RECALL_POT)) {
                addPotionPool(tableBuilder, ModItems.RECALL_POT, isHighTier ? HIGH_SPAWNING_CHANCE : LOW_SPAWNING_CHANCE, MIN_COUNT, isHighTier ? MAX_COUNT_HIGH : MAX_COUNT_LOW);
            }
        }
    }

    private static boolean containsAny(String text, List<String> keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private static void addPotionPool(LootTable.Builder tableBuilder, Item potion, float chance, int minCount, int maxCount) {
        LootPool.Builder pool = LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(chance))
                .add(LootItem.lootTableItem(potion)
                        .apply(SetItemCountFunction.setCount(ContextIntProviders.between(minCount, maxCount))));
        tableBuilder.withPool(pool);
    }
}