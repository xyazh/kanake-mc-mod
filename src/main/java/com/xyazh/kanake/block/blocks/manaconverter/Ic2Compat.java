package com.xyazh.kanake.block.blocks.manaconverter;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.Event;

import java.lang.reflect.Constructor;

/**
 * Reflective IC2 EnergyNet bridge. This class deliberately has no IC2 API
 * types in its signatures, so it can be loaded safely in packs without IC2;
 * the optional {@link TileManaConverterIc2} is the only class that directly
 * implements the IC2 interface.
 *
 * <p>The event constructor changed between IC2 releases: 2.8.100 used
 * {@code TileEntity}, while 2.8.221 uses {@code IEnergyTile}. Reflection lets
 * one jar support both without calling a missing constructor.</p>
 */
final class Ic2Compat {
    private static final String ENERGY_TILE =
            "ic2.api.energy.tile.IEnergyTile";
    private static final String LOAD_EVENT =
            "ic2.api.energy.event.EnergyTileLoadEvent";
    private static final String UNLOAD_EVENT =
            "ic2.api.energy.event.EnergyTileUnloadEvent";

    private Ic2Compat() {
    }

    static void register(Object tileEntity) {
        post(LOAD_EVENT, tileEntity);
    }

    static void unregister(Object tileEntity) {
        post(UNLOAD_EVENT, tileEntity);
    }

    private static void post(String eventClassName, Object tileEntity) {
        try {
            ClassLoader loader = tileEntity.getClass().getClassLoader();
            Class<?> energyTileClass = Class.forName(ENERGY_TILE, false, loader);
            // Use the IC2 API class loader so this also works with mod
            // class loaders that isolate API jars from the kanake loader.
            Class<?> eventClass = Class.forName(eventClassName, true,
                    energyTileClass.getClassLoader());
            Constructor<?> constructor;
            try {
                constructor = eventClass.getConstructor(energyTileClass);
            } catch (NoSuchMethodException ignored) {
                constructor = eventClass.getConstructor(TileEntity.class);
            }
            Event event = (Event) constructor.newInstance(tileEntity);
            MinecraftForge.EVENT_BUS.post(event);
        } catch (ReflectiveOperationException | LinkageError exception) {
            throw new IllegalStateException(
                    "Unable to register mana converter with IC2 EnergyNet", exception);
        }
    }
}
