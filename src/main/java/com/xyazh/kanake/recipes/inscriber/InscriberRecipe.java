package com.xyazh.kanake.recipes.inscriber;

import com.xyazh.kanake.Kanake;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.OreIngredient;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One magic-inscriber recipe.
 *
 * <p>Format:
 * {@code <template>*breakChance|<input>*count,<input>*count|<product>*count|energy}.
 * The template is matched by the template slot and is not consumed unless the
 * break chance triggers. Inputs and products support {@code <mod:item>} and
 * {@code <ore:oreName>}. An ore product resolves to the candidate with the
 * fewest ore-dictionary registrations. A recipe whose output ore dictionary has
 * no item at all is skipped silently.</p>
 */
public final class InscriberRecipe {
    public static final class Input {
        private final Ingredient ingredient;
        private final int count;

        private Input(@Nonnull Ingredient ingredient, int count) {
            this.ingredient = ingredient;
            this.count = count;
        }

        @Nonnull
        public Ingredient getIngredient() {
            return this.ingredient;
        }

        public int getCount() {
            return this.count;
        }
    }

    private final Ingredient template;
    @Nullable
    private final Item templateItem;
    private final double templateBreakChance;
    private final boolean copyTemplateOutput;
    private final List<Input> inputs;
    private final ItemStack output;
    private final int outputCount;
    private final int energyCost;

    private InscriberRecipe(@Nonnull Ingredient template, @Nullable Item templateItem,
                            double templateBreakChance, boolean copyTemplateOutput,
                            @Nonnull List<Input> inputs, @Nonnull ItemStack output,
                            int outputCount, int energyCost) {
        this.template = template;
        this.templateItem = templateItem;
        this.templateBreakChance = templateBreakChance;
        this.copyTemplateOutput = copyTemplateOutput;
        this.inputs = Collections.unmodifiableList(new ArrayList<>(inputs));
        this.output = output.copy();
        this.output.setCount(1);
        this.outputCount = outputCount;
        this.energyCost = energyCost;
    }

    @Nonnull
    public Ingredient getTemplate() {
        return this.template;
    }

    public double getTemplateBreakChance() {
        return this.templateBreakChance;
    }

    @Nonnull
    public List<Input> getInputs() {
        return this.inputs;
    }

    public boolean isCopyTemplateOutput() {
        return this.copyTemplateOutput;
    }

    @Nonnull
    public ItemStack getOutputTemplate() {
        if (this.copyTemplateOutput) {
            return this.getTemplateDisplayStack();
        }
        return this.output.copy();
    }

    @Nonnull
    private ItemStack getTemplateDisplayStack() {
        if (this.templateItem != null) {
            return new ItemStack(this.templateItem);
        }
        ItemStack[] stacks = this.template.getMatchingStacks();
        if (stacks.length == 0) {
            return ItemStack.EMPTY;
        }
        ItemStack display = stacks[0].copy();
        if (display.getMetadata() == OreDictionary.WILDCARD_VALUE) {
            display.setItemDamage(0);
        }
        display.setCount(1);
        return display;
    }

    public int getOutputCount() {
        return this.outputCount;
    }

    public int getEnergyCost() {
        return this.energyCost;
    }

    /**
     * True when the recipe copies the template stack's NBT (enchanted books,
     * written books and filled maps) instead of producing a blank item.
     */
    public boolean copiesTemplateData() {
        Item item = this.output.getItem();
        return item == Items.ENCHANTED_BOOK
                || item == Items.WRITTEN_BOOK
                || item == Items.FILLED_MAP;
    }

    @Nonnull
    public List<ItemStack> createOutputs() {
        if (this.copyTemplateOutput) {
            ItemStack display = this.getOutputTemplate();
            if (display.isEmpty()) {
                return new ArrayList<>();
            }
            display.setCount(this.outputCount);
            return splitOutput(display, this.outputCount);
        }
        return this.createOutputs(ItemStack.EMPTY);
    }

