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
import net.minecraft.item.crafting.Ingredient;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.List;

/**
 * JEI category for the mono pedestal/table recipes.
 */
public class MonoRecipeCategory extends BlankRecipeCategory<MonoRecipeWrapper> {
    public static final String UID = "kanake.mono";
    private static final int INPUT_COLUMNS = 3;
    private static final int INPUT_ROWS = 4;
    private static final int MAX_INPUTS = INPUT_COLUMNS * INPUT_ROWS;
    private static final int OUTPUT_SLOT = MAX_INPUTS + 1;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;

    public MonoRecipeCategory(@Nonnull IGuiHelper helper) {
        this.background = helper.createBlankDrawable(190, 100);
        this.icon = helper.createDrawableIngredient(
                new ItemStack(ModBlocks.MONO));
        this.slot = helper.getSlotDrawable();
    }

    @Override
    public String getUid() {
        return UID;
    }

    @Override
    public String getTitle() {
        return I18n.format("jei.kanake.mono");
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
                          @Nonnull MonoRecipeWrapper wrapper,
                          @Nonnull IIngredients ingredients) {
        IGuiItemStackGroup stacks = layout.getItemStacks();

        Ingredient core = wrapper.getRecipe().getCoreItem();
        stacks.init(0, true, 10, 40);
        stacks.setBackground(0, this.slot);
        if (core != null) {
            stacks.set(0, Arrays.asList(core.getMatchingStacks()));
        }

        List<Ingredient> inputs = wrapper.getRecipe().getIngredients();
        int count = Math.min(inputs.size(), MAX_INPUTS);
        for (int i = 0; i < count; ++i) {
            int column = i % INPUT_COLUMNS;
            int row = i / INPUT_COLUMNS;
            int slot = i + 1;
            stacks.init(slot, true, 40 + column * 18, 20 + row * 18);
            stacks.setBackground(slot, this.slot);
            stacks.set(slot, Arrays.asList(inputs.get(i).getMatchingStacks()));
        }

        stacks.init(OUTPUT_SLOT, false, 160, 40);
        stacks.setBackground(OUTPUT_SLOT, this.slot);
        stacks.set(OUTPUT_SLOT, wrapper.getRecipe().getOutItem());
    }
}
