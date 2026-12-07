package com.xyazh.kanake.recipes.sifter;

import com.xyazh.kanake.Kanake;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * One line of the sand-sifter probability table.
 *
 * <p>Format: {@code <product>|chance}. The product is a registry name,
 * optionally followed by a metadata value: {@code <minecraft:dye:4>|0.005}.
 * Every line is rolled independently, so one sifting cycle can produce zero,
 * one or several different products.</p>
 */
public final class SifterRecipe {
    private final String productSpec;
    private final ItemStack output;
    private final double chance;

    private SifterRecipe(@Nonnull String productSpec, @Nonnull ItemStack output,
                         double chance) {
        this.productSpec = productSpec;
        this.output = output;
        this.chance = chance;
    }

    @Nonnull
    public String getProductSpec() {
        return this.productSpec;
    }

    @Nonnull
    public ItemStack getOutput() {
        return this.output;
    }

    @Nonnull
    public ItemStack createOutput() {
        return this.output.copy();
    }

    public double getChance() {
        return this.chance;
    }

    /**
     * Parses one config line. Invalid lines are logged and skipped instead of
     * aborting the remaining table.
     */
    @Nullable
    public static SifterRecipe parse(@Nonnull String line) {
        String[] parts = line.split("\\|", 2);
        if (parts.length != 2) {
            Kanake.logger.warn("Invalid sand sifter recipe (expected <product>|chance): " + line);
            return null;
        }

        String productSpec = stripBrackets(parts[0]);
        ItemStack output = parseProduct(productSpec, line);
        if (output == null) {
            return null;
        }

        double chance;
        try {
            chance = Double.parseDouble(parts[1].trim());
        } catch (NumberFormatException exception) {
            Kanake.logger.warn("Invalid sand sifter chance: " + line);
            return null;
        }
        if (Double.isNaN(chance) || Double.isInfinite(chance)
                || chance < 0.0D || chance > 1.0D) {
            Kanake.logger.warn("Sand sifter chance must be between 0 and 1: " + line);
            return null;
        }

        return new SifterRecipe(productSpec, output, chance);
    }

    @Nullable
    private static ItemStack parseProduct(@Nonnull String rawSpec, @Nonnull String line) {
        String spec = rawSpec.trim();
        if (spec.isEmpty()) {
            Kanake.logger.warn("Sand sifter recipe has an empty product: " + line);
            return null;
        }

        int metadata = 0;
        int lastColon = spec.lastIndexOf(':');
        if (lastColon > 0) {
            String metadataPart = spec.substring(lastColon + 1).trim();
            if (isInteger(metadataPart) && lastColon > spec.indexOf(':')) {
                try {
                    metadata = Integer.parseInt(metadataPart);
                } catch (NumberFormatException exception) {
                    Kanake.logger.warn("Invalid sand sifter product metadata: " + line);
                    return null;
                }
                spec = spec.substring(0, lastColon).trim();
            }
        }
        if (metadata < 0 || metadata > Short.MAX_VALUE) {
            Kanake.logger.warn("Invalid sand sifter product metadata: " + line);
            return null;
        }

        Item item;
        try {
            item = Item.getByNameOrId(spec);
        } catch (RuntimeException exception) {
            Kanake.logger.warn("Invalid sand sifter product name: " + line, exception);
            return null;
        }
        if (item == null) {
            Kanake.logger.warn("Unknown sand sifter product: " + line);
            return null;
        }
        return new ItemStack(item, 1, metadata);
    }

    private static boolean isInteger(@Nonnull String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); ++i) {
            if (!Character.isDigit(text.charAt(i))) {
                return false;
            }
        }
        return true;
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
}
