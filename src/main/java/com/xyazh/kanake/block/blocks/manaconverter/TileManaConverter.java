package com.xyazh.kanake.block.blocks.manaconverter;

import cofh.redstoneflux.api.IEnergyReceiver;
import com.xyazh.kanake.api.IManaStorage;
import com.xyazh.kanake.block.blocks.TileManaStorageBase;
import ic2.api.energy.tile.IEnergyEmitter;
import ic2.api.energy.tile.IEnergySink;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Forge Energy to mana converter.
 *
 * <p>The machine has a 240000 FE-equivalent input buffer and a 2000 mana
 * buffer. The FE buffer is exactly 2000 mana worth of energy (2000 * 120),
 * and it can receive up to 240000 FE-equivalent units per tick. Conversion
 * ratios are:</p>
 *
 * <pre>1 mana = 120 FE = 120 RF = 30 EU</pre>
 *
 * <p>FE and RF use the same internal unit. RF is accepted through the
 * RedstoneFlux API, and IC2 EU is accepted through {@link IEnergySink}
 * (1 EU = 4 FE-equivalent units). Produced mana is pushed into any adjacent
 * {@link IManaStorage} immediately; leftovers stay in the internal buffer.
 * The internal mana can also be extracted by mana transmitters through the
 * normal {@link IManaStorage} interface.</p>
 *
 * <p>All energy inputs are input-only: the energy capability never allows
 * external extraction. Likewise, external mana insertion is rejected so the
 * machine cannot be used as a mana storage by receivers.</p>
 */
@Optional.Interface(iface = "cofh.redstoneflux.api.IEnergyReceiver",
        modid = "redstoneflux", striprefs = true)
@Optional.Interface(iface = "ic2.api.energy.tile.IEnergySink",
        modid = "ic2", striprefs = true)
