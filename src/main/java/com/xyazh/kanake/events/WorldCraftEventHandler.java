package com.xyazh.kanake.events;

import com.xyazh.kanake.entity.EntityAltarCoreItem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Replaces freshly spawned altar core drops with EntityAltarCoreItem so they
 * can watch for the structure-material world-crafting recipe.
 */
@Mod.EventBusSubscriber(modid = com.xyazh.kanake.Kanake.MODID)
public final class WorldCraftEventHandler {
    private WorldCraftEventHandler() {
    }

    @SubscribeEvent
    public static void onEntityJoinWorld(EntityJoinWorldEvent event) {
        World world = event.getWorld();
        if (world.isRemote) {
            return;
        }
        Entity entity = event.getEntity();
        if (!(entity instanceof EntityItem) || entity instanceof EntityAltarCoreItem) {
            return;
        }
        ItemStack stack = ((EntityItem) entity).getItem();
        if (!EntityAltarCoreItem.isCoreItem(stack)) {
            return;
        }

        event.setCanceled(true);
        EntityAltarCoreItem replacement = new EntityAltarCoreItem(world,
                entity.posX, entity.posY, entity.posZ, stack.copy());
        replacement.motionX = entity.motionX;
        replacement.motionY = entity.motionY;
        replacement.motionZ = entity.motionZ;
        replacement.setPickupDelay(20);
        world.spawnEntity(replacement);
    }
}
