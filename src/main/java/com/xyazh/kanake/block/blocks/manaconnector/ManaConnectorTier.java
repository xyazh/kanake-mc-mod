package com.xyazh.kanake.block.blocks.manaconnector;

import com.xyazh.kanake.common.ConfigLoader;

/**
 * Level data shared by mana receivers and transmitters.
 *
 * <p>Only connectors of the same tier may be linked. Higher tiers support more
 * simultaneous links, move mana faster and keep the lossless range longer.
 * The maximum link count of each tier is read from the
 * {@code mana_connectors} config category.</p>
 *
 * <p>Loss model: up to {@link #losslessRange} blocks a link transfers without
 * loss. From there the efficiency falls linearly to 0% at {@link #maxRange};
 * links at or beyond {@code maxRange} cannot be created.</p>
 */
public enum ManaConnectorTier {
    TIER_1(1, "I", 4, 2.0D, 8.0D, 16.0D, 0xFF66E6, -0.08D),
    TIER_2(2, "II", 16, 8.0D, 24.0D, 48.0D, 0xD24DFF, 0.04D),
    TIER_3(3, "III", 64, 32.0D, 64.0D, 128.0D, 0xA64DFF, 0.10D);

    /** Ticks per second used only for tooltip display. */
    public static final double TICKS_PER_SECOND = 20.0D;

    private final int level;
    private final String roman;
    private final int maxConnections;
    private final double transferPerTick;
    private final double losslessRange;
    private final double maxRange;
    private final int color;
    /**
     * Distance from the block centre to the emitter head along the exposed
     * direction. The model is shorter than one block, so links must start at
     * the actual head instead of the block face.
     */
    private final double emitterOffset;

    ManaConnectorTier(int level, String roman, int maxConnections,
                      double transferPerTick, double losslessRange,
                      double maxRange, int color, double emitterOffset) {
        this.level = level;
        this.roman = roman;
        this.maxConnections = maxConnections;
        this.transferPerTick = transferPerTick;
        this.losslessRange = losslessRange;
        this.maxRange = maxRange;
        this.color = color;
        this.emitterOffset = emitterOffset;
    }

    public int getLevel() {
        return this.level;
    }

    public String getRoman() {
        return this.roman;
    }

    public int getMaxConnections() {
        switch (this.level) {
            case 2:
                return Math.max(1, ConfigLoader.manaConnectorTier2MaxConnections);
            case 3:
                return Math.max(1, ConfigLoader.manaConnectorTier3MaxConnections);
            case 1:
            default:
                return Math.max(1, ConfigLoader.manaConnectorTier1MaxConnections);
        }
    }

    /** Mana moved per tick by one link. */
    public double getTransferPerTick() {
        return this.transferPerTick;
    }

    public double getTransferPerSecond() {
        return this.transferPerTick * TICKS_PER_SECOND;
    }

    public double getLosslessRange() {
        return this.losslessRange;
    }

    public double getMaxRange() {
        return this.maxRange;
    }

    public int getColor() {
        return this.color;
    }

    public double getEmitterOffset() {
        return this.emitterOffset;
    }

    /**
     * @return 0.0 (100% loss) to 1.0 (lossless) for the supplied block distance
     */
    public double getEfficiency(double distance) {
        if (distance <= this.losslessRange) {
            return 1.0D;
        }
        if (distance >= this.maxRange) {
            return 0.0D;
        }
        double span = this.maxRange - this.losslessRange;
        if (span <= 0.0D) {
            return 0.0D;
        }
        return 1.0D - (distance - this.losslessRange) / span;
    }

    public static ManaConnectorTier byLevel(int level) {
        for (ManaConnectorTier tier : values()) {
            if (tier.level == level) {
                return tier;
            }
        }
        return TIER_1;
    }
}
