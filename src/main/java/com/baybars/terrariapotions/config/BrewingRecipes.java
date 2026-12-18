package com.baybars.terrariapotions.config;

import com.baybars.terrariapotions.ModItems;
import com.baybars.terrariapotions.TerrariaPotions;
import net.minecraft.core.component.predicates.PotionsPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayList;
import java.util.List;

public class BrewingRecipes {
    public static List<RecipeHolder<BrewingRecipe>> buildConfiguredRecipes() {
        Config config = Config.get();
        List<RecipeHolder<BrewingRecipe>> recipes = new ArrayList<>();

        if (!config.enableBrewingRecipes) {
            return recipes;
        }

        PotionIngredient waterBottle = PotionIngredient.of(
                Items.POTION,
                PotionsPredicate.ofPotion(Potions.WATER)
        );

        Item recallReagent = Config.resolveIngredient(config.recallBrewingIngredient, Items.PRISMARINE_CRYSTALS);
        Item wormholeReagent = Config.resolveIngredient(config.wormholeBrewingIngredient, Items.ENDER_EYE);
        Item teleportReagent = Config.resolveIngredient(config.teleportationBrewingIngredient, Items.POPPED_CHORUS_FRUIT);

        if (config.enableRecallPotion) {
            recipes.add(holder("recall_potion", new BrewingRecipe(
                    waterBottle,
                    PotionIngredient.of(recallReagent),
                    new ItemStackTemplate(ModItems.RECALL_POT)
            )));
        }

        if (config.enableWormholePotion) {
            PotionIngredient wormholeBase = (config.enableChainedBrewing && config.enableRecallPotion)
                    ? PotionIngredient.of(ModItems.RECALL_POT)
                    : waterBottle;

            recipes.add(holder("wormhole_potion", new BrewingRecipe(
                    wormholeBase,
                    PotionIngredient.of(wormholeReagent),
                    new ItemStackTemplate(ModItems.WORMHOLE_POT)
            )));
        }

        if (config.enableTeleportationPotion) {
            PotionIngredient teleportBase = waterBottle;
            if (config.enableChainedBrewing) {
                if (config.enableWormholePotion) {
                    teleportBase = PotionIngredient.of(ModItems.WORMHOLE_POT);
                } else if (config.enableRecallPotion) {
                    teleportBase = PotionIngredient.of(ModItems.RECALL_POT);
                }
            }

            recipes.add(holder("teleportation_potion", new BrewingRecipe(
                    teleportBase,
                    PotionIngredient.of(teleportReagent),
                    new ItemStackTemplate(ModItems.TELEPORTATION_POT)
            )));
        }

        return recipes;
    }

    private static RecipeHolder<BrewingRecipe> holder(String name, BrewingRecipe recipe) {
        ResourceKey<Recipe<?>> key = ResourceKey.create(
                Registries.RECIPE,
                Identifier.fromNamespaceAndPath(TerrariaPotions.MOD_ID, name)
        );
        return new RecipeHolder<>(key, recipe);
    }
}