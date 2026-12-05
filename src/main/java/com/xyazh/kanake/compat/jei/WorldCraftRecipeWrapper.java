package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.recipes.worldcraft.WorldCraftRecipe;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.BlankRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * JEI page for an altar-core world-crafting recipe.
 */
public class WorldCraftRecipeWrapper extends BlankRecipeWrapper {
    private final WorldCraftRecipe recipe;

    public WorldCraftRecipeWrapper(@Nonnull WorldCraftRecipe recipe) {
        this.recipe = recipe;
    }

    @Nonnull
    public WorldCraftRecipe getRecipe() {
        return this.recipe;
    }

    @Override
    public void getIngredients(@Nonnull IIngredients ingredients) {
        List<List<ItemStack>> inputs = new ArrayList<>();
        for (ItemStack stack : this.recipe.getDisplayInputs()) {
            inputs.add(Collections.singletonList(stack.copy()));
        }
        ingredients.setInputLists(VanillaTypes.ITEM, inputs);
        ingredients.setOutput(VanillaTypes.ITEM, this.recipe.getOutput());
    }

    @Override
    public void drawInfo(@Nonnull Minecraft minecraft, int recipeWidth,
                         int recipeHeight, int mouseX, int mouseY) {
        minecraft.fontRenderer.drawString(
                I18n.format("jei.kanake.world_craft.drop"), 8, 62, 0x707070);
    }
}
