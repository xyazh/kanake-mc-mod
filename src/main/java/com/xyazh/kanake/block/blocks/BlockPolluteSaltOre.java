package com.xyazh.kanake.block.blocks;

import com.xyazh.kanake.item.ModItems;
import com.xyazh.kanake.init.ModCreativeTab;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;
import java.util.Random;

/**
 * Polluted salt ore. Normal mining drops one to three polluted salt; silk
 * touch preserves the ore block itself.
 */
public class BlockPolluteSaltOre extends BlockBase {
    public BlockPolluteSaltOre(String name) {
        super(name, net.minecraft.block.material.Material.ROCK);
        this.setCreativeTab(ModCreativeTab.KNK_BLOCKS);
        this.setHardness(3.0F);
        this.setResistance(3.0F);
    }

    @Override
    @Nonnull
    public Item getItemDropped(@Nonnull IBlockState state, @Nonnull Random rand, int fortune) {
        return ModItems.WS_POLLUTE_SALT;
    }

    @Override
    public int quantityDropped(@Nonnull Random random) {
        return 1 + random.nextInt(3);
    }

    @Override
    @Nonnull
    public ItemStack getSilkTouchDrop(@Nonnull IBlockState state) {
        return new ItemStack(this);
    }
}
