package com.baybars.terrariapotions;

import com.baybars.terrariapotions.config.Config;
import com.baybars.terrariapotions.recall.RecallPotionItem;
import com.baybars.terrariapotions.teleportation.TeleportationPotionItem;
import com.baybars.terrariapotions.wormhole.WormholePotionItem;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class ModItems {
    private static final Map<ResourceKey<CreativeModeTab>, List<Item>> TAB_ITEMS = new HashMap<>();

    public static final Item TELEPORTATION_POT = createPotion("teleportation_potion", TeleportationPotionItem::new);
    public static final Item WORMHOLE_POT = createPotion("wormhole_potion", WormholePotionItem::new);
    public static final Item RECALL_POT = createPotion("recall_potion", RecallPotionItem::new);
    // public static final Item RETURN_POT = createPotion("return_potion", ReturnPotionItem::new);
    // TODO: return potion can be added later esp when i get better at pixel art as im not even attempting to draw an animated portal

    public static ResourceKey<Item> createKey(String name) {
        return ResourceKey.create(
                Registries.ITEM,
                Identifier.fromNamespaceAndPath(TerrariaPotions.MOD_ID, name)
        );
    }

    public static Item createPotion(String name, Function<Item.Properties, Item> itemFactory) {
        Config config = Config.get();
        Item.Properties properties = new Item.Properties()
                .stacksTo(config.potionStackSize)
                .component(DataComponents.CONSUMABLE, Consumables.DEFAULT_DRINK);

        if (config.returnGlassBottle) {
            properties.usingConvertsTo(Items.GLASS_BOTTLE);
        }

        return createItem(name, itemFactory, properties, CreativeModeTabs.FOOD_AND_DRINKS);
    }

    public static Item createItem(String name, Function<Item.Properties, Item> itemFactory, Item.Properties properties) {
        ResourceKey<Item> itemKey = createKey(name);
        Item item = itemFactory.apply(properties.setId(itemKey));

        return Registry.register(BuiltInRegistries.ITEM, itemKey, item);
    }

    public static Item createItem(
            String name,
            Function<Item.Properties, Item> itemFactory,
            Item.Properties properties,
            ResourceKey<CreativeModeTab> tab
    ) {
        Item item = createItem(name, itemFactory, properties);
        if (tab != null) {
            TAB_ITEMS.computeIfAbsent(tab, key -> new ArrayList<>()).add(item);
        }
        return item;
    }

    public static void initialize() {
        TAB_ITEMS.forEach((tab, items) ->
                CreativeModeTabEvents.modifyOutputEvent(tab).register(creativeTab -> {
                    for (Item item : items) {
                        if (Config.get().isPotionEnabled(item)) {
                            creativeTab.accept(item);
                        }
                    }
                })
        );
    }
}