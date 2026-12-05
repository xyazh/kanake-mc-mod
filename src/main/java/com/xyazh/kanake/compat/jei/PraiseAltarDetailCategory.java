package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.block.ModBlocks;
import com.xyazh.kanake.block.blocks.praisealtar.PraiseType;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.BlankRecipeCategory;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;

/**
 * Detailed requirements page for one summonable product.
 */
public class PraiseAltarDetailCategory extends BlankRecipeCategory<PraiseAltarRecipeWrapper> {
    public static final String UID = "kanake.praise_altar_detail";

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;

    public PraiseAltarDetailCategory(@Nonnull IGuiHelper helper) {
        this.background = helper.createBlankDrawable(220, 110);
        this.icon = helper.createDrawableIngredient(new ItemStack(ModBlocks.PRAISE_ALTAR));
        this.slot = helper.getSlotDrawable();
    }

    @Override
    public String getUid() {
        return UID;
    }

    @Override
    public String getTitle() {
        return I18n.format("jei.kanake.praise_altar_detail");
    }

    @Override
    public String getModName() {
        return Kanake.NAME;
    }

    @Override
    public IDrawable getBackground() {
        return this.background;
    }

    @Override
    public IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void setRecipe(@Nonnull IRecipeLayout layout,
                          @Nonnull PraiseAltarRecipeWrapper wrapper,
                          @Nonnull IIngredients ingredients) {
        IGuiItemStackGroup stacks = layout.getItemStacks();
        stacks.init(0, false, 8, 8);
        stacks.setBackground(0, this.slot);
        stacks.set(0, wrapper.getRecipe().getOutput());

        double[] costs = wrapper.getRecipe().getPraiseCosts();
        for (int i = 0; i < costs.length; ++i) {
            int slot = i + 1;
            int x = 8 + i * 18;
            int y = 30;
            stacks.init(slot, true, x, y);
            stacks.setBackground(slot, this.slot);
            if (costs[i] > 0.0D) {
                stacks.set(slot, PraiseType.values()[i].getConceptStack(
                        Math.max(1, (int) Math.ceil(costs[i]))));
            }
        }
    }
}
