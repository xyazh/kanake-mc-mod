package ic2.api.energy.tile;

import net.minecraft.util.EnumFacing;

/**
 * Compile-only stub for the IC2 energy API.
 */
public interface IEnergyAcceptor extends IEnergyTile {
    boolean acceptsEnergyFrom(IEnergyEmitter emitter, EnumFacing directionFrom);
}
