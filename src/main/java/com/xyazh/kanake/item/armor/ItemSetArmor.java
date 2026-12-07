package com.xyazh.kanake.item.armor;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.item.ModItems;
import com.xyazh.kanake.util.IHasModel;
import net.minecraft.entity.Entity;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;

/**
 * Armor item carrying the per-piece fixed reduction and mana absorption
 * values for the waste-iron and magic-iron sets. The actual diamond armor
 * values and toughness come from ArmorMaterial.DIAMOND.
 */
public class ItemSetArmor extends ItemArmor implements IHasModel {
    private final String textureSet;
    private final float fixedReduction;
    private final float manaAbsorption;

    public ItemSetArmor(String name, EntityEquipmentSlot slot, String textureSet,
                        float fixedReduction, float manaAbsorption) {
        super(ArmorMaterial.DIAMOND, slot == EntityEquipmentSlot.LEGS ? 1 : 0, slot);
        setRegistryName(name);
        setUnlocalizedName(name);
        this.textureSet = textureSet;
        this.fixedReduction = fixedReduction;
        this.manaAbsorption = manaAbsorption;
        ModItems.ITEMS.add(this);
    }

    /**
     * The base material is diamond, so this doubles the diamond durability
     * for both the waste-iron and magic-iron sets.
     */
    @Override
    public int getMaxDamage() {
        return super.getMaxDamage() * 2;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity,
                                  EntityEquipmentSlot slot, String type) {
        return "kanake:textures/models/armor/" + this.textureSet
                + "_layer_" + (slot == EntityEquipmentSlot.LEGS ? 2 : 1) + ".png";
    }

    @Override
    public boolean getIsRepairable(@Nonnull ItemStack toRepair,
                                   @Nonnull ItemStack repair) {
        if (repair.isEmpty()) {
            return false;
        }
        Item item = repair.getItem();
        return "ws".equals(this.textureSet)
                ? item == ModItems.WS_WS_INGOT
                : item == ModItems.WS_MAGIC_INGOT;
    }

    public float getFixedReduction() {
        return this.fixedReduction;
    }

    public float getManaAbsorption() {
        return this.manaAbsorption;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerModels() {
        Kanake.proxy.registerItemRenderer(this, 0, "inventory");
    }
}
