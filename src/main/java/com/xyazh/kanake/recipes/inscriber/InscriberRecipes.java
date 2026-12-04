package com.xyazh.kanake.recipes.inscriber;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.common.ConfigLoader;
import com.xyazh.kanake.common.ModRarities;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Default magic-inscriber recipes.
 *
 * <p>Emblem copies always state concept counts explicitly. Common emblems use
 * one concept, uncommon emblems use two of their matching concept, and
 * rare/epic emblems use two different concepts. The template is kept unless its
 * break chance triggers.</p>
 *
 * <p>{@code <*>} as the product performs a deep copy of the template stack,
 * including NBT and metadata. This is used for maps, books, Galacticraft
 * schematics and Thaumcraft celestial notes. Recipes for mods that are not
 * installed are skipped silently by the parser.</p>
 */
public final class InscriberRecipes {
    public static final String ENCHANTED_BOOK_COPY =
            "<minecraft:enchanted_book>*0.2|<minecraft:experience_bottle>*1.0,<ore:gemElemental>*1.0,<minecraft:writable_book>*1.0|<*>|1500";
    public static final String FILLED_MAP_COPY =
            "<minecraft:filled_map>*0.0|<minecraft:map>*1.0,<ore:dye>*1.0|<*>|500";
    public static final String WRITTEN_BOOK_COPY =
            "<minecraft:written_book>*0.0|<minecraft:writable_book>*1.0|<*>|500";

    public static final String TWILIGHT_MAGIC_MAP_COPY =
            "<twilightforest:filled_magic_map>*0.0|<twilightforest:magic_map_empty>*1.0,<ore:dye>*1.0|<*>|500";
    public static final String TWILIGHT_MAZE_MAP_COPY =
            "<twilightforest:filled_maze_map>*0.0|<twilightforest:maze_map>*1.0,<ore:dye>*1.0|<*>|500";

    public static final String GALACTICRAFT_CORE_SCHEMATIC_COPY =
            "<galacticraftcore:schematic>*0.0|<ore:paper>*4.0,<ore:ingotMeteoricIron>*4.0,<ore:dye>*1.0|<*>|500";
    public static final String GALACTICRAFT_PLANETS_SCHEMATIC_COPY =
            "<galacticraftplanets:schematic>*0.0|<ore:paper>*4.0,<ore:ingotDesh>*4.0,<ore:dye>*1.0|<*>|500";

    public static final String THAUMCRAFT_CELESTIAL_NOTES_COPY =
            "<thaumcraft:celestial_notes>*0.0|<ore:dye>*1.0,<ore:paper>*1.0|<*>|500";

    private static final String[] SPECIAL_COPY_RECIPE_LINES = {
            ENCHANTED_BOOK_COPY,
            FILLED_MAP_COPY,
            WRITTEN_BOOK_COPY,
            TWILIGHT_MAGIC_MAP_COPY,
            TWILIGHT_MAZE_MAP_COPY,
            GALACTICRAFT_CORE_SCHEMATIC_COPY,
            GALACTICRAFT_PLANETS_SCHEMATIC_COPY,
            THAUMCRAFT_CELESTIAL_NOTES_COPY
    };

    /**
     * Concept crystals are used as templates to transmute one crystal type
     * into another. The template's number is its break chance; the input and
     * output are one crystal each.
     */
    public static final String[] CONCEPT_TRANSMUTATION_RECIPES = {
            "<kanake:fire_concept>*1.0|<kanake:crystal_ice>*1.0|<kanake:crystal_fire>*1.0|100",
            "<kanake:fire_concept>*0.5|<kanake:crystal_end>*1.0|<kanake:crystal_fire>*1.0|100",
            "<kanake:fire_concept>*0.0|<kanake:crystal_magic>*1.0|<kanake:crystal_fire>*1.0|100",
            "<kanake:ice_concept>*1.0|<kanake:crystal_fire>*1.0|<kanake:crystal_ice>*1.0|100",
            "<kanake:ice_concept>*0.5|<kanake:crystal_end>*1.0|<kanake:crystal_ice>*1.0|100",
            "<kanake:ice_concept>*0.0|<kanake:crystal_magic>*1.0|<kanake:crystal_ice>*1.0|100",
            "<kanake:magic_concept>*0.5|<kanake:crystal_fire>*1.0|<kanake:crystal_magic>*1.0|100",
            "<kanake:magic_concept>*0.5|<kanake:crystal_ice>*1.0|<kanake:crystal_magic>*1.0|100",
            "<kanake:magic_concept>*0.0|<kanake:crystal_end>*1.0|<kanake:crystal_magic>*1.0|100",
            "<kanake:spacetime_concept>*0.5|<kanake:crystal_fire>*1.0|<kanake:crystal_end>*1.0|100",
            "<kanake:spacetime_concept>*0.5|<kanake:crystal_ice>*1.0|<kanake:crystal_end>*1.0|100",
            "<kanake:spacetime_concept>*0.0|<kanake:crystal_magic>*1.0|<kanake:crystal_end>*1.0|100"
    };

