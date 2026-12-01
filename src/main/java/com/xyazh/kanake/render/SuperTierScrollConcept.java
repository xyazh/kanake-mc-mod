package com.xyazh.kanake.render;

/**
 * Visual identity of a super-tier spell icon.
 *
 * <p>Each concept owns the accent colour of its casting array and 3D spell
 * object, plus a dark colour for the array platform. The actual geometry is
 * built procedurally by {@link ScrollItemStackRenderer}; this enum
 * intentionally contains no client-only Minecraft types so it can be loaded on
 * both sides.</p>
 */
public enum SuperTierScrollConcept {
    /** {@code scroll_sky_strike} - Heaven's Judgment (天罚). */
    SKY_STRIKE(0x93E6FF, 0x15313F),
    /** {@code scroll_heaven_strike} - Sky Strike (天击). */
    HEAVEN_STRIKE(0xA45CFF, 0x240B3A),
    /** Wrath of God (神之怒). */
    GOD_WRATH(0xFFD34E, 0x3A2608),
    /** Silent Rain (静寂之雨). */
    SILENT_RAIN(0x9DC8E8, 0x1B2E3B),
    /** Nuclear Strike (核击). */
    NUCLEAR_STRIKE(0xFF9A33, 0x3A2008),
    /** Black Hole (黑洞). */
    BLACK_HOLE(0x8E5CFF, 0x100A20),
    /** Star (恒星). */
    STAR(0xFFB43C, 0x3A2108),
    /** Wide-Area Lightning (广域雷击). */
    WIDE_LIGHTNING(0x54F2FF, 0x08333B);

    /** Bright colour used for the array rings, runes and spell highlights. */
    public final int accent;
    /** Dark colour used for the horizontal array platform. */
    public final int dark;

    SuperTierScrollConcept(int accent, int dark) {
        this.accent = accent;
        this.dark = dark;
    }
}
