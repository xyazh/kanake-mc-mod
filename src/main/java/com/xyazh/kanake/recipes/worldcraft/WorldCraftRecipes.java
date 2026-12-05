package com.xyazh.kanake.recipes.worldcraft;

import com.xyazh.kanake.block.ModBlocks;
import com.xyazh.kanake.item.ModItems;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Built-in altar-core world-crafting recipes.
 *
 * <p>Counts are the exact non-air block counts of the two generated
 * structures. The core is not part of the material list.</p>
 */
public final class WorldCraftRecipes {
    private static List<WorldCraftRecipe> recipes;

    private WorldCraftRecipes() {
    }

    public static synchronized void reload() {
        recipes = build();
    }

    @Nonnull
    public static synchronized List<WorldCraftRecipe> getRecipes() {
        if (recipes == null) {
            recipes = build();
        }
        return Collections.unmodifiableList(recipes);
    }

    public static WorldCraftRecipe findForCore(@Nonnull ItemStack stack) {
        for (WorldCraftRecipe recipe : getRecipes()) {
            if (recipe.matchesCore(stack)) {
                return recipe;
            }
        }
        return null;
    }

    private static List<WorldCraftRecipe> build() {
        List<WorldCraftRecipe> result = new ArrayList<>();

        List<ItemStack> praiseMaterials = new ArrayList<>();
        add(praiseMaterials, Blocks.QUARTZ_BLOCK, 179);
        add(praiseMaterials, Blocks.QUARTZ_STAIRS, 56);
        add(praiseMaterials, Blocks.GLOWSTONE, 32);
        add(praiseMaterials, Blocks.GLASS, 8);
        add(praiseMaterials, ModBlocks.HARMONIUM_CRYSTAL_PURE_BLOCK, 11);
        add(praiseMaterials, ModBlocks.HARMONIUM_CRYSTAL_MAGIC_BLOCK, 7);
        add(praiseMaterials, ModBlocks.T_MONO, 12);
        result.add(new WorldCraftRecipe(new ItemStack(ModBlocks.PRAISE_ALTAR),
                new ItemStack(ModItems.PRAISE_ALTAR_SP), praiseMaterials));

        List<ItemStack> monoMaterials = new ArrayList<>();
        add(monoMaterials, Blocks.QUARTZ_BLOCK, 55);
        add(monoMaterials, Blocks.QUARTZ_STAIRS, 32);
        add(monoMaterials, ModBlocks.T_MONO, 12);
        result.add(new WorldCraftRecipe(new ItemStack(ModBlocks.MONO),
                new ItemStack(ModItems.MONO_SP), monoMaterials));

        return result;
    }

    private static void add(List<ItemStack> list,
                            net.minecraft.block.Block block, int count) {
        ItemStack stack = new ItemStack(block, count);
        if (!stack.isEmpty()) {
            list.add(stack);
        }
    }
}
