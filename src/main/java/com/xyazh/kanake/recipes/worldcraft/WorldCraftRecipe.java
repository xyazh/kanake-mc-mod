package com.xyazh.kanake.recipes.worldcraft;

import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One altar-core world-crafting recipe. The core itself is dropped separately
 * by {@code EntityAltarCoreItem}; the material list is everything else that
 * must be dropped at the same spot.
 */
public final class WorldCraftRecipe {
    private final ItemStack core;
    private final ItemStack output;
    private final List<ItemStack> materials;

    public WorldCraftRecipe(@Nonnull ItemStack core, @Nonnull ItemStack output,
                            @Nonnull List<ItemStack> materials) {
        this.core = core.copy();
        this.core.setCount(1);
        this.output = output.copy();
        this.output.setCount(1);
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack stack : materials) {
            if (stack != null && !stack.isEmpty()) {
                copy.add(stack.copy());
            }
        }
        this.materials = Collections.unmodifiableList(copy);
    }

    @Nonnull
    public ItemStack getCore() {
        return this.core.copy();
    }

    @Nonnull
    public ItemStack getOutput() {
        return this.output.copy();
    }

    @Nonnull
    public List<ItemStack> getMaterials() {
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack stack : this.materials) {
            copy.add(stack.copy());
        }
        return copy;
    }

    /** Inputs used by JEI: the core plus every required material type. */
    @Nonnull
    public List<ItemStack> getDisplayInputs() {
        List<ItemStack> inputs = new ArrayList<>();
        inputs.add(this.getCore());
        inputs.addAll(this.getMaterials());
        return inputs;
    }

    public boolean matchesCore(@Nonnull ItemStack stack) {
        return !stack.isEmpty() && ItemStack.areItemsEqual(this.core, stack);
    }

    public static boolean sameItem(@Nonnull ItemStack left, @Nonnull ItemStack right) {
        return !left.isEmpty() && !right.isEmpty()
                && ItemStack.areItemsEqual(left, right);
    }
}
