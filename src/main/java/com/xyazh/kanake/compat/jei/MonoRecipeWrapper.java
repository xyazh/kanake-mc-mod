package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.recipes.mono.MonoRecipe;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.BlankRecipeWrapper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * JEI wrapper for one mono-pedestal recipe.
 */
public class MonoRecipeWrapper extends BlankRecipeWrapper {
    private final MonoRecipe recipe;

    public MonoRecipeWrapper(@Nonnull MonoRecipe recipe) {
        this.recipe = recipe;
    }

    @Nonnull
    public MonoRecipe getRecipe() {
        return this.recipe;
    }

    @Override
    public void getIngredients(@Nonnull IIngredients ingredients) {
        List<List<ItemStack>> inputs = new ArrayList<>();
        Ingredient core = this.recipe.getCoreItem();
        if (core != null) {
            inputs.add(Arrays.asList(core.getMatchingStacks()));
        }
        for (Ingredient ingredient : this.recipe.getIngredients()) {
            inputs.add(Arrays.asList(ingredient.getMatchingStacks()));
        }
        ingredients.setInputLists(VanillaTypes.ITEM, inputs);
        ingredients.setOutput(VanillaTypes.ITEM, this.recipe.getOutItem());
    }
}
