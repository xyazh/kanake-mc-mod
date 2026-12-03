package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.block.ModBlocks;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.BlankRecipeCategory;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.List;

/**
 * JEI category for the mana analyzer.
 */
public class AnalyzerRecipeCategory extends BlankRecipeCategory<AnalyzerRecipeWrapper> {
    public static final String UID = "kanake.mana_analyzer";
    private static final int OUTPUT_COLUMNS = 3;
    private static final int OUTPUT_ROWS = 3;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;

    public AnalyzerRecipeCategory(@Nonnull IGuiHelper helper) {
        this.background = helper.createBlankDrawable(170, 100);
        this.icon = helper.createDrawableIngredient(
                new ItemStack(ModBlocks.MANA_ANALYZER));
        this.slot = helper.getSlotDrawable();
    }

    @Override
    public String getUid() {
        return UID;
    }

    @Override
    public String getTitle() {
        return I18n.format("jei.kanake.mana_analyzer");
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
                          @Nonnull AnalyzerRecipeWrapper wrapper,
                          @Nonnull IIngredients ingredients) {
        IGuiItemStackGroup stacks = layout.getItemStacks();
        stacks.init(0, true, 20, 40);
        stacks.setBackground(0, this.slot);
        stacks.set(0, Arrays.asList(wrapper.getRecipe().getInput().getMatchingStacks()));

        List<ItemStack> outputs = wrapper.getRecipe().getMaximumOutputs();
        int count = Math.min(outputs.size(), OUTPUT_COLUMNS * OUTPUT_ROWS);
        for (int i = 0; i < count; ++i) {
            int column = i % OUTPUT_COLUMNS;
            int row = i / OUTPUT_COLUMNS;
            int slot = i + 1;
            stacks.init(slot, false, 70 + column * 18, 20 + row * 18);
            stacks.setBackground(slot, this.slot);
            stacks.set(slot, outputs.get(i));
        }
    }
}
