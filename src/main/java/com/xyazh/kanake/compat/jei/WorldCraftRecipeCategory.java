package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.item.ModItems;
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
 * JEI category for the two altar-core drop recipes.
 */
public class WorldCraftRecipeCategory extends BlankRecipeCategory<WorldCraftRecipeWrapper> {
    public static final String UID = "kanake.world_craft";

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;

    public WorldCraftRecipeCategory(@Nonnull IGuiHelper helper) {
        this.background = helper.createBlankDrawable(160, 80);
        this.icon = helper.createDrawableIngredient(new ItemStack(ModItems.PRAISE_ALTAR_SP));
        this.slot = helper.getSlotDrawable();
    }

    @Override
    public String getUid() {
        return UID;
    }

    @Override
    public String getTitle() {
        return I18n.format("jei.kanake.world_craft");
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
                          @Nonnull WorldCraftRecipeWrapper wrapper,
                          @Nonnull IIngredients ingredients) {
        IGuiItemStackGroup stacks = layout.getItemStacks();
        List<ItemStack> inputs = wrapper.getRecipe().getDisplayInputs();
        for (int i = 0; i < 9; ++i) {
            int x = 8 + (i % 3) * 18;
            int y = 8 + (i / 3) * 18;
            stacks.init(i, true, x, y);
            stacks.setBackground(i, this.slot);
            if (i < inputs.size()) {
                stacks.set(i, inputs.get(i));
            }
        }
        stacks.init(9, false, 118, 26);
        stacks.setBackground(9, this.slot);
        stacks.set(9, wrapper.getRecipe().getOutput());
    }
}
