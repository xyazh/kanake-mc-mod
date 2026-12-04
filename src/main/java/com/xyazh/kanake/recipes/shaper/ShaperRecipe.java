package com.xyazh.kanake.recipes.shaper;

import com.xyazh.kanake.recipes.inscriber.InscriberRecipe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One magic-shaper recipe.
 *
 * <p>Format:
 * {@code <mold>*breakChance|<input>*count,<input>*count|<product>*count|energy}.
 * The mold is matched by the template slot and is not consumed unless its
 * break chance triggers. Inputs and products support {@code <mod:item>} and
 * {@code <ore:oreName>}. An ore product resolves to the candidate with the
 * fewest ore-dictionary registrations, and a recipe whose output ore has no
 * item is skipped silently.</p>
 *
 * <p>The grammar and ore-output selection are shared with the inscriber, so
 * this class delegates parsing to {@link InscriberRecipe} and exposes a
 * shaper-specific recipe view.</p>
 */
public final class ShaperRecipe {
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

    private final InscriberRecipe delegate;
    private final Ingredient template;
    private final double templateBreakChance;
    private final List<Input> inputs;
    private final int energyCost;

    private ShaperRecipe(@Nonnull InscriberRecipe delegate) {
        this.delegate = delegate;
        this.template = delegate.getTemplate();
        this.templateBreakChance = delegate.getTemplateBreakChance();
        this.energyCost = delegate.getEnergyCost();
        List<Input> converted = new ArrayList<>();
        for (InscriberRecipe.Input input : delegate.getInputs()) {
            converted.add(new Input(input.getIngredient(), input.getCount()));
        }
        this.inputs = Collections.unmodifiableList(converted);
    }

    @Nullable
    public static ShaperRecipe parse(@Nonnull String line) {
        InscriberRecipe parsed = InscriberRecipe.parse(line);
        return parsed == null ? null : new ShaperRecipe(parsed);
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

    public int getEnergyCost() {
        return this.energyCost;
    }

    public int getOutputCount() {
        return this.delegate.getOutputCount();
    }

    public boolean matches(@Nonnull ItemStack templateStack,
                           @Nonnull List<ItemStack> slots) {
        return this.delegate.matches(templateStack, slots);
    }

    /**
     * Creates the products for the current mold/input state. The inscriber's
     * template-copy extension is intentionally unused by shaper recipes, but
     * normal item and ore-dictionary outputs behave exactly the same.
     */
    @Nonnull
    public List<ItemStack> createOutputs(@Nonnull ItemStack templateStack) {
        return this.delegate.createOutputs(templateStack);
    }

    @Nonnull
    public List<ItemStack> createOutputs() {
        return this.delegate.createOutputs();
    }
}
