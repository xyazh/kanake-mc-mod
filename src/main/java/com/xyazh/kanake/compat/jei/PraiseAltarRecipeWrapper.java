package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.block.blocks.praisealtar.PraiseType;
import com.xyazh.kanake.recipes.praisealtar.PraiseAltarRecipe;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.BlankRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * JEI wrapper shared by the praise-altar product overview and detail pages.
 */
public class PraiseAltarRecipeWrapper extends BlankRecipeWrapper {
    private final PraiseAltarRecipe recipe;
    private final boolean detail;

    public PraiseAltarRecipeWrapper(@Nonnull PraiseAltarRecipe recipe, boolean detail) {
        this.recipe = recipe;
        this.detail = detail;
    }

    @Nonnull
    public PraiseAltarRecipe getRecipe() {
        return this.recipe;
    }

    @Override
    public void getIngredients(@Nonnull IIngredients ingredients) {
        ingredients.setOutput(VanillaTypes.ITEM, this.recipe.getOutput());
        if (!this.detail) {
            return;
        }
        List<List<ItemStack>> inputs = new ArrayList<>();
        double[] costs = this.recipe.getPraiseCosts();
        for (int i = 0; i < costs.length; ++i) {
            if (costs[i] > 0.0D) {
                List<ItemStack> stacks = new ArrayList<>();
                stacks.add(PraiseType.values()[i].getConceptStack(
                        Math.max(1, (int) Math.ceil(costs[i]))));
                inputs.add(stacks);
            }
        }
        ingredients.setInputLists(VanillaTypes.ITEM, inputs);
    }

    @Override
    public void drawInfo(@Nonnull Minecraft minecraft, int recipeWidth,
                         int recipeHeight, int mouseX, int mouseY) {
        if (this.detail) {
            minecraft.fontRenderer.drawString(
                    I18n.format("jei.kanake.praise_altar.base_weight",
                            format(this.recipe.getBaseWeight())), 8, 55, 0x404040);
            minecraft.fontRenderer.drawString(
                    I18n.format("jei.kanake.praise_altar.minimum_mana",
                            format(this.recipe.getMinimumMana())), 8, 68, 0x404040);
            minecraft.fontRenderer.drawString(
                    I18n.format("jei.kanake.praise_altar.mana_cost",
                            format(this.recipe.getManaCost())), 8, 81, 0x404040);
            minecraft.fontRenderer.drawString(
                    I18n.format("jei.kanake.praise_altar.formula"), 8, 94, 0x707070);
        } else {
            minecraft.fontRenderer.drawString(
                    I18n.format("jei.kanake.praise_altar.base_weight",
                            format(this.recipe.getBaseWeight())), 32, 14, 0x404040);
        }
    }

    private static String format(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.000001D) {
            return Long.toString(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
