package com.xyazh.kanake.block.blocks.refinery;

import com.xyazh.kanake.block.blocks.TileManaStorageBase;
import com.xyazh.kanake.common.ConfigLoader;
import com.xyazh.kanake.recipes.refinery.ManaRefineryRecipe;
import com.xyazh.kanake.recipes.refinery.ManaRefineryRecipeManager;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The mana refinery. It has one input slot and nine output slots. A recipe's
 * third field is its total mana cost. By default the machine spends one mana
 * per tick, so the cost is also the number of productive ticks; the rate and
 * the internal buffer are configurable.
 *
 * <p>Input is not consumed until the run finishes, and the input slot is
 * locked while the run is active. If mana runs out or the output is full, the
 * run pauses instead of destroying the input.</p>
 */
public class TileManaRefinery extends TileManaStorageBase {
    public static final double MAX_MANA = 200.0D;
    public static final double MANA_PER_TICK = 1.0D;
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOTS = 9;
    public static final int INVENTORY_SIZE = OUTPUT_SLOTS + 1;

    private final NonNullList<ItemStack> itemStacks =
            NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private final IItemHandler itemHandler = new RefineryItemHandler();
    private int progress = 0;
    @Nullable
    private ManaRefineryRecipe recipe = null;

    public TileManaRefinery() {
        super();
        this.maxManaStored = ConfigLoader.refineryMaxMana;
    }

    private static double manaPerTick() {
        return Math.max(0.0001D, ConfigLoader.refineryManaPerTick);
    }

