package com.xyazh.kanake.block.blocks.analyzer;

import com.xyazh.kanake.block.blocks.TileManaStorageBase;
import com.xyazh.kanake.common.ConfigLoader;
import com.xyazh.kanake.recipes.analyzer.AnalyzerRecipe;
import com.xyazh.kanake.recipes.analyzer.AnalyzerRecipeManager;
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

import javax.annotation.Nonnull;
import java.util.List;

/**
 * The mana analyzer. It holds one input stack and up to nine output stacks.
 * A run costs 50 mana. By default the machine consumes 0.25 mana per tick, so
 * a run takes 200 ticks (10 seconds at 20 TPS). The consumption rate and the
 * internal buffer are configurable.
 */
public class TileManaAnalyzer extends TileManaStorageBase {
    public static final double MAX_MANA = 200.0D;
    public static final double MANA_PER_RUN = 50.0D;
    public static final int RUN_TICKS = 200;
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOTS = 9;
    public static final int INVENTORY_SIZE = OUTPUT_SLOTS + 1;

    private final NonNullList<ItemStack> itemStacks =
            NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private int progress = 0;

    public TileManaAnalyzer() {
        super();
        this.maxManaStored = ConfigLoader.analyzerMaxMana;
    }

    private static int runTicks() {
        long ticks = (long) Math.ceil(MANA_PER_RUN
                / Math.max(0.0001D, ConfigLoader.analyzerManaPerTick));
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

    public boolean isRunning() {
        return this.progress > 0;
    }

    public ItemStack getInput() {
        return this.itemStacks.get(INPUT_SLOT);
    }

    /** Client renderer view of the input first, then the output slots. */
    @Nonnull
    public List<ItemStack> getDisplayItems() {
        List<ItemStack> items = new java.util.ArrayList<>();
        for (ItemStack stack : this.itemStacks) {
            if (!stack.isEmpty()) {
                items.add(stack.copy());
            }
        }
        return items;
    }

    /**
     * Accepts one item from a player/hopper. The machine refuses changes while
     * a run is in progress so the active recipe cannot change halfway through.
     */
    public boolean insertInput(@Nonnull ItemStack stack) {
        if (stack.isEmpty() || this.progress > 0 || !this.isEmpty()) {
            return false;
        }
        ItemStack input = stack.copy();
        input.setCount(1);
        this.itemStacks.set(INPUT_SLOT, input);
        this.markDirty();
        this.sync();
        return true;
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
        if (this.progress > 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = this.itemStacks.get(INPUT_SLOT);
        if (!stack.isEmpty()) {
            this.itemStacks.set(INPUT_SLOT, ItemStack.EMPTY);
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

        if (this.progress > 0) {
            if (!this.canContinueRun()) {
                this.progress = 0;
                this.markDirty();
                return;
            }
            ++this.progress;
            if (this.progress >= runTicks()) {
                this.finishRun();
            }
            return;
        }

        if (this.manaStored < MANA_PER_RUN) {
            return;
        }
        ItemStack input = this.getInput();
        if (input.isEmpty()) {
            return;
        }
        AnalyzerRecipe recipe = AnalyzerRecipeManager.find(input);
        if (recipe == null || !this.canStore(recipe.getMaximumOutputs())) {
            return;
        }

        this.extractMana(MANA_PER_RUN);
        this.progress = 1;
        this.markDirty();
    }

    private boolean canContinueRun() {
        ItemStack input = this.getInput();
        return !input.isEmpty() && AnalyzerRecipeManager.find(input) != null;
    }

    private void finishRun() {
        ItemStack input = this.getInput();
        AnalyzerRecipe recipe = AnalyzerRecipeManager.find(input);
        this.progress = 0;
        if (recipe == null) {
            this.markDirty();
            return;
        }

        List<ItemStack> outputs = recipe.roll(this.world.rand);
        if (!this.canStore(outputs)) {
            // External code may have consumed output space while the run was
            // active. Keep the input for a later attempt instead of losing it.
            this.markDirty();
            return;
        }

        for (ItemStack output : outputs) {
            this.addOutput(output);
        }
        input.shrink(1);
        if (input.isEmpty()) {
            this.itemStacks.set(INPUT_SLOT, ItemStack.EMPTY);
        }
        this.markDirty();
        this.sync();
    }

    private boolean canStore(@Nonnull List<ItemStack> outputs) {
        ItemStack[] simulated = new ItemStack[OUTPUT_SLOTS];
        for (int i = 0; i < OUTPUT_SLOTS; ++i) {
            simulated[i] = this.itemStacks.get(i + INPUT_SLOT + 1).copy();
        }

        for (ItemStack output : outputs) {
            int remaining = output.getCount();
            for (int i = 0; i < simulated.length && remaining > 0; ++i) {
                ItemStack existing = simulated[i];
                if (!existing.isEmpty() && isSameItem(existing, output)) {
                    int room = Math.min(existing.getMaxStackSize(),
                            this.getInventoryStackLimit()) - existing.getCount();
                    int move = Math.min(room, remaining);
                    existing.grow(move);
                    remaining -= move;
                }
            }
            for (int i = 0; i < simulated.length && remaining > 0; ++i) {
                if (simulated[i].isEmpty()) {
                    int move = Math.min(remaining,
                            Math.min(output.getMaxStackSize(), this.getInventoryStackLimit()));
                    ItemStack stack = output.copy();
                    stack.setCount(move);
                    simulated[i] = stack;
                    remaining -= move;
                }
            }
            if (remaining > 0) {
                return false;
            }
        }
        return true;
    }

    private void addOutput(@Nonnull ItemStack output) {
        int remaining = output.getCount();
        for (int i = INPUT_SLOT + 1; i < INVENTORY_SIZE && remaining > 0; ++i) {
            ItemStack existing = this.itemStacks.get(i);
            if (!existing.isEmpty() && isSameItem(existing, output)) {
                int room = Math.min(existing.getMaxStackSize(),
                        this.getInventoryStackLimit()) - existing.getCount();
                int move = Math.min(room, remaining);
                existing.grow(move);
                remaining -= move;
            }
        }
        for (int i = INPUT_SLOT + 1; i < INVENTORY_SIZE && remaining > 0; ++i) {
            if (this.itemStacks.get(i).isEmpty()) {
                int move = Math.min(remaining,
                        Math.min(output.getMaxStackSize(), this.getInventoryStackLimit()));
                ItemStack stack = output.copy();
                stack.setCount(move);
                this.itemStacks.set(i, stack);
                remaining -= move;
            }
        }
    }

    private static boolean isSameItem(@Nonnull ItemStack first, @Nonnull ItemStack second) {
        return ItemStack.areItemsEqual(first, second)
                && ItemStack.areItemStackTagsEqual(first, second);
    }

    private void sync() {
        if (this.world != null && !this.world.isRemote) {
            this.setShouldSync();
            // Send immediately so the floating item display is removed on
            // the client in the same interaction, not one tick later.
            IBlockState state = this.world.getBlockState(this.pos);
            this.world.notifyBlockUpdate(this.pos, state, state, 2);
        }
    }

    /**
     * Include inventory and progress in the normal tile sync so the client
     * renderer can display the input and output items above the machine.
     */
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

    @Nonnull
    @Override
    public NBTTagCompound getUpdateTag() {
        return this.writeToNBT(new NBTTagCompound());
    }

    @Override
    public void handleUpdateTag(@Nonnull NBTTagCompound tag) {
        this.readFromNBT(tag);
    }

    public void dropContents(@Nonnull World world, @Nonnull BlockPos pos) {
        for (ItemStack stack : this.itemStacks) {
            if (!stack.isEmpty()) {
                EntityItem entityItem = new EntityItem(world,
                        pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        stack.copy());
                world.spawnEntity(entityItem);
            }
        }
        for (int i = 0; i < this.itemStacks.size(); ++i) {
            this.itemStacks.set(i, ItemStack.EMPTY);
        }
        this.progress = 0;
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
        if (index < 0 || index >= INVENTORY_SIZE || count <= 0
                || (index == INPUT_SLOT && this.progress > 0)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = this.itemStacks.get(index);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (stack.getCount() <= count) {
            this.itemStacks.set(index, ItemStack.EMPTY);
            this.markDirty();
            return stack;
        }
        ItemStack result = stack.copy();
        result.setCount(count);
        stack.shrink(count);
        this.markDirty();
        return result;
    }

    @Nonnull
    @Override
    public ItemStack removeStackFromSlot(int index) {
        if (index < 0 || index >= INVENTORY_SIZE
                || (index == INPUT_SLOT && this.progress > 0)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = this.itemStacks.get(index);
        this.itemStacks.set(index, ItemStack.EMPTY);
        if (!stack.isEmpty()) {
            this.markDirty();
        }
        return stack;
    }

    @Override
    public void setInventorySlotContents(int index, @Nonnull ItemStack stack) {
        if (index < 0 || index >= INVENTORY_SIZE) {
            return;
        }
        if (index == INPUT_SLOT) {
            if (this.progress > 0 || (!stack.isEmpty() && !this.isEmpty())
                    || stack.getCount() > 1) {
                return;
            }
            ItemStack input = stack.copy();
            if (!input.isEmpty()) {
                input.setCount(1);
            }
            this.itemStacks.set(index, input);
        } else {
            this.itemStacks.set(index, stack);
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
        this.markDirty();
    }

    @Nonnull
    @Override
    public String getName() {
        return "container.mana_analyzer";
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
        return index == INPUT_SLOT && this.progress == 0
                && this.isEmpty() && stack.getCount() == 1
                && this.isItemValidForSlot(index, stack);
    }

    @Override
    public boolean canExtractItem(int index, @Nonnull ItemStack stack,
                                  @Nonnull EnumFacing direction) {
        return index > INPUT_SLOT;
    }

    @Override
    public boolean isItemValidForSlot(int index, @Nonnull ItemStack stack) {
        return index == INPUT_SLOT && this.progress == 0
                && this.isEmpty() && !stack.isEmpty();
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound compound) {
        super.readFromNBT(compound);
        // ItemStackHelper.loadAllItems only overwrites slots present in the
        // packet. Clear first, otherwise removed output slots remain in the
        // client-side TE and the floating-item TESR keeps rendering them.
        for (int i = 0; i < INVENTORY_SIZE; ++i) {
            this.itemStacks.set(i, ItemStack.EMPTY);
        }
        ItemStackHelper.loadAllItems(compound, this.itemStacks);
        this.progress = compound.getInteger("progress");
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(@Nonnull NBTTagCompound compound) {
        super.writeToNBT(compound);
        ItemStackHelper.saveAllItems(compound, this.itemStacks);
        compound.setInteger("progress", this.progress);
        return compound;
    }
}
