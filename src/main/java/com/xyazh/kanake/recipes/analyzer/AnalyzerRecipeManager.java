package com.xyazh.kanake.recipes.analyzer;

import net.minecraft.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Runtime registry for mana-analyzer recipes. The config list is authoritative:
 * adding a line adds a recipe, editing it modifies the recipe and removing it
 * removes the recipe.
 */
public final class AnalyzerRecipeManager {
    private static final Map<String, AnalyzerRecipe> RECIPES = new LinkedHashMap<>();

    private AnalyzerRecipeManager() {
    }

    public static void clear() {
        RECIPES.clear();
    }

    public static void addStringRecipe(String line) {
        AnalyzerRecipe recipe = AnalyzerRecipe.parse(line);
        if (recipe != null) {
            // Keying by input makes a later config line override an earlier one.
            RECIPES.put(recipe.getInputSpec(), recipe);
        }
    }

    @Nullable
    public static AnalyzerRecipe find(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (AnalyzerRecipe recipe : RECIPES.values()) {
            if (recipe.matches(stack)) {
                return recipe;
            }
        }
        return null;
    }

    public static int size() {
        return RECIPES.size();
    }

    public static Collection<AnalyzerRecipe> getRecipes() {
        return Collections.unmodifiableCollection(RECIPES.values());
    }
}
