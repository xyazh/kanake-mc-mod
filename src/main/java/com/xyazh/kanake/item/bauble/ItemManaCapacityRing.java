package com.xyazh.kanake.item.bauble;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.data.ManaAttribute;
import com.xyazh.kanake.data.ManaData;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Ring that raises the player's maximum mana while equipped.
 *
 * <p>Two copies of the same ring can be worn in the two ring slots, so this
 * uses two different modifier UUIDs like the existing mana rings. Different
 * ring items derive different UUIDs from their registry name.</p>
 */
public class ItemManaCapacityRing extends ItemBaubleBase {
    private final UUID attributeUUID1;
    private final UUID attributeUUID2;
    private final AttributeModifier modifier1;
    private final AttributeModifier modifier2;

    public ItemManaCapacityRing(String name, double amount) {
        super(name);
        this.attributeUUID1 = UUID.nameUUIDFromBytes(
                (Kanake.MODID + ":" + name + ":mana1").getBytes(StandardCharsets.UTF_8));
        this.attributeUUID2 = UUID.nameUUIDFromBytes(
                (Kanake.MODID + ":" + name + ":mana2").getBytes(StandardCharsets.UTF_8));
        this.modifier1 = new AttributeModifier(
                this.attributeUUID1, Kanake.MODID + ":maxMana", amount,
                Constants.AttributeModifierOperation.ADD);
        this.modifier2 = new AttributeModifier(
                this.attributeUUID2, Kanake.MODID + ":maxMana", amount,
                Constants.AttributeModifierOperation.ADD);
    }

    @Override
    public void onEquipped(ItemStack itemstack, EntityLivingBase player) {
        IAttributeInstance attribute = player.getAttributeMap()
                .getAttributeInstance(ManaAttribute.MANA_ATTRIBUTE);
        if (attribute != null) {
            if (!attribute.hasModifier(this.modifier1)) {
                attribute.applyModifier(this.modifier1);
            } else if (!attribute.hasModifier(this.modifier2)) {
                attribute.applyModifier(this.modifier2);
            }
        }
        super.onEquipped(itemstack, player);
    }

    @Override
    public void onUnequipped(ItemStack itemstack, EntityLivingBase player) {
        IAttributeInstance attribute = player.getAttributeMap()
                .getAttributeInstance(ManaAttribute.MANA_ATTRIBUTE);
        if (attribute != null) {
            if (attribute.hasModifier(this.modifier1)) {
                attribute.removeModifier(this.modifier1);
            } else if (attribute.hasModifier(this.modifier2)) {
                attribute.removeModifier(this.modifier2);
            }
        }

        // Removing a large capacity bonus can leave the current mana above the
        // new maximum. Clamp it on the server and sync the HUD value.
        if (!player.world.isRemote && player instanceof EntityPlayer) {
            EntityPlayer entityPlayer = (EntityPlayer) player;
            double max = ManaData.getMax(entityPlayer);
            if (ManaData.get(entityPlayer) > max) {
                if (entityPlayer instanceof EntityPlayerMP) {
                    ManaData.setSync((EntityPlayerMP) entityPlayer, max);
                } else {
                    ManaData.set(entityPlayer, max);
                }
            }
        }
        super.onUnequipped(itemstack, player);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean hasEffect(ItemStack stack) {
        return true;
    }
}
