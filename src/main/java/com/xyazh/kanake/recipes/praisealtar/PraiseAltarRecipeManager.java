package com.xyazh.kanake.recipes.praisealtar;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Runtime registry for praise-altar recipes. The config list is authoritative.
 */
public final class PraiseAltarRecipeManager {
    private static final List<PraiseAltarRecipe> RECIPES = new ArrayList<>();

    private PraiseAltarRecipeManager() {
    }

    public static void clear() {
        RECIPES.clear();
    }

    public static void addStringRecipe(String line) {
        PraiseAltarRecipe recipe = PraiseAltarRecipe.parse(line);
        if (recipe != null) {
            RECIPES.add(recipe);
        }
    }

    public static int size() {
        return RECIPES.size();
    }

    public static List<PraiseAltarRecipe> getRecipes() {
        return Collections.unmodifiableList(RECIPES);
    }
}