    /**
     * Creates the products. An output of {@code <*>} performs a deep copy of
     * the template stack, preserving NBT and metadata. The legacy special-case
     * copy for enchanted books, written books and filled maps is kept for
     * recipes that still name the item explicitly.
     */
    @Nonnull
    public List<ItemStack> createOutputs(@Nonnull ItemStack templateStack) {
        ItemStack base;
        if (this.copyTemplateOutput) {
            if (templateStack.isEmpty()) {
                return new ArrayList<>();
            }
            base = templateStack.copy();
        } else if (this.copiesTemplateData() && !templateStack.isEmpty()
                && templateStack.getItem() == this.output.getItem()) {
            base = templateStack.copy();
        } else {
            base = this.output.copy();
        }
        base.setCount(this.outputCount);
        return splitOutput(base, this.outputCount);
    }

    @Nonnull
    private static List<ItemStack> splitOutput(@Nonnull ItemStack stack, int count) {
        List<ItemStack> result = new ArrayList<>();
        int remaining = count;
        int max = Math.max(1, Math.min(64, stack.getMaxStackSize()));
        while (remaining > 0) {
            int part = Math.min(max, remaining);
            ItemStack copy = stack.copy();
            copy.setCount(part);
            result.add(copy);
            remaining -= part;
        }
        return result;
    }

    public boolean matchesTemplate(@Nonnull ItemStack stack) {
        if (stack.isEmpty() || !this.template.apply(stack)) {
            return false;
        }
        // Only real enchanted books, written books and filled maps are valid
        // templates for their special copy recipes. templateItem is used here
        // because an <*> output has no concrete output item.
        if (this.templateItem == Items.ENCHANTED_BOOK) {
            // Enchanted books store their enchantments under
            // "StoredEnchantments"; ItemStack.isItemEnchanted() only checks the
            // normal "ench" tag and therefore always returned false here.
            return !ItemEnchantedBook.getEnchantments(stack).hasNoTags()
                    || stack.isItemEnchanted();
        }
        if (this.templateItem == Items.WRITTEN_BOOK) {
            return stack.hasTagCompound()
                    && stack.getTagCompound().hasKey("pages");
        }
        if (this.templateItem == Items.FILLED_MAP) {
            return stack.hasTagCompound()
                    && stack.getTagCompound().hasKey("map");
        }
        return true;
    }

    public boolean matchesInputs(@Nonnull List<ItemStack> slots) {
        int[] remaining = new int[slots.size()];
        for (int i = 0; i < slots.size(); ++i) {
            remaining[i] = slots.get(i).getCount();
        }
        for (Input input : this.inputs) {
            int need = input.count;
            for (int i = 0; i < slots.size() && need > 0; ++i) {
                ItemStack stack = slots.get(i);
                if (!stack.isEmpty() && remaining[i] > 0
                        && input.ingredient.apply(stack)) {
                    int take = Math.min(need, remaining[i]);
                    remaining[i] -= take;
                    need -= take;
                }
            }
            if (need > 0) {
                return false;
            }
        }
        return true;
    }

