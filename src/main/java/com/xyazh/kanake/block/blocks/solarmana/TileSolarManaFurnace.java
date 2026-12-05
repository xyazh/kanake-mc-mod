package com.xyazh.kanake.block.blocks.solarmana;

import com.xyazh.kanake.block.blocks.TileManaStorageBase;
import com.xyazh.kanake.common.ConfigLoader;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;

import javax.annotation.Nonnull;

/**
 * Mana storage for the solar focus furnace.
 *
 * <p>It is intentionally extract-only: {@link #receiveMana(double)},
 * {@link #setManaStored(double)} and {@link #setFull()} never add mana. Mana is
 * generated internally only when it is daytime, there is no block above, and
 * the sky light / sun brightness are high enough.</p>
 */
public class TileSolarManaFurnace extends TileManaStorageBase {
    /** Full storage is intentionally small, matching the "slow trickle" role. */
    public static final double MAX_MANA = 200.0D;
    /** Maximum generation per tick at perfect sunlight. */
    public static final double MANA_PER_TICK = 0.05D;
    /** Recheck the column above at most once per second. */
    private static final int SKY_CHECK_INTERVAL = 20;
    /** Per-tick interpolation factor for the client-side liquid level. */
    private static final double DISPLAY_SMOOTHING = 0.20D;
    /** Do not draw the liquid until the smoothed amount reaches this value. */
    private static final double MIN_RENDER_MANA = 2.0D;
    /** Once visible, keep the liquid until it falls below this smaller value. */
    private static final double MIN_RENDER_MANA_OFF = 1.0D;

    private int skyCheckTimer = 0;
    private boolean hasClearSky = false;
    private boolean working = false;
    private double displayedManaStored = -1.0D;
    private boolean renderManaFill = false;

    public TileSolarManaFurnace() {
        super();
        this.maxManaStored = ConfigLoader.solarFurnaceMaxMana;
    }

    public boolean isWorking() {
        return this.working;
    }

    /**
     * Client-side smoothed amount used by the tank renderer. This prevents a
     * small fill from snapping to zero (and back) when mana is added and
     * extracted in alternating ticks.
     */
    public double getDisplayedManaStored() {
        if (this.displayedManaStored < 0.0D) {
            this.displayedManaStored = this.getManaStored();
            this.renderManaFill = this.displayedManaStored >= MIN_RENDER_MANA;
        }
        return this.displayedManaStored;
    }

    /**
     * The liquid is intentionally hidden below a small amount instead of being
     * drawn for every value above zero. This suppresses the sub-pixel surface
     * flicker when a nearly empty container is filled and drained in turns.
     */
    public boolean shouldRenderManaFill() {
        this.getDisplayedManaStored();
        return this.renderManaFill;
    }

    private void updateDisplayedManaStored() {
        double target = this.getManaStored();
        if (this.displayedManaStored < 0.0D) {
            this.displayedManaStored = target;
            this.renderManaFill = this.displayedManaStored >= MIN_RENDER_MANA;
            return;
        }
        double difference = target - this.displayedManaStored;
        if (Math.abs(difference) < 0.0001D) {
            this.displayedManaStored = target;
        } else {
            this.displayedManaStored += difference * DISPLAY_SMOOTHING;
        }

        if (this.renderManaFill) {
            if (this.displayedManaStored < MIN_RENDER_MANA_OFF) {
                this.renderManaFill = false;
            }
        } else if (this.displayedManaStored >= MIN_RENDER_MANA) {
            this.renderManaFill = true;
        }
    }

    @Override
    public void update() {
        super.update();
        if (this.world == null) {
            return;
        }
        if (this.world.isRemote) {
            this.updateDisplayedManaStored();
            return;
        }
        boolean previous = this.working;
        this.working = false;
        this.generateMana();
        if (this.working != previous) {
            this.setShouldSync();
        }
    }

    private void generateMana() {
        if (this.isFull() || !this.world.isDaytime()) {
            return;
        }

        if (--this.skyCheckTimer <= 0) {
            this.skyCheckTimer = SKY_CHECK_INTERVAL;
            this.hasClearSky = this.checkClearSky();
        }
        if (!this.hasClearSky) {
            return;
        }

        BlockPos above = this.pos.up();
        int skyLight = this.world.getLightFor(EnumSkyBlock.SKY, above);
        if (skyLight <= 0) {
            return;
        }

        // Includes world time (celestial angle), rain and thunder.
        float sunBrightness = this.world.getSunBrightnessFactor(1.0F);
        if (sunBrightness <= 0.01F) {
            return;
        }
        double lightFactor = skyLight / 15.0D;
        double generated = MANA_PER_TICK * sunBrightness * lightFactor;
        if (generated <= 0.0D) {
            return;
        }

        this.manaStored = Math.min(this.maxManaStored, this.manaStored + generated);
        this.working = true;
        this.markDirty();
        this.setShouldSync();
    }

    /**
     * Strict check: every position between the furnace and the world ceiling
     * must be air. Unlike the heightmap-based {@code canSeeSky}, transparent
     * blocks above the furnace also block generation.
     */
    private boolean checkClearSky() {
        if (!this.world.canSeeSky(this.pos.up())) {
            return false;
        }
        int top = this.world.getHeight();
        for (int y = this.pos.getY() + 1; y < top; ++y) {
            BlockPos check = new BlockPos(this.pos.getX(), y, this.pos.getZ());
            IBlockState state = this.world.getBlockState(check);
            if (!state.getBlock().isAir(state, this.world, check)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        NBTTagCompound compound = new NBTTagCompound();
        compound.setDouble("manaStored", this.getManaStored());
        compound.setBoolean("working", this.working);
        return new SPacketUpdateTileEntity(this.pos, 1, compound);
    }

    @Override
    public void onDataPacket(@Nonnull NetworkManager manager,
                             @Nonnull SPacketUpdateTileEntity packet) {
        super.onDataPacket(manager, packet);
        this.working = packet.getNbtCompound().getBoolean("working");
    }

    @Nonnull
    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound compound = super.getUpdateTag();
        compound.setBoolean("working", this.working);
        return compound;
    }

    @Override
    public void handleUpdateTag(@Nonnull NBTTagCompound tag) {
        super.handleUpdateTag(tag);
        this.working = tag.getBoolean("working");
    }

    /**
     * The solar furnace is extract-only; all incoming mana is rejected.
     */
    @Override
    public double receiveMana(double n) {
        return n;
    }

    @Override
    public void setFull() {
        // Do not allow external filling.
    }

    @Override
    public void setManaStored(double n) {
        // Do not allow external filling.
    }
}

