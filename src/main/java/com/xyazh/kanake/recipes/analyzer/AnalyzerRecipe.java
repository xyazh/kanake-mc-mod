package com.xyazh.kanake.recipes.analyzer;

import com.xyazh.kanake.Kanake;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.CraftingHelper;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * One mana-analyzer recipe.
 *
 * <p>String format: {@code <input>|<product>*amount,<product>*amount}.
 * The integer part of amount is guaranteed, while the fractional part is the
 * probability of one additional item (0.5 = 50%).</p>
 */
public class AnalyzerRecipe {
    private final String inputSpec;
    private final Ingredient input;
    private final List<Output> outputs;

    private AnalyzerRecipe(String inputSpec, Ingredient input, List<Output> outputs) {
        this.inputSpec = inputSpec;
        this.input = input;
        this.outputs = outputs;
    }

    public String getInputSpec() {
        return this.inputSpec;
    }

    @Nonnull
    public Ingredient getInput() {
        return this.input;
    }

    public boolean matches(@Nonnull ItemStack stack) {
        return !stack.isEmpty() && this.input.apply(stack);
    }

    @Nonnull
    public List<ItemStack> getMaximumOutputs() {
        List<ItemStack> result = new ArrayList<>();
        for (Output output : this.outputs) {
            int count = output.guaranteed + (output.chance > 0.0D ? 1 : 0);
            while (count > 0) {
                int part = Math.min(count, output.stack.getMaxStackSize());
                ItemStack stack = output.stack.copy();
                stack.setCount(part);
                result.add(stack);
                count -= part;
            }
        }
        return result;
    }

    /**
     * Expected output amounts, including the fractional chance of an extra
     * item. This is used by machines that need a deterministic concept value
     * instead of a random roll.
     */
    @Nonnull
    public Map<Item, Double> getExpectedOutputs() {
        Map<Item, Double> result = new LinkedHashMap<>();
        for (Output output : this.outputs) {
            result.merge(output.stack.getItem(),
                    output.guaranteed + output.chance, Double::sum);
        }
        return result;
    }

    @Nonnull
    public List<ItemStack> roll(@Nonnull Random random) {
        List<ItemStack> result = new ArrayList<>();
        for (Output output : this.outputs) {
            int count = output.guaranteed;
            if (output.chance > 0.0D && random.nextDouble() < output.chance) {
                ++count;
            }
            while (count > 0) {
                int part = Math.min(count, output.stack.getMaxStackSize());
                ItemStack stack = output.stack.copy();
                stack.setCount(part);
                result.add(stack);
                count -= part;
            }
        }
        return result;
    }

    @Nullable
    public static AnalyzerRecipe parse(@Nonnull String line) {
        String[] parts = line.split("\\|", 2);
        if (parts.length != 2) {
            Kanake.logger.warn("Invalid analyzer recipe (expected input|outputs): " + line);
            return null;
        }

        String rawInput = parts[0].trim();
        Ingredient ingredient = parseIngredient(rawInput);
        if (ingredient == null) {
            return null;
        }

        List<Output> outputs = new ArrayList<>();
        for (String rawOutput : parts[1].split(",")) {
            Output output = parseOutput(rawOutput.trim());
            if (output != null) {
                outputs.add(output);
            }
        }
        if (outputs.isEmpty()) {
            Kanake.logger.warn("Analyzer recipe has no valid outputs: " + line);
            return null;
        }

        return new AnalyzerRecipe(normalizeSpec(rawInput), ingredient, outputs);
    }

    @Nullable
    private static Ingredient parseIngredient(@Nonnull String rawSpec) {
        String spec = stripBrackets(rawSpec);
        if (spec.isEmpty()) {
            return null;
        }
        if (spec.regionMatches(true, 0, "ore:", 0, 4)) {
            String oreName = spec.substring(4).trim();
            if (oreName.isEmpty()) {
                return null;
            }
            Ingredient ingredient = CraftingHelper.getIngredient(oreName);
            if (ingredient == null) {
                Kanake.logger.warn("Unknown analyzer ore input: " + rawSpec);
            }
            return ingredient;
        }

        Item item;
        try {
            item = Item.getByNameOrId(spec);
        } catch (RuntimeException exception) {
            Kanake.logger.warn("Invalid analyzer item input: " + rawSpec, exception);
            return null;
        }
        if (item == null) {
            Kanake.logger.warn("Unknown analyzer item input: " + rawSpec);
            return null;
        }
        return CraftingHelper.getIngredient(new ItemStack(item));
    }

    @Nullable
    private static Output parseOutput(@Nonnull String rawSpec) {
        if (rawSpec.isEmpty()) {
            return null;
        }
        double amount = 1.0D;
        String spec = rawSpec;
        int star = spec.lastIndexOf('*');
        if (star >= 0) {
            String amountText = spec.substring(star + 1).trim();
            spec = spec.substring(0, star).trim();
            try {
                amount = Double.parseDouble(amountText);
            } catch (NumberFormatException exception) {
                Kanake.logger.warn("Invalid analyzer output amount: " + rawSpec);
                return null;
            }
        }
        if (amount <= 0.0D || Double.isNaN(amount) || Double.isInfinite(amount)) {
            Kanake.logger.warn("Analyzer output amount must be positive: " + rawSpec);
            return null;
        }

        spec = stripBrackets(spec);
        Item item;
        try {
            item = Item.getByNameOrId(spec);
        } catch (RuntimeException exception) {
            Kanake.logger.warn("Invalid analyzer item output: " + rawSpec, exception);
            return null;
        }
        if (item == null) {
            Kanake.logger.warn("Unknown analyzer item output: " + rawSpec);
            return null;
        }

        int guaranteed = (int) Math.floor(amount);
        double chance = amount - guaranteed;
        if (chance < 0.000001D) {
            chance = 0.0D;
        }
        return new Output(new ItemStack(item), guaranteed, chance);
    }

    @Nonnull
    private static String normalizeSpec(@Nonnull String spec) {
        return stripBrackets(spec).trim().toLowerCase(Locale.ROOT);
    }

    @Nonnull
    private static String stripBrackets(@Nonnull String spec) {
        String normalized = spec.trim();
        if (normalized.startsWith("<")) {
            normalized = normalized.substring(1);
        }
        if (normalized.endsWith(">")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized.trim();
    }

    private static final class Output {
        private final ItemStack stack;
        private final int guaranteed;
        private final double chance;

        private Output(ItemStack stack, int guaranteed, double chance) {
            this.stack = stack;
            this.guaranteed = guaranteed;
            this.chance = chance;
        }
    }
}
