package cofh.redstoneflux.api;

import net.minecraft.util.EnumFacing;

/**
 * Compile-only stub for the RedstoneFlux API.
 */
public interface IEnergyHandler extends IEnergyConnection {
    int getEnergyStored(EnumFacing from);

    int getMaxEnergyStored(EnumFacing from);
}
