package com.xyazh.kanake.block.blocks.solarmana;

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
 * Solar mana focus furnace.
 *
 * <p>The block itself is only a container; the generation logic lives in
 * {@link TileSolarManaFurnace}. It slowly produces mana while it is daytime
 * and the block above has a clear view of the sky.</p>
 */
public class BlockSolarManaFurnace extends BlockBase implements ITileEntityProvider {
    public BlockSolarManaFurnace(String name, Material material) {
        super(name, material);
        this.setLightLevel(0.9F);
        this.setTickRandomly(false);
        GameRegistry.registerTileEntity(TileSolarManaFurnace.class,
                new ResourceLocation(Kanake.MODID, name));
        if (!Kanake.proxy.isServer()) {
            this.bindTileRender();
        }
    }

    @SideOnly(Side.CLIENT)
    protected void bindTileRender() {
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                TileSolarManaFurnace.class,
                new com.xyazh.kanake.block.blocks.solarmana.render.RenderTileSolarManaFurnace());
    }

    @Override
    public boolean isFullCube(@Nonnull IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(@Nonnull IBlockState state) {
        return false;
    }

    @Nonnull
    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getBlockLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(@Nonnull World worldIn, int meta) {
        return new TileSolarManaFurnace();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(@Nonnull ItemStack stack, @Nullable World worldIn,
                               @Nonnull List<String> tooltip, @Nonnull ITooltipFlag flag) {
        tooltip.add(I18n.format("tile.solar_mana_furnace.desc"));
        tooltip.add(I18n.format("tile.solar_mana_furnace.desc.1"));
    }
}
