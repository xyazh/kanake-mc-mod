package com.xyazh.kanake.block.blocks.plantaccelerator;

import com.xyazh.kanake.block.blocks.BlockCropsBase;
import com.xyazh.kanake.block.blocks.TileManaStorageBase;
import com.xyazh.kanake.common.ConfigLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.IGrowable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * Crop accelerator.
 *
 * <p>The block stores 200 mana and supports a crop directly above it. While
 * enabled (no redstone signal), it spends 5 mana every tick and invokes the
 * crop's normal
 * {@link Block#updateTick(net.minecraft.world.World, BlockPos, IBlockState,
 * java.util.Random)} method once every 10 seconds (200 ticks). A mature crop
 * is harvested, its block is reset to the initial growth stage, and the drops
 * are inserted into adjacent inventories. Any remaining drops are ejected into
 * the world.</p>
 */
public class TilePlantAccelerator extends TileManaStorageBase {
    public static final double MAX_MANA = 200.0D;
    /**
     * 10 seconds at 20 TPS.
     */
    public static final int GROWTH_INTERVAL = 20;
    public static final double MANA_PER_TICK = 2.0D;

    private boolean working = false;
    private int growthTimer = GROWTH_INTERVAL;

    public TilePlantAccelerator() {
        super();
        this.maxManaStored = ConfigLoader.plantAcceleratorMaxMana;
    }

    private static double manaPerTick() {
        return Math.max(0.0001D, ConfigLoader.plantAcceleratorManaPerTick);
    }

    public boolean isWorking() {
        return this.working;
    }

    public boolean isPowered() {
        return this.world != null
                && (this.world.isBlockPowered(this.pos)
                || this.world.isBlockIndirectlyGettingPowered(this.pos) > 0);
    }

    @Override
    public void update() {
        super.update();
        if (this.world == null || this.world.isRemote) {
            return;
        }

        boolean wasWorking = this.working;
        this.working = false;
        if (!this.isPowered()) {
            this.tickCrop();
        }
        if (this.working != wasWorking) {
            this.markDirty();
            this.setShouldSync();
        }
    }

    private void tickCrop() {
        BlockPos cropPos = this.pos.up();
        IBlockState cropState = this.world.getBlockState(cropPos);
        Block cropBlock = cropState.getBlock();
        // BlockNetherWart is not an IGrowable in 1.12.2; handle its AGE
        // property explicitly below.
        boolean netherWart = cropBlock instanceof BlockNetherWart;
        if (!netherWart && !(cropBlock instanceof IGrowable)) {
            return;
        }
        double manaCost = manaPerTick();
        if (this.manaStored < manaCost) {
            return;
        }
        double extracted = this.extractMana(manaCost);
        if (extracted < manaCost) {
            return;
        }
        this.working = true;
        if (this.isMature(cropBlock, cropState, cropPos)) {
            this.harvest(cropPos, cropState);
            return;
        }
        if (this.growthTimer > 0) {
            --this.growthTimer;
            if (this.growthTimer > 0) {
                return;
            }
        }
        if (netherWart) {
            this.growNetherWart(cropPos, cropState);
            this.growthTimer = GROWTH_INTERVAL;
            this.markDirty();
            this.setShouldSync();
            return;
        }
        IGrowable growable = (IGrowable) cropBlock;
        if (!growable.canGrow(this.world, cropPos, cropState, false)) {
            return;
        }
        growable.grow(this.world, this.world.rand, cropPos, cropState);
        this.growthTimer = GROWTH_INTERVAL;
        this.markDirty();
        this.setShouldSync();
    }

    private boolean isMature(Block cropBlock, IBlockState cropState, BlockPos cropPos) {
        if (cropBlock instanceof BlockNetherWart) {
            return cropState.getValue(BlockNetherWart.AGE).intValue() >= 3;
        }
        if (cropBlock instanceof BlockCrops) {
            return ((BlockCrops) cropBlock).isMaxAge(cropState);
        }
        if (cropBlock instanceof IGrowable) {
            return !((IGrowable) cropBlock).canGrow(
                    this.world, cropPos, cropState, false);
        }
        return false;
    }

    private void growNetherWart(BlockPos cropPos, IBlockState cropState) {
        int age = cropState.getValue(BlockNetherWart.AGE).intValue();
        if (age >= 3) {
            return;
        }
        if (!ForgeHooks.onCropsGrowPre(this.world, cropPos, cropState, true)) {
            return;
        }
        IBlockState grown = cropState.withProperty(
                BlockNetherWart.AGE, Integer.valueOf(age + 1));
        this.world.setBlockState(cropPos, grown, 2);
        ForgeHooks.onCropsGrowPost(
                this.world, cropPos, cropState, this.world.getBlockState(cropPos));
    }