public class TileManaConverter extends TileManaStorageBase
        implements IEnergyReceiver, IEnergySink {
    /** 2000 mana * 120 FE/mana. */
    public static final int FE_CAPACITY = 240000;
    public static final int FE_RECEIVE_PER_TICK = 240000;
    public static final int FE_PER_MANA = 120;
    /** 30 EU = 1 mana = 120 FE. */
    public static final int FE_PER_EU = 4;
    public static final double MANA_CAPACITY = 2000.0D;

    private final ConverterEnergyStorage energyStorage = new ConverterEnergyStorage();
    private boolean working = false;
    private boolean ic2Registered = false;
    private boolean ic2RegistrationChecked = false;

    public TileManaConverter() {
        super();
        this.maxManaStored = MANA_CAPACITY;
    }

    public int getEnergyStored() {
        return this.energyStorage.getEnergyStored();
    }

    public int getMaxEnergyStored() {
        return this.energyStorage.getMaxEnergyStored();
    }

    public boolean isWorking() {
        return this.working;
    }

    /**
     * IC2 tiles have to be added to the EnergyNet after they are placed. The
     * helper class is only loaded when IC2 is present, so a missing IC2 API
     * never prevents this tile entity from loading.
     */
    private void tryRegisterIc2() {
        if (this.ic2Registered || this.ic2RegistrationChecked) {
            return;
        }
        if (this.world == null || this.world.isRemote) {
            return;
        }
        this.ic2RegistrationChecked = true;
        if (!Loader.isModLoaded("ic2")) {
            return;
        }
        Ic2Compat.register(this);
        this.ic2Registered = true;
    }

    private void unregisterIc2() {
        if (!this.ic2Registered) {
            return;
        }
        this.ic2Registered = false;
        if (Loader.isModLoaded("ic2")) {
            Ic2Compat.unregister(this);
        }
    }

    /**
     * Adds EU to the FE-equivalent internal buffer. One EU is four FE units,
     * therefore 30 EU becomes exactly one mana. The return value is the
     * accepted amount in EU, not FE.
     */
    public double receiveEuEnergy(double amount, boolean simulate) {
        if (amount <= 0.0D) {
            return 0.0D;
        }
        double feAmount = amount * FE_PER_EU;
        int requestedFe = (int) Math.floor(Math.min(
                feAmount, (double) Integer.MAX_VALUE));
        if (requestedFe <= 0) {
            return 0.0D;
        }
        int acceptedFe = this.energyStorage.receiveEnergy(requestedFe, simulate);
        return acceptedFe / (double) FE_PER_EU;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.world != null && !this.world.isRemote) {
            this.tryRegisterIc2();
        }
    }

    @Override
    public void invalidate() {
        this.unregisterIc2();
        super.invalidate();
    }

    @Override
    public void onChunkUnload() {
        this.unregisterIc2();
        super.onChunkUnload();
    }

    @Override
    public void update() {
        if (this.world != null && !this.world.isRemote) {
            this.tryRegisterIc2();
        }
        super.update();
        if (this.world == null || this.world.isRemote) {
            return;
        }

        boolean wasWorking = this.working;
        this.working = false;

        // Make room first if a neighboring storage can accept mana, then
        // convert FE, and finally distribute the newly produced mana.
        this.pushManaToNeighbors();
        this.convertFeToMana();
        this.pushManaToNeighbors();

        if (this.working != wasWorking) {
            this.markDirty();
            this.setShouldSync();
        }
    }

    private void convertFeToMana() {
        double space = this.maxManaStored - this.manaStored;
        if (space < 1.0D) {
            return;
        }
        int availableEnergy = this.energyStorage.getEnergyStored();
        int manaByEnergy = availableEnergy / FE_PER_MANA;
        int manaBySpace = (int) Math.floor(space);
        int manaToProduce = Math.min(manaByEnergy, manaBySpace);
        if (manaToProduce <= 0) {
            return;
        }

        int consumed = this.energyStorage.consume(manaToProduce * FE_PER_MANA);
        int produced = consumed / FE_PER_MANA;
        if (produced <= 0) {
            return;
        }

        this.manaStored = Math.min(this.maxManaStored, this.manaStored + produced);
        this.working = true;
        this.markDirty();
        this.setShouldSync();
        this.onEnergyChanged();
    }

    /**
     * Pushes buffered mana into all adjacent mana storages. A rejected amount
     * stays in this converter's internal buffer.
     */
    private void pushManaToNeighbors() {
        if (this.world == null || this.world.isRemote || this.manaStored <= 0.0D) {
            return;
        }

        for (EnumFacing facing : EnumFacing.values()) {
            if (this.manaStored <= 0.0D) {
                break;
            }
            TileEntity tileEntity = this.world.getTileEntity(this.pos.offset(facing));
            if (!(tileEntity instanceof IManaStorage) || tileEntity == this) {
                continue;
            }

            IManaStorage storage = (IManaStorage) tileEntity;
            if (!storage.canWork(this) || storage.isFull()) {
                continue;
            }
            double space = storage.remain();
            if (space <= 0.0D) {
                continue;
            }

            double offered = Math.min(this.manaStored, space);
            double rejected = storage.receiveMana(offered);
            double accepted = offered - rejected;
            if (accepted > 0.0D) {
                this.manaStored -= accepted;
                this.markDirty();
                this.setShouldSync();
            }
        }
    }

    private void onEnergyChanged() {
        this.markDirty();
        if (this.world != null && !this.world.isRemote) {
            this.setShouldSync();
        }
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.energyStorage.setStored(compound.getInteger("energy"));
        this.working = compound.getBoolean("working");
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(@Nonnull NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("energy", this.energyStorage.getEnergyStored());
        compound.setBoolean("working", this.working);
        return compound;
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        NBTTagCompound compound = new NBTTagCompound();
        compound.setDouble("manaStored", this.manaStored);
        compound.setInteger("energy", this.energyStorage.getEnergyStored());
        compound.setBoolean("working", this.working);
        return new SPacketUpdateTileEntity(this.pos, 1, compound);
    }

    @Override
    public void onDataPacket(@Nonnull NetworkManager manager,
                             @Nonnull SPacketUpdateTileEntity packet) {
        NBTTagCompound compound = packet.getNbtCompound();
        this.manaStored = compound.getDouble("manaStored");
        this.energyStorage.setStored(compound.getInteger("energy"));
        this.working = compound.getBoolean("working");
    }

    /**
     * The converter is a mana source. Receivers must not be able to fill it;
     * transmitters may still extract through {@link #extractMana(double)}.
     */
    @Override
    public double receiveMana(double n) {
        return n;
    }

    @Override
    public void setFull() {
        // Do not allow external filling.
    }

    @Override
    public void setManaStored(double n) {
        // Do not allow external filling.
    }

    // RedstoneFlux receiver. RF uses the same numeric scale as FE.
    @Override
    public boolean canConnectEnergy(EnumFacing from) {
        return true;
    }

    @Override
    public int getEnergyStored(EnumFacing from) {
        return this.energyStorage.getEnergyStored();
    }

    @Override
    public int getMaxEnergyStored(EnumFacing from) {
        return this.energyStorage.getMaxEnergyStored();
    }

    @Override
    public int receiveEnergy(EnumFacing from, int maxReceive, boolean simulate) {
        return this.energyStorage.receiveEnergy(maxReceive, simulate);
    }

    // IC2 EU receiver. 30 EU are equivalent to 120 FE, hence one mana.
    @Override
    @Optional.Method(modid = "ic2")
    public double getDemandedEnergy() {
        int freeFe = this.energyStorage.getMaxEnergyStored()
                - this.energyStorage.getEnergyStored();
        int acceptedFe = Math.min(freeFe, FE_RECEIVE_PER_TICK);
        return acceptedFe / (double) FE_PER_EU;
    }

    @Override
    @Optional.Method(modid = "ic2")
    public int getSinkTier() {
        return 5;
    }

    @Override
    @Optional.Method(modid = "ic2")
    public double injectEnergy(EnumFacing directionFrom, double amount, double voltage) {
        double acceptedEu = this.receiveEuEnergy(amount, false);
        return Math.max(0.0D, amount - acceptedEu);
    }

    @Override
    @Optional.Method(modid = "ic2")
    public boolean acceptsEnergyFrom(IEnergyEmitter emitter, EnumFacing directionFrom) {
        return true;
    }

    @Override
    public boolean hasCapability(@Nonnull Capability<?> capability,
                                 @Nullable EnumFacing facing) {
        return capability == CapabilityEnergy.ENERGY
                || super.hasCapability(capability, facing);
    }

    @Nullable
    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability,
                               @Nullable EnumFacing facing) {
        if (capability == CapabilityEnergy.ENERGY) {
            return CapabilityEnergy.ENERGY.cast(this.energyStorage);
        }
        return super.getCapability(capability, facing);
    }

    /**
     * Forge Energy buffer. Extraction is disabled because the machine consumes
     * FE internally rather than passing it through.
     */
    private final class ConverterEnergyStorage extends EnergyStorage {
        private ConverterEnergyStorage() {
            super(FE_CAPACITY, FE_RECEIVE_PER_TICK, 0, 0);
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            int received = super.receiveEnergy(maxReceive, simulate);
            if (!simulate && received > 0) {
                TileManaConverter.this.onEnergyChanged();
            }
            return received;
        }

        private int consume(int amount) {
            int consumed = Math.min(this.energy, Math.max(0, amount));
            this.energy -= consumed;
            return consumed;
        }

        private void setStored(int amount) {
            this.energy = Math.max(0, Math.min(this.capacity, amount));
        }
    }
}
