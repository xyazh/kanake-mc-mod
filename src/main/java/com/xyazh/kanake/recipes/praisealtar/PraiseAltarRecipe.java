package com.xyazh.kanake.recipes.praisealtar;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.block.blocks.praisealtar.PraiseType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Locale;

/**
 * One praise-altar summoning recipe.
 *
 * <p>Format:
 * {@code product|baseWeight|minimumMana|manaCost|ice|fire|speed|magic|spacetime|quantity|opposite}.
 * The mana cost is clamped below the minimum mana requirement.</p>
 */
public class PraiseAltarRecipe {
    public static final double NO_OUTPUT_WEIGHT = 10000.0D;

    private final ItemStack output;
    private final double baseWeight;
    private final double minimumMana;
    private final double manaCost;
    private final double[] praiseCosts;

    private PraiseAltarRecipe(ItemStack output, double baseWeight,
                              double minimumMana, double manaCost,
                              double[] praiseCosts) {
        this.output = output;
        this.baseWeight = baseWeight;
        this.minimumMana = minimumMana;
        this.manaCost = manaCost;
        this.praiseCosts = praiseCosts;
    }

    @Nonnull
    public ItemStack getOutput() {
        return this.output.copy();
    }

    public double getBaseWeight() {
        return this.baseWeight;
    }

    public double getMinimumMana() {
        return this.minimumMana;
    }

    public double getManaCost() {
        return this.manaCost;
    }

    @Nonnull
    public double[] getPraiseCosts() {
        return this.praiseCosts.clone();
    }

    /** Whether the altar currently satisfies this recipe's entry conditions. */
    public boolean isEligible(double mana, @Nonnull double[] praise) {
        if (mana + 0.000001D < this.minimumMana) {
            return false;
        }
        for (int i = 0; i < this.praiseCosts.length; ++i) {
            if (praise[i] + 0.000001D < this.praiseCosts[i]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Formula from the machine specification:
     * {@code baseWeight + sum(internalPraise * requiredPraise)}.
     */
    public double getWeight(double mana, @Nonnull double[] praise) {
        if (!this.isEligible(mana, praise)) {
            return 0.0D;
        }
        double weight = this.baseWeight;
        for (int i = 0; i < this.praiseCosts.length; ++i) {
            weight += praise[i] * this.praiseCosts[i];
        }
        return Math.max(0.0D, weight);
    }

    @Nullable
    public static PraiseAltarRecipe parse(@Nonnull String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length < 4 + PraiseType.count()) {
            Kanake.logger.warn("Invalid praise altar recipe (not enough fields): " + line);
            return null;
        }

        String outputSpec = stripBrackets(parts[0].trim());
        int outputCount = 1;
        int star = outputSpec.lastIndexOf('*');
        if (star >= 0) {
            try {
                outputCount = Math.max(1, Integer.parseInt(outputSpec.substring(star + 1).trim()));
                outputSpec = outputSpec.substring(0, star).trim();
            } catch (NumberFormatException exception) {
                Kanake.logger.warn("Invalid praise altar output count: " + line);
                return null;
            }
        }

        Item outputItem = Item.getByNameOrId(outputSpec);
        if (outputItem == null) {
            Kanake.logger.warn("Unknown praise altar output item: " + outputSpec);
            return null;
        }

        double baseWeight = parseDouble(parts[1], 0.0D);
        double minimumMana = Math.max(0.0D, parseDouble(parts[2], 0.0D));
        double manaCost = Math.max(0.0D, parseDouble(parts[3], 0.0D));
        if (minimumMana > 0.0D) {
            manaCost = Math.min(manaCost, Math.max(0.0D, minimumMana - 0.000001D));
        } else {
            manaCost = 0.0D;
        }

        double[] praiseCosts = new double[PraiseType.count()];
        for (int i = 0; i < praiseCosts.length; ++i) {
            praiseCosts[i] = Math.max(0.0D, parseDouble(parts[4 + i], 0.0D));
        }

        ItemStack output = new ItemStack(outputItem, outputCount);
        return new PraiseAltarRecipe(output, Math.max(0.0D, baseWeight),
                minimumMana, manaCost, praiseCosts);
    }

    private static double parseDouble(String value, double fallback) {
        try {
            double parsed = Double.parseDouble(value.trim());
            return Double.isNaN(parsed) || Double.isInfinite(parsed) ? fallback : parsed;
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static String stripBrackets(String value) {
        String result = value.trim();
        if (result.startsWith("<")) {
            result = result.substring(1);
        }
        if (result.endsWith(">")) {
            result = result.substring(0, result.length() - 1);
        }
        return result.trim().toLowerCase(Locale.ROOT);
    }
}
