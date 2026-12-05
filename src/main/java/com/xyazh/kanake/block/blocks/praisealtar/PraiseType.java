package com.xyazh.kanake.block.blocks.praisealtar;

import com.xyazh.kanake.item.ModItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * The seven concept values used by the praise altar. The declaration order is
 * also the order used by the recipe string format.
 */
public enum PraiseType {
    ICE("ice", "praiseIce"),
    FIRE("fire", "praiseFire"),
    SPEED("speed", "praiseSpeed"),
    MAGIC("magic", "praiseMagic"),
    SPACETIME("spacetime", "praiseSpacetime"),
    QUANTITY("quantity", "praiseQuantity"),
    OPPOSITE("opposite", "praiseOpposite");

    private final String id;
    private final String nbtKey;

    PraiseType(String id, String nbtKey) {
        this.id = id;
        this.nbtKey = nbtKey;
    }

    public String getId() {
        return this.id;
    }

    public String getNbtKey() {
        return this.nbtKey;
    }

    public String getTranslationKey() {
        return "praise.kanake." + this.id;
    }

    public static int count() {
        return values().length;
    }

    public static double[] newValues() {
        return new double[count()];
    }

    /**
     * Maps a concept item to its praise type. Only the seven exact concept
     * items are accepted; unrelated items return {@code null}.
     */
    public static PraiseType byConceptItem(Item item) {
        if (item == ModItems.ICE_CONCEPT) {
            return ICE;
        }
        if (item == ModItems.FIRE_CONCEPT) {
            return FIRE;
        }
        if (item == ModItems.SPEED_CONCEPT) {
            return SPEED;
        }
        if (item == ModItems.MAGIC_CONCEPT) {
            return MAGIC;
        }
        if (item == ModItems.SPACETIME_CONCEPT) {
            return SPACETIME;
        }
        if (item == ModItems.QUANTITY_CONCEPT) {
            return QUANTITY;
        }
        if (item == ModItems.OPPOSITE_CONCEPT) {
            return OPPOSITE;
        }
        return null;
    }

    public static PraiseType byConceptItem(ItemStack stack) {
        return stack == null || stack.isEmpty() ? null : byConceptItem(stack.getItem());
    }

    public Item getConceptItem() {
        switch (this) {
            case ICE:
                return ModItems.ICE_CONCEPT;
            case FIRE:
                return ModItems.FIRE_CONCEPT;
            case SPEED:
                return ModItems.SPEED_CONCEPT;
            case MAGIC:
                return ModItems.MAGIC_CONCEPT;
            case SPACETIME:
                return ModItems.SPACETIME_CONCEPT;
            case QUANTITY:
                return ModItems.QUANTITY_CONCEPT;
            case OPPOSITE:
                return ModItems.OPPOSITE_CONCEPT;
            default:
                return ModItems.MAGIC_CONCEPT;
        }
    }

    public ItemStack getConceptStack(int count) {
        return new ItemStack(this.getConceptItem(), Math.max(1, count));
    }
}
