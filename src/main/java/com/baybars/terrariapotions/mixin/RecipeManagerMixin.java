package com.baybars.terrariapotions.mixin;

import com.baybars.terrariapotions.config.BrewingRecipes;
import com.baybars.terrariapotions.TerrariaPotions;
import com.baybars.terrariapotions.config.Config;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultimap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {

    @Shadow
    @Final
    @Mutable
    private RecipeMap recipes;

    @Inject(method = "finalizeRecipeLoading", at = @At("HEAD"))
    private void onFinalizeRecipeLoading(FeatureFlagSet enabledFlags, CallbackInfo ci) {
        Config.load();

        ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>> byType = ImmutableMultimap.builder();
        ImmutableMap.Builder<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey = ImmutableMap.builder();

        for (RecipeHolder<?> holder : this.recipes.values()) {
            if (!holder.id().identifier().getNamespace().equals(TerrariaPotions.MOD_ID)) {
                byType.put(holder.value().getType(), holder);
                byKey.put(holder.id(), holder);
            }
        }

        for (RecipeHolder<?> holder : BrewingRecipes.buildConfiguredRecipes()) {
            byType.put(holder.value().getType(), holder);
            byKey.put(holder.id(), holder);
        }

        this.recipes = RecipeMapAccessor.create(byType.build(), byKey.build());
    }
}