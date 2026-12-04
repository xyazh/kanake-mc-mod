package com.xyazh.kanake.block.blocks.manaconverter;

import ic2.api.energy.tile.IEnergyEmitter;
import ic2.api.energy.tile.IEnergySink;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.fml.common.Loader;

/**
 * Optional IC2-facing tile entity. This class is loaded only when IC2 is
 * present; the base {@link TileManaConverter} intentionally has no direct
 * references to any IC2 class so a pack without IC2 can still place the
 * converter without a {@link NoClassDefFoundError}.
 */
public class TileManaConverterIc2 extends TileManaConverter implements IEnergySink {
    private boolean ic2Registered = false;
    private boolean ic2RegistrationChecked = false;

    @Override
    public void update() {
        if (this.world != null && !this.world.isRemote) {
            this.tryRegisterIc2();
        }
        super.update();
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
        try {
            Ic2Compat.register(this);
            this.ic2Registered = true;
        } catch (RuntimeException ignored) {
            // A broken/mismatched IC2 API must never crash the converter.
        }
    }

    private void unregisterIc2() {
        if (!this.ic2Registered) {
            return;
        }
        this.ic2Registered = false;
        if (Loader.isModLoaded("ic2")) {
            try {
                Ic2Compat.unregister(this);
            } catch (RuntimeException ignored) {
                // The tile may already have left the energy net during unload.
            }
        }
    }

    @Override
    public double getDemandedEnergy() {
        return this.getDemandedEu();
    }

    @Override
    public int getSinkTier() {
        return 5;
    }

    @Override
    public double injectEnergy(EnumFacing directionFrom, double amount, double voltage) {
        return this.injectEu(amount);
    }

    @Override
    public boolean acceptsEnergyFrom(IEnergyEmitter emitter, EnumFacing directionFrom) {
        return true;
    }
}
