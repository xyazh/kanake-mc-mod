package com.xyazh.kanake.block.blocks.refinery;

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
 * The mana refinery block. Right-click with items to insert them, or use an
 * empty hand to take an output stack (or the input when idle).
 */
public class BlockManaRefinery extends BlockBase implements ITileEntityProvider {
    public BlockManaRefinery(String name, Material material) {
        super(name, material);
        this.setHardness(4.0F);
        this.setResistance(12.0F);
        this.setLightLevel(0.35F);
        GameRegistry.registerTileEntity(TileManaRefinery.class,
                new ResourceLocation(Kanake.MODID, name));
        if (!Kanake.proxy.isServer()) {
            this.bindTileRender();
        }
    }

    @SideOnly(Side.CLIENT)
    protected void bindTileRender() {
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
                TileManaRefinery.class,
                new com.xyazh.kanake.block.blocks.refinery.render.RenderTileManaRefinery());
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(@Nonnull World worldIn, int meta) {
        return new TileManaRefinery();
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

    @Override
    public boolean onBlockActivated(@Nonnull World worldIn, @Nonnull BlockPos pos,
                                    @Nonnull IBlockState state, @Nonnull EntityPlayer playerIn,
                                    @Nonnull EnumHand hand, @Nonnull EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity tileEntity = worldIn.getTileEntity(pos);
        if (!(tileEntity instanceof TileManaRefinery)) {
            return false;
        }
        if (worldIn.isRemote) {
            return true;
        }

        TileManaRefinery refinery = (TileManaRefinery) tileEntity;
        ItemStack held = playerIn.getHeldItem(hand);
        if (held.isEmpty()) {
            ItemStack output = refinery.takeOutput();
            if (output.isEmpty()) {
                output = refinery.takeInput();
            }
            if (!output.isEmpty()) {
                if (!playerIn.inventory.addItemStackToInventory(output)) {
                    playerIn.dropItem(output, false);
                }
            }
            return true;
        }

        int inserted = refinery.insertInput(held);
        if (inserted > 0) {
            if (!playerIn.capabilities.isCreativeMode) {
                held.shrink(inserted);
            }
            return true;
        }
        return false;
    }

    @Override
    public void breakBlock(@Nonnull World worldIn, @Nonnull BlockPos pos,
                           @Nonnull IBlockState state) {
        TileEntity tileEntity = worldIn.getTileEntity(pos);
        if (tileEntity instanceof TileManaRefinery) {
            ((TileManaRefinery) tileEntity).dropContents(worldIn, pos);
        }
        super.breakBlock(worldIn, pos, state);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(@Nonnull ItemStack stack, @Nullable World worldIn,
                               @Nonnull List<String> tooltip, @Nonnull ITooltipFlag flag) {
        tooltip.add(I18n.format("tile.mana_refinery.desc"));
        tooltip.add(I18n.format("tile.mana_refinery.desc.1"));
        tooltip.add(I18n.format("tile.mana_refinery.desc.2"));
        tooltip.add(I18n.format("tile.mana_refinery.desc.3"));
    }
}
