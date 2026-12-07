package com.xyazh.kanake.item.bauble;

import com.xyazh.kanake.data.ManaData;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

/**
 * Ring that restores a fixed amount of mana every five seconds while worn.
 * Baubles calls {@link #onWornTick(ItemStack, EntityLivingBase)} every tick;
 * only the server is allowed to change mana, so the HUD stays authoritative.
 */
public class ItemManaRegenRing extends ItemBaubleBase {
    /** Five seconds at 20 TPS. */
    public static final int RESTORE_INTERVAL = 100;

    private final double manaPerRestore;

    public ItemManaRegenRing(String name, double manaPerRestore) {
        super(name);
        this.manaPerRestore = manaPerRestore;
    }

    @Override
    public void onWornTick(ItemStack itemstack, EntityLivingBase player) {
        if (player == null || player.world == null || player.world.isRemote) {
            return;
        }
        if (!player.isEntityAlive() || !(player instanceof EntityPlayer)) {
            return;
        }

        EntityPlayer entityPlayer = (EntityPlayer) player;
        if (entityPlayer.ticksExisted % RESTORE_INTERVAL != 0) {
            return;
        }
        if (ManaData.isFull(entityPlayer)) {
            return;
        }

        if (entityPlayer instanceof EntityPlayerMP) {
            ManaData.addSync((EntityPlayerMP) entityPlayer, this.manaPerRestore);
        } else {
            ManaData.add(entityPlayer, this.manaPerRestore);
        }
    }
}
