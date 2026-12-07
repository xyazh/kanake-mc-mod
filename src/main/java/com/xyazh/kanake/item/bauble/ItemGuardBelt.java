package com.xyazh.kanake.item.bauble;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Belt that spends mana to offset part of incoming damage and prevents death
 * while the remaining mana fraction is above the belt's threshold.
 */
public class ItemGuardBelt extends ItemBaubleBase {
    private final float absorption;
    private final float deathManaThreshold;

    public ItemGuardBelt(String name, float absorption, float deathManaThreshold) {
        super(name);
        setBaubleType(BELT);
        this.absorption = absorption;
        this.deathManaThreshold = deathManaThreshold;
    }

    /**
     * Fraction of the final damage that this belt tries to pay with mana.
     */
    public float getAbsorption() {
        return this.absorption;
    }

    /**
     * Minimum remaining mana fraction required to cancel a lethal hit.
     */
    public float getDeathManaThreshold() {
        return this.deathManaThreshold;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public boolean hasEffect(ItemStack stack) {
        return this.absorption >= 0.75F || super.hasEffect(stack);
    }
}
