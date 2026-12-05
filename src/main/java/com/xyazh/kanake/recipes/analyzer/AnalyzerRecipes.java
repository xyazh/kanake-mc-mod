package com.xyazh.kanake.recipes.analyzer;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.common.ConfigLoader;

/**
 * Default mana-analyzer recipes. These strings are also written to the
 * {@code mana_analyzer.recipes} config list, so editing that list is enough to
 * add, modify or remove recipes without rebuilding the mod.
 */
public final class AnalyzerRecipes {
    public static final String[] DEFAULT_RECIPE_LINES = {
            "<ore:gemIceElemental>|<kanake:ice_concept>*0.5",
            "<ore:gemFireElemental>|<kanake:fire_concept>*0.5",
            "<ore:gemMagicElemental>|<kanake:magic_concept>*0.5",
            "<ore:gemEnderElemental>|<kanake:spacetime_concept>*0.5",
            "<ore:blockIce>|<kanake:ice_concept>*2.0",
            "<ore:rodBlaze>|<kanake:fire_concept>*1.0",
            "<ore:dustMagic>|<kanake:magic_concept>*1.0",
            "<ore:gemQuartz>|<kanake:magic_concept>*1.0",
            "<ore:gemDiamond>|<kanake:magic_concept>*1.0",
            "<ore:gemEnderPearl>|<kanake:spacetime_concept>*1.0",
            "<ore:feather>|<kanake:speed_concept>*1.0",
            "<ore:egg>|<kanake:quantity_concept>*1.0",
            "<ore:slimeball>|<kanake:quantity_concept>*1.0",
            "<ore:cropWheat>|<kanake:quantity_concept>*0.5",
            "<minecraft:ice>|<kanake:ice_concept>*1.0",
            "<minecraft:packed_ice>|<kanake:ice_concept>*2.0",
            "<minecraft:snowball>|<kanake:ice_concept>*0.5",
            "<minecraft:blaze_powder>|<kanake:fire_concept>*1.0",
            "<minecraft:magma_cream>|<kanake:fire_concept>*1.0",
            "<minecraft:coal>|<kanake:fire_concept>*0.5",
            "<minecraft:sugar>|<kanake:speed_concept>*1.0",
            "<minecraft:feather>|<kanake:speed_concept>*0.5",
            "<minecraft:rabbit_foot>|<kanake:speed_concept>*2.0",
            "<minecraft:ender_pearl>|<kanake:magic_concept>*1.0,<kanake:spacetime_concept>*0.5",
            "<minecraft:enchanted_book>|<kanake:magic_concept>*2.0",
            "<minecraft:end_crystal>|<kanake:spacetime_concept>*2.0",
            "<minecraft:chorus_fruit>|<kanake:spacetime_concept>*0.5",
            "<minecraft:egg>|<kanake:quantity_concept>*1.0",
            "<minecraft:slime_ball>|<kanake:quantity_concept>*1.0",
            "<minecraft:gunpowder>|<kanake:quantity_concept>*0.5",
            "<minecraft:redstone>|<kanake:opposite_concept>*1.0",
            "<minecraft:fermented_spider_eye>|<kanake:opposite_concept>*1.0",
            "<minecraft:spider_eye>|<kanake:opposite_concept>*0.5",
            "<minecraft:prismarine_shard>|<kanake:opposite_concept>*0.5",
            "<kanake:mana_gem>|<kanake:magic_concept>*1.0",
            "<kanake:rune_empty>|<kanake:magic_concept>*0.5",
            "<minecraft:obsidian>|<kanake:fire_concept>*0.2,<kanake:opposite_concept>*0.5",
            "<minecraft:netherrack>|<kanake:fire_concept>*0.1,<kanake:magic_concept>*0.1,<kanake:opposite_concept>*0.1",
            "<minecraft:soul_sand>|<kanake:fire_concept>*0.1,<kanake:spacetime_concept>*0.1,<kanake:opposite_concept>*0.1",
            "<minecraft:emerald>|<kanake:quantity_concept>*2.0",
            "<minecraft:prismarine>|<kanake:ice_concept>*1.5",
            "<minecraft:magma>|<kanake:fire_concept>*0.5",
            "<minecraft:red_mushroom>|<kanake:quantity_concept>*0.5",
            "<minecraft:brown_mushroom>|<kanake:quantity_concept>*0.5",
            "<minecraft:end_stone>|<kanake:spacetime_concept>*0.1,<kanake:magic_concept>*0.1",
            "<minecraft:fireworks>|<kanake:speed_concept>*1.0",
            "<ore:boat>|<kanake:speed_concept>*0.5",
            "<minecraft:minecart>|<kanake:speed_concept>*1.0",
            "<minecraft:elytra>|<kanake:speed_concept>*5.0,<kanake:magic_concept>*5.0,<kanake:spacetime_concept>*5.0",
            "<ore:seed>|<kanake:quantity_concept>*0.5",
            "<minecraft:nether_star>|<kanake:magic_concept>*5.0,<kanake:spacetime_concept>*5.0,<kanake:opposite_concept>*5.0"
    };

    private AnalyzerRecipes() {
    }

    public static void reload() {
        AnalyzerRecipeManager.clear();
        String[] lines = ConfigLoader.analyzerRecipeLines;
        if (lines == null) {
            lines = DEFAULT_RECIPE_LINES;
        }
        for (String line : lines) {
            AnalyzerRecipeManager.addStringRecipe(line);
        }
        Kanake.logger.info("Loaded " + AnalyzerRecipeManager.size()
                + " mana analyzer recipes from config.");
    }
}
