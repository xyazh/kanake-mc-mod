package com.xyazh.kanake.block.blocks.inscriber;

import com.xyazh.kanake.block.blocks.TileManaStorageBase;
import com.xyazh.kanake.common.ConfigLoader;
import com.xyazh.kanake.recipes.inscriber.InscriberRecipe;
import com.xyazh.kanake.recipes.inscriber.InscriberRecipeManager;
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
 * The magic inscriber. Slot 0 is the template, slots 1-4 are input slots and
 * slots 5-8 are output slots.
 *
 * <p>The template slot is player-only. Automation may insert into the input
 * slots and extract from the output slots, but only while a template is
 * present. By default the machine consumes four mana per second, and a
 * recipe's energy field is its total mana cost. The consumption rate and the
 * internal buffer are configurable, so the productive duration is derived
 * from the configured rate.</p>
 */
public class TileManaInscriber extends TileManaStorageBase {
    public static final double MAX_MANA = 2000.0D;
    public static final int MANA_PER_SECOND = 4;
    public static final int TICKS_PER_SECOND = 20;
    public static final int TICKS_PER_MANA = TICKS_PER_SECOND / MANA_PER_SECOND;

    public static final int TEMPLATE_SLOT = 0;
    public static final int INPUT_SLOTS = 4;
    public static final int OUTPUT_SLOTS = 4;
    public static final int INPUT_START = 1;
    public static final int OUTPUT_START = INPUT_START + INPUT_SLOTS;
    public static final int INVENTORY_SIZE = OUTPUT_START + OUTPUT_SLOTS;

    private final NonNullList<ItemStack> itemStacks =
            NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private final IItemHandler itemHandler = new InscriberItemHandler();
    private int progressTicks = 0;
    private int manaTickCounter = 0;
    @Nullable
    private InscriberRecipe recipe = null;

    public TileManaInscriber() {
        super();
        this.maxManaStored = ConfigLoader.inscriberMaxMana;
    }

    private static double manaPerTick() {
        return Math.max(0.0001D,
                ConfigLoader.inscriberManaPerSecond / TICKS_PER_SECOND);
    }

    /**
     * The template/input/output items float above the block. Without an
     * expanded render box the TESR is frustum-culled as soon as the block
     * itself leaves the view, which made the floating items disappear
     * intermittently.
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
        return this.progressTicks;
    }

    public boolean isWorking() {
        return this.progressTicks > 0;
    }

    @Nonnull
    public ItemStack getTemplate() {
        return this.itemStacks.get(TEMPLATE_SLOT);
    }

    /**
     * Client renderer view: template first, then inputs, then outputs.
     */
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

    @Nonnull
    private List<ItemStack> getInputStacks() {
        List<ItemStack> stacks = new ArrayList<>(INPUT_SLOTS);
        for (int i = 0; i < INPUT_SLOTS; ++i) {
            stacks.add(this.itemStacks.get(INPUT_START + i));
        }
        return stacks;
    }

    /**
     * Player right-click insertion. The template slot has priority, then the
     * input slots are filled by merging and finally by using empty slots.
     *
     * @return number of items inserted from the held stack
     */
    public int insertPreferred(@Nonnull ItemStack stack) {
        if (stack.isEmpty() || this.world == null || this.world.isRemote) {
            return 0;
        }
        ItemStack template = this.itemStacks.get(TEMPLATE_SLOT);
        if (template.isEmpty()) {
            ItemStack one = stack.copy();
            one.setCount(1);
            this.itemStacks.set(TEMPLATE_SLOT, one);
            this.markDirty();
            this.sync();
            return 1;
        }

        int inserted = 0;
        int maxStack = Math.min(this.getInventoryStackLimit(), stack.getMaxStackSize());
        for (int i = 0; i < INPUT_SLOTS && inserted < stack.getCount(); ++i) {
            ItemStack slot = this.itemStacks.get(INPUT_START + i);
            if (!slot.isEmpty() && sameItem(slot, stack)) {
                int room = Math.min(this.getInventoryStackLimit(), slot.getMaxStackSize())
                        - slot.getCount();
                if (room > 0) {
                    int move = Math.min(room, stack.getCount() - inserted);
                    slot.grow(move);
                    inserted += move;
                }
            }
        }
        for (int i = 0; i < INPUT_SLOTS && inserted < stack.getCount(); ++i) {
            ItemStack slot = this.itemStacks.get(INPUT_START + i);
            if (slot.isEmpty()) {
                int move = Math.min(maxStack, stack.getCount() - inserted);
                ItemStack copy = stack.copy();
                copy.setCount(move);
                this.itemStacks.set(INPUT_START + i, copy);
                inserted += move;
            }
        }
        if (inserted > 0) {
            this.markDirty();
            this.sync();
        }
        return inserted;
    }

