package com.xyazh.kanake.recipes.refinery;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One mana-refinery recipe.
 *
 * <p>Format: {@code <input>*amount|<output>*amount|energy}. Multiple outputs
 * use a comma separator:
 * {@code <input>*amount|<output1>*amount,<output2>*amount|energy}. Input and
 * outputs may use {@code <ore:oreName>}. The third field is the total mana
 * cost; the machine spends one mana per tick, so it is also the run duration
 * in ticks.</p>
 *
 * <p>An ore-dictionary output is resolved to the matching item with the fewest
 * ore-dictionary names. This prefers a plain copper ingot over an alloy ingot
 * that is also registered as copper. An unresolvable output entry is omitted;
 * the recipe is skipped only when none of its products resolve.</p>
 */
public final class ManaRefineryRecipe {
    private final Ingredient input;
    private final int inputCount;
    private final List<Output> outputs;
    private final int energyCost;

    private ManaRefineryRecipe(@Nonnull Ingredient input, int inputCount,
                               @Nonnull List<Output> outputs, int energyCost) {
        this.input = input;
        this.inputCount = inputCount;
        this.outputs = Collections.unmodifiableList(new ArrayList<>(outputs));
        this.energyCost = energyCost;
    }

    @Nonnull
    public Ingredient getInput() {
        return this.input;
    }

    public int getInputCount() {
        return this.inputCount;
    }

    /**
     * Returns all products, each with its configured count. A recipe may have
     * more than one product (for example ilmenite gives titanium and iron).
     */
    @Nonnull
    public List<ItemStack> createOutputs() {
        List<ItemStack> result = new ArrayList<>();
        for (Output output : this.outputs) {
            ItemStack stack = output.stack.copy();
            stack.setCount(output.count);
            result.add(stack);
        }
        return result;
    }

    /**
     * Convenience accessor for single-output callers such as the JEI preview.
     */
    @Nonnull
    public ItemStack createOutput() {
        List<ItemStack> all = this.createOutputs();
        return all.isEmpty() ? ItemStack.EMPTY : all.get(0);
    }

