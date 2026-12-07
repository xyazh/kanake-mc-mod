package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.block.ModBlocks;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.BlankRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;

/**
 * JEI category for the sand-sifter probability table. Each page represents one
 * independently rolled product line.
 */
public class SifterRecipeCategory extends BlankRecipeCategory<SifterRecipeWrapper> {
    public static final String UID = "kanake.sand_sifter";

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;

    public SifterRecipeCategory(@Nonnull IGuiHelper helper) {
        this.background = helper.createBlankDrawable(160, 76);
        this.icon = helper.createDrawableIngredient(
                new ItemStack(ModBlocks.SAND_SIFTER));
        this.slot = helper.getSlotDrawable();
    }

    @Override
    public String getUid() {
        return UID;
    }

    @Override
    public String getTitle() {
        return I18n.format("jei.kanake.sand_sifter");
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

    @SideOnly(Side.CLIENT)
    @Override
    public void drawExtras(@Nonnull Minecraft minecraft) {
        minecraft.fontRenderer.drawString(
                I18n.format("jei.kanake.sand_sifter.water"),
                5, 48, 0x404040);
        minecraft.fontRenderer.drawString(
                I18n.format("jei.kanake.sand_sifter.container"),
                5, 60, 0x404040);
    }

    @Override
    public void setRecipe(@Nonnull IRecipeLayout layout,
                          @Nonnull SifterRecipeWrapper wrapper,
                          @Nonnull IIngredients ingredients) {
        IGuiItemStackGroup stacks = layout.getItemStacks();
        stacks.init(0, false, 64, 8);
        stacks.setBackground(0, this.slot);
        stacks.set(0, wrapper.getRecipe().createOutput());
    }
}
