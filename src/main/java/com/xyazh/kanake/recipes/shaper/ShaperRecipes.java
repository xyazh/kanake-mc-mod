package com.xyazh.kanake.recipes.shaper;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.common.ConfigLoader;
import com.xyazh.kanake.recipes.inscriber.InscriberRecipes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Built-in magic-shaper recipes.
 *
 * <p>The machine turns ingots and gems into plates and rods using a mold. The
 * config list is authoritative; every line follows
 * {@code <mold>*breakChance|<input>*count,<input>*count|<product>*count|energy}.
 * Compatibility lines deliberately mention common ore-dictionary names: lines
 * whose input or output ore is not installed are skipped by the parser, so a
 * pack only loads the recipes it can actually use.</p>
 */
public final class ShaperRecipes {
    public static final String PLATE_MOLD = "<kanake:mold_plate>";
    public static final String ROD_MOLD = "<kanake:mold_rod>";

    /**
     * Common ingot materials. Our own waste iron, magic iron and thaumium are
     * added explicitly below so their direct items are guaranteed to work.
     */
    private static final String[] INGOT_MATERIALS = {
            "Iron", "Gold", "Copper", "Tin", "Lead", "Silver", "Nickel",
            "Bronze", "Steel", "Aluminum", "Aluminium", "Uranium", "Zinc",
            "Cobalt", "Ardite", "Manyullyn", "Titanium", "Tungsten", "Osmium",
            "Platinum", "Bismuth", "Manganese", "Antimony", "Zirconium",
            "Palladium", "Iridium", "Chromium", "Cadmium", "Mithril",
            "Orichalcum", "Draconium", "Desh", "MeteoricIron",
            "AstralStarmetal", "Abyssalnite", "Graphite", "Lithium",
            "Beryllium", "Boron", "Sodium", "Magnesium", "Silicon",
            "Phosphorus", "Calcium", "Vanadium", "Molybdenum", "Neodymium",
            "Thorium", "Gallium", "Caesium", "Quicksilver", "Electrum",
            "Invar", "Constantan", "Signalum", "Lumium", "Enderium"
    };

    private static final String[] GEM_MATERIALS = {
            "Diamond", "Emerald", "Ruby", "Sapphire", "Amber", "Peridot",
            "Topaz", "Malachite", "Amethyst", "CertusQuartz", "Fluorite",
            "Apatite", "RockSalt", "Salt", "Monazite", "Barite", "Lapis",
            "BlueStone", "Firestone", "Coralium", "Quartzite", "Jasper",
            "Olivine", "Opal", "GarnetRed", "GarnetYellow", "Vinteum",
            "Lignite", "Prosperity"
    };

    public static final String[] DEFAULT_RECIPE_LINES = createDefaultLines();

    private ShaperRecipes() {
    }

