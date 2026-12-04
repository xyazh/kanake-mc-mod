package com.xyazh.kanake.recipes.ingredient;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Matches one item id while ignoring metadata/damage and NBT. This is used for
 * mana containers, whose item damage and NBT represent their stored mana.
 */
public final class IgnoreNbtIngredient extends Ingredient {
    private final Item item;

    public IgnoreNbtIngredient(@Nonnull Item item) {
        super(new ItemStack(item));
        this.item = item;
    }

    @Override
    public boolean apply(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() == this.item;
    }

    @Nonnull
    @Override
    public ItemStack[] getMatchingStacks() {
        return new ItemStack[]{new ItemStack(this.item)};
    }
}
