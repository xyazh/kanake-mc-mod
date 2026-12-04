package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.recipes.inscriber.InscriberRecipe;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.BlankRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * JEI wrapper for one magic-inscriber recipe. The template and each input keep
 * their own slot so the required item types and counts stay visible.
 */
public class InscriberRecipeWrapper extends BlankRecipeWrapper {
    private final InscriberRecipe recipe;

    public InscriberRecipeWrapper(@Nonnull InscriberRecipe recipe) {
        this.recipe = recipe;
    }

    @Nonnull
    public InscriberRecipe getRecipe() {
        return this.recipe;
    }

    @Nonnull
    public List<ItemStack> getTemplateStacks() {
        return withCount(this.recipe.getTemplate().getMatchingStacks(), 1);
    }

    @Nonnull
    public List<List<ItemStack>> getInputLists() {
        List<List<ItemStack>> lists = new ArrayList<>();
        for (InscriberRecipe.Input input : this.recipe.getInputs()) {
            lists.add(withCount(input.getIngredient().getMatchingStacks(),
                    input.getCount()));
        }
        return lists;
    }

    @Nonnull
    public List<ItemStack> getOutputStacks() {
        return this.recipe.createOutputs();
    }

    @Override
    public void getIngredients(@Nonnull IIngredients ingredients) {
        List<List<ItemStack>> inputs = new ArrayList<>();
        inputs.add(this.getTemplateStacks());
        inputs.addAll(this.getInputLists());
        ingredients.setInputLists(VanillaTypes.ITEM, inputs);
        ingredients.setOutputs(VanillaTypes.ITEM, this.getOutputStacks());
    }

    @Override
    public void drawInfo(@Nonnull Minecraft minecraft, int recipeWidth,
                         int recipeHeight, int mouseX, int mouseY) {
        String energy = I18n.format("jei.kanake.mana_inscriber.energy",
                this.recipe.getEnergyCost());
        minecraft.fontRenderer.drawString(energy, 5, 76, 0x404040);
        if (this.recipe.getTemplateBreakChance() > 0.0D) {
            int percent = (int) Math.round(
                    this.recipe.getTemplateBreakChance() * 100.0D);
            minecraft.fontRenderer.drawString(
                    I18n.format("jei.kanake.mana_inscriber.break_chance", percent),
                    5, 88, 0x404040);
        }
    }

    @Nonnull
    private static List<ItemStack> withCount(@Nonnull ItemStack[] stacks, int count) {
        List<ItemStack> list = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack display = stack.copy();
            if (display.getMetadata() == OreDictionary.WILDCARD_VALUE) {
                display.setItemDamage(0);
            }
            display.setCount(Math.min(count, Math.max(1, display.getMaxStackSize())));
            list.add(display);
        }
        return list;
    }
}