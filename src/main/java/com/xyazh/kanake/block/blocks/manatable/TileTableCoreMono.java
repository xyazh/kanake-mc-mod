package com.xyazh.kanake.block.blocks.manatable;

import com.xyazh.kanake.api.IManaStorage;
import com.xyazh.kanake.common.ConfigLoader;
import com.xyazh.kanake.entity.EntitySpawnParticle;
import com.xyazh.kanake.recipes.mono.MonoRecipeManager;
import com.xyazh.kanake.recipes.mono.MonoRecipe;
import com.xyazh.kanake.recipes.mono.MonoWorkingRecipe;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nonnull;
import java.util.LinkedList;

public class TileTableCoreMono extends TileTableCheckStructMono implements IManaStorage {
    public static final double MAX_MANA = 2000.0D;
    public static final double MANA_PER_TICK = 1.0D;

    public EntitySpawnParticle particle = null;
    public final MonoWorkingRecipe monoWorkingRecipe = new MonoWorkingRecipe(this);
    public boolean shouldFindRecipe = true;
    protected double manaStored = 0.0D;
    private boolean shouldSyncMana = true;

    @Override
    public double getManaStored() {
        return this.manaStored;
    }

    @Override
    public double getMaxManaStored() {
        return ConfigLoader.monoCoreMaxMana;
    }

    public boolean isWorking() {
        return this.monoWorkingRecipe.isWorking();
    }

    @Override
    public void update() {
        super.update();
        if (world.isRemote) {
            return;
        }
        if (!this.isInited) {
            return;
        }
        this.trySyncMana();
        this.selectWorkStatus();
    }

    protected void selectWorkStatus() {
        if (this.monoWorkingRecipe.isWorking()) {
            // The core is the single mana buffer for the whole altar. Every
            // tick with pending pedestal work consumes one mana. Running out
            // of mana is treated exactly like an input being removed
            // mid-recipe: the recipe fails immediately.
            if (this.monoWorkingRecipe.hasPendingWork()
                    && !this.consumeMana(ConfigLoader.monoCoreManaPerTick)) {
                this.monoWorkingRecipe.fail();
                return;
            }
            this.monoWorkingRecipe.doWork();
            if (this.monoWorkingRecipe.isWorking()) {
                this.workParticle(Integer.MAX_VALUE);
            }
        } else if (this.shouldFindRecipe) {
            this.findingRecipe();
        }
    }

    private boolean consumeMana(double amount) {
        if (this.manaStored + 0.000001D < amount) {
            return false;
        }
        this.manaStored -= amount;
        if (this.manaStored < 0.0D) {
            this.manaStored = 0.0D;
        }
        this.markManaDirty();
        return true;
    }

    protected void markManaDirty() {
        this.markDirty();
        if (this.world != null && !this.world.isRemote) {
            this.shouldSyncMana = true;
        }
    }

    private void trySyncMana() {
        if (this.world == null || this.world.isRemote || !this.shouldSyncMana) {
            return;
        }
        this.shouldSyncMana = false;
        IBlockState state = this.world.getBlockState(this.pos);
        this.world.notifyBlockUpdate(this.pos, state, state,
                Constants.BlockFlags.SEND_TO_CLIENTS);
    }


    @Override
    protected void onStructureChanged(boolean valid) {
        if(valid){
            // 结构恢复/仍然有效时重新尝试匹配，避免 shouldFindRecipe 被一次性消耗后永不重试
            this.shouldFindRecipe = true;
        }
    }

    public void findingRecipe() {
        if(!this.finishStruct()){
            // 结构尚未检查完成或已失效：保留 shouldFindRecipe，等结构恢复后再试
            return;
        }
        LinkedList<TileTableMono> subTiles = this.getSubTile();
        if(subTiles.isEmpty()){
            // 台座方块实体尚未准备好，下个 tick/下轮结构检测再试
            return;
        }
        this.newRecipe(subTiles);
        this.shouldFindRecipe = false;
    }

