package com.xyazh.kanake.block.blocks.manaconnector;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.api.IManaStorage;
import com.xyazh.kanake.block.blocks.BlockBase;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * A mana receiver or transmitter. It must be placed directly next to a block
 * whose tile entity implements {@link IManaStorage}; the {@link #FACING}
 * property points from the connector towards that storage, so the model can be
 * rotated for all six attachment sides.
 */
public class BlockManaConnector extends BlockBase implements ITileEntityProvider {
    public static final PropertyDirection FACING = BlockDirectional.FACING;

    private static final String TE_NAME = "mana_connector";
    private static boolean tileEntityRegistered = false;
    private static boolean rendererBound = false;

    private final ManaConnectorType connectorType;
    private final ManaConnectorTier connectorTier;

    public BlockManaConnector(String name, Material material,
                              ManaConnectorType connectorType,
                              ManaConnectorTier connectorTier) {
        super(name, material);
        this.connectorType = connectorType;
        this.connectorTier = connectorTier;
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.UP));
        this.setLightLevel(0.6F);
        this.setTickRandomly(false);

        if (!tileEntityRegistered) {
            GameRegistry.registerTileEntity(TileManaConnector.class,
                    new ResourceLocation(Kanake.MODID, TE_NAME));
            tileEntityRegistered = true;
        }
        if (!Kanake.proxy.isServer() && !rendererBound) {
            this.bindTileRender();
            rendererBound = true;
        }
    }

    public ManaConnectorType getConnectorType() {
        return this.connectorType;
    }

    public ManaConnectorTier getConnectorTier() {
        return this.connectorTier;
    }

    @SideOnly(Side.CLIENT)
    protected void bindTileRender() {
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                TileManaConnector.class,
                new com.xyazh.kanake.block.blocks.manaconnector.render.RenderTileManaConnector());
    }

    @Nonnull
    @Override
    public IBlockState getStateForPlacement(@Nonnull World worldIn, @Nonnull BlockPos pos,
                                            @Nonnull EnumFacing facing, float hitX, float hitY,
                                            float hitZ, int meta, @Nonnull EntityLivingBase placer) {
        // The clicked face points from the storage to the new connector, so the
        // direction back to the storage is its opposite.
        EnumFacing attached = facing.getOpposite();
        if (!(worldIn.getTileEntity(pos.offset(attached)) instanceof IManaStorage)) {
            attached = this.findAttachedFacing(worldIn, pos, attached);
        }
        return this.getDefaultState().withProperty(FACING, attached);
    }

    @Override
    public void onBlockPlacedBy(@Nonnull World worldIn, @Nonnull BlockPos pos,
                                @Nonnull IBlockState state, @Nonnull EntityLivingBase placer,
                                @Nonnull ItemStack stack) {
        if (worldIn.isRemote) {
            return;
        }
        EnumFacing current = state.getValue(FACING);
        if (!(worldIn.getTileEntity(pos.offset(current)) instanceof IManaStorage)) {
            EnumFacing attached = this.findAttachedFacing(worldIn, pos, current);
            if (attached != current) {
                worldIn.setBlockState(pos, state.withProperty(FACING, attached), 3);
            }
        }
    }

    @Override
    public void neighborChanged(@Nonnull IBlockState state, @Nonnull World worldIn,
                                @Nonnull BlockPos pos, @Nonnull net.minecraft.block.Block blockIn,
                                @Nonnull BlockPos fromPos) {
        if (worldIn.isRemote) {
            return;
        }
        EnumFacing current = state.getValue(FACING);
        if (worldIn.getTileEntity(pos.offset(current)) instanceof IManaStorage) {
            return;
        }
        EnumFacing attached = this.findAttachedFacing(worldIn, pos, current);
        if (attached != current) {
            worldIn.setBlockState(pos, state.withProperty(FACING, attached), 3);
        }
    }

    private EnumFacing findAttachedFacing(World worldIn, BlockPos pos, EnumFacing fallback) {
        for (EnumFacing side : EnumFacing.values()) {
            if (worldIn.getTileEntity(pos.offset(side)) instanceof IManaStorage) {
                return side;
            }
        }
        return fallback;
    }

    @Override
    public void breakBlock(@Nonnull World worldIn, @Nonnull BlockPos pos,
                           @Nonnull IBlockState state) {
        TileEntity tileEntity = worldIn.getTileEntity(pos);
        if (tileEntity instanceof TileManaConnector) {
            ((TileManaConnector) tileEntity).detachAllConnections();
        }
        super.breakBlock(worldIn, pos, state);
    }

    @Nonnull
    @Override
    public EnumBlockRenderType getRenderType(@Nonnull IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Nonnull
    @Override
    @SideOnly(Side.CLIENT)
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


    @Nonnull
    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.getFront(meta & 7);
        if (facing == null) {
            facing = EnumFacing.UP;
        }
        return this.getDefaultState().withProperty(FACING, facing);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    @Nonnull
    @Override
    public IBlockState withRotation(@Nonnull IBlockState state, @Nonnull Rotation rot) {
        return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Nonnull
    @Override
    public IBlockState withMirror(@Nonnull IBlockState state, @Nonnull Mirror mirrorIn) {
        return state.withRotation(mirrorIn.toRotation(state.getValue(FACING)));
    }

    @Nonnull
    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(@Nonnull World worldIn, int meta) {
        return new TileManaConnector();
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(@Nonnull ItemStack stack, @Nullable World worldIn,
                               @Nonnull List<String> tooltip, @Nonnull ITooltipFlag flag) {
        tooltip.add(I18n.format("tooltip.mana_connector.type",
                I18n.format(this.connectorType.getTranslationKey())));
        tooltip.add(I18n.format("tooltip.mana_connector.tier", this.connectorTier.getRoman()));
        tooltip.add(I18n.format("tooltip.mana_connector.connections",
                this.connectorTier.getMaxConnections()));
        tooltip.add(I18n.format("tooltip.mana_connector.rate",
                this.connectorTier.getTransferPerSecond()));
        tooltip.add(I18n.format("tooltip.mana_connector.range",
                this.connectorTier.getLosslessRange(),
                this.connectorTier.getMaxRange()));
        tooltip.add(I18n.format("tooltip.mana_connector.usage"));
    }
}

