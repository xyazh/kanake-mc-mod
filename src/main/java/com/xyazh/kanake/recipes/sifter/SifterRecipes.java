package com.xyazh.kanake.recipes.sifter;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.common.ConfigLoader;

/**
 * Built-in sand-sifter products. The config list is authoritative, so server
 * owners can change probabilities or add modded products without rebuilding.
 */
public final class SifterRecipes {
    public static final String[] DEFAULT_RECIPE_LINES = {
            "<minecraft:cobblestone>|0.025",
            "<minecraft:sand>|0.025",
            "<minecraft:gravel>|0.025",
            "<minecraft:sandstone>|0.025",
            "<minecraft:flint>|0.025",
            "<minecraft:leather>|0.0125",
            "<minecraft:stick>|0.0125",
            "<minecraft:waterlily>|0.0125",
            "<minecraft:glass_bottle>|0.0125",
            "<minecraft:bowl>|0.0125",
            "<minecraft:string>|0.0125",
            "<minecraft:bone>|0.0125",
            "<minecraft:dye:0>|0.0125",
            "<minecraft:clay_ball>|0.0125",
            "<minecraft:feather>|0.0125",
            "<minecraft:gunpowder>|0.0125",
            "<minecraft:reeds>|0.0125",
            "<minecraft:slime_ball>|0.0125",
            "<minecraft:quartz>|0.005",
            "<kanake:harmonium_crystal>|0.005",
            "<kanake:pollute_salt>|0.005",
            "<minecraft:glowstone_dust>|0.005",
            "<minecraft:dye:4>|0.005",
            "<minecraft:redstone>|0.005",
            "<kanake:ws_kakera>|0.005",
            "<minecraft:prismarine_shard>|0.005",
            "<minecraft:prismarine_crystals>|0.005",
            "<minecraft:experience_bottle>|0.005",
            "<minecraft:iron_nugget>|0.005",
            "<minecraft:gold_nugget>|0.0025",
            "<minecraft:ender_pearl>|0.005",
            "<minecraft:blaze_powder>|0.00125",
            "<minecraft:nether_wart>|0.00125",
            "<minecraft:emerald>|0.00125",
            "<minecraft:diamond>|0.00125",
            "<kanake:slime_core>|0.00125",
            "<minecraft:fish:0>|0.025",
            "<minecraft:fish:1>|0.025",
            "<minecraft:fish:3>|0.025",
            "<minecraft:fish:2>|0.025"
    };

    private SifterRecipes() {
    }

    public static void reload() {
        SifterRecipeManager.clear();
        String[] lines = ConfigLoader.sifterRecipeLines;
        if (lines == null || lines.length == 0) {
            lines = DEFAULT_RECIPE_LINES;
        }
        for (String line : lines) {
            SifterRecipeManager.addStringRecipe(line);
        }
        Kanake.logger.info("Loaded " + SifterRecipeManager.size()
                + " sand sifter recipes from config.");
    }
}