    private static int getDurationTicks(@Nonnull ManaRefineryRecipe recipe) {
        long ticks = (long) Math.ceil(recipe.getEnergyCost() / manaPerTick());
        return ticks > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) ticks;
    }

    /**
     * The input/output items float above the block. Without an expanded render
     * box the TESR is frustum-culled as soon as the block itself leaves the
     * view, which made the floating items disappear intermittently.
     */
    @Nonnull
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(
                this.pos.getX() - 0.5D,
                this.pos.getY(),
                this.pos.getZ() - 0.5D,
                this.pos.getX() + 1.5D,
                this.pos.getY() + 2.0D,
                this.pos.getZ() + 1.5D);
    }

    public int getProgress() {
        return this.progress;
    }

    public boolean isWorking() {
        return this.progress > 0;
    }

    @Nonnull
    public ItemStack getInput() {
        return this.itemStacks.get(INPUT_SLOT);
    }

    /** Client renderer view of the input first, then non-empty outputs. */
    @Nonnull
    public List<ItemStack> getDisplayItems() {
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack stack : this.itemStacks) {
            if (!stack.isEmpty()) {
                items.add(stack.copy());
            }
        }
        return items;
    }

    /**
     * Inserts part of a held stack. The input slot accepts stack sizes because
     * recipes may require two or four items.
     *
     * @return number of items inserted
     */
    public int insertInput(@Nonnull ItemStack stack) {
        if (stack.isEmpty() || this.world == null || this.world.isRemote) {
            return 0;
        }

        ItemStack current = this.itemStacks.get(INPUT_SLOT);
        // A running recipe locks the input's identity, but additional stacks
        // of the same item are allowed so a hopper can keep it supplied.
        if (this.progress > 0 && current.isEmpty()) {
            return 0;
        }
        if (!current.isEmpty() && !sameItem(current, stack)) {
            return 0;
        }

        int limit = Math.min(this.getInventoryStackLimit(), stack.getMaxStackSize());
        int room = limit - (current.isEmpty() ? 0 : current.getCount());
        if (room <= 0) {
            return 0;
        }
        int inserted = Math.min(room, stack.getCount());
        if (inserted <= 0) {
            return 0;
        }

        if (current.isEmpty()) {
            ItemStack input = stack.copy();
            input.setCount(inserted);
            this.itemStacks.set(INPUT_SLOT, input);
        } else {
            current.grow(inserted);
        }
        this.markDirty();
        this.sync();
        return inserted;
    }

    @Nonnull
    public ItemStack takeOutput() {
        for (int slot = INPUT_SLOT + 1; slot < INVENTORY_SIZE; ++slot) {
            ItemStack stack = this.itemStacks.get(slot);
            if (!stack.isEmpty()) {
                this.itemStacks.set(slot, ItemStack.EMPTY);
                this.markDirty();
                this.sync();
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Nonnull
    public ItemStack takeInput() {
        ItemStack stack = this.itemStacks.get(INPUT_SLOT);
        if (!stack.isEmpty()) {
            this.itemStacks.set(INPUT_SLOT, ItemStack.EMPTY);
            // A player taking the input aborts the active run. This is the
            // only input-extraction path; logistics extraction is disabled in
            // canExtractItem/decrStackSize/removeStackFromSlot.
            this.progress = 0;
            this.recipe = null;
            this.markDirty();
            this.sync();
        }
        return stack;
    }
    @Override
    public void update() {
        super.update();
        if (this.world == null || this.world.isRemote) {
            return;
        }

        ItemStack input = this.itemStacks.get(INPUT_SLOT);
        if (input.isEmpty()) {
            this.resetRun();
            return;
        }

        if (this.recipe == null) {
            this.recipe = ManaRefineryRecipeManager.findRecipe(input);
            if (this.recipe == null) {
                this.progress = 0;
                return;
            }
        }

        if (!this.recipe.matches(input)) {
            this.resetRun();
            return;
        }

        List<ItemStack> outputs = this.recipe.createOutputs();
        if (this.progress == 0 && !this.canStoreAll(outputs)) {
            return;
        }

        int duration = getDurationTicks(this.recipe);
        // A finished recipe waits here when its output could not be inserted.
        if (this.progress >= duration) {
            this.finishRun();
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

        ++this.progress;
        this.markDirty();
        if (this.progress >= duration) {
            this.finishRun();
        }
    }

    private void finishRun() {
        if (this.recipe == null) {
            this.resetRun();
            return;
        }
        List<ItemStack> outputs = this.recipe.createOutputs();
        if (!this.canStoreAll(outputs)) {
            return;
        }

        ItemStack input = this.itemStacks.get(INPUT_SLOT);
        int consume = this.recipe.getInputCount();
        if (input.isEmpty() || !this.recipe.matches(input)
                || input.getCount() < consume) {
            this.resetRun();
            return;
        }

        input.shrink(consume);
        if (input.isEmpty()) {
            this.itemStacks.set(INPUT_SLOT, ItemStack.EMPTY);
        }
        for (ItemStack output : outputs) {
            this.addOutput(output);
        }
        this.progress = 0;
        this.recipe = null;
        this.markDirty();
        this.sync();
    }

    private void resetRun() {
        if (this.progress == 0 && this.recipe == null) {
            return;
        }
        this.progress = 0;
        this.recipe = null;
        this.markDirty();
        this.sync();
    }

    /**
     * Simulates all products together so two outputs cannot both claim the
     * same empty output slot.
     */
    private boolean canStoreAll(@Nonnull List<ItemStack> outputs) {
        List<ItemStack> simulated = new ArrayList<>();
        for (int slot = INPUT_SLOT + 1; slot < INVENTORY_SIZE; ++slot) {
            simulated.add(this.itemStacks.get(slot).copy());
        }
        for (ItemStack output : outputs) {
            if (!simulateInsert(simulated, output)) {
                return false;
            }
        }
        return true;
    }

    private boolean simulateInsert(@Nonnull List<ItemStack> slots,
                                   @Nonnull ItemStack output) {
        ItemStack remaining = output.copy();
        int maxStack = Math.min(64, output.getMaxStackSize());
        for (int slot = 0; slot < slots.size() && !remaining.isEmpty(); ++slot) {
            ItemStack existing = slots.get(slot);
            if (existing.isEmpty()) {
                int move = Math.min(maxStack, remaining.getCount());
                ItemStack inserted = remaining.copy();
                inserted.setCount(move);
                slots.set(slot, inserted);
                remaining.shrink(move);
            } else if (sameItem(existing, remaining)) {
                int room = Math.min(64, existing.getMaxStackSize())
                        - existing.getCount();
                if (room > 0) {
                    int move = Math.min(room, remaining.getCount());
                    existing.grow(move);
                    remaining.shrink(move);
                }
            }
        }
        return remaining.isEmpty();
    }

    private void addOutput(@Nonnull ItemStack output) {
        ItemStack remaining = output.copy();
        int maxStack = Math.min(64, output.getMaxStackSize());
        for (int slot = INPUT_SLOT + 1; slot < INVENTORY_SIZE
                && !remaining.isEmpty(); ++slot) {
            ItemStack existing = this.itemStacks.get(slot);
            if (existing.isEmpty()) {
                int move = Math.min(maxStack, remaining.getCount());
                ItemStack inserted = remaining.copy();
                inserted.setCount(move);
                this.itemStacks.set(slot, inserted);
                remaining.shrink(move);
            } else if (sameItem(existing, remaining)) {
                int room = Math.min(64, existing.getMaxStackSize())
                        - existing.getCount();
                if (room > 0) {
                    int move = Math.min(room, remaining.getCount());
                    existing.grow(move);
                    remaining.shrink(move);
                }
            }
        }
    }

    private static boolean sameItem(@Nonnull ItemStack first, @Nonnull ItemStack second) {
        return ItemStack.areItemsEqual(first, second)
                && ItemStack.areItemStackTagsEqual(first, second);
    }

    private void sync() {
        if (this.world != null && !this.world.isRemote) {
            this.setShouldSync();
            IBlockState state = this.world.getBlockState(this.pos);
            this.world.notifyBlockUpdate(this.pos, state, state, 2);
        }
    }

    public void dropContents(@Nonnull World world, @Nonnull BlockPos pos) {
        if (world.isRemote) {
            return;
        }
        for (ItemStack stack : this.itemStacks) {
            if (!stack.isEmpty()) {
                EntityItem entityItem = new EntityItem(world,
                        pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        stack.copy());
                world.spawnEntity(entityItem);
            }
        }
        for (int i = 0; i < INVENTORY_SIZE; ++i) {
            this.itemStacks.set(i, ItemStack.EMPTY);
        }
        this.progress = 0;
        this.recipe = null;
        this.markDirty();
    }

    @Override
    public int getSizeInventory() {
        return INVENTORY_SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.itemStacks) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Nonnull
    @Override
    public ItemStack getStackInSlot(int index) {
        return index >= 0 && index < INVENTORY_SIZE
                ? this.itemStacks.get(index) : ItemStack.EMPTY;
    }

    @Nonnull
    @Override
    public ItemStack decrStackSize(int index, int count) {
        // Logistics must never pull from the input slot. Only the player's
        // explicit takeInput() path may remove it.
        if (index <= INPUT_SLOT || index >= INVENTORY_SIZE || count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = this.itemStacks.get(index);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (stack.getCount() <= count) {
            this.itemStacks.set(index, ItemStack.EMPTY);
            this.markDirty();
            this.sync();
            return stack;
        }
        ItemStack result = stack.copy();
        result.setCount(count);
        stack.shrink(count);
        this.markDirty();
        this.sync();
        return result;
    }

    @Nonnull
    @Override
    public ItemStack removeStackFromSlot(int index) {
        // See decrStackSize: the input is player-only and must not be pulled
        // by hoppers or other logistics blocks.
        if (index <= INPUT_SLOT || index >= INVENTORY_SIZE) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = this.itemStacks.get(index);
        this.itemStacks.set(index, ItemStack.EMPTY);
        if (!stack.isEmpty()) {
            this.markDirty();
            this.sync();
        }
        return stack;
    }

    @Override
    public void setInventorySlotContents(int index, @Nonnull ItemStack stack) {
        if (index < 0 || index >= INVENTORY_SIZE) {
            return;
        }
        if (index == INPUT_SLOT) {
            ItemStack current = this.itemStacks.get(INPUT_SLOT);
            if (stack.isEmpty()) {
                if (this.progress > 0) {
                    return;
                }
                this.itemStacks.set(index, ItemStack.EMPTY);
            } else if (current.isEmpty()) {
                if (this.progress > 0) {
                    return;
                }
                ItemStack copy = stack.copy();
                int limit = Math.min(this.getInventoryStackLimit(),
                        copy.getMaxStackSize());
                if (copy.getCount() > limit) {
                    copy.setCount(limit);
                }
                this.itemStacks.set(index, copy);
            } else if (sameItem(current, stack)) {
                // Replace rather than grow. Vanilla TileEntityHopper merges
                // into the destination stack first and then calls this setter
                // with the already-grown stack; growing here would duplicate
                // input every transfer and cause extra recipe executions.
                ItemStack copy = stack.copy();
                int limit = Math.min(this.getInventoryStackLimit(),
                        copy.getMaxStackSize());
                if (copy.getCount() > limit) {
                    copy.setCount(limit);
                }
                this.itemStacks.set(index, copy);
            } else {
                return;
            }
        } else {
            // Keep this setter usable for vanilla's failed-hopper-pull restore:
            // pullItemFromSlot() calls it with the extracted stack when the
            // destination could not accept it. Normal insertion is still
            // rejected by canInsertItem() for output slots.
            ItemStack copy = stack.copy();
            int limit = Math.min(this.getInventoryStackLimit(), copy.getMaxStackSize());
            if (copy.getCount() > limit) {
                copy.setCount(limit);
            }
            this.itemStacks.set(index, copy);
        }
        this.markDirty();
        this.sync();
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUsableByPlayer(@Nonnull EntityPlayer player) {
        return this.world != null
                && this.world.getTileEntity(this.pos) == this
                && player.getDistanceSq(this.pos.getX() + 0.5D,
                this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clear() {
        for (int i = 0; i < INVENTORY_SIZE; ++i) {
            this.itemStacks.set(i, ItemStack.EMPTY);
        }
        this.progress = 0;
        this.recipe = null;
        this.markDirty();
    }

    @Nonnull
    @Override
    public String getName() {
        return "container.mana_refinery";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Nonnull
    @Override
    public int[] getSlotsForFace(@Nonnull EnumFacing side) {
        int[] slots = new int[INVENTORY_SIZE];
        for (int i = 0; i < INVENTORY_SIZE; ++i) {
            slots[i] = i;
        }
        return slots;
    }

    @Override
    public boolean canInsertItem(int index, @Nonnull ItemStack stack,
                                 @Nonnull EnumFacing direction) {
        if (index != INPUT_SLOT || stack.isEmpty()) {
            return false;
        }
        ItemStack current = this.itemStacks.get(INPUT_SLOT);
        if (current.isEmpty()) {
            return this.progress == 0;
        }
        if (!sameItem(current, stack)) {
            return false;
        }
        return current.getCount() < Math.min(this.getInventoryStackLimit(),
                current.getMaxStackSize());
    }

    @Override
    public boolean canExtractItem(int index, @Nonnull ItemStack stack,
                                  @Nonnull EnumFacing direction) {
        return index > INPUT_SLOT;
    }

    @Override
    public boolean isItemValidForSlot(int index, @Nonnull ItemStack stack) {
        if (index != INPUT_SLOT || stack.isEmpty()) {
            return false;
        }
        ItemStack current = this.itemStacks.get(INPUT_SLOT);
        if (current.isEmpty()) {
            return this.progress == 0;
        }
        return sameItem(current, stack)
                && current.getCount() < Math.min(this.getInventoryStackLimit(),
                current.getMaxStackSize());
    }


    @Override
    public boolean hasCapability(@Nonnull Capability<?> capability,
                                 @Nullable EnumFacing facing) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
                || super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability,
                               @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.itemHandler);
        }
        return super.getCapability(capability, facing);
    }

    /**
     * Capability view used by Forge's hopper hooks and by item pipes. It keeps
     * the same rules as the IInventory methods: input slot insert-only, output
     * slots extract-only, with same-item insertion allowed during a run.
     */
    private final class RefineryItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return INVENTORY_SIZE;
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {
            return TileManaRefinery.this.getStackInSlot(slot);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack,
                                    boolean simulate) {
            if (slot != INPUT_SLOT || stack.isEmpty()) {
                return stack;
            }
            ItemStack current = TileManaRefinery.this.itemStacks.get(INPUT_SLOT);
            if (TileManaRefinery.this.progress > 0 && current.isEmpty()) {
                return stack;
            }
            if (!current.isEmpty() && !sameItem(current, stack)) {
                return stack;
            }
            int limit = Math.min(TileManaRefinery.this.getInventoryStackLimit(),
                    stack.getMaxStackSize());
            int room = limit - (current.isEmpty() ? 0 : current.getCount());
            if (room <= 0) {
                return stack;
            }
            int moved = Math.min(room, stack.getCount());
            if (!simulate) {
                if (current.isEmpty()) {
                    ItemStack input = stack.copy();
                    input.setCount(moved);
                    TileManaRefinery.this.itemStacks.set(INPUT_SLOT, input);
                } else {
                    current.grow(moved);
                }
                TileManaRefinery.this.markDirty();
                TileManaRefinery.this.sync();
            }
            ItemStack remainder = stack.copy();
            remainder.shrink(moved);
            return remainder;
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot <= INPUT_SLOT || slot >= INVENTORY_SIZE || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack current = TileManaRefinery.this.itemStacks.get(slot);
            if (current.isEmpty()) {
                return ItemStack.EMPTY;
            }
            int moved = Math.min(amount, current.getCount());
            ItemStack result = current.copy();
            result.setCount(moved);
            if (!simulate) {
                current.shrink(moved);
                if (current.isEmpty()) {
                    TileManaRefinery.this.itemStacks.set(slot, ItemStack.EMPTY);
                }
                TileManaRefinery.this.markDirty();
                TileManaRefinery.this.sync();
            }
            return result;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            if (slot != INPUT_SLOT || stack.isEmpty()) {
                return false;
            }
            ItemStack current = TileManaRefinery.this.itemStacks.get(INPUT_SLOT);
            if (current.isEmpty()) {
                return TileManaRefinery.this.progress == 0;
            }
            if (!sameItem(current, stack)) {
                return false;
            }
            return current.getCount() < Math.min(
                    TileManaRefinery.this.getInventoryStackLimit(),
                    current.getMaxStackSize());
        }
    }


    @Override
    public void readFromNBT(@Nonnull NBTTagCompound compound) {
        super.readFromNBT(compound);
        for (int i = 0; i < INVENTORY_SIZE; ++i) {
            this.itemStacks.set(i, ItemStack.EMPTY);
        }
        ItemStackHelper.loadAllItems(compound, this.itemStacks);
        this.progress = Math.max(0, compound.getInteger("progress"));
        this.recipe = null;
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(@Nonnull NBTTagCompound compound) {
        super.writeToNBT(compound);
        ItemStackHelper.saveAllItems(compound, this.itemStacks);
        compound.setInteger("progress", this.progress);
        return compound;
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 1,
                this.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        if (pkt.getNbtCompound() != null) {
            this.readFromNBT(pkt.getNbtCompound());
        }
    }
}

