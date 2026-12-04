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
import net.minecraftforge.fml.common.Loader;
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
    private static final String IC2_TILE_CLASS_NAME =
            "com.xyazh.kanake.block.blocks.manaconverter.TileManaConverterIc2";
    private static boolean ic2TileClassChecked = false;
    private static Class<? extends TileEntity> ic2TileClass = null;

    public BlockManaConverter(String name, Material material) {
        super(name, material);
        this.setHardness(5.0F);
        this.setResistance(15.0F);
        this.setLightLevel(0.55F);
        GameRegistry.registerTileEntity(TileManaConverter.class,
                new ResourceLocation(Kanake.MODID, name));
        Class<? extends TileEntity> ic2Class = findIc2TileClass();
        if (ic2Class != null) {
            GameRegistry.registerTileEntity(ic2Class,
                    new ResourceLocation(Kanake.MODID, name + "_ic2"));
        }
        if (!Kanake.proxy.isServer()) {
            this.bindTileRender();
        }
    }

    /**
     * Loads the IC2-facing subclass by name only when IC2 is installed. The
     * base converter and this block therefore have no IC2 type references in
     * their constant pools, which keeps the machine usable without IC2.
     */
    @SuppressWarnings("unchecked")
    private static Class<? extends TileEntity> findIc2TileClass() {
        if (ic2TileClassChecked) {
            return ic2TileClass;
        }
        ic2TileClassChecked = true;
        if (!Loader.isModLoaded("ic2")) {
            return null;
        }
        try {
            Class<?> clazz = Class.forName(IC2_TILE_CLASS_NAME);
            if (TileEntity.class.isAssignableFrom(clazz)) {
                ic2TileClass = clazz.asSubclass(TileEntity.class);
            }
        } catch (ClassNotFoundException | LinkageError exception) {
            if (Kanake.logger != null) {
                Kanake.logger.warn("IC2 is loaded but the optional mana converter " +
                        "tile entity could not be loaded; using the base converter.", exception);
            }
        }
        return ic2TileClass;
    }

    @SideOnly(Side.CLIENT)
    protected void bindTileRender() {
        com.xyazh.kanake.block.blocks.manaconverter.render.RenderTileManaConverter renderer =
                new com.xyazh.kanake.block.blocks.manaconverter.render.RenderTileManaConverter();
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                TileManaConverter.class, renderer);
        Class<? extends TileEntity> ic2Class = findIc2TileClass();
        if (ic2Class != null) {
            // Also bind the subclass; some TESR dispatcher versions only look
            // up the exact tile entity class.
            net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                    (Class) ic2Class, renderer);
        }
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(@Nonnull World worldIn, int meta) {
        Class<? extends TileEntity> ic2Class = findIc2TileClass();
        if (ic2Class != null) {
            try {
                return ic2Class.getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException | LinkageError exception) {
                if (Kanake.logger != null) {
                    Kanake.logger.warn("Failed to create the IC2 mana converter; " +
                            "falling back to the base tile entity.", exception);
                }
            }
        }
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
