package com.xyazh.kanake.block.blocks.manaconverter;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.block.blocks.BlockBase;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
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
 * Mana converter block. It accepts Forge Energy, RedstoneFlux and IC2 EU
 * (when the corresponding optional APIs are present) and turns them into mana.
 */
public class BlockManaConverter extends BlockBase implements ITileEntityProvider {
    public BlockManaConverter(String name, Material material) {
        super(name, material);
        this.setHardness(5.0F);
        this.setResistance(15.0F);
        this.setLightLevel(0.55F);
        GameRegistry.registerTileEntity(TileManaConverter.class,
                new ResourceLocation(Kanake.MODID, name));
        if (!Kanake.proxy.isServer()) {
            this.bindTileRender();
        }
    }

    @SideOnly(Side.CLIENT)
    protected void bindTileRender() {
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                TileManaConverter.class,
                new com.xyazh.kanake.block.blocks.manaconverter.render.RenderTileManaConverter());
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(@Nonnull World worldIn, int meta) {
        return new TileManaConverter();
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

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(@Nonnull ItemStack stack, @Nullable World worldIn,
                               @Nonnull List<String> tooltip, @Nonnull ITooltipFlag flag) {
        tooltip.add(I18n.format("tile.mana_converter.desc"));
        tooltip.add(I18n.format("tile.mana_converter.desc.1"));
        tooltip.add(I18n.format("tile.mana_converter.desc.2"));
        tooltip.add(I18n.format("tile.mana_converter.desc.3"));
    }
}
