package com.xyazh.kanake.compat.jei;

import com.xyazh.kanake.block.ModBlocks;
import com.xyazh.kanake.recipes.analyzer.AnalyzerRecipe;
import com.xyazh.kanake.recipes.analyzer.AnalyzerRecipeManager;
import com.xyazh.kanake.recipes.inscriber.InscriberRecipe;
import com.xyazh.kanake.recipes.inscriber.InscriberRecipeManager;
import com.xyazh.kanake.recipes.inscriber.InscriberRecipes;
import com.xyazh.kanake.recipes.mono.MonoRecipe;
import com.xyazh.kanake.recipes.mono.MonoRecipeManager;
import com.xyazh.kanake.recipes.praisealtar.PraiseAltarRecipe;
import com.xyazh.kanake.recipes.praisealtar.PraiseAltarRecipeManager;
import com.xyazh.kanake.recipes.praisealtar.PraiseAltarRecipes;
import com.xyazh.kanake.recipes.refinery.ManaRefineryRecipe;
import com.xyazh.kanake.recipes.refinery.ManaRefineryRecipeManager;
import com.xyazh.kanake.recipes.shaper.ShaperRecipe;
import com.xyazh.kanake.recipes.shaper.ShaperRecipeManager;
import com.xyazh.kanake.recipes.shaper.ShaperRecipes;
import com.xyazh.kanake.recipes.sifter.SifterRecipe;
import com.xyazh.kanake.recipes.sifter.SifterRecipeManager;
import com.xyazh.kanake.recipes.sifter.SifterRecipes;
import com.xyazh.kanake.recipes.worldcraft.WorldCraftRecipe;
import com.xyazh.kanake.recipes.worldcraft.WorldCraftRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Optional JEI integration. JEI loads this class only when JEI itself is
 * installed; the base mod has no hard dependency on JEI.
 */
@JEIPlugin
public class KanakeJeiPlugin implements IModPlugin {
    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new AnalyzerRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new MonoRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new ManaRefineryRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new InscriberRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new ShaperRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new SifterRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new PraiseAltarDetailCategory(registration.getJeiHelpers().getGuiHelper()),
                new WorldCraftRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void register(IModRegistry registry) {
        List<AnalyzerRecipeWrapper> analyzerRecipes = new ArrayList<>();
        for (AnalyzerRecipe recipe : AnalyzerRecipeManager.getRecipes()) {
            analyzerRecipes.add(new AnalyzerRecipeWrapper(recipe));
        }
        registry.addRecipes(analyzerRecipes, AnalyzerRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(ModBlocks.MANA_ANALYZER),
                AnalyzerRecipeCategory.UID);

        List<MonoRecipeWrapper> monoRecipes = new ArrayList<>();
        for (MonoRecipe recipe : MonoRecipeManager.getRecipes()) {
            monoRecipes.add(new MonoRecipeWrapper(recipe));
        }
        registry.addRecipes(monoRecipes, MonoRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(ModBlocks.MONO),
                MonoRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(ModBlocks.T_MONO),
                MonoRecipeCategory.UID);

        List<ManaRefineryRecipeWrapper> refineryRecipes = new ArrayList<>();
        for (ManaRefineryRecipe recipe : ManaRefineryRecipeManager.getRecipes()) {
            refineryRecipes.add(new ManaRefineryRecipeWrapper(recipe));
        }
        registry.addRecipes(refineryRecipes, ManaRefineryRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(ModBlocks.MANA_REFINERY),
                ManaRefineryRecipeCategory.UID);

        // JEI starts on FMLLoadCompleteEvent, after the inscriber recipes were
        // loaded in postInit. This fallback keeps the category usable even if
        // another mod triggers JEI earlier than expected.
        if (InscriberRecipeManager.size() == 0) {
            InscriberRecipes.reload();
        }
        List<InscriberRecipeWrapper> inscriberRecipes = new ArrayList<>();
        for (InscriberRecipe recipe : InscriberRecipeManager.getRecipes()) {
            inscriberRecipes.add(new InscriberRecipeWrapper(recipe));
        }
        registry.addRecipes(inscriberRecipes, InscriberRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(ModBlocks.MANA_INSCRIBER),
                InscriberRecipeCategory.UID);

        if (ShaperRecipeManager.size() == 0) {
            ShaperRecipes.reload();
        }
        List<ShaperRecipeWrapper> shaperRecipes = new ArrayList<>();
        for (ShaperRecipe recipe : ShaperRecipeManager.getRecipes()) {
            shaperRecipes.add(new ShaperRecipeWrapper(recipe));
        }
        registry.addRecipes(shaperRecipes, ShaperRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(ModBlocks.MANA_SHAPER),
                ShaperRecipeCategory.UID);

        if (SifterRecipeManager.size() == 0) {
            SifterRecipes.reload();
        }
        List<SifterRecipeWrapper> sifterRecipes = new ArrayList<>();
        for (SifterRecipe recipe : SifterRecipeManager.getRecipes()) {
            sifterRecipes.add(new SifterRecipeWrapper(recipe));
        }
        registry.addRecipes(sifterRecipes, SifterRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(ModBlocks.SAND_SIFTER),
                SifterRecipeCategory.UID);

        if (PraiseAltarRecipeManager.size() == 0) {
            PraiseAltarRecipes.reload();
        }
        List<PraiseAltarRecipe> altarRecipes =
                new ArrayList<>(PraiseAltarRecipeManager.getRecipes());
        altarRecipes.sort((left, right) ->
                Double.compare(right.getBaseWeight(), left.getBaseWeight()));
        List<PraiseAltarRecipeWrapper> detailRecipes = new ArrayList<>();
        for (PraiseAltarRecipe recipe : altarRecipes) {
            detailRecipes.add(new PraiseAltarRecipeWrapper(recipe, true));
        }
        registry.addRecipes(detailRecipes, PraiseAltarDetailCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(ModBlocks.PRAISE_ALTAR),
                PraiseAltarDetailCategory.UID);

        List<WorldCraftRecipeWrapper> worldCraftRecipes = new ArrayList<>();
        for (WorldCraftRecipe recipe : WorldCraftRecipes.getRecipes()) {
            worldCraftRecipes.add(new WorldCraftRecipeWrapper(recipe));
        }
        registry.addRecipes(worldCraftRecipes, WorldCraftRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(ModBlocks.PRAISE_ALTAR),
                WorldCraftRecipeCategory.UID);
        registry.addRecipeCatalyst(new ItemStack(ModBlocks.MONO),
                WorldCraftRecipeCategory.UID);
    }
}
