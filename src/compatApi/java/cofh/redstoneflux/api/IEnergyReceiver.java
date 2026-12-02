package cofh.redstoneflux.api;

import net.minecraft.util.EnumFacing;

/**
 * Compile-only stub for the RedstoneFlux API.
 */
public interface IEnergyReceiver extends IEnergyHandler {
    int receiveEnergy(EnumFacing from, int maxReceive, boolean simulate);
}
