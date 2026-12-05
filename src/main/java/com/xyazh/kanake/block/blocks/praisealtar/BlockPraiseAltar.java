package com.xyazh.kanake.block.blocks.praisealtar;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.block.blocks.BlockBase;
import com.xyazh.kanake.block.blocks.praisealtar.render.RenderTilePraiseAltarMana;
import com.xyazh.kanake.init.ModCreativeTab;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Praise altar core block.
 */
public class BlockPraiseAltar extends BlockBase implements ITileEntityProvider {
    public BlockPraiseAltar(String name) {
        super(name, Material.ROCK);
        this.setCreativeTab(ModCreativeTab.KNK_MACHINES);
        this.setLightLevel(0.7F);
        this.setLightOpacity(0);
        this.setHardness(8.0F);
        this.setResistance(30.0F);
        GameRegistry.registerTileEntity(TilePraiseAltar.class,
                new ResourceLocation(Kanake.MODID, name));
        // The output item is displayed by the inherited
        // TileManaWithForeverEntity EntityForeverItem; this TESR only draws
        // the internal mana liquid.
        if (!Kanake.proxy.isServer()) {
            this.bindManaRenderer();
        }
    }

    @SideOnly(Side.CLIENT)
    protected void bindManaRenderer() {
        ClientRegistry.bindTileEntitySpecialRenderer(TilePraiseAltar.class,
                new RenderTilePraiseAltarMana());
    }

    @Nonnull
    @Override
    public EnumBlockRenderType getRenderType(@Nonnull IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public boolean isOpaqueCube(@Nonnull IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(@Nonnull IBlockState state) {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getBlockLayer() {
        // The altar model contains a glass reservoir in addition to solid
        // quartz/crystal parts.
        return BlockRenderLayer.CUTOUT;
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(@Nonnull World worldIn, int meta) {
        return new TilePraiseAltar();
    }

    @Override
    public boolean onBlockActivated(@Nonnull World worldIn, @Nonnull BlockPos pos,
                                    @Nonnull IBlockState state, @Nonnull EntityPlayer playerIn,
                                    @Nonnull EnumHand hand, @Nonnull EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (worldIn.isRemote) {
            return true;
        }
        TileEntity tileEntity = worldIn.getTileEntity(pos);
        if (tileEntity instanceof TilePraiseAltar) {
            return ((TilePraiseAltar) tileEntity).onActivated(playerIn, hand);
        }
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(@Nonnull ItemStack stack, @Nullable World worldIn,
                               @Nonnull List<String> tooltip, @Nonnull ITooltipFlag flagIn) {
        tooltip.add(I18n.format("tile.praise_altar.desc"));
        tooltip.add(I18n.format("tile.praise_altar.desc.1"));
        tooltip.add(I18n.format("tile.praise_altar.desc.2"));
    }

    @Override
    public void breakBlock(@Nonnull World worldIn, @Nonnull BlockPos pos,
                           @Nonnull IBlockState state) {
        if (!worldIn.isRemote) {
            TileEntity tileEntity = worldIn.getTileEntity(pos);
            if (tileEntity instanceof TilePraiseAltar) {
                ((TilePraiseAltar) tileEntity).drop();
            }
        }
        super.breakBlock(worldIn, pos, state);
    }
}
