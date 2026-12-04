package com.xyazh.kanake.block.blocks;

import com.xyazh.kanake.block.ModBlocks;
import com.xyazh.kanake.init.ModCreativeTab;
import com.xyazh.kanake.item.ModItems;
import com.xyazh.kanake.particle.simple.SimpleParticle;
import com.xyazh.kanake.particle.simple.particles.WanaParticle;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import java.util.Random;

public class BlockHarmoniumCrystalOre extends BlockBase {
    public BlockHarmoniumCrystalOre(String name) {
        super(name, Blocks.EMERALD_ORE.getDefaultState().getMaterial());
        this.setCreativeTab(ModCreativeTab.KNK_MATERIALS);
        this.setTickRandomly(true);
    }

    @Nonnull
    public Item getItemDropped(@Nonnull IBlockState state, @Nonnull Random rand, int fortune) {
        return ModItems.HARMONIUM_CRYSTAL;
    }

    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        super.updateTick(worldIn, pos, state, rand);
        if (!worldIn.isAreaLoaded(pos, 1)) return;
        if (rand.nextFloat() > 0.005) {
            return;
        }
        BlockPos up = pos.up();
        if (!worldIn.isAirBlock(up)) {
            return;
        }
        worldIn.setBlockState(up, ModBlocks.PURE_HANA.getDefaultState());
    }

    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState stateIn, World worldIn, BlockPos pos, Random rand) {
    }

    public int tickRate(World worldIn) {
        return 1;
    }

    public void onEntityWalk(@Nonnull World worldIn, @Nonnull BlockPos pos, @Nonnull Entity entityIn) {
        if (entityIn instanceof EntitySlime) {
            entityIn.attackEntityFrom(DamageSource.CACTUS, 2);
        }
    }
}