    public boolean newRecipe(LinkedList<TileTableMono> subTiles) {
        LinkedList<TileTableMono> outTiles = new LinkedList<>();
        MonoRecipe recipe = MonoRecipeManager.findRecipe(this.itemStacks[0], subTiles, this.world, this, outTiles);
        if (recipe == null) {
            return false;
        }
        this.monoWorkingRecipe.clear();
        this.monoWorkingRecipe.load(this.getStackInSlot(0), outTiles, recipe.getOutItem(), recipe);
        return true;
    }

    @Override
    public boolean isFull() {
        return this.manaStored >= this.getMaxManaStored();
    }

    @Override
    public void setFull() {
        double max = this.getMaxManaStored();
        if (this.manaStored != max) {
            this.manaStored = max;
            this.markManaDirty();
        }
    }

    @Override
    public boolean isManaEmpty() {
        return this.manaStored <= 0.0D;
    }

    @Override
    public void clearMana() {
        if (this.manaStored != 0.0D) {
            this.manaStored = 0.0D;
            this.markManaDirty();
        }
    }

    @Override
    public double remain() {
        return this.getMaxManaStored() - this.manaStored;
    }

    @Override
    public boolean canWork(Object object) {
        return true;
    }

    /**
     * The core only accepts mana. Working progress consumes it; external
     * transmitters must not drain the altar's buffer.
     */
    @Override
    public boolean canExtract(Object object) {
        return false;
    }

    @Override
    public double receiveMana(double n) {
        if (n <= 0.0D || this.isFull()) {
            return Math.max(0.0D, n);
        }
        double accepted = Math.min(n, this.getMaxManaStored() - this.manaStored);
        this.manaStored += accepted;
        this.markManaDirty();
        return n - accepted;
    }

    @Override
    public double extractMana(double n) {
        return 0.0D;
    }

    @Override
    public void setManaStored(double n) {
        double clamped = Math.max(0.0D, Math.min(this.getMaxManaStored(), n));
        if (this.manaStored != clamped) {
            this.manaStored = clamped;
            this.markManaDirty();
        }
    }

    public void workParticle(int age) {
        if (this.particle != null) {
            return;
        }
        TileTableMono workingTile = this.monoWorkingRecipe.getWorkingTile();
        if (workingTile == null) {
            return;
        }
        ItemStack workingItem = this.monoWorkingRecipe.getWorkingItemStack();
        if (workingItem.isEmpty()) {
            return;
        }
        int itemId = Item.getIdFromItem(workingItem.getItem());
        double x1, y1, z1, x2, y2, z2;
        x1 = workingTile.getPos().getX() + 0.5;
        y1 = workingTile.getPos().getY() + 1.5;
        z1 = workingTile.getPos().getZ() + 0.5;
        x2 = this.pos.getX() + 0.5;
        y2 = this.pos.getY() + 1.5;
        z2 = this.pos.getZ() + 0.5;
        EntitySpawnParticle particle = new EntitySpawnParticle(this.world, age, itemId, x1, y1, z1, x2, y2, z2);
        this.particle = particle;
        this.world.spawnEntity(particle);
    }

    public void readFromNBT(@Nonnull NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.monoWorkingRecipe.readFromNBT(compound);
        this.manaStored = Math.max(0.0D, Math.min(this.getMaxManaStored(),
                compound.getDouble("manaStored")));
        this.shouldSyncMana = true;
    }

    @Nonnull
    public NBTTagCompound writeToNBT(@Nonnull NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound = this.monoWorkingRecipe.writeToNBT(compound);
        compound.setDouble("manaStored", this.manaStored);
        return compound;
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        // Regular synchronization only needs the mana value for the TESR;
        // the full NBT is still sent as the initial chunk update tag.
        NBTTagCompound compound = new NBTTagCompound();
        compound.setDouble("manaStored", this.manaStored);
        return new SPacketUpdateTileEntity(this.pos, 1, compound);
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        if (pkt.getNbtCompound() != null) {
            this.manaStored = Math.max(0.0D, Math.min(this.getMaxManaStored(),
                    pkt.getNbtCompound().getDouble("manaStored")));
        }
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
}
