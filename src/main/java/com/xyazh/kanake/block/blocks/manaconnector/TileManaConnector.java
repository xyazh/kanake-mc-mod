package com.xyazh.kanake.block.blocks.manaconnector;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.api.IManaStorage;
import com.xyazh.kanake.block.blocks.TileBase;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Tile entity for a mana receiver or transmitter.
 *
 * <p>A transmitter extracts mana from the {@link IManaStorage} behind its
 * {@link BlockManaConnector#FACING} and pushes it into the storage behind each
 * connected receiver. Connections are stored symmetrically on both endpoints
 * and synchronised to the client for the link renderer.</p>
 */
public class TileManaConnector extends TileBase implements ITickable {
    private static final String TAG_CONNECTIONS = "connections";
    private static final String TAG_X = "x";
    private static final String TAG_Y = "y";
    private static final String TAG_Z = "z";

    private final List<BlockPos> connections = new ArrayList<>();
    private int validationTimer = 0;

    /**
     * Keep the connector renderer active beyond the normal chunk/TE view
     * distance so a link does not vanish when its transmitter is far away.
     */
    @SideOnly(Side.CLIENT)
    @Override
    public double getMaxRenderDistanceSquared() {
        return 65536.0D;
    }

    /**
     * An infinite render box disables frustum culling for this TESR so the
     * transmitter's link does not disappear when the transmitter is outside the
     * normal camera frustum.
     */
    @Nonnull
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(
                Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY,
                Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY
        );
    }

    private BlockManaConnector getConnectorBlock() {
        if (this.world == null) {
            return null;
        }
        Block block = this.world.getBlockState(this.pos).getBlock();
        return block instanceof BlockManaConnector ? (BlockManaConnector) block : null;
    }

    public ManaConnectorType getConnectorType() {
        BlockManaConnector block = this.getConnectorBlock();
        return block == null ? ManaConnectorType.RECEIVER : block.getConnectorType();
    }

    public ManaConnectorTier getConnectorTier() {
        BlockManaConnector block = this.getConnectorBlock();
        return block == null ? ManaConnectorTier.TIER_1 : block.getConnectorTier();
    }

    public boolean isTransmitter() {
        return this.getConnectorType().isTransmitter();
    }

    public boolean isReceiver() {
        return this.getConnectorType().isReceiver();
    }

    /** Direction from this connector towards the storage it is attached to. */
    public EnumFacing getAttachedFacing() {
        if (this.world == null || this.getConnectorBlock() == null) {
            return EnumFacing.UP;
        }
        IBlockState state = this.world.getBlockState(this.pos);
        return state.getValue(BlockManaConnector.FACING);
    }

    public TileEntity getAttachedStorageTile() {
        if (this.world == null) {
            return null;
        }
        return this.world.getTileEntity(this.pos.offset(this.getAttachedFacing()));
    }

    public IManaStorage getAttachedStorage() {
        TileEntity tileEntity = this.getAttachedStorageTile();
        return tileEntity instanceof IManaStorage ? (IManaStorage) tileEntity : null;
    }

    public boolean isAttachedToStorage() {
        return this.getAttachedStorage() != null;
    }

    /** World-space point at the emitter head from which links leave. */
    public double getLinkX() {
        Vec3i direction = this.getAttachedFacing().getOpposite().getDirectionVec();
        return this.pos.getX() + 0.5D + direction.getX() * this.getConnectorTier().getEmitterOffset();
    }

    public double getLinkY() {
        Vec3i direction = this.getAttachedFacing().getOpposite().getDirectionVec();
        return this.pos.getY() + 0.5D + direction.getY() * this.getConnectorTier().getEmitterOffset();
    }

    public double getLinkZ() {
        Vec3i direction = this.getAttachedFacing().getOpposite().getDirectionVec();
        return this.pos.getZ() + 0.5D + direction.getZ() * this.getConnectorTier().getEmitterOffset();
    }

    public double getDistanceTo(BlockPos other) {
        double dx = this.pos.getX() - other.getX();
        double dy = this.pos.getY() - other.getY();
        double dz = this.pos.getZ() - other.getZ();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public double getTransferEfficiency(double distance) {
        return this.getConnectorTier().getEfficiency(distance);
    }

    public static boolean isInfiniteStorage(IManaStorage storage) {
        return storage != null && Double.isInfinite(storage.getMaxManaStored());
    }

    /**
     * Client-side check used for mana-flow particles. The link itself is
     * rendered independently so the connection remains visible while mana is
     * empty, full, or its remote chunk is not loaded.
     */
    public boolean isLinkActive(BlockPos targetPos) {
        if (!this.isTransmitter() || this.world == null) {
            return false;
        }
        TileEntity targetTile = this.world.getTileEntity(targetPos);
        if (!(targetTile instanceof TileManaConnector)) {
            return false;
        }
        TileManaConnector receiver = (TileManaConnector) targetTile;
        if (!receiver.isReceiver() || receiver.getConnectorTier() != this.getConnectorTier()) {
            return false;
        }
        if (!this.hasConnection(targetPos) || !receiver.hasConnection(this.pos)) {
            return false;
        }
        double distance = this.getDistanceTo(targetPos);
        if (this.getTransferEfficiency(distance) <= 0.0D) {
            return false;
        }

        IManaStorage source = this.getAttachedStorage();
        IManaStorage sink = receiver.getAttachedStorage();
        if (source == null || sink == null) {
            return false;
        }
        if (source.isManaEmpty() || (!isInfiniteStorage(sink) && sink.isFull())) {
            return false;
        }
        if (!source.canWork(this) || !source.canExtract(this)) {
            return false;
        }
        return sink.canWork(receiver);
    }

    private void transferTick() {
        IManaStorage source = this.getAttachedStorage();
        if (source == null || source.isManaEmpty()) {
            return;
        }
        if (!source.canWork(this) || !source.canExtract(this)) {
            return;
        }

        List<BlockPos> snapshot = this.getConnections();
        if (snapshot.isEmpty()) {
            return;
        }
        for (BlockPos targetPos : snapshot) {
            if (!this.world.isBlockLoaded(targetPos)) {
                // Do not drop links just because the other chunk is unloaded.
                continue;
            }
            TileEntity targetTile = this.world.getTileEntity(targetPos);
            if (!(targetTile instanceof TileManaConnector)) {
                this.removeConnection(targetPos);
                continue;
            }
            TileManaConnector receiver = (TileManaConnector) targetTile;
            if (!receiver.isReceiver()
                    || receiver.getConnectorTier() != this.getConnectorTier()) {
                this.removeConnection(targetPos);
                continue;
            }
            if (!receiver.hasConnection(this.pos)) {
                this.removeConnection(targetPos);
                continue;
            }

            IManaStorage sink = receiver.getAttachedStorage();
            if (sink == null || !sink.canWork(receiver)) {
                continue;
            }
            if (!isInfiniteStorage(sink) && sink.isFull()) {
                continue;
            }

            double distance = this.getDistanceTo(targetPos);
            double efficiency = this.getTransferEfficiency(distance);
            if (efficiency <= 0.0D) {
                continue;
            }
            double capacity = isInfiniteStorage(sink)
                    ? Double.POSITIVE_INFINITY : sink.remain();
            if (capacity <= 0.0D) {
                continue;
            }

            double rate = this.getConnectorTier().getTransferPerTick();
            double deliverable = Math.min(rate * efficiency, capacity);
            if (deliverable <= 0.0D) {
                continue;
            }
            double extracted = source.extractMana(deliverable / efficiency);
            if (extracted <= 0.0D) {
                break;
            }
            double delivered = extracted * efficiency;
            if (isInfiniteStorage(sink)) {
                sink.receiveMana(delivered);
            } else {
                double rejected = sink.receiveMana(delivered);
                if (rejected > 0.0D) {
                    source.receiveMana(rejected);
                }
            }
        }
    }


    private void validateConnections() {
        if (this.world == null || this.world.isRemote) {
            return;
        }
        boolean changed = false;
        Iterator<BlockPos> iterator = this.connections.iterator();
        while (iterator.hasNext()) {
            BlockPos other = iterator.next();
            if (!this.world.isBlockLoaded(other)) {
                continue;
            }
            TileEntity otherTile = this.world.getTileEntity(other);
            if (!(otherTile instanceof TileManaConnector)) {
                iterator.remove();
                changed = true;
                continue;
            }
            TileManaConnector connector = (TileManaConnector) otherTile;
            if (connector.isTransmitter() == this.isTransmitter()
                    || connector.getConnectorTier() != this.getConnectorTier()
                    || !connector.hasConnection(this.pos)) {
                iterator.remove();
                changed = true;
            }
        }
        if (changed) {
            this.markDirty();
            this.notifySync();
        }
    }

    public boolean addConnection(BlockPos other) {
        if (other == null || other.equals(this.pos)) {
            return false;
        }
        if (this.connections.contains(other)) {
            return true;
        }
        if (this.connections.size() >= this.getConnectorTier().getMaxConnections()) {
            return false;
        }
        this.connections.add(other);
        this.markDirty();
        this.notifySync();
        return true;
    }

    public boolean removeConnection(BlockPos other) {
        boolean removed = this.connections.remove(other);
        if (removed) {
            this.markDirty();
            this.notifySync();
        }
        return removed;
    }

    public boolean hasConnection(BlockPos other) {
        return this.connections.contains(other);
    }

    public int getConnectionCount() {
        return this.connections.size();
    }

    public List<BlockPos> getConnections() {
        return new ArrayList<>(this.connections);
    }

    /**
     * Removes every link from both endpoints. Called before the block and its
     * tile entity disappear.
     */
    public void detachAllConnections() {
        if (this.world == null) {
            return;
        }
        List<BlockPos> snapshot = this.getConnections();
        for (BlockPos other : snapshot) {
            TileEntity otherTile = this.world.getTileEntity(other);
            if (otherTile instanceof TileManaConnector) {
                ((TileManaConnector) otherTile).removeConnection(this.pos);
            }
        }
        if (!this.connections.isEmpty()) {
            this.connections.clear();
            this.markDirty();
        }
    }


    @Override
    public void update() {
        if (this.world == null) {
            return;
        }
        if (this.world.isRemote) {
            if (this.isTransmitter()) {
                this.clientTick();
            }
            return;
        }
        if (++this.validationTimer >= 20) {
            this.validationTimer = 0;
            this.validateConnections();
        }
        if (this.isTransmitter()) {
            this.transferTick();
        }
    }

    private void clientTick() {
        if (this.connections.isEmpty()) {
            return;
        }
        long worldTime = this.world.getTotalWorldTime();
        for (BlockPos targetPos : this.getConnections()) {
            if (!this.isLinkActive(targetPos)) {
                continue;
            }
            TileEntity targetTile = this.world.getTileEntity(targetPos);
            if (!(targetTile instanceof TileManaConnector)) {
                continue;
            }
            TileManaConnector receiver = (TileManaConnector) targetTile;
            double distance = this.getDistanceTo(targetPos);
            // Keep roughly six motes alive per link: one spawn per
            // (travel time / 6), staggered by the target position.
            int interval = Math.max(3, (int) Math.ceil(distance / 0.35D / 6.0D));
            if (Math.floorMod(targetPos.hashCode(), interval)
                    != (int) (worldTime % interval)) {
                continue;
            }
            Kanake.proxy.spawnManaFlowParticle(this.world,
                    this.getLinkX(), this.getLinkY(), this.getLinkZ(),
                    receiver.getLinkX(), receiver.getLinkY(), receiver.getLinkZ(),
                    this.getConnectorTier().getColor(), 1.4F);
        }
    }

    private void notifySync() {
        if (this.world == null || this.world.isRemote) {
            return;
        }
        IBlockState state = this.world.getBlockState(this.pos);
        this.world.notifyBlockUpdate(this.pos, state, state,
                Constants.BlockFlags.SEND_TO_CLIENTS);
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.readConnections(compound);
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(@Nonnull NBTTagCompound compound) {
        super.writeToNBT(compound);
        this.writeConnections(compound);
        return compound;
    }

    @Nonnull
    @Override
    public NBTTagCompound getUpdateTag() {
        return this.writeToNBT(new NBTTagCompound());
    }

    @Override
    public void handleUpdateTag(@Nonnull NBTTagCompound tag) {
        this.readFromNBT(tag);
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        NBTTagCompound compound = new NBTTagCompound();
        this.writeConnections(compound);
        return new SPacketUpdateTileEntity(this.pos, 1, compound);
    }

    @Override
    public void onDataPacket(@Nonnull NetworkManager manager,
                             @Nonnull SPacketUpdateTileEntity packet) {
        this.readConnections(packet.getNbtCompound());
    }

    private void writeConnections(NBTTagCompound compound) {
        NBTTagList list = new NBTTagList();
        for (BlockPos pos : this.connections) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger(TAG_X, pos.getX());
            tag.setInteger(TAG_Y, pos.getY());
            tag.setInteger(TAG_Z, pos.getZ());
            list.appendTag(tag);
        }
        compound.setTag(TAG_CONNECTIONS, list);
    }

    private void readConnections(NBTTagCompound compound) {
        this.connections.clear();
        NBTTagList list = compound.getTagList(TAG_CONNECTIONS,
                Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); ++i) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            BlockPos pos = new BlockPos(tag.getInteger(TAG_X),
                    tag.getInteger(TAG_Y), tag.getInteger(TAG_Z));
            if (!pos.equals(this.pos) && !this.connections.contains(pos)) {
                this.connections.add(pos);
            }
        }
    }
}

