package com.xyazh.kanake.item.items;

import com.xyazh.kanake.block.blocks.praisealtar.PraiseAltarStructure;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * One-click placement tool for the praise altar multiblock.
 */
public class ItemPraiseAltarSP extends ItemBase {
    public ItemPraiseAltarSP(String name) {
        super(name);
    }

    @Nonnull
    @Override
    public EnumActionResult onItemUse(@Nonnull EntityPlayer player, @Nonnull World worldIn,
                                      @Nonnull BlockPos pos, @Nonnull EnumHand hand,
                                      @Nonnull EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (worldIn.isRemote) {
            return EnumActionResult.SUCCESS;
        }
        // The first tier starts one block above the clicked ground, so the
        // core (three tiers above it) is four blocks above the clicked block.
        // Clamp the core into the clicked chunk, matching the pedestal-altar
        // placer and keeping the whole 11x11 footprint chunk-local.
        BlockPos corePos = PraiseAltarStructure.alignCoreToChunk(pos.up(4));
        if (corePos.getY() + PraiseAltarStructure.CROWN_Y >= worldIn.getHeight()
                || !PraiseAltarStructure.canPlace(worldIn, corePos)) {
            player.sendStatusMessage(
                    new TextComponentTranslation("message.praise_altar_sp.fail"), true);
            return EnumActionResult.FAIL;
        }

        PraiseAltarStructure.place(worldIn, corePos);
        if (!player.isCreative()) {
            player.getHeldItem(hand).shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(@Nonnull ItemStack stack, @Nullable World worldIn,
                               @Nonnull List<String> tooltip, @Nonnull ITooltipFlag flagIn) {
        tooltip.add(I18n.format("item.praise_altar_sp.desc"));
    }
}