    private static final String LEGACY_ENCHANTED_BOOK_COPY =
            "<minecraft:enchanted_book>*0.2|<minecraft:experience_bottle>*1.0,<ore:gemElemental>*1.0,<minecraft:writable_book>*1.0|<minecraft:enchanted_book>*1.0|1500";
    private static final String LEGACY_FILLED_MAP_COPY =
            "<minecraft:filled_map>*0.0|<minecraft:experience_bottle>*1.0,<ore:gemElemental>*1.0,<minecraft:map>*1.0|<minecraft:filled_map>*1.0|500";
    private static final String LEGACY_WRITTEN_BOOK_COPY =
            "<minecraft:written_book>*0.0|<minecraft:experience_bottle>*1.0,<ore:gemElemental>*1.0,<minecraft:writable_book>*1.0|<minecraft:written_book>*1.0|500";

    private static final Map<String, String> LEGACY_LINES = createLegacyLines();

    public static final String[] DEFAULT_RECIPE_LINES = createDefaultLines();

    private InscriberRecipes() {
    }

    private static String[] createDefaultLines() {
        List<String> lines = new ArrayList<>();
        for (ModRarities.EmblemInfo info : ModRarities.getEmblems()) {
            lines.add(createEmblemLine(info));
        }
        for (String line : SPECIAL_COPY_RECIPE_LINES) {
            lines.add(line);
        }
        return lines.toArray(new String[0]);
    }

    private static String createEmblemLine(ModRarities.EmblemInfo info) {
        int id = info.getCommandId();
        ModRarities.Tier tier = info.getTier();
        StringBuilder inputs = new StringBuilder();
        inputs.append("<kanake:emblem_base>*1.0");
        inputs.append(",<ore:dye>*1.0");

        if (tier == ModRarities.Tier.COMMON) {
            inputs.append(",<kanake:").append(info.getConcept()).append(">*1.0");
        } else if (tier == ModRarities.Tier.UNCOMMON) {
            inputs.append(",<kanake:").append(info.getConcept()).append(">*2.0");
        } else {
            String secondary = "magic_concept".equals(info.getConcept())
                    ? "quantity_concept" : "magic_concept";
            int count = tier == ModRarities.Tier.EPIC ? 2 : 1;
            inputs.append(",<kanake:").append(info.getConcept())
                    .append(">*").append(count).append(".0");
            inputs.append(",<kanake:").append(secondary)
                    .append(">*").append(count).append(".0");
        }

        return "<kanake:emblem_" + id + ">*0.0|" + inputs
                + "|<kanake:emblem_" + id + ">*1.0|"
                + info.getCopyManaCost();
    }

    private static String createLegacyEmblemLine(ModRarities.EmblemInfo info) {
        int id = info.getCommandId();
        return "<kanake:emblem_" + id + ">*0.0"
                + "|<kanake:emblem_base>*1.0,<ore:dye>*1.0,<kanake:"
                + info.getConcept() + ">"
                + "|<kanake:emblem_" + id + ">*1.0|"
                + info.getCopyManaCost();
    }

    private static Map<String, String> createLegacyLines() {
        Map<String, String> map = new HashMap<>();
        for (ModRarities.EmblemInfo info : ModRarities.getEmblems()) {
            map.put(createLegacyEmblemLine(info), createEmblemLine(info));
        }
        map.put(LEGACY_ENCHANTED_BOOK_COPY, ENCHANTED_BOOK_COPY);
        map.put(LEGACY_FILLED_MAP_COPY, FILLED_MAP_COPY);
        map.put(LEGACY_WRITTEN_BOOK_COPY, WRITTEN_BOOK_COPY);
        return map;
    }

    /**
     * Converts old default lines to the current layout. Existing configs are
     * never extended with new defaults; users must delete the config or add a
     * line manually to pick up a new default recipe.
     */
    public static String[] migrateLegacyLines(String[] lines) {
        if (lines == null) {
            return DEFAULT_RECIPE_LINES;
        }
        List<String> result = new ArrayList<>();
        for (String line : lines) {
            if (line == null) {
                result.add(null);
                continue;
            }
            // SRParasites compatibility was removed; drop any old config line.
            if (line.contains("srparasites:vector_map")) {
                continue;
            }
            // Concept transmutation is a magic-shaper feature. Remove lines
            // that an earlier build may have appended to the inscriber config.
            if (isConceptTransmutationRecipe(line)) {
                continue;
            }
            String replacement = LEGACY_LINES.get(line.trim());
            result.add(replacement != null ? replacement : line);
        }
        return result.toArray(new String[0]);
    }

    private static boolean isConceptTransmutationRecipe(String line) {
        if (line == null) {
            return false;
        }
        String trimmed = line.trim();
        for (String recipe : CONCEPT_TRANSMUTATION_RECIPES) {
            if (recipe.equals(trimmed)) {
                return true;
            }
        }
        return false;
    }

    public static void reload() {
        InscriberRecipeManager.clear();
        String[] lines = migrateLegacyLines(ConfigLoader.manaInscriberRecipeLines);
        for (String line : lines) {
            if (isConceptTransmutationRecipe(line)) {
                continue;
            }
            InscriberRecipeManager.addStringRecipe(line);
        }
        Kanake.logger.info("Loaded " + InscriberRecipeManager.size()
                + " magic inscriber recipes from config.");
    }
}