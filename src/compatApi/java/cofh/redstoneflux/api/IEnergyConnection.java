package cofh.redstoneflux.api;

import net.minecraft.util.EnumFacing;

/**
 * Compile-only stub for the RedstoneFlux API. The real class is provided by
 * RedstoneFlux at runtime and is not bundled in the kanake jar.
 */
public interface IEnergyConnection {
    boolean canConnectEnergy(EnumFacing from);
}
