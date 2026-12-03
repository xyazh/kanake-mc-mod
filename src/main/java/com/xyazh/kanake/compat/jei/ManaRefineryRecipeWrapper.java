package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.recipes.refinery.ManaRefineryRecipe;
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
 * JEI wrapper for one mana-refinery recipe. The input stacks carry the
 * required count so JEI displays, for example, 4 quartz instead of 1.
 */
public class ManaRefineryRecipeWrapper extends BlankRecipeWrapper {
    private final ManaRefineryRecipe recipe;

    public ManaRefineryRecipeWrapper(@Nonnull ManaRefineryRecipe recipe) {
        this.recipe = recipe;
    }

    @Nonnull
    public ManaRefineryRecipe getRecipe() {
        return this.recipe;
    }

    @Nonnull
    public List<ItemStack> getInputStacks() {
        List<ItemStack> inputs = new ArrayList<>();
        for (ItemStack stack : this.recipe.getInput().getMatchingStacks()) {
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack display = stack.copy();
            display.setCount(Math.min(this.recipe.getInputCount(),
                    Math.max(1, display.getMaxStackSize())));
            inputs.add(display);
        }
        return inputs;
    }

    @Nonnull
    public List<ItemStack> getOutputStacks() {
        return this.recipe.createOutputs();
    }

    @Override
    public void getIngredients(@Nonnull IIngredients ingredients) {
        ingredients.setInputLists(VanillaTypes.ITEM,
                Collections.singletonList(this.getInputStacks()));
        ingredients.setOutputs(VanillaTypes.ITEM, this.getOutputStacks());
    }

    @Override
    public void drawInfo(@Nonnull Minecraft minecraft, int recipeWidth,
                         int recipeHeight, int mouseX, int mouseY) {
        String energy = I18n.format("jei.kanake.mana_refinery.energy",
                this.recipe.getEnergyCost());
        minecraft.fontRenderer.drawString(energy, 20, 44, 0x404040);
    }
}
