package com.xyazh.kanake.block.blocks.manaconverter;

import ic2.api.energy.tile.IEnergyTile;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.Event;

import java.lang.reflect.Constructor;

/**
 * Kept separate from the tile entity so classes from the IC2 API are only
 * resolved when IC2 is actually installed.
 *
 * <p>The event constructor changed between IC2 releases: 2.8.100 used
 * {@code TileEntity}, while 2.8.221 uses {@code IEnergyTile}. Reflection lets
 * one jar support both without calling a missing constructor.</p>
 */
final class Ic2Compat {
    private static final String LOAD_EVENT =
            "ic2.api.energy.event.EnergyTileLoadEvent";
    private static final String UNLOAD_EVENT =
            "ic2.api.energy.event.EnergyTileUnloadEvent";

    private Ic2Compat() {
    }

    static void register(IEnergyTile tileEntity) {
        post(LOAD_EVENT, tileEntity);
    }

    static void unregister(IEnergyTile tileEntity) {
        post(UNLOAD_EVENT, tileEntity);
    }

    private static void post(String eventClassName, IEnergyTile tileEntity) {
        try {
            // Use the IC2 API class loader so this also works with mod
            // class loaders that isolate API jars from the kanake loader.
            Class<?> eventClass = Class.forName(eventClassName, true,
                    IEnergyTile.class.getClassLoader());
            Constructor<?> constructor;
            try {
                constructor = eventClass.getConstructor(IEnergyTile.class);
            } catch (NoSuchMethodException ignored) {
                constructor = eventClass.getConstructor(TileEntity.class);
            }
            Event event = (Event) constructor.newInstance(tileEntity);
            MinecraftForge.EVENT_BUS.post(event);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Unable to register mana converter with IC2 EnergyNet", exception);
        }
    }
}