    private void harvest(BlockPos cropPos, IBlockState cropState) {
        Block cropBlock = cropState.getBlock();
        List<ItemStack> drops = cropBlock.getDrops(
                this.world, cropPos, cropState, 0);
        IBlockState resetState = cropBlock instanceof BlockCrops
                ? ((BlockCrops) cropBlock).withAge(0)
                : cropBlock.getDefaultState();
        this.world.setBlockState(cropPos, resetState, 3);
        this.outputDrops(drops);
        this.growthTimer = GROWTH_INTERVAL;

        this.working = true;
        this.markDirty();
        this.setShouldSync();
    }

    private void outputDrops(@Nonnull List<ItemStack> drops) {
        List<ItemStack> remaining = new ArrayList<>();
        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) {
                remaining.add(drop.copy());
            }
        }
        if (remaining.isEmpty()) {
            return;
        }

        for (EnumFacing facing : EnumFacing.values()) {
            if (remaining.isEmpty()) {
                break;
            }
            if (facing == EnumFacing.UP) {
                continue;
            }
            TileEntity tileEntity = this.world.getTileEntity(this.pos.offset(facing));
            if (tileEntity == null) {
                continue;
            }
            for (int i = 0; i < remaining.size(); ) {
                ItemStack rest = this.insertInto(tileEntity, facing, remaining.get(i));
                if (rest.isEmpty()) {
                    remaining.remove(i);
                } else {
                    remaining.set(i, rest);
                    ++i;
                }
            }
        }

        for (ItemStack stack : remaining) {
            this.dropStack(stack);
        }
    }

    private ItemStack insertInto(TileEntity target, EnumFacing side, ItemStack stack) {
        IItemHandler handler = target.getCapability(
                CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,
                side.getOpposite());
        if (handler == null) {
            handler = target.getCapability(
                    CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        }
        if (handler != null) {
            return ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false);
        }
        if (target instanceof IInventory) {
            return this.insertIntoInventory((IInventory) target, stack);
        }
        return stack;
    }

    /**
     * IInventory fallback for vanilla chests and other non-capability
     * containers. It first tops up matching stacks, then fills empty slots.
     */
    private ItemStack insertIntoInventory(IInventory inventory, ItemStack stack) {
        ItemStack remaining = stack.copy();
        int limit = Math.min(inventory.getInventoryStackLimit(),
                remaining.getMaxStackSize());

        for (int slot = 0; slot < inventory.getSizeInventory()
                && !remaining.isEmpty(); ++slot) {
            if (!inventory.isItemValidForSlot(slot, remaining)) {
                continue;
            }
            ItemStack existing = inventory.getStackInSlot(slot);
            if (existing == null) {
                existing = ItemStack.EMPTY;
            }
            if (existing.isEmpty() || !sameItem(existing, remaining)) {
                continue;
            }
            int room = Math.min(limit, existing.getMaxStackSize())
                    - existing.getCount();
            if (room <= 0) {
                continue;
            }
            int move = Math.min(room, remaining.getCount());
            existing.grow(move);
            inventory.setInventorySlotContents(slot, existing);
            remaining.shrink(move);
        }

        for (int slot = 0; slot < inventory.getSizeInventory()
                && !remaining.isEmpty(); ++slot) {
            ItemStack existing = inventory.getStackInSlot(slot);
            if (!inventory.isItemValidForSlot(slot, remaining)
                    || (existing != null && !existing.isEmpty())) {
                continue;
            }
            int move = Math.min(limit, remaining.getCount());
            ItemStack inserted = remaining.copy();
            inserted.setCount(move);
            inventory.setInventorySlotContents(slot, inserted);
            remaining.shrink(move);
        }

        if (remaining.getCount() != stack.getCount()) {
            inventory.markDirty();
        }
        return remaining;
    }

    private static boolean sameItem(ItemStack first, ItemStack second) {
        return ItemStack.areItemsEqual(first, second)
                && ItemStack.areItemStackTagsEqual(first, second);
    }

    private void dropStack(ItemStack stack) {
        EntityItem entityItem = new EntityItem(this.world,
                this.pos.getX() + 0.5D,
                this.pos.getY() + 1.0D,
                this.pos.getZ() + 0.5D,
                stack.copy());
        entityItem.motionX = (this.world.rand.nextDouble() - 0.5D) * 0.08D;
        entityItem.motionY = 0.12D + this.world.rand.nextDouble() * 0.08D;
        entityItem.motionZ = (this.world.rand.nextDouble() - 0.5D) * 0.08D;
        entityItem.setDefaultPickupDelay();
        this.world.spawnEntity(entityItem);
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.working = compound.getBoolean("working");
        this.growthTimer = compound.getInteger("growthTimer");
        if (this.growthTimer < 0 || this.growthTimer > GROWTH_INTERVAL) {
            this.growthTimer = GROWTH_INTERVAL;
        }
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(@Nonnull NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setBoolean("working", this.working);
        compound.setInteger("growthTimer", this.growthTimer);
        return compound;
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 1,
                this.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void onDataPacket(@Nonnull NetworkManager manager,
                             @Nonnull SPacketUpdateTileEntity packet) {
        this.readFromNBT(packet.getNbtCompound());
    }
}
