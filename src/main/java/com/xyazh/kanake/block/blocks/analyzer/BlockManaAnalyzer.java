package com.xyazh.kanake.block.blocks.analyzer;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.block.blocks.BlockBase;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Mana analyzer block. Right-click with an item to insert one item; right-click
 * with an empty hand to take one output stack (or the input when idle).
 */
public class BlockManaAnalyzer extends BlockBase implements ITileEntityProvider {
    public BlockManaAnalyzer(String name, Material material) {
        super(name, material);
        this.setHardness(4.0F);
        this.setResistance(12.0F);
        this.setLightLevel(0.35F);
        GameRegistry.registerTileEntity(TileManaAnalyzer.class,
                new ResourceLocation(Kanake.MODID, name));
        if (!Kanake.proxy.isServer()) {
            this.bindTileRender();
        }
    }

    @SideOnly(Side.CLIENT)
    protected void bindTileRender() {
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                TileManaAnalyzer.class,
                new com.xyazh.kanake.block.blocks.analyzer.render.RenderTileManaAnalyzer());
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(@Nonnull World worldIn, int meta) {
        return new TileManaAnalyzer();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getBlockLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public boolean isFullCube(@Nonnull IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(@Nonnull IBlockState state) {
        return false;
    }

    @Override
    public boolean onBlockActivated(@Nonnull World worldIn, @Nonnull BlockPos pos,
                                    @Nonnull IBlockState state, @Nonnull EntityPlayer playerIn,
                                    @Nonnull EnumHand hand, @Nonnull EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity tileEntity = worldIn.getTileEntity(pos);
        if (!(tileEntity instanceof TileManaAnalyzer)) {
            return false;
        }
        if (worldIn.isRemote) {
            return true;
        }

        TileManaAnalyzer analyzer = (TileManaAnalyzer) tileEntity;
        ItemStack held = playerIn.getHeldItem(hand);
        if (held.isEmpty()) {
            ItemStack output = analyzer.takeOutput();
            if (output.isEmpty()) {
                output = analyzer.takeInput();
            }
            if (!output.isEmpty()) {
                if (!playerIn.inventory.addItemStackToInventory(output)) {
                    playerIn.dropItem(output, false);
                }
            }
            return true;
        }

        if (analyzer.insertInput(held)) {
            if (!playerIn.capabilities.isCreativeMode) {
                held.shrink(1);
            }
            return true;
        }
        return false;
    }

    @Override
    public void breakBlock(@Nonnull World worldIn, @Nonnull BlockPos pos,
                           @Nonnull IBlockState state) {
        TileEntity tileEntity = worldIn.getTileEntity(pos);
        if (tileEntity instanceof TileManaAnalyzer) {
            ((TileManaAnalyzer) tileEntity).dropContents(worldIn, pos);
        }
        super.breakBlock(worldIn, pos, state);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(@Nonnull ItemStack stack, @Nullable World worldIn,
                               @Nonnull List<String> tooltip, @Nonnull ITooltipFlag flag) {
        tooltip.add(I18n.format("tile.mana_analyzer.desc"));
        tooltip.add(I18n.format("tile.mana_analyzer.desc.1"));
        tooltip.add(I18n.format("tile.mana_analyzer.desc.2"));
        tooltip.add(I18n.format("tile.mana_analyzer.desc.3"));
    }
}