    private static String[] createDefaultLines() {
        List<String> lines = new ArrayList<>();

        // Native materials. Direct outputs make these available even when no
        // other mod registers a plate/rod ore dictionary.
        addPlate(lines, "<ore:gemHarmoniumCrystal>",
                "<kanake:harmonium_crystal_plate>");
        addPlate(lines, "<ore:gemPureHarmoniumCrystal>",
                "<kanake:harmonium_crystal_pure_plate>");
        addPlate(lines, "<minecraft:quartz>",
                "<kanake:nether_quartz_plate>");
        addPlate(lines, "<ore:gemNetherQuartz>",
                "<kanake:nether_quartz_plate>");
        addPlate(lines, "<kanake:ws_ingot>", "<kanake:ws_plate>");
        addPlate(lines, "<ore:ingotGold>", "<kanake:gold_plate>");
        addPlate(lines, "<ore:ingotThaumium>", "<kanake:ws_magic_plate>");

        addRod(lines, "<ore:gemHarmoniumCrystal>",
                "<kanake:harmonium_crystal_rod>");
        addRod(lines, "<ore:gemPureHarmoniumCrystal>",
                "<kanake:harmonium_crystal_pure_rod>");
        addRod(lines, "<minecraft:quartz>",
                "<kanake:nether_quartz_rod>");
        addRod(lines, "<ore:gemNetherQuartz>",
                "<kanake:nether_quartz_rod>");
        addRod(lines, "<kanake:ws_ingot>", "<kanake:ws_rod>");
        addRod(lines, "<ore:ingotThaumium>", "<kanake:ws_magic_rod>");

        // Concept transmutation. The shaper uses the same template/break-chance
        // format as the inscriber, so concepts can be used in either machine.
        lines.addAll(Arrays.asList(InscriberRecipes.CONCEPT_TRANSMUTATION_RECIPES));

        // Broad ingot compatibility. Missing inputs or outputs are skipped.
        for (String material : INGOT_MATERIALS) {
            addPlateCompat(lines, "ingot", material);
            addRodCompat(lines, "ingot", material);
        }
        // Broad gem compatibility.
        for (String material : GEM_MATERIALS) {
            addPlateCompat(lines, "gem", material);
            addRodCompat(lines, "gem", material);
        }
        return lines.toArray(new String[0]);
    }

    private static void addPlate(List<String> lines, String input, String output) {
        lines.add(PLATE_MOLD + "*0.0|" + input + "*1.0|" + output + "*1.0|80");
    }

    private static void addRod(List<String> lines, String input, String output) {
        // One ingot/gem produces two rods.
        lines.add(ROD_MOLD + "*0.0|" + input + "*1.0|" + output + "*2.0|80");
    }

    private static void addPlateCompat(List<String> lines, String prefix,
                                       String material) {
        lines.add(PLATE_MOLD + "*0.0|<ore:" + prefix + material
                + ">*1.0|<ore:plate" + material + ">*1.0|80");
    }

    private static void addRodCompat(List<String> lines, String prefix,
                                     String material) {
        // "rod" and "stick" are both used by common 1.12 mods. The parser
        // silently drops whichever name is absent from the pack.
        lines.add(ROD_MOLD + "*0.0|<ore:" + prefix + material
                + ">*1.0|<ore:rod" + material + ">*2.0|80");
        lines.add(ROD_MOLD + "*0.0|<ore:" + prefix + material
                + ">*1.0|<ore:stick" + material + ">*2.0|80");
    }

    /**
     * Upgrades existing config lines to the new "one ingot/gem -> two rods"
     * rule. Only the product amount of mold-rod recipes is changed; custom
     * inputs, molds and energy values are left untouched.
     */
    public static String[] migrateLegacyLines(String[] lines) {
        if (lines == null) {
            return null;
        }
        for (int i = 0; i < lines.length; ++i) {
            String line = lines[i];
            if (line == null) {
                continue;
            }
            String[] parts = line.split("\\|", 4);
            if (parts.length < 4 || !parts[0].trim().startsWith(ROD_MOLD)) {
                continue;
            }
            String output = parts[2].trim();
            int star = output.lastIndexOf('*');
            if (star < 0) {
                continue;
            }
            try {
                double count = Double.parseDouble(output.substring(star + 1).trim());
                if (Math.abs(count - 1.0D) < 1.0E-6D) {
                    parts[2] = output.substring(0, star) + "*2.0";
                    lines[i] = String.join("|", parts);
                }
            } catch (NumberFormatException ignored) {
                // Leave malformed or custom output amounts untouched.
            }
        }
        return lines;
    }

    public static void reload() {
        ShaperRecipeManager.clear();
        String[] lines = migrateLegacyLines(ConfigLoader.shaperRecipeLines);
        if (lines == null) {
            lines = DEFAULT_RECIPE_LINES;
        }
        for (String line : lines) {
            ShaperRecipeManager.addStringRecipe(line);
        }
        Kanake.logger.info("Loaded " + ShaperRecipeManager.size()
                + " magic shaper recipes from config.");
    }
}
