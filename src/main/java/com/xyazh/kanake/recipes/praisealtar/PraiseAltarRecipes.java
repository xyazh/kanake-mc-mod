package com.xyazh.kanake.recipes.praisealtar;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.common.ConfigLoader;
import com.xyazh.kanake.common.ModRarities;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Built-in praise-altar recipes.
 *
 * <p>The config list can add or override recipes. Rune and emblem lines are
 * generated from {@link ModRarities}; a generated line is only used when the
 * config has no line for that output. This keeps existing configs working
 * after new runes/emblems are added.</p>
 */
public final class PraiseAltarRecipes {
    public static final String[] DEFAULT_RECIPE_LINES = buildDefaultLines();

    private static String[] buildDefaultLines() {
        List<String> lines = new ArrayList<>();
        // Keep the hand-written sample recipe for reference.
        lines.add("<kanake:rune_empty_magic>|200|1000|500|0|0|0|4|0|0|0");
        // The blank rune is a rune item too, although it has no spell rarity.
        lines.add("<kanake:rune_empty>|2000|1000|400|0|0|0|1|0|0|0");

        for (Map.Entry<String, ModRarities.Tier> entry : ModRarities.getRunes()) {
            String name = entry.getKey();
            lines.add(createRuneLine(name, entry.getValue(), conceptForRune(name)));
        }
        for (ModRarities.EmblemInfo info : ModRarities.getEmblems()) {
            lines.add(createEmblemLine(info));
        }
        return lines.toArray(new String[0]);
    }

    private static String createRuneLine(String runeName, ModRarities.Tier tier,
                                         String concept) {
        return createLine("<kanake:" + runeName + ">", tier, concept);
    }

    private static String createEmblemLine(ModRarities.EmblemInfo info) {
        return createLine("<kanake:emblem_" + info.getCommandId() + ">",
                info.getTier(), info.getConcept());
    }

    private static String createLine(String output, ModRarities.Tier tier,
                                     String concept) {
        int baseWeight = baseWeight(tier);
        int minimumMana = minimumMana(tier);
        int manaCost = manaCost(tier);
        int amount = conceptAmount(tier);
        StringBuilder line = new StringBuilder();
        line.append(output).append('|').append(baseWeight).append('|')
                .append(minimumMana).append('|').append(manaCost);

        int[] values = new int[7];
        addConcept(values, concept, amount);
        if (tier == ModRarities.Tier.RARE || tier == ModRarities.Tier.EPIC) {
            String secondary = "magic_concept".equals(concept)
                    ? "spacetime_concept" : "magic_concept";
            addConcept(values, secondary,
                    tier == ModRarities.Tier.EPIC ? 2 : 1);
        }
        for (int value : values) {
            line.append('|').append(value);
        }
        return line.toString();
    }

    private static void addConcept(int[] values, String concept, int amount) {
        int index = conceptIndex(concept);
        values[index] += amount;
    }

    private static int conceptIndex(String concept) {
        if ("ice_concept".equals(concept)) {
            return 0;
        }
        if ("fire_concept".equals(concept)) {
            return 1;
        }
        if ("speed_concept".equals(concept)) {
            return 2;
        }
        if ("magic_concept".equals(concept)) {
            return 3;
        }
        if ("spacetime_concept".equals(concept)) {
            return 4;
        }
        if ("quantity_concept".equals(concept)) {
            return 5;
        }
        if ("opposite_concept".equals(concept)) {
            return 6;
        }
        return 3;
    }

    /**
     * Rune concepts follow the spell's dominant theme. Prefix matching keeps
     * this aligned with the existing spell names without needing a second
     * hand-maintained table.
     */
    private static String conceptForRune(String name) {
        if (name.contains("fire")) {
            return "fire_concept";
        }
        if (name.contains("ice") || name.contains("frost")) {
            return "ice_concept";
        }
        if (name.contains("ender") || name.contains("tp")
                || name.contains("guardian")) {
            return "spacetime_concept";
        }
        if (name.contains("speed") || name.contains("launch")
                || name.contains("fly") || name.contains("jump")) {
            return "speed_concept";
        }
        if (name.contains("life")) {
            return "quantity_concept";
        }
        if (name.contains("explosion") || name.contains("destroy")
                || name.contains("curse")) {
            return "opposite_concept";
        }
        return "magic_concept";
    }

    private static int baseWeight(ModRarities.Tier tier) {
        switch (tier) {
            case UNCOMMON:
                return 1000;
            case RARE:
                return 500;
            case EPIC:
                return 250;
            case COMMON:
            default:
                return 2000;
        }
    }

    private static int minimumMana(ModRarities.Tier tier) {
        switch (tier) {
            case UNCOMMON:
                return 2000;
            case RARE:
                return 5000;
            case EPIC:
                return 10000;
            case COMMON:
            default:
                return 1000;
        }
    }

    private static int manaCost(ModRarities.Tier tier) {
        switch (tier) {
            case UNCOMMON:
                return 800;
            case RARE:
                return 2000;
            case EPIC:
                return 4000;
            case COMMON:
            default:
                return 400;
        }
    }

    private static int conceptAmount(ModRarities.Tier tier) {
        switch (tier) {
            case UNCOMMON:
                return 2;
            case RARE:
                return 4;
            case EPIC:
                return 8;
            case COMMON:
            default:
                return 1;
        }
    }

    private PraiseAltarRecipes() {
    }

    public static void reload() {
        PraiseAltarRecipeManager.clear();
        String[] configured = ConfigLoader.praiseAltarRecipeLines;
        List<String> lines = new ArrayList<>();
        if (configured != null) {
            for (String line : configured) {
                if (line != null && !line.trim().isEmpty()) {
                    lines.add(line);
                }
            }
        }

        // The generated rune/emblem recipes are part of the machine itself.
        // Add a generated line when the config has no entry for that output,
        // while still allowing a config line to override it.
        List<String> outputs = new ArrayList<>();
        for (String line : lines) {
            outputs.add(outputKey(line));
        }
        for (String line : DEFAULT_RECIPE_LINES) {
            String key = outputKey(line);
            if (!outputs.contains(key)) {
                lines.add(line);
                outputs.add(key);
            }
        }

        for (String line : lines) {
            PraiseAltarRecipeManager.addStringRecipe(line);
        }
        Kanake.logger.info("Loaded " + PraiseAltarRecipeManager.size()
                + " praise altar recipes.");
    }

    private static String outputKey(String line) {
        if (line == null) {
            return "";
        }
        int separator = line.indexOf('|');
        String output = separator >= 0 ? line.substring(0, separator) : line;
        output = output.trim();
        if (output.startsWith("<")) {
            output = output.substring(1);
        }
        if (output.endsWith(">")) {
            output = output.substring(0, output.length() - 1);
        }
        return output.trim();
    }
}
