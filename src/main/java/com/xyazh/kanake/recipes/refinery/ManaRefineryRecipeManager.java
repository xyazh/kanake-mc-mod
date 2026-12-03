package com.xyazh.kanake.recipes.refinery;

import net.minecraft.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Runtime registry for mana-refinery recipes. The config list is authoritative:
 * adding a line adds a recipe, editing it modifies the recipe and removing it
 * removes the recipe.
 */
public final class ManaRefineryRecipeManager {
    private static final List<ManaRefineryRecipe> RECIPES = new ArrayList<>();

    private ManaRefineryRecipeManager() {
    }

    public static void clear() {
        RECIPES.clear();
    }

    public static void addStringRecipe(@Nullable String line) {
        if (line == null) {
            return;
        }
        ManaRefineryRecipe recipe = ManaRefineryRecipe.parse(line);
        if (recipe != null) {
            RECIPES.add(recipe);
        }
    }

    @Nullable
    public static ManaRefineryRecipe findRecipe(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        for (ManaRefineryRecipe recipe : RECIPES) {
            if (recipe.matches(stack)) {
                return recipe;
            }
        }
        return null;
    }

    public static int size() {
        return RECIPES.size();
    }

    public static Collection<ManaRefineryRecipe> getRecipes() {
        return Collections.unmodifiableCollection(RECIPES);
    }
}