    @Nonnull
    public ItemStack getOutputTemplate() {
        if (this.outputs.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = this.outputs.get(0).stack.copy();
        stack.setCount(1);
        return stack;
    }

    public int getOutputCount() {
        return this.outputs.isEmpty() ? 0 : this.outputs.get(0).count;
    }

    public int getEnergyCost() {
        return this.energyCost;
    }

    public boolean matches(@Nonnull ItemStack stack) {
        return !stack.isEmpty()
                && stack.getCount() >= this.inputCount
                && this.input.apply(stack);
    }

    @Nullable
    public static ManaRefineryRecipe parse(@Nonnull String line) {
        String[] parts = line.split("\\|", 3);
        if (parts.length != 3) {
            return null;
        }

        Spec inputSpec = parseSpec(parts[0]);
        if (inputSpec == null) {
            return null;
        }
        int inputCount = toCount(inputSpec.amount);
        int energyCost = toEnergy(parts[2]);
        if (inputCount <= 0 || energyCost <= 0) {
            return null;
        }

        Ingredient input = resolveInput(inputSpec.spec);
        if (input == null) {
            return null;
        }

        List<Output> outputs = new ArrayList<>();
        for (String rawOutput : parts[1].split(",")) {
            Spec outputSpec = parseSpec(rawOutput);
            if (outputSpec == null) {
                return null;
            }
            int outputCount = toCount(outputSpec.amount);
            if (outputCount <= 0) {
                return null;
            }
            ItemStack output = resolveOutput(outputSpec.spec);
            if (output == null || output.isEmpty()) {
                // Ore-dictionary entries may be absent depending on the
                // installed mods. Keep the outputs that exist and skip only
                // the unavailable entries; the recipe is dropped below when
                // none of its products are available.
                continue;
            }
            outputs.add(new Output(output, outputCount));
        }
        if (outputs.isEmpty()) {
            return null;
        }

        return new ManaRefineryRecipe(input, inputCount, outputs, energyCost);
    }

    @Nullable
    private static Ingredient resolveInput(@Nonnull String spec) {
        try {
            if (spec.regionMatches(true, 0, "ore:", 0, 4)) {
                String oreName = spec.substring(4).trim();
                if (oreName.isEmpty() || OreDictionary.getOres(oreName).isEmpty()) {
                    return null;
                }
                Ingredient ingredient = CraftingHelper.getIngredient(oreName);
                return ingredient == null || ingredient == Ingredient.EMPTY
                        || ingredient.getMatchingStacks().length == 0
                        ? null : ingredient;
            }

            Item item = getItem(spec);
            if (item == null) {
                return null;
            }
            Ingredient ingredient = CraftingHelper.getIngredient(new ItemStack(item));
            return ingredient == null || ingredient == Ingredient.EMPTY
                    || ingredient.getMatchingStacks().length == 0
                    ? null : ingredient;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    @Nullable
    private static ItemStack resolveOutput(@Nonnull String spec) {
        try {
            if (spec.regionMatches(true, 0, "ore:", 0, 4)) {
                String oreName = spec.substring(4).trim();
                if (oreName.isEmpty()) {
                    return null;
                }
                return chooseOreOutput(oreName);
            }

            Item item = getItem(spec);
            return item == null ? null : new ItemStack(item);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    /**
     * Selects the candidate with the fewest ore-dictionary registrations. A
     * registry-name tie-breaker keeps the result deterministic across runs.
     */
    @Nullable
    private static ItemStack chooseOreOutput(@Nonnull String oreName) {
        try {
            List<ItemStack> candidates = OreDictionary.getOres(oreName);
            ItemStack best = null;
            int bestOreCount = Integer.MAX_VALUE;
            String bestName = "";
            for (ItemStack candidate : candidates) {
                if (candidate.isEmpty()) {
                    continue;
                }
                ItemStack normalized = candidate.copy();
                normalized.setCount(1);
                int oreCount = OreDictionary.getOreIDs(normalized).length;
                String registryName = String.valueOf(
                        Item.REGISTRY.getNameForObject(normalized.getItem()));
                if (oreCount < bestOreCount
                        || (oreCount == bestOreCount
                        && registryName.compareTo(bestName) < 0)) {
                    best = normalized;
                    bestOreCount = oreCount;
                    bestName = registryName;
                }
            }
            return best;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    @Nullable
    private static Item getItem(@Nonnull String spec) {
        try {
            return Item.getByNameOrId(spec);
        } catch (RuntimeException exception) {
            return null;
        }
    }


    @Nullable
    private static Spec parseSpec(@Nonnull String rawSpec) {
        String text = rawSpec.trim();
        if (text.isEmpty()) {
            return null;
        }

        double amount = 1.0D;
        int star = text.lastIndexOf('*');
        if (star >= 0) {
            String amountText = text.substring(star + 1).trim();
            text = text.substring(0, star).trim();
            try {
                amount = Double.parseDouble(amountText);
            } catch (NumberFormatException exception) {
                return null;
            }
        }

        String spec = stripBrackets(text);
        if (spec.isEmpty() || Double.isNaN(amount) || Double.isInfinite(amount)) {
            return null;
        }
        return new Spec(spec, amount);
    }

    private static int toCount(double amount) {
        if (amount <= 0.0D) {
            return -1;
        }
        long rounded = Math.round(amount);
        if (rounded <= 0L || rounded > Integer.MAX_VALUE) {
            return -1;
        }
        return (int) rounded;
    }

    private static int toEnergy(@Nonnull String rawEnergy) {
        try {
            long energy = Math.round(Double.parseDouble(rawEnergy.trim()));
            if (energy <= 0L || energy > Integer.MAX_VALUE) {
                return -1;
            }
            return (int) energy;
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    @Nonnull
    private static String stripBrackets(@Nonnull String raw) {
        String spec = raw.trim();
        if (spec.startsWith("<")) {
            spec = spec.substring(1);
        }
        if (spec.endsWith(">")) {
            spec = spec.substring(0, spec.length() - 1);
        }
        return spec.trim();
    }

    private static final class Spec {
        private final String spec;
        private final double amount;

        private Spec(@Nonnull String spec, double amount) {
            this.spec = spec;
            this.amount = amount;
        }
    }

    private static final class Output {
        private final ItemStack stack;
        private final int count;

        private Output(@Nonnull ItemStack stack, int count) {
            this.stack = stack;
            this.count = count;
        }
    }
}

