package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.recipes.sifter.SifterRecipe;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.BlankRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import java.math.BigDecimal;

/**
 * JEI wrapper for one independent sand-sifter product roll.
 */
public class SifterRecipeWrapper extends BlankRecipeWrapper {
    private final SifterRecipe recipe;

    public SifterRecipeWrapper(@Nonnull SifterRecipe recipe) {
        this.recipe = recipe;
    }

    @Nonnull
    public SifterRecipe getRecipe() {
        return this.recipe;
    }

    @Override
    public void getIngredients(@Nonnull IIngredients ingredients) {
        ingredients.setOutput(VanillaTypes.ITEM, this.recipe.createOutput());
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void drawInfo(@Nonnull Minecraft minecraft, int recipeWidth,
                         int recipeHeight, int mouseX, int mouseY) {
        String percent = BigDecimal.valueOf(this.recipe.getChance() * 100.0D)
                .stripTrailingZeros().toPlainString();
        minecraft.fontRenderer.drawString(
                I18n.format("jei.kanake.sand_sifter.chance", percent),
                5, 35, 0x404040);
    }
}
