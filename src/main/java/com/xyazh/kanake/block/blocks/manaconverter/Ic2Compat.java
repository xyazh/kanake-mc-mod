package com.xyazh.kanake.block.blocks.manaconverter;

import ic2.api.energy.event.EnergyTileLoadEvent;
import ic2.api.energy.event.EnergyTileUnloadEvent;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.MinecraftForge;

/**
 * Kept separate from the tile entity so classes from the IC2 API are only
 * resolved when IC2 is actually installed.
 */
final class Ic2Compat {
    private Ic2Compat() {
    }

    static void register(TileEntity tileEntity) {
        MinecraftForge.EVENT_BUS.post(new EnergyTileLoadEvent(tileEntity));
    }

    static void unregister(TileEntity tileEntity) {
        MinecraftForge.EVENT_BUS.post(new EnergyTileUnloadEvent(tileEntity));
    }
}
