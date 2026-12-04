package com.xyazh.kanake.common;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps the legacy ore-dictionary names (whose prefixes are rejected by some
 * Forge builds) to the legal gem-based aliases registered by this mod.
 */
public final class OreDictMigration {
    private static final Map<String, String> REPLACEMENTS = new HashMap<>();

    static {
        REPLACEMENTS.put("shardFire", "gemFireElemental");
        REPLACEMENTS.put("shardIce", "gemIceElemental");
        REPLACEMENTS.put("shardMagic", "gemMagicElemental");
        REPLACEMENTS.put("shardEnder", "gemEnderElemental");
        REPLACEMENTS.put("shardElemental", "gemElemental");
        REPLACEMENTS.put("shardWater", "gemWaterElemental");
        REPLACEMENTS.put("shardAir", "gemAirElemental");
        REPLACEMENTS.put("shardEarth", "gemEarthElemental");
        REPLACEMENTS.put("slimeCore", "gemSlime");
        REPLACEMENTS.put("coreSlime", "gemCoreSlime");
        REPLACEMENTS.put("magicCrystal", "gemElemental");
    }

    private OreDictMigration() {
    }

    public static String mapName(String name) {
        if (name == null) {
            return null;
        }
        String replacement = REPLACEMENTS.get(name);
        return replacement == null ? name : replacement;
    }

    /**
     * Replaces {@code <ore:legacyName>} tokens in a recipe line.
     */
    public static String replaceLegacyNames(String line) {
        if (line == null) {
            return null;
        }
        String result = line;
        for (Map.Entry<String, String> entry : REPLACEMENTS.entrySet()) {
            result = result.replace("<ore:" + entry.getKey() + ">",
                    "<ore:" + entry.getValue() + ">");
        }
        return result;
    }

    public static String[] replaceLegacyNames(String[] lines) {
        if (lines == null) {
            return null;
        }
        String[] result = new String[lines.length];
        for (int i = 0; i < lines.length; ++i) {
            result[i] = replaceLegacyNames(lines[i]);
        }
        return result;
    }
}