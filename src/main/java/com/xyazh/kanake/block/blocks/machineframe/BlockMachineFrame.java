package com.xyazh.kanake.block.blocks.machineframe;

import com.xyazh.kanake.block.blocks.BlockBase;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * An empty machine shell made from the common lower body of the mana machines:
 * base plate, four corner pillars and glass side panels. It deliberately has
 * no tile entity or top machinery, so it can be used as a decorative frame or
 * as a future modular-machine component.
 */
public class BlockMachineFrame extends BlockBase {
    public BlockMachineFrame(String name) {
        super(name, Material.ROCK);
        this.setHardness(4.0F);
        this.setResistance(12.0F);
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
        tooltip.add(I18n.format("tile.machine_frame.desc"));
    }
}
