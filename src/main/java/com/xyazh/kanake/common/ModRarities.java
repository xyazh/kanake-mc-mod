package com.xyazh.kanake.common;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Shared rarity data for runes and emblems.
 *
 * <p>The rarity decides how likely an item is to appear in chests or witch
 * drops, and how much mana the magic inscriber needs to copy an emblem. The
 * concept entry is the ingredient that must accompany an emblem base and a
 * dye when that emblem is copied.</p>
 */
public final class ModRarities {
    public enum Tier {
        COMMON,
        UNCOMMON,
        RARE,
        EPIC;

        public String id() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    public static final class EmblemInfo {
        private final int commandId;
        private final Tier tier;
        private final String concept;

        private EmblemInfo(int commandId, Tier tier, String concept) {
            this.commandId = commandId;
            this.tier = tier;
            this.concept = concept;
        }

        public int getCommandId() {
            return this.commandId;
        }

        public Tier getTier() {
            return this.tier;
        }

        public String getConcept() {
            return this.concept;
        }

        public int getCopyManaCost() {
            return copyManaCost(this.tier);
        }
    }

    private static final Map<Integer, EmblemInfo> EMBLEMS = new LinkedHashMap<>();
    private static final Map<String, Tier> RUNES = new HashMap<>();

    static {
        addEmblem(4, Tier.COMMON, "speed_concept");
        addEmblem(5, Tier.UNCOMMON, "speed_concept");
        addEmblem(6, Tier.UNCOMMON, "speed_concept");
        addEmblem(10, Tier.RARE, "quantity_concept");
        addEmblem(18, Tier.COMMON, "fire_concept");
        addEmblem(19, Tier.COMMON, "ice_concept");
        addEmblem(21, Tier.COMMON, "spacetime_concept");
        addEmblem(22, Tier.COMMON, "spacetime_concept");
        addEmblem(23, Tier.UNCOMMON, "magic_concept");
        addEmblem(24, Tier.UNCOMMON, "opposite_concept");
        addEmblem(25, Tier.RARE, "quantity_concept");
        addEmblem(26, Tier.COMMON, "magic_concept");
        addEmblem(27, Tier.UNCOMMON, "magic_concept");
        addEmblem(28, Tier.COMMON, "magic_concept");
        addEmblem(29, Tier.UNCOMMON, "magic_concept");
        addEmblem(30, Tier.UNCOMMON, "opposite_concept");
        addEmblem(31, Tier.RARE, "opposite_concept");
        addEmblem(32, Tier.COMMON, "opposite_concept");
        addEmblem(36, Tier.RARE, "spacetime_concept");
        addEmblem(37, Tier.UNCOMMON, "spacetime_concept");
        addEmblem(38, Tier.UNCOMMON, "spacetime_concept");
        addEmblem(39, Tier.COMMON, "fire_concept");
        addEmblem(40, Tier.COMMON, "quantity_concept");
        addEmblem(41, Tier.UNCOMMON, "quantity_concept");
        addEmblem(42, Tier.RARE, "quantity_concept");
        addEmblem(43, Tier.UNCOMMON, "magic_concept");
        addEmblem(44, Tier.RARE, "magic_concept");
        addEmblem(45, Tier.UNCOMMON, "magic_concept");
        addEmblem(46, Tier.UNCOMMON, "spacetime_concept");
        addEmblem(47, Tier.UNCOMMON, "spacetime_concept");
        addEmblem(48, Tier.COMMON, "spacetime_concept");
        addEmblem(49, Tier.COMMON, "spacetime_concept");
        addEmblem(50, Tier.COMMON, "speed_concept");
        addEmblem(51, Tier.RARE, "spacetime_concept");
        addEmblem(52, Tier.COMMON, "speed_concept");
        addEmblem(53, Tier.COMMON, "speed_concept");
        addEmblem(54, Tier.UNCOMMON, "spacetime_concept");
        addEmblem(55, Tier.RARE, "quantity_concept");
        addEmblem(56, Tier.COMMON, "magic_concept");
        addEmblem(57, Tier.RARE, "opposite_concept");
        addEmblem(58, Tier.RARE, "opposite_concept");
        addEmblem(59, Tier.EPIC, "magic_concept");
        addEmblem(60, Tier.EPIC, "magic_concept");
        addEmblem(61, Tier.RARE, "fire_concept");
        addEmblem(62, Tier.EPIC, "quantity_concept");
        addEmblem(63, Tier.UNCOMMON, "fire_concept");
        // Spell runes. Crafting paper such as rune_empty is intentionally not
        // included: only usable spell runes belong in the loot pools.
        addRune("rune_blocking_look_at", Tier.COMMON);
        addRune("rune_fire_ball", Tier.COMMON);
        addRune("rune_fire_ball_look_at", Tier.COMMON);
        addRune("rune_ice_bolt", Tier.COMMON);
        addRune("rune_magic", Tier.COMMON);
        addRune("rune_ender", Tier.UNCOMMON);
        addRune("rune_fire_curse", Tier.UNCOMMON);
        addRune("rune_ice_frost", Tier.UNCOMMON);
        addRune("rune_launch", Tier.UNCOMMON);
        addRune("rune_explosion", Tier.RARE);
        addRune("rune_explosion_look_at", Tier.RARE);
        addRune("rune_guardian_beam", Tier.RARE);
        addRune("rune_life_drain", Tier.RARE);
        addRune("rune_tp", Tier.RARE);
        addRune("rune_magic_cannon", Tier.EPIC);
        addRune("rune_destroy_sphere", Tier.EPIC);
    }

    private ModRarities() {
    }

    private static void addEmblem(int commandId, Tier tier, String concept) {
        EMBLEMS.put(commandId, new EmblemInfo(commandId, tier, concept));
    }

    private static void addRune(String registryName, Tier tier) {
        RUNES.put(registryName, tier);
    }

    public static EmblemInfo getEmblem(int commandId) {
        return EMBLEMS.get(commandId);
    }

    /**
     * Emblem infos in command-id order. Used to build the default inscriber
     * recipes without touching item instances during configuration loading.
     */
    public static Collection<EmblemInfo> getEmblems() {
        return Collections.unmodifiableCollection(EMBLEMS.values());
    }

    public static Tier getRune(String registryName) {
        return RUNES.get(registryName);
    }

    /**
     * All usable spell runes with their rarity. Used to generate the praise
     * altar's built-in summoning recipes without touching item instances.
     */
    public static Collection<Map.Entry<String, Tier>> getRunes() {
        return Collections.unmodifiableCollection(RUNES.entrySet());
    }

    public static int copyManaCost(Tier tier) {
        switch (tier) {
            case UNCOMMON:
                return 60;
            case RARE:
                return 100;
            case EPIC:
                return 160;
            case COMMON:
            default:
                return 40;
        }
    }
}