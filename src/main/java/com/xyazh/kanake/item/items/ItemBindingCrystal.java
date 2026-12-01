package com.xyazh.kanake.item.items;

import com.xyazh.kanake.block.blocks.manaconnector.ManaConnectorTier;
import com.xyazh.kanake.block.blocks.manaconnector.TileManaConnector;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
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
import java.util.Locale;

/**
 * Binding crystal for mana connectors.
 *
 * <p>The first right-click on a connector records its position in the item's
 * NBT. Right-clicking another connector of the same tier creates a two-way
 * link and clears the record. To create several links from one connector,
 * simply right-click that connector again before the next receiver. The
 * sneak-right-click clears the recorded position.</p>
 */
public class ItemBindingCrystal extends ItemBase {
    private static final String TAG_BINDING = "mana_binding";
    private static final String TAG_X = "x";
    private static final String TAG_Y = "y";
    private static final String TAG_Z = "z";
    private static final String TAG_DIM = "dim";
    private static final String TAG_TYPE = "type";
    private static final String TAG_TIER = "tier";

    public ItemBindingCrystal(String name) {
        super(name);
        this.setMaxStackSize(1);
    }

    @Nonnull
    @Override
    public EnumActionResult onItemUse(@Nonnull EntityPlayer player, @Nonnull World worldIn,
                                      @Nonnull BlockPos pos, @Nonnull EnumHand hand,
                                      @Nonnull EnumFacing facing, float hitX, float hitY,
                                      float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        if (!(stack.getItem() instanceof ItemBindingCrystal)) {
            return EnumActionResult.PASS;
        }
        if (worldIn.isRemote) {
            TileEntity tile = worldIn.getTileEntity(pos);
            return tile instanceof TileManaConnector
                    ? EnumActionResult.SUCCESS : EnumActionResult.PASS;
        }

        if (player.isSneaking()) {
            boolean hadBinding = getBinding(stack) != null;
            clearBinding(stack);
            message(player, hadBinding ? "message.binding_crystal.cleared"
                    : "message.binding_crystal.nothing");
            return EnumActionResult.SUCCESS;
        }

        TileEntity tile = worldIn.getTileEntity(pos);
        if (!(tile instanceof TileManaConnector)) {
            return EnumActionResult.PASS;
        }
        TileManaConnector connector = (TileManaConnector) tile;
        if (!connector.isAttachedToStorage()) {
            message(player, "message.binding_crystal.no_storage");
            return EnumActionResult.SUCCESS;
        }

        BlockPos bound = getBinding(stack);
        if (bound == null) {
            saveBinding(stack, worldIn.provider.getDimension(), connector);
            message(player, "message.binding_crystal.saved",
                    pos.getX(), pos.getY(), pos.getZ());
            return EnumActionResult.SUCCESS;
        }
        if (bound.equals(pos)) {
            message(player, "message.binding_crystal.already_marked");
            return EnumActionResult.SUCCESS;
        }
        if (getBindingDimension(stack) != worldIn.provider.getDimension()) {
            message(player, "message.binding_crystal.dimension_mismatch");
            return EnumActionResult.SUCCESS;
        }
        if (!worldIn.isBlockLoaded(bound)) {
            message(player, "message.binding_crystal.target_missing");
            return EnumActionResult.SUCCESS;
        }
        TileEntity firstTile = worldIn.getTileEntity(bound);
        if (!(firstTile instanceof TileManaConnector)) {
            clearBinding(stack);
            message(player, "message.binding_crystal.target_missing");
            return EnumActionResult.SUCCESS;
        }
        if (this.tryConnect((TileManaConnector) firstTile, connector, player)) {
            clearBinding(stack);
        }
        return EnumActionResult.SUCCESS;
    }

