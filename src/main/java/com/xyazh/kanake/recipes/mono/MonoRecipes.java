package com.xyazh.kanake.recipes.mono;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.common.ConfigLoader;
import net.minecraft.util.ResourceLocation;

/**
 * Built-in mono recipes. The config list is authoritative, so server owners can
 * add, edit or remove entries without rebuilding the mod.
 */
public class MonoRecipes {
    public static final String[] DEFAULT_RECIPE_LINES = {
            "<ore:gemHarmoniumCrystal>|<ore:shardFire>,<ore:shardFire>,<ore:shardFire>,<ore:shardFire>|<kanake:harmonium_crystal_fire>",
            "<ore:gemHarmoniumCrystal>|<ore:shardIce>,<ore:shardIce>,<ore:shardIce>,<ore:shardIce>|<kanake:harmonium_crystal_ice>",
            "<ore:gemHarmoniumCrystal>|<ore:shardMagic>,<ore:shardMagic>,<ore:shardMagic>,<ore:shardMagic>|<kanake:harmonium_crystal_magic>",
            "<ore:gemHarmoniumCrystal>|<ore:shardEnder>,<ore:shardEnder>,<ore:shardEnder>,<ore:shardEnder>|<kanake:harmonium_crystal_end>",
            "<ore:slimeCore>|<kanake:harmonium_crystal_fire>,<kanake:harmonium_crystal_fire>,<kanake:harmonium_crystal_fire>,<kanake:harmonium_crystal_fire>,<kanake:harmonium_crystal_fire>,<kanake:harmonium_crystal_fire>,<kanake:harmonium_crystal_fire>,<kanake:harmonium_crystal_fire>,<kanake:harmonium_crystal_fire>,<kanake:harmonium_crystal_fire>,<kanake:harmonium_crystal_fire>,<kanake:harmonium_crystal_fire>|<kanake:slime_core_fire>",
            "<ore:slimeCore>|<kanake:harmonium_crystal_ice>,<kanake:harmonium_crystal_ice>,<kanake:harmonium_crystal_ice>,<kanake:harmonium_crystal_ice>,<kanake:harmonium_crystal_ice>,<kanake:harmonium_crystal_ice>,<kanake:harmonium_crystal_ice>,<kanake:harmonium_crystal_ice>,<kanake:harmonium_crystal_ice>,<kanake:harmonium_crystal_ice>,<kanake:harmonium_crystal_ice>,<kanake:harmonium_crystal_ice>|<kanake:slime_core_ice>",
            "<ore:slimeCore>|<kanake:harmonium_crystal_magic>,<kanake:harmonium_crystal_magic>,<kanake:harmonium_crystal_magic>,<kanake:harmonium_crystal_magic>,<kanake:harmonium_crystal_magic>,<kanake:harmonium_crystal_magic>,<kanake:harmonium_crystal_magic>,<kanake:harmonium_crystal_magic>,<kanake:harmonium_crystal_magic>,<kanake:harmonium_crystal_magic>,<kanake:harmonium_crystal_magic>,<kanake:harmonium_crystal_magic>|<kanake:slime_core_magic>",
            "<ore:slimeCore>|<kanake:harmonium_crystal_end>,<kanake:harmonium_crystal_end>,<kanake:harmonium_crystal_end>,<kanake:harmonium_crystal_end>,<kanake:harmonium_crystal_end>,<kanake:harmonium_crystal_end>,<kanake:harmonium_crystal_end>,<kanake:harmonium_crystal_end>,<kanake:harmonium_crystal_end>,<kanake:harmonium_crystal_end>,<kanake:harmonium_crystal_end>,<kanake:harmonium_crystal_end>|<kanake:slime_core_end>",
            "<ore:ingotIron>|<kanake:ws_kakera>,<kanake:ws_kakera>,<kanake:ws_kakera>,<kanake:ws_kakera>,<kanake:ws_kakera>,<kanake:ws_kakera>,<kanake:ws_ingot>",
            "<kanake:ws_ingot>|<ore:dustMagic>|<kanake:ws_magic_ingot>"
    };

    private MonoRecipes() {
    }

    public static void reload() {
        MonoRecipeManager.clear();
        String[] lines = ConfigLoader.monoRecipeLines;
        if (lines == null) {
            lines = DEFAULT_RECIPE_LINES;
        }
        for (int i = 0; i < lines.length; ++i) {
            MonoRecipeManager.addStringRecipe(
                    new ResourceLocation(Kanake.MODID, "config_mono_recipe_" + i),
                    lines[i]);
        }
        Kanake.logger.info("Loaded " + MonoRecipeManager.RECIPES.size()
                + " mono recipes from config.");
    }

    /** Kept for compatibility with older callers. */
    public static void addMonoRecipes() {
        reload();
    }
}
