package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.recipes.analyzer.AnalyzerRecipe;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.BlankRecipeWrapper;
import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.Arrays;

/**
 * JEI wrapper for one mana-analyzer recipe.
 */
public class AnalyzerRecipeWrapper extends BlankRecipeWrapper {
    private final AnalyzerRecipe recipe;

    public AnalyzerRecipeWrapper(@Nonnull AnalyzerRecipe recipe) {
        this.recipe = recipe;
    }

    @Nonnull
    public AnalyzerRecipe getRecipe() {
        return this.recipe;
    }

    @Override
    public void getIngredients(@Nonnull IIngredients ingredients) {
        ingredients.setInputLists(VanillaTypes.ITEM,
                java.util.Collections.singletonList(
                        Arrays.asList(this.recipe.getInput().getMatchingStacks())));
        ingredients.setOutputs(VanillaTypes.ITEM, this.recipe.getMaximumOutputs());
    }
}
