package com.xyazh.kanake.recipes.sifter;

import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Runtime registry for the sand-sifter probability table.
 *
 * <p>The config list is authoritative. Each entry is independent, which is
 * intentional: a single cycle may produce any combination of the listed
 * products. Keeping this as a list instead of a map also allows the same
 * product to appear more than once.</p>
 */
public final class SifterRecipeManager {
    private static final List<SifterRecipe> RECIPES = new ArrayList<>();

    private SifterRecipeManager() {
    }

    public static void clear() {
        RECIPES.clear();
    }

    public static void addStringRecipe(@Nonnull String line) {
        SifterRecipe recipe = SifterRecipe.parse(line);
        if (recipe != null) {
            RECIPES.add(recipe);
        }
    }

    /**
     * Rolls every entry once. The returned stacks are always fresh copies and
     * may contain multiple entries for the same item.
     */
    @Nonnull
    public static List<ItemStack> roll(@Nonnull Random random) {
        List<ItemStack> result = new ArrayList<>();
        for (SifterRecipe recipe : RECIPES) {
            if (recipe.getChance() > 0.0D
                    && random.nextDouble() < recipe.getChance()) {
                result.add(recipe.createOutput());
            }
        }
        return result;
    }

    public static int size() {
        return RECIPES.size();
    }

    @Nonnull
    public static List<SifterRecipe> getRecipes() {
        return Collections.unmodifiableList(RECIPES);
    }
}
