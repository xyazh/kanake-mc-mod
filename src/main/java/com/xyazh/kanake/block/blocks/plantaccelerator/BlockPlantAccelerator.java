package com.xyazh.kanake.block.blocks.plantaccelerator;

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
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Plant accelerator block. The block acts as a valid crop soil on its top
 * face, so normal seed items can plant directly above it.
 */
public class BlockPlantAccelerator extends BlockBase implements ITileEntityProvider {
    public BlockPlantAccelerator(String name, Material material) {
        super(name, material);
        this.setHardness(4.0F);
        this.setResistance(12.0F);
        this.setLightLevel(0.25F);
        GameRegistry.registerTileEntity(TilePlantAccelerator.class,
                new ResourceLocation(Kanake.MODID, name));
        if (!Kanake.proxy.isServer()) {
            this.bindTileRender();
        }
    }

    @SideOnly(Side.CLIENT)
    protected void bindTileRender() {
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                TilePlantAccelerator.class,
                new com.xyazh.kanake.block.blocks.plantaccelerator.render.RenderTilePlantAccelerator());
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(@Nonnull World worldIn, int meta) {
        return new TilePlantAccelerator();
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

    /**
     * Makes the top face usable as crop soil. Forge's seed placement calls this
     * hook on the block below the future crop.
     */
    @Override
    public boolean canSustainPlant(@Nonnull IBlockState state,
                                   @Nonnull IBlockAccess world,
                                   @Nonnull BlockPos pos,
                                   @Nonnull EnumFacing direction,
                                   @Nonnull IPlantable plantable) {
        if (direction == EnumFacing.UP) {
            EnumPlantType type = plantable.getPlantType(
                    world, pos.offset(direction));
            // Crop / Plains cover normal crops and flowers. Nether is used by
            // nether wart (ItemSeeds and BlockBush both ask the soil block via
            // canSustainPlant in 1.12.2).
            if (type == EnumPlantType.Crop || type == EnumPlantType.Plains
                    || type == EnumPlantType.Nether) {
                return true;
            }
        }
        return super.canSustainPlant(state, world, pos, direction, plantable);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(@Nonnull ItemStack stack, @Nullable World worldIn,
                               @Nonnull List<String> tooltip, @Nonnull ITooltipFlag flag) {
        tooltip.add(I18n.format("tile.plant_accelerator.desc"));
        tooltip.add(I18n.format("tile.plant_accelerator.desc.1"));
        tooltip.add(I18n.format("tile.plant_accelerator.desc.2"));
        tooltip.add(I18n.format("tile.plant_accelerator.desc.3"));
    }
}
