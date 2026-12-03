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
import java.util.List;

/**
 * JEI category for mana-refinery recipes.
 */
public class ManaRefineryRecipeCategory extends BlankRecipeCategory<ManaRefineryRecipeWrapper> {
    public static final String UID = "kanake.mana_refinery";
    private static final int OUTPUT_COLUMNS = 3;
    private static final int OUTPUT_ROWS = 3;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;

    public ManaRefineryRecipeCategory(@Nonnull IGuiHelper helper) {
        this.background = helper.createBlankDrawable(190, 80);
        this.icon = helper.createDrawableIngredient(
                new ItemStack(ModBlocks.MANA_REFINERY));
        this.slot = helper.getSlotDrawable();
    }

    @Override
    public String getUid() {
        return UID;
    }

    @Override
    public String getTitle() {
        return I18n.format("jei.kanake.mana_refinery");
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
                          @Nonnull ManaRefineryRecipeWrapper wrapper,
                          @Nonnull IIngredients ingredients) {
        IGuiItemStackGroup stacks = layout.getItemStacks();

        stacks.init(0, true, 20, 21);
        stacks.setBackground(0, this.slot);
        stacks.set(0, wrapper.getInputStacks());

        List<ItemStack> outputs = wrapper.getOutputStacks();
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