    /**
     * Player right-click extraction: output first, then inputs, then template.
     */
    @Nonnull
    public ItemStack takePreferred() {
        ItemStack output = this.takeOutput();
        if (!output.isEmpty()) {
            return output;
        }
        for (int i = 0; i < INPUT_SLOTS; ++i) {
            int slot = INPUT_START + i;
            ItemStack stack = this.itemStacks.get(slot);
            if (!stack.isEmpty()) {
                this.itemStacks.set(slot, ItemStack.EMPTY);
                this.resetRun();
                this.markDirty();
                this.sync();
                return stack;
            }
        }
        ItemStack template = this.itemStacks.get(TEMPLATE_SLOT);
        if (!template.isEmpty()) {
            this.itemStacks.set(TEMPLATE_SLOT, ItemStack.EMPTY);
            this.resetRun();
            this.markDirty();
            this.sync();
        }
        return template;
    }
    @Nonnull
    private ItemStack takeOutput() {
        for (int slot = OUTPUT_START; slot < INVENTORY_SIZE; ++slot) {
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

    @Override
    public void update() {
        super.update();
        if (this.world == null || this.world.isRemote) {
            return;
        }

        ItemStack template = this.itemStacks.get(TEMPLATE_SLOT);
        if (template.isEmpty()) {
            this.resetRun();
            return;
        }

        List<ItemStack> inputs = this.getInputStacks();
        if (this.recipe == null) {
            this.recipe = InscriberRecipeManager.findRecipe(template, inputs);
            if (this.recipe == null) {
                this.resetRun();
                return;
            }
        }
        if (!this.recipe.matches(template, inputs)) {
            this.progressTicks = 0;
            this.manaTickCounter = 0;
            this.recipe = InscriberRecipeManager.findRecipe(template, inputs);
            if (this.recipe == null) {
                this.markDirty();
                return;
            }
        }

        int duration = getDurationTicks(this.recipe);
        if (this.progressTicks >= duration) {
            this.finishRun();
            return;
        }
        if (this.progressTicks == 0
                && !this.canStoreAll(this.recipe.createOutputs(template))) {
            return;
        }
        double manaCost = manaPerTick();
        if (this.manaStored < manaCost) {
            return;
        }

        this.extractMana(manaCost);
        ++this.progressTicks;
        this.markDirty();
        if (this.progressTicks >= duration) {
            this.finishRun();
        }
    }

    private static int getDurationTicks(@Nonnull InscriberRecipe recipe) {
        long ticks = (long) Math.ceil(recipe.getEnergyCost() / manaPerTick());
        return ticks > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) ticks;
    }

    private void finishRun() {
        if (this.recipe == null) {
            this.resetRun();
            return;
        }
        ItemStack template = this.itemStacks.get(TEMPLATE_SLOT);
        List<ItemStack> inputs = this.getInputStacks();
        if (!this.recipe.matches(template, inputs)) {
            this.resetRun();
            return;
        }

        List<ItemStack> outputs = this.recipe.createOutputs(template);
        if (!this.canStoreAll(outputs)) {
            return;
        }

        this.consumeInputs(this.recipe.getInputs(), inputs);
        for (ItemStack output : outputs) {
            this.addOutput(output);
        }

        if (this.world != null
                && this.world.rand.nextDouble() < this.recipe.getTemplateBreakChance()) {
            ItemStack currentTemplate = this.itemStacks.get(TEMPLATE_SLOT);
            currentTemplate.shrink(1);
            if (currentTemplate.isEmpty()) {
                this.itemStacks.set(TEMPLATE_SLOT, ItemStack.EMPTY);
            }
        }

        this.progressTicks = 0;
        this.manaTickCounter = 0;
        this.recipe = null;
        this.markDirty();
        this.sync();
    }

    private void consumeInputs(@Nonnull List<InscriberRecipe.Input> requirements,
                               @Nonnull List<ItemStack> slots) {
        for (InscriberRecipe.Input input : requirements) {
            int need = input.getCount();
            for (int i = 0; i < slots.size() && need > 0; ++i) {
                ItemStack stack = slots.get(i);
                if (!stack.isEmpty() && input.getIngredient().apply(stack)) {
                    int take = Math.min(need, stack.getCount());
                    stack.shrink(take);
                    need -= take;
                    if (stack.isEmpty()) {
                        this.itemStacks.set(INPUT_START + i, ItemStack.EMPTY);
                    }
                }
            }
        }
    }

    private void resetRun() {
        if (this.progressTicks == 0 && this.manaTickCounter == 0
                && this.recipe == null) {
            return;
        }
        this.progressTicks = 0;
        this.manaTickCounter = 0;
        this.recipe = null;
        this.markDirty();
        this.sync();
    }
    private boolean canStoreAll(@Nonnull List<ItemStack> outputs) {
        List<ItemStack> simulated = new ArrayList<>();
        for (int slot = OUTPUT_START; slot < INVENTORY_SIZE; ++slot) {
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
                int room = Math.min(64, existing.getMaxStackSize()) - existing.getCount();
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
        for (int slot = OUTPUT_START; slot < INVENTORY_SIZE
                && !remaining.isEmpty(); ++slot) {
            ItemStack existing = this.itemStacks.get(slot);
            if (existing.isEmpty()) {
                int move = Math.min(maxStack, remaining.getCount());
                ItemStack inserted = remaining.copy();
                inserted.setCount(move);
                this.itemStacks.set(slot, inserted);
                remaining.shrink(move);
            } else if (sameItem(existing, remaining)) {
                int room = Math.min(64, existing.getMaxStackSize()) - existing.getCount();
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
        this.progressTicks = 0;
        this.manaTickCounter = 0;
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
        if (index < OUTPUT_START || index >= INVENTORY_SIZE || count <= 0) {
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
        if (index < OUTPUT_START || index >= INVENTORY_SIZE) {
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
        // The template slot is player-only; automation must never call this
        // setter for slot 0. Input and output slots keep vanilla's failed-
        // hopper-pull restore working.
        if (index < INPUT_START || index >= INVENTORY_SIZE) {
            return;
        }
        ItemStack copy = stack.copy();
        int limit = Math.min(this.getInventoryStackLimit(), copy.getMaxStackSize());
        if (copy.getCount() > limit) {
            copy.setCount(limit);
        }
        this.itemStacks.set(index, copy);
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
        this.progressTicks = 0;
        this.manaTickCounter = 0;
        this.recipe = null;
        this.markDirty();
    }

    @Nonnull
    @Override
    public String getName() {
        return "container.mana_inscriber";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Nonnull
    @Override
    public int[] getSlotsForFace(@Nonnull EnumFacing side) {
        int[] slots = new int[INPUT_SLOTS + OUTPUT_SLOTS];
        int index = 0;
        for (int i = 0; i < INPUT_SLOTS; ++i) {
            slots[index++] = INPUT_START + i;
        }
        for (int i = 0; i < OUTPUT_SLOTS; ++i) {
            slots[index++] = OUTPUT_START + i;
        }
        return slots;
    }

    @Override
    public boolean canInsertItem(int index, @Nonnull ItemStack stack,
                                 @Nonnull EnumFacing direction) {
        return this.isItemValidForSlot(index, stack);
    }

    @Override
    public boolean canExtractItem(int index, @Nonnull ItemStack stack,
                                  @Nonnull EnumFacing direction) {
        return index >= OUTPUT_START && index < INVENTORY_SIZE;
    }

    @Override
    public boolean isItemValidForSlot(int index, @Nonnull ItemStack stack) {
        if (index < INPUT_START || index >= OUTPUT_START || stack.isEmpty()) {
            return false;
        }
        // Automation may only feed the inputs while a template is present.
        if (this.itemStacks.get(TEMPLATE_SLOT).isEmpty()) {
            return false;
        }
        ItemStack current = this.itemStacks.get(index);
        if (current.isEmpty()) {
            return true;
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

    private final class InscriberItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return INVENTORY_SIZE;
        }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) {
            return TileManaInscriber.this.getStackInSlot(slot);
        }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack,
                                    boolean simulate) {
            if (slot < INPUT_START || slot >= OUTPUT_START || stack.isEmpty()
                    || TileManaInscriber.this.itemStacks.get(TEMPLATE_SLOT).isEmpty()) {
                return stack;
            }
            ItemStack current = TileManaInscriber.this.itemStacks.get(slot);
            if (!current.isEmpty() && !sameItem(current, stack)) {
                return stack;
            }
            int limit = Math.min(TileManaInscriber.this.getInventoryStackLimit(),
                    stack.getMaxStackSize());
            int room = limit - (current.isEmpty() ? 0 : current.getCount());
            if (room <= 0) {
                return stack;
            }
            int moved = Math.min(room, stack.getCount());
            if (!simulate) {
                if (current.isEmpty()) {
                    ItemStack inserted = stack.copy();
                    inserted.setCount(moved);
                    TileManaInscriber.this.itemStacks.set(slot, inserted);
                } else {
                    current.grow(moved);
                }
                TileManaInscriber.this.markDirty();
                TileManaInscriber.this.sync();
            }
            ItemStack remainder = stack.copy();
            remainder.shrink(moved);
            return remainder;
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < OUTPUT_START || slot >= INVENTORY_SIZE || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack current = TileManaInscriber.this.itemStacks.get(slot);
            if (current.isEmpty()) {
                return ItemStack.EMPTY;
            }
            int moved = Math.min(amount, current.getCount());
            ItemStack result = current.copy();
            result.setCount(moved);
            if (!simulate) {
                current.shrink(moved);
                if (current.isEmpty()) {
                    TileManaInscriber.this.itemStacks.set(slot, ItemStack.EMPTY);
                }
                TileManaInscriber.this.markDirty();
                TileManaInscriber.this.sync();
            }
            return result;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return TileManaInscriber.this.isItemValidForSlot(slot, stack);
        }
    }
    @Override
    public void readFromNBT(@Nonnull NBTTagCompound compound) {
        super.readFromNBT(compound);
        for (int i = 0; i < INVENTORY_SIZE; ++i) {
            this.itemStacks.set(i, ItemStack.EMPTY);
        }
        ItemStackHelper.loadAllItems(compound, this.itemStacks);
        this.progressTicks = Math.max(0, compound.getInteger("progress"));
        this.manaTickCounter = 0;
        this.recipe = null;
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(@Nonnull NBTTagCompound compound) {
        super.writeToNBT(compound);
        ItemStackHelper.saveAllItems(compound, this.itemStacks);
        compound.setInteger("progress", this.progressTicks);
        compound.setInteger("manaTick", this.manaTickCounter);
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