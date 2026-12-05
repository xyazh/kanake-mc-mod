package com.xyazh.kanake.entity;

import com.xyazh.kanake.block.ModBlocks;
import com.xyazh.kanake.recipes.worldcraft.WorldCraftRecipe;
import com.xyazh.kanake.recipes.worldcraft.WorldCraftRecipes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Dropped altar core item. It watches nearby dropped structure materials and
 * creates the corresponding one-click placer when the full structure has been
 * offered at the same spot.
 *
 * <p>Only the server performs the recipe check. The entity is registered and
 * rendered because it must survive chunk save/load while the player gathers
 * the materials.</p>
 */
public class EntityAltarCoreItem extends EntityItem {
    private static final double MATERIAL_RADIUS = 2.0D;
    private static final int CHECK_INTERVAL = 10;

    private int craftCheck;
    private boolean crafting;

    public EntityAltarCoreItem(World worldIn) {
        super(worldIn);
        this.setNoDespawn();
        this.craftCheck = 20;
    }

    public EntityAltarCoreItem(World worldIn, double x, double y, double z,
                               @Nonnull ItemStack stack) {
        super(worldIn, x, y, z, stack);
        this.setNoDespawn();
        this.setPickupDelay(20);
        this.craftCheck = 20;
    }

    public static boolean isCoreItem(@Nonnull ItemStack stack) {
        return !stack.isEmpty()
                && (stack.getItem() == net.minecraft.item.Item.getItemFromBlock(ModBlocks.PRAISE_ALTAR)
                || stack.getItem() == net.minecraft.item.Item.getItemFromBlock(ModBlocks.MONO));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote || this.isDead || this.crafting) {
            return;
        }
        if (--this.craftCheck > 0) {
            return;
        }
        this.craftCheck = CHECK_INTERVAL;
        this.tryCraft();
    }

    private void tryCraft() {
        ItemStack coreStack = this.getItem();
        WorldCraftRecipe recipe = WorldCraftRecipes.findForCore(coreStack);
        if (recipe == null) {
            return;
        }
        List<EntityItem> candidates = this.world.getEntitiesWithinAABB(
                EntityItem.class, this.getEntityBoundingBox().grow(MATERIAL_RADIUS),
                entity -> entity != this
                        && !entity.isDead
                        && !(entity instanceof EntityAltarCoreItem)
                        && !isCoreItem(entity.getItem()));
        List<ItemStack> materials = recipe.getMaterials();
        for (ItemStack required : materials) {
            int found = 0;
            for (EntityItem candidate : candidates) {
                ItemStack stack = candidate.getItem();
                if (WorldCraftRecipe.sameItem(required, stack)) {
                    found += stack.getCount();
                }
            }
            if (found < required.getCount()) {
                return;
            }
        }

        this.crafting = true;
        for (ItemStack required : materials) {
            int remaining = required.getCount();
            for (EntityItem candidate : candidates) {
                if (candidate.isDead || remaining <= 0) {
                    continue;
                }
                ItemStack stack = candidate.getItem();
                if (!WorldCraftRecipe.sameItem(required, stack)) {
                    continue;
                }
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
                if (stack.isEmpty()) {
                    candidate.setDead();
                }
            }
        }

        this.setDead();
        EntityItem output = new EntityItem(this.world, this.posX, this.posY + 0.2D,
                this.posZ, recipe.getOutput());
        output.setDefaultPickupDelay();
        this.world.spawnEntity(output);
        this.world.playSound(null, this.posX, this.posY, this.posZ,
                SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS,
                0.8F, 0.9F);
        this.world.spawnParticle(EnumParticleTypes.ENCHANTMENT_TABLE,
                this.posX, this.posY + 0.35D, this.posZ,
                0.0D, 0.08D, 0.0D);
    }
}
