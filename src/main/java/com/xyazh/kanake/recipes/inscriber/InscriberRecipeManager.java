package com.xyazh.kanake.recipes.inscriber;

import net.minecraft.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Runtime registry for magic-inscriber recipes. The config list is
 * authoritative: adding a line adds a recipe, editing it changes the recipe,
 * and removing it removes the recipe.
 */
public final class InscriberRecipeManager {
    private static final List<InscriberRecipe> RECIPES = new ArrayList<>();

    private InscriberRecipeManager() {
    }

    public static void clear() {
        RECIPES.clear();
    }

    public static void addStringRecipe(@Nullable String line) {
        if (line == null) {
            return;
        }
        InscriberRecipe recipe = InscriberRecipe.parse(line);
        if (recipe != null) {
            RECIPES.add(recipe);
        }
    }

    @Nullable
    public static InscriberRecipe findRecipe(@Nullable ItemStack template,
                                             @Nullable List<ItemStack> inputs) {
        if (template == null || template.isEmpty() || inputs == null) {
            return null;
        }
        for (InscriberRecipe recipe : RECIPES) {
            if (recipe.matches(template, inputs)) {
                return recipe;
            }
        }
        return null;
    }

    public static int size() {
        return RECIPES.size();
    }

    public static Collection<InscriberRecipe> getRecipes() {
        return Collections.unmodifiableCollection(RECIPES);
    }
}