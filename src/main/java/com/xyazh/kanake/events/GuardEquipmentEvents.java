package com.xyazh.kanake.events;

import baubles.api.BaublesApi;
import baubles.api.cap.IBaublesItemHandler;
import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.data.ManaData;
import com.xyazh.kanake.item.armor.ItemSetArmor;
import com.xyazh.kanake.item.bauble.ItemGuardBelt;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketUpdateHealth;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Unified guard equipment handler for guard belts and armor sets.
 *
 * <p>Mana absorption from the belt and armor is added together and capped at
 * 100%. The death-protection threshold is max(0, 1 - totalManaAbsorption).
 * Armor fixed reduction is a separate percentage. Ten mana cancel one point
 * of damage.</p>
 */
@Mod.EventBusSubscriber(modid = Kanake.MODID)
public final class GuardEquipmentEvents {
    private static final double MANA_PER_DAMAGE = 10.0D;
    private static final EntityEquipmentSlot[] ARMOR_SLOTS = {
            EntityEquipmentSlot.HEAD,
            EntityEquipmentSlot.CHEST,
            EntityEquipmentSlot.LEGS,
            EntityEquipmentSlot.FEET
    };

    private GuardEquipmentEvents() {
    }

    private static float getBeltAbsorption(EntityPlayer player) {
        IBaublesItemHandler handler = BaublesApi.getBaublesHandler(player);
        if (handler == null) {
            return 0.0F;
        }
        float best = 0.0F;
        for (int slot = 0; slot < handler.getSlots(); ++slot) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof ItemGuardBelt) {
                best = Math.max(best, ((ItemGuardBelt) stack.getItem()).getAbsorption());
            }
        }
        return best;
    }

    private static ArmorStats getArmorStats(EntityPlayer player) {
        float fixedReduction = 0.0F;
        float manaAbsorption = 0.0F;
        int pieces = 0;
        for (EntityEquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getItemStackFromSlot(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof ItemSetArmor)) {
                continue;
            }
            ItemSetArmor armor = (ItemSetArmor) stack.getItem();
            fixedReduction += armor.getFixedReduction();
            manaAbsorption += armor.getManaAbsorption();
            ++pieces;
        }
        return new ArmorStats(fixedReduction, manaAbsorption, pieces);
    }

    private static GuardStats getGuardStats(EntityPlayer player) {
        float beltAbsorption = getBeltAbsorption(player);
        ArmorStats armor = getArmorStats(player);
        float totalManaAbsorption = Math.min(1.0F,
                beltAbsorption + armor.manaAbsorption);
        float deathThreshold = Math.max(0.0F, 1.0F - totalManaAbsorption);
        boolean active = beltAbsorption > 0.0F || armor.pieces > 0;
        return new GuardStats(armor.fixedReduction, totalManaAbsorption,
                deathThreshold, active);
    }

    private static void payMana(EntityPlayer player, double mana) {
        if (player instanceof EntityPlayerMP) {
            ManaData.subSync((EntityPlayerMP) player, mana);
        } else {
            ManaData.sub(player, mana);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onLivingDamage(LivingDamageEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (event.isCanceled() || entity.world.isRemote
                || !(entity instanceof EntityPlayer)) {
            return;
        }

        EntityPlayer player = (EntityPlayer) entity;
        GuardStats stats = getGuardStats(player);
        if (!stats.active) {
            return;
        }

        float amount = event.getAmount();
        if (amount <= 0.0F) {
            return;
        }

        float fixedReduction = amount * stats.fixedReduction;
        double manaNeeded = amount * stats.manaAbsorption * MANA_PER_DAMAGE;
        double mana = ManaData.get(player);
        double usedMana = Math.min(manaNeeded, Math.max(0.0D, mana));
        float manaOffset = (float) (usedMana / MANA_PER_DAMAGE);

        if (usedMana > 0.0D) {
            payMana(player, usedMana);
        }
        event.setAmount(Math.max(0.0F, amount - fixedReduction - manaOffset));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onLivingDeath(LivingDeathEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote || !(entity instanceof EntityPlayer)) {
            return;
        }

        EntityPlayer player = (EntityPlayer) entity;
        GuardStats stats = getGuardStats(player);
        if (!stats.active || stats.manaAbsorption <= 0.0F) {
            return;
        }

        double maxMana = ManaData.getMax(player);
        if (maxMana <= 0.0D) {
            return;
        }
        double ratio = ManaData.get(player) / maxMana;
        if (ratio <= stats.deathThreshold) {
            return;
        }

        event.setCanceled(true);
        player.isDead = false;
        player.deathTime = 0;
        player.setHealth(Math.max(1.0F, player.getMaxHealth()));

        if (player instanceof EntityPlayerMP) {
            EntityPlayerMP mp = (EntityPlayerMP) player;
            if (mp.connection != null) {
                mp.connection.sendPacket(new SPacketUpdateHealth(
                        mp.getHealth(),
                        mp.getFoodStats().getFoodLevel(),
                        mp.getFoodStats().getSaturationLevel()));
            }
        }
    }

    private static final class ArmorStats {
        private final float fixedReduction;
        private final float manaAbsorption;
        private final int pieces;

        private ArmorStats(float fixedReduction, float manaAbsorption, int pieces) {
            this.fixedReduction = fixedReduction;
            this.manaAbsorption = manaAbsorption;
            this.pieces = pieces;
        }
    }

    private static final class GuardStats {
        private final float fixedReduction;
        private final float manaAbsorption;
        private final float deathThreshold;
        private final boolean active;

        private GuardStats(float fixedReduction, float manaAbsorption,
                           float deathThreshold, boolean active) {
            this.fixedReduction = fixedReduction;
            this.manaAbsorption = manaAbsorption;
            this.deathThreshold = deathThreshold;
            this.active = active;
        }
    }
}
