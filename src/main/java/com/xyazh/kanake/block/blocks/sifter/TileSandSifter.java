package com.xyazh.kanake.block.blocks.sifter;

import com.xyazh.kanake.block.blocks.TileBase;
import com.xyazh.kanake.recipes.sifter.SifterRecipeManager;
import net.minecraft.block.material.Material;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.InvWrapper;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * Sand sifter logic.
 *
 * <p>The machine needs a water block directly above it and at least one
 * adjacent inventory. Every 200 ticks it rolls every configured product line
 * independently. Products are inserted into adjacent containers; if all
 * containers are full, the remainder stays in this tile and is retried on the
 * next tick instead of being dropped into the world.</p>
 */
public class TileSandSifter extends TileBase implements ITickable {
    /** Ten seconds at 20 TPS. */
    public static final int SIFT_INTERVAL = 200;

    private static final EnumFacing[] OUTPUT_SIDES = {
            EnumFacing.NORTH,
            EnumFacing.SOUTH,
            EnumFacing.WEST,
            EnumFacing.EAST,
            EnumFacing.DOWN
    };

    private boolean working = false;
    private int progress = 0;
    private final List<ItemStack> pendingOutputs = new ArrayList<>();

    public TileSandSifter() {
        super();
    }

    public boolean isWorking() {
        return this.working;
    }

    public boolean isWaterAbove() {
        return this.world != null
                && this.world.getBlockState(this.pos.up()).getMaterial() == Material.WATER;
    }

    /**
     * Returns true when at least one neighbour exposes an item inventory. The
     * water block above the machine is not considered an output side.
     */
    public boolean hasOutputContainer() {
        if (this.world == null) {
            return false;
        }
        for (EnumFacing side : OUTPUT_SIDES) {
            TileEntity target = this.world.getTileEntity(this.pos.offset(side));
            if (target == null) {
                continue;
            }
            IItemHandler handler = target.getCapability(
                    CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,
                    side.getOpposite());
            if (handler == null) {
                handler = target.getCapability(
                        CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
            }
            if (handler != null && handler.getSlots() > 0) {
                return true;
            }
            if (target instanceof IInventory
                    && ((IInventory) target).getSizeInventory() > 0) {
                return true;
            }
        }
        return false;
    }


    @Override
    public void update() {
        if (this.world == null || this.world.isRemote) {
            return;
        }

        boolean valid = this.isWaterAbove() && this.hasOutputContainer();
        boolean wasWorking = this.working;
        if (!valid) {
            if (this.working || this.progress != 0) {
                this.working = false;
                this.progress = 0;
                this.markDirty();
            }
            return;
        }

        this.working = true;
        this.drainPendingOutputs();

        // Start a fresh cycle only when the machine has just become valid.
        // This prevents a roll from happening immediately when water or a
        // container is placed.
        if (!wasWorking) {
            this.progress = SIFT_INTERVAL;
            this.markDirty();
            return;
        }

        if (this.progress > 0) {
            --this.progress;
        }
        if (this.progress <= 0) {
            this.rollAndInsert();
            this.progress = SIFT_INTERVAL;
            this.markDirty();
        } else if (this.progress % 20 == 0) {
            // Keep a coarse persistence checkpoint without writing NBT every tick.
            this.markDirty();
        }
    }

    private void rollAndInsert() {
        List<ItemStack> rolled = SifterRecipeManager.roll(this.world.rand);
        if (rolled.isEmpty()) {
            return;
        }
        List<ItemStack> leftover = this.insertOutputs(rolled);
        if (!leftover.isEmpty()) {
            this.pendingOutputs.addAll(leftover);
        }
    }

    private void drainPendingOutputs() {
        if (this.pendingOutputs.isEmpty()) {
            return;
        }
        int before = pendingItemCount();
        List<ItemStack> leftover = this.insertOutputs(this.pendingOutputs);
        this.pendingOutputs.clear();
        this.pendingOutputs.addAll(leftover);
        if (pendingItemCount() != before) {
            this.markDirty();
        }
    }

    private int pendingItemCount() {
        int count = 0;
        for (ItemStack stack : this.pendingOutputs) {
            count += stack.getCount();
        }
        return count;
    }

    @Nonnull
    private List<ItemStack> insertOutputs(@Nonnull List<ItemStack> stacks) {
        List<ItemStack> remaining = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack rest = stack.copy();
            for (EnumFacing side : OUTPUT_SIDES) {
                if (rest.isEmpty()) {
                    break;
                }
                TileEntity target = this.world.getTileEntity(this.pos.offset(side));
                if (target == null || target == this) {
                    continue;
                }
                rest = this.insertInto(target, side, rest);
            }
            if (!rest.isEmpty()) {
                remaining.add(rest);
            }
        }
        return remaining;
    }

    @Nonnull
    private ItemStack insertInto(@Nonnull TileEntity target, @Nonnull EnumFacing side,
                                 @Nonnull ItemStack stack) {
        IItemHandler handler = target.getCapability(
                CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,
                side.getOpposite());
        if (handler == null) {
            handler = target.getCapability(
                    CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        }
        if (handler != null) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(
                    handler, stack.copy(), false);
            if (rest.getCount() != stack.getCount()) {
                target.markDirty();
            }
            return rest;
        }
        if (target instanceof IInventory) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(
                    new InvWrapper((IInventory) target), stack.copy(), false);
            if (rest.getCount() != stack.getCount()) {
                target.markDirty();
            }
            return rest;
        }
        return stack;
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.working = compound.getBoolean("working");
        this.progress = compound.getInteger("progress");
        if (this.progress < 0 || this.progress > SIFT_INTERVAL) {
            this.progress = 0;
        }

        this.pendingOutputs.clear();
        NBTTagList list = compound.getTagList("pendingOutputs",
                net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); ++i) {
            ItemStack stack = new ItemStack(list.getCompoundTagAt(i));
            if (!stack.isEmpty()) {
                this.pendingOutputs.add(stack);
            }
        }
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(@Nonnull NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setBoolean("working", this.working);
        compound.setInteger("progress", this.progress);
        NBTTagList list = new NBTTagList();
        for (ItemStack stack : this.pendingOutputs) {
            if (!stack.isEmpty()) {
                list.appendTag(stack.writeToNBT(new NBTTagCompound()));
            }
        }
        compound.setTag("pendingOutputs", list);
        return compound;
    }
}
