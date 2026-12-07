package com.xyazh.kanake.block.blocks.sifter;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.block.blocks.BlockBase;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Sand sifter block.
 *
 * <p>The block itself is only a container and model; all processing is in
 * {@link TileSandSifter}. It must have a water block directly above it and at
 * least one adjacent container for its products.</p>
 */
public class BlockSandSifter extends BlockBase implements ITileEntityProvider {
    public BlockSandSifter(String name, Material material) {
        super(name, material);
        this.setHardness(3.5F);
        this.setResistance(12.0F);
        this.setSoundType(SoundType.METAL);
        this.setLightOpacity(0);
        GameRegistry.registerTileEntity(TileSandSifter.class,
                new ResourceLocation(Kanake.MODID, name));
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(@Nonnull World worldIn, int meta) {
        return new TileSandSifter();
    }

    @Nonnull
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
        tooltip.add(I18n.format("tile.sand_sifter.desc"));
        tooltip.add(I18n.format("tile.sand_sifter.desc.1"));
        tooltip.add(I18n.format("tile.sand_sifter.desc.2"));
        tooltip.add(I18n.format("tile.sand_sifter.desc.3"));
    }
}