    @Nonnull
    @Override
    public ActionResult<ItemStack> onItemRightClick(@Nonnull World world, @Nonnull EntityPlayer player,
                                                    @Nonnull EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSneaking() && getBinding(stack) != null) {
            if (!world.isRemote) {
                clearBinding(stack);
                message(player, "message.binding_crystal.cleared");
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        return new ActionResult<>(EnumActionResult.PASS, stack);
    }

    private boolean tryConnect(TileManaConnector first, TileManaConnector second,
                               EntityPlayer player) {
        if (first.getPos().equals(second.getPos())) {
            message(player, "message.binding_crystal.already_marked");
            return false;
        }
        if (first.getConnectorTier() != second.getConnectorTier()) {
            message(player, "message.binding_crystal.same_tier");
            return false;
        }
        if (first.isTransmitter() == second.isTransmitter()) {
            message(player, "message.binding_crystal.need_pair");
            return false;
        }
        if (!first.isAttachedToStorage() || !second.isAttachedToStorage()) {
            message(player, "message.binding_crystal.no_storage");
            return false;
        }

        double distance = first.getDistanceTo(second.getPos());
        ManaConnectorTier tier = first.getConnectorTier();
        if (distance >= tier.getMaxRange()) {
            message(player, "message.binding_crystal.too_far",
                    String.format(Locale.ROOT, "%.1f", distance),
                    String.format(Locale.ROOT, "%.0f", tier.getMaxRange()));
            return false;
        }
        if (first.hasConnection(second.getPos())) {
            message(player, "message.binding_crystal.already_connected");
            return false;
        }

        int maxConnections = tier.getMaxConnections();
        if (first.getConnectionCount() >= maxConnections) {
            message(player, "message.binding_crystal.full",
                    first.getConnectionCount(), maxConnections);
            return false;
        }
        if (second.getConnectionCount() >= maxConnections) {
            message(player, "message.binding_crystal.full",
                    second.getConnectionCount(), maxConnections);
            return false;
        }

        if (!first.addConnection(second.getPos())) {
            message(player, "message.binding_crystal.full",
                    first.getConnectionCount(), maxConnections);
            return false;
        }
        if (!second.addConnection(first.getPos())) {
            first.removeConnection(second.getPos());
            message(player, "message.binding_crystal.full",
                    second.getConnectionCount(), maxConnections);
            return false;
        }

        double efficiency = tier.getEfficiency(distance);
        message(player, "message.binding_crystal.connected",
                String.format(Locale.ROOT, "%.1f", distance),
                String.format(Locale.ROOT, "%.0f", efficiency * 100.0D));
        return true;
    }

    private static void saveBinding(ItemStack stack, int dimension,
                                    TileManaConnector connector) {
        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            root = new NBTTagCompound();
            stack.setTagCompound(root);
        }
        NBTTagCompound tag = new NBTTagCompound();
        BlockPos pos = connector.getPos();
        tag.setInteger(TAG_X, pos.getX());
        tag.setInteger(TAG_Y, pos.getY());
        tag.setInteger(TAG_Z, pos.getZ());
        tag.setInteger(TAG_DIM, dimension);
        tag.setString(TAG_TYPE, connector.getConnectorType().name());
        tag.setInteger(TAG_TIER, connector.getConnectorTier().getLevel());
        root.setTag(TAG_BINDING, tag);
    }

    @Nullable
    private static NBTTagCompound getBindingTag(ItemStack stack) {
        NBTTagCompound root = stack.getTagCompound();
        if (root == null || !root.hasKey(TAG_BINDING)) {
            return null;
        }
        return root.getCompoundTag(TAG_BINDING);
    }

    @Nullable
    public static BlockPos getBinding(ItemStack stack) {
        NBTTagCompound tag = getBindingTag(stack);
        if (tag == null || !tag.hasKey(TAG_X) || !tag.hasKey(TAG_Y) || !tag.hasKey(TAG_Z)) {
            return null;
        }
        return new BlockPos(tag.getInteger(TAG_X), tag.getInteger(TAG_Y),
                tag.getInteger(TAG_Z));
    }

    private static int getBindingDimension(ItemStack stack) {
        NBTTagCompound tag = getBindingTag(stack);
        return tag == null ? 0 : tag.getInteger(TAG_DIM);
    }

    private static void clearBinding(ItemStack stack) {
        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            return;
        }
        root.removeTag(TAG_BINDING);
        if (root.hasNoTags()) {
            stack.setTagCompound(null);
        }
    }

    private static void message(EntityPlayer player, String key, Object... args) {
        player.sendStatusMessage(new TextComponentTranslation(key, args), true);
    }


    @SideOnly(Side.CLIENT)
    @Override
    public boolean hasEffect(@Nonnull ItemStack stack) {
        return getBinding(stack) != null;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(@Nonnull ItemStack stack, @Nullable World worldIn,
                               @Nonnull List<String> tooltip, @Nonnull ITooltipFlag flag) {
        tooltip.add(I18n.format("tooltip.binding_crystal.usage.0"));
        tooltip.add(I18n.format("tooltip.binding_crystal.usage.1"));
        tooltip.add(I18n.format("tooltip.binding_crystal.usage.2"));

        BlockPos pos = getBinding(stack);
        if (pos != null) {
            NBTTagCompound tag = getBindingTag(stack);
            String type = tag == null ? "" : tag.getString(TAG_TYPE);
            int tierLevel = tag == null ? 1 : tag.getInteger(TAG_TIER);
            String typeKey = "TRANSMITTER".equals(type)
                    ? "mana_connector.type.transmitter" : "mana_connector.type.receiver";
            tooltip.add(I18n.format("tooltip.binding_crystal.bound",
                    I18n.format(typeKey),
                    ManaConnectorTier.byLevel(tierLevel).getRoman(),
                    pos.getX(), pos.getY(), pos.getZ()));
        }
    }
}

