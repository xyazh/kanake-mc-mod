package ic2.api.energy.tile;

import net.minecraft.util.EnumFacing;

/**
 * Compile-only stub for the IC2 energy API.
 */
public interface IEnergySink {
    double getDemandedEnergy();

    int getSinkTier();

    double injectEnergy(EnumFacing directionFrom, double amount, double voltage);

    boolean acceptsEnergyFrom(IEnergyEmitter emitter, EnumFacing directionFrom);
}