    public boolean matches(@Nonnull ItemStack templateStack,
                           @Nonnull List<ItemStack> slots) {
        return this.matchesTemplate(templateStack) && this.matchesInputs(slots);
    }
    @Nullable
    public static InscriberRecipe parse(@Nonnull String line) {
        String[] parts = line.split("\\|", 4);
        if (parts.length != 4) {
            Kanake.logger.warn("Invalid inscriber recipe (expected 4 fields): " + line);
            return null;
        }

        Spec templateSpec = parseSpec(parts[0], 0.0D);
        if (templateSpec == null || templateSpec.amount < 0.0D
                || templateSpec.amount > 1.0D) {
            Kanake.logger.warn("Invalid inscriber template or break chance: " + line);
            return null;
        }
        Ingredient template = resolveIngredient(templateSpec.spec);
        if (template == null) {
            return null;
        }
        Item templateItem = null;
        if (!templateSpec.spec.regionMatches(true, 0, "ore:", 0, 4)) {
            try {
                templateItem = Item.getByNameOrId(templateSpec.spec);
            } catch (RuntimeException ignored) {
                templateItem = null;
            }
        }

        List<Input> inputs = new ArrayList<>();
        for (String rawInput : parts[1].split(",")) {
            if (rawInput.trim().isEmpty()) {
                continue;
            }
            Spec inputSpec = parseSpec(rawInput, 1.0D);
            if (inputSpec == null) {
                Kanake.logger.warn("Invalid inscriber input: " + line);
                return null;
            }
            int inputCount = toCount(inputSpec.amount);
            if (inputCount <= 0) {
                Kanake.logger.warn("Inscriber input count must be positive: " + line);
                return null;
            }
            Ingredient ingredient = resolveIngredient(inputSpec.spec);
            if (ingredient == null) {
                return null;
            }
            inputs.add(new Input(ingredient, inputCount));
        }
        if (inputs.isEmpty()) {
            Kanake.logger.warn("Inscriber recipe has no inputs: " + line);
            return null;
        }

        boolean copyTemplateOutput = false;
        ItemStack output = ItemStack.EMPTY;
        int outputCount;
        String outputText = parts[2].trim();
        if (outputText.startsWith("<*>")) {
            copyTemplateOutput = true;
            String suffix = outputText.substring(3).trim();
            if (suffix.isEmpty()) {
                outputCount = 1;
            } else if (suffix.startsWith("*")) {
                try {
                    outputCount = toCount(
                            Double.parseDouble(suffix.substring(1).trim()));
                } catch (NumberFormatException exception) {
                    Kanake.logger.warn(
                            "Invalid inscriber template output count: " + line);
                    return null;
                }
                if (outputCount <= 0) {
                    Kanake.logger.warn(
                            "Inscriber output count must be positive: " + line);
                    return null;
                }
            } else {
                Kanake.logger.warn(
                        "Invalid inscriber template output: " + line);
                return null;
            }
        } else {
            Spec outputSpec = parseSpec(parts[2], 1.0D);
            if (outputSpec == null) {
                Kanake.logger.warn("Invalid inscriber output: " + line);
                return null;
            }
            outputCount = toCount(outputSpec.amount);
            if (outputCount <= 0) {
                Kanake.logger.warn(
                        "Inscriber output count must be positive: " + line);
                return null;
            }
            ItemStack resolved = resolveOutput(outputSpec.spec);
            if (resolved == null || resolved.isEmpty()) {
                // A missing ore-dictionary output silently skips the line.
                return null;
            }
            output = resolved;
        }

        int energyCost = toEnergy(parts[3]);
        if (energyCost <= 0) {
            Kanake.logger.warn("Inscriber energy must be positive: " + line);
            return null;
        }
        return new InscriberRecipe(template, templateItem,
                templateSpec.amount, copyTemplateOutput,
                inputs, output, outputCount, energyCost);
    }

    @Nullable
    private static Ingredient resolveIngredient(@Nonnull String spec) {
        try {
            if (spec.regionMatches(true, 0, "ore:", 0, 4)) {
                String oreName = spec.substring(4).trim();
                if (oreName.isEmpty() || OreDictionary.getOres(oreName).isEmpty()) {
                    return null;
                }
                return new OreIngredient(oreName);
            }
            Item item = Item.getByNameOrId(spec);
            return item == null ? null : Ingredient.fromStacks(
                    new ItemStack(item, 1, OreDictionary.WILDCARD_VALUE));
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
            Item item = Item.getByNameOrId(spec);
            return item == null ? null : new ItemStack(item);
        } catch (RuntimeException exception) {
            return null;
        }
    }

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
                if (normalized.getMetadata() == OreDictionary.WILDCARD_VALUE) {
                    normalized.setItemDamage(0);
                }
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
    private static Spec parseSpec(@Nonnull String rawSpec, double defaultAmount) {
        String text = rawSpec.trim();
        if (text.isEmpty()) {
            return null;
        }
        double amount = defaultAmount;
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
        if (amount <= 0.0D || Double.isNaN(amount) || Double.isInfinite(amount)) {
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
}