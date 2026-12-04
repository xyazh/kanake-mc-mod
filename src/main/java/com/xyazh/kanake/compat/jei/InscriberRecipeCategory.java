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
import java.util.List;

/**
 * JEI category for magic-inscriber recipes.
 */
public class InscriberRecipeCategory extends BlankRecipeCategory<InscriberRecipeWrapper> {
    public static final String UID = "kanake.mana_inscriber";

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;

    public InscriberRecipeCategory(@Nonnull IGuiHelper helper) {
        this.background = helper.createBlankDrawable(190, 104);
        this.icon = helper.createDrawableIngredient(
                new ItemStack(ModBlocks.MANA_INSCRIBER));
        this.slot = helper.getSlotDrawable();
    }

    @Override
    public String getUid() {
        return UID;
    }

    @Override
    public String getTitle() {
        return I18n.format("jei.kanake.mana_inscriber");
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
    @SideOnly(Side.CLIENT)
    public void drawExtras(@Nonnull Minecraft minecraft) {
        minecraft.fontRenderer.drawString(
                I18n.format("jei.kanake.mana_inscriber.template"), 5, 18, 0x404040);
        minecraft.fontRenderer.drawString(
                I18n.format("jei.kanake.mana_inscriber.inputs"), 38, 0, 0x404040);
        minecraft.fontRenderer.drawString(
                I18n.format("jei.kanake.mana_inscriber.output"), 120, 18, 0x404040);
        minecraft.fontRenderer.drawString("->", 101, 35, 0x404040);
    }

    @Override
    public void setRecipe(@Nonnull IRecipeLayout layout,
                          @Nonnull InscriberRecipeWrapper wrapper,
                          @Nonnull IIngredients ingredients) {
        IGuiItemStackGroup stacks = layout.getItemStacks();
        int slotIndex = 0;

        // Template slot.
        stacks.init(slotIndex, true, 15, 30);
        stacks.setBackground(slotIndex, this.slot);
        stacks.set(slotIndex, wrapper.getTemplateStacks());
        ++slotIndex;

        // Input slots.
        List<List<ItemStack>> inputs = wrapper.getInputLists();
        for (int i = 0; i < inputs.size(); ++i) {
            int y = 12 + i * 18;
            stacks.init(slotIndex, true, 45, y);
            stacks.setBackground(slotIndex, this.slot);
            stacks.set(slotIndex, inputs.get(i));
            ++slotIndex;
        }

        // Output slot.
        stacks.init(slotIndex, false, 130, 30);
        stacks.setBackground(slotIndex, this.slot);
        stacks.set(slotIndex, wrapper.getOutputStacks());
    }
}