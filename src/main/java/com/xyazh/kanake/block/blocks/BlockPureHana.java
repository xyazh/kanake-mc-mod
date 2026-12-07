package com.xyazh.kanake.block.blocks;

import com.xyazh.kanake.block.ModBlocks;
import com.xyazh.kanake.item.ItemBlockBase;
import com.xyazh.kanake.item.ModItems;
import com.xyazh.kanake.item.itemblock.ItemPureHanaSeed;
import com.xyazh.kanake.util.PlayerUtil;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import java.util.Random;

public class BlockPureHana extends BlockCropsBase {
    public static final EnumPlantType ORE_CROP = EnumPlantType.getPlantType("ore_crop");
    static Random rand = new Random();

    public BlockPureHana(String name) {
        super(name);
    }

    @Override
    protected ItemBlockBase getItemBlockBase() {
        if (this.itemBlockBase == null) {
            this.itemBlockBase = new ItemPureHanaSeed(this);
        }
        return this.itemBlockBase;
    }

    @Nonnull
    @Override
    protected Item getSeed() {
        return Items.AIR;
    }

    @Nonnull
    @Override
    protected Item getCrop() {
        return ModItems.PURE_HARMONIUM_CRYSTAL;
    }

    @Override
    public boolean canBlockStay(@Nonnull World worldIn, @Nonnull BlockPos pos, @Nonnull IBlockState state) {
        return this.canSustainBush(worldIn.getBlockState(pos.down()));
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        Block block = state.getBlock();
        return block == ModBlocks.HARMONIUM_CRYSTAL_ORE ||
                block == ModBlocks.PLANT_ACCELERATOR ||
                block == ModBlocks.HARMONIUM_CRYSTAL_BLOCK ||
                block == ModBlocks.HARMONIUM_CRYSTAL_PURE_BLOCK;
    }


    protected int getBonemealAgeIncrease(World worldIn) {
        return 0;
    }

    @Override
    public boolean canUseBonemeal(@Nonnull World worldIn, @Nonnull Random rand, @Nonnull BlockPos pos, @Nonnull IBlockState state) {
        return false;
    }

    @Override
    public int getLightValue(@Nonnull IBlockState state, @Nonnull IBlockAccess world, @Nonnull BlockPos pos) {
        return (int) ((float) this.getAge(state) / (float) this.getMaxAge() * 8);
    }

    @Override
    public boolean onBlockActivated(@Nonnull World worldIn, @Nonnull BlockPos pos, @Nonnull IBlockState state, @Nonnull EntityPlayer playerIn, @Nonnull EnumHand hand, @Nonnull EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!this.isMaxAge(state)) {
            return this.onItemUseToBlock(worldIn,pos,state,playerIn,hand,facing,hitX,hitY,hitZ);
        }
        this.dropBlockAsItem(worldIn, pos, state, 0);
        this.reGrow(worldIn, pos, state);
        return true;
    }

    public boolean onItemUseToBlock(@Nonnull World worldIn, @Nonnull BlockPos pos, @Nonnull IBlockState state, @Nonnull EntityPlayer playerIn, @Nonnull EnumHand hand, @Nonnull EnumFacing facing, float hitX, float hitY, float hitZ){
        if(!PlayerUtil.isMainHandItem(playerIn,ModItems.DUST_MAGIC)){
            return false;
        }
        if(!PlayerUtil.isCreative(playerIn)){
            PlayerUtil.countMainHandItemStack(playerIn,1);
        }
        int i = this.getAge(state)+1;
        int j = this.getMaxAge();
        if (i > j) {
            i = j;
        }
        worldIn.setBlockState(pos, this.withAge(i), 2);
        if (!worldIn.isRemote)
        {
            worldIn.playEvent(2005, pos, 0);
        }
        return true;
    }

    @Override
    public boolean useMinecraftEvent(){
        return false;
    }

    @Override
    public boolean canGrow(World worldIn, BlockPos pos, IBlockState state, boolean isClient) {
        return !this.isMaxAge(state);
    }

    @Override
    public void grow(World worldIn, BlockPos pos, IBlockState state) {
        int i = this.getAge(state) + 1;
        int j = this.getMaxAge();
        if (i > j) {
            i = j;
        }
        worldIn.setBlockState(pos, this.withAge(i), 2);
    }

    @Nonnull
    @Override
    public EnumPlantType getPlantType(@Nonnull IBlockAccess world, @Nonnull BlockPos pos) {
        return ORE_CROP;
    }
}
