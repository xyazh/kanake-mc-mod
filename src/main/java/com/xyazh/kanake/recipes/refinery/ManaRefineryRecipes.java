package com.xyazh.kanake.recipes.refinery;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.common.ConfigLoader;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Default mana-refinery recipes. These strings are also written to the
 * {@code mana_refinery} config list, so editing that list is enough to add,
 * modify or remove recipes without rebuilding the mod.
 *
 * <p>Inputs and outputs can use ore dictionary names. A missing input skips
 * the line. Missing output entries are omitted and the available products are
 * still produced; the line is dropped only when none of its outputs resolve.</p>
 */
public final class ManaRefineryRecipes {
    public static final String QUARTZ_TO_HARMONIUM =
            "<ore:gemQuartz>*4.0|<kanake:harmonium_crystal>*1.0|200";
    /** Four sand produce one nether quartz. */
    public static final String SAND_TO_QUARTZ =
            "<minecraft:sand>*4.0|<minecraft:quartz>*1.0|100";
    /** Pollution salt is refined into two magic dust. */
    public static final String POLLUTION_TO_MAGIC_DUST =
            "<kanake:pollute_salt>*1.0|<kanake:dust_magic>*2.0|100";
    /** One polluted salt ore yields five polluted salt. */
    public static final String POLLUTE_SALT_ORE_TO_SALT =
            "<kanake:pollute_salt_ore>*1.0|<kanake:pollute_salt>*5.0|100";
    /**
     * The old default incorrectly produced a pure crystal from four quartz.
     * It is migrated on load so existing config files pick up the correction.
     */
    public static final String LEGACY_QUARTZ_TO_PURE =
            "<ore:gemQuartz>*4.0|<kanake:harmonium_crystal_pure>*1.0|200";
    private static final String LEGACY_COAL_OUTPUT =
            "<ore:oreCoal>*1.0|<ore:gemCoal>*2.0|100";
    private static final String COAL_OUTPUT =
            "<ore:oreCoal>*1.0|<minecraft:coal>*2.0|100";

    private static final String[] BASE_RECIPE_LINES = {
            // Harmonium crystal conversion.
            "<kanake:harmonium_crystal>*2.0|<kanake:harmonium_crystal_pure>*1.0|200",
            SAND_TO_QUARTZ,
            QUARTZ_TO_HARMONIUM,
            POLLUTION_TO_MAGIC_DUST,
            POLLUTE_SALT_ORE_TO_SALT,

            // Vanilla ores. Ingot/gem yields are doubled compared to a furnace.
            "<ore:oreIron>*1.0|<ore:ingotIron>*2.0|100",
            "<ore:oreGold>*1.0|<ore:ingotGold>*2.0|100",
            "<ore:oreCoal>*1.0|<minecraft:coal>*2.0|100",
            "<ore:oreDiamond>*1.0|<ore:gemDiamond>*2.0|100",
            "<ore:oreEmerald>*1.0|<ore:gemEmerald>*2.0|100",
            "<ore:oreRedstone>*1.0|<ore:dustRedstone>*8.0|100",
            "<ore:oreLapis>*1.0|<ore:gemLapis>*6.0|100",
            "<ore:oreQuartz>*1.0|<ore:gemQuartz>*2.0|100",
            "<ore:oreNetherQuartz>*1.0|<ore:gemQuartz>*2.0|100",

            // Common modded metal ores.
            "<ore:oreCopper>*1.0|<ore:ingotCopper>*2.0|100",
            "<ore:oreTin>*1.0|<ore:ingotTin>*2.0|100",
            "<ore:oreLead>*1.0|<ore:ingotLead>*2.0|100",
            "<ore:oreSilver>*1.0|<ore:ingotSilver>*2.0|100",
            "<ore:oreCobalt>*1.0|<ore:ingotCobalt>*2.0|100",
            "<ore:oreNickel>*1.0|<ore:ingotNickel>*2.0|100",
            "<ore:oreUranium>*1.0|<ore:ingotUranium>*2.0|100",
            "<ore:oreZinc>*1.0|<ore:ingotZinc>*2.0|100",
            "<ore:oreArdite>*1.0|<ore:ingotArdite>*2.0|100",
            "<ore:oreAluminum>*1.0|<ore:ingotAluminum>*2.0|100",
            "<ore:oreAluminium>*1.0|<ore:ingotAluminium>*2.0|100",
            "<ore:oreTitanium>*1.0|<ore:ingotTitanium>*2.0|100",
            "<ore:oreTungsten>*1.0|<ore:ingotTungsten>*2.0|100",
            "<ore:oreOsmium>*1.0|<ore:ingotOsmium>*2.0|100",
            "<ore:orePlatinum>*1.0|<ore:ingotPlatinum>*2.0|100",
            "<ore:oreBismuth>*1.0|<ore:ingotBismuth>*2.0|100",
            "<ore:oreManganese>*1.0|<ore:ingotManganese>*2.0|100",
            "<ore:oreAntimony>*1.0|<ore:ingotAntimony>*2.0|100",
            "<ore:oreZirconium>*1.0|<ore:ingotZirconium>*2.0|100",
            "<ore:orePalladium>*1.0|<ore:ingotPalladium>*2.0|100",
            "<ore:oreIridium>*1.0|<ore:ingotIridium>*2.0|100",
            "<ore:oreChromium>*1.0|<ore:ingotChromium>*2.0|100",
            "<ore:oreCadmium>*1.0|<ore:ingotCadmium>*2.0|100",
            "<ore:oreMithril>*1.0|<ore:ingotMithril>*2.0|100",
            "<ore:oreOrichalcum>*1.0|<ore:ingotOrichalcum>*2.0|100",
            "<ore:oreDraconium>*1.0|<ore:ingotDraconium>*2.0|100",

            // Common ore-dictionary aliases and special materials.
            "<ore:oreSteel>*1.0|<ore:ingotSteel>*2.0|100",
            "<ore:oreSulfur>*1.0|<ore:dustSulfur>*2.0|100",
            "<ore:oreSulphur>*1.0|<ore:dustSulphur>*2.0|100",
            "<ore:oreSaltpeter>*1.0|<ore:dustSaltpeter>*2.0|100",
            "<ore:oreNiter>*1.0|<ore:dustNiter>*2.0|100",
            "<ore:oreRuby>*1.0|<ore:gemRuby>*2.0|100",
            "<ore:oreSapphire>*1.0|<ore:gemSapphire>*2.0|100",
            "<ore:oreBlueStone>*1.0|<ore:dustBlueStone>*8.0|100",
            "<ore:oreBlueStone>*1.0|<ore:gemBlueStone>*8.0|100",
            "<ore:oreAlduorite>*1.0|<ore:ingotAlduorite>*2.0|100",
            "<ore:oreDragon>*1.0|<ore:ingotDraconium>*2.0|100",
            "<ore:oreThaumium>*1.0|<ore:ingotThaumium>*2.0|100",
            "<ore:oreMysticBlueGold>*1.0|<ore:ingotMysticBlueGold>*2.0|100",
            "<ore:oreManaSteel>*1.0|<ore:ingotManaSteel>*2.0|100",
            "<ore:oreWumpt>*1.0|<ore:ingotWumpt>*2.0|100",
            "<ore:oreVibranium>*1.0|<ore:ingotVibranium>*2.0|100",

            // Harmonium ore and additional modded ores.
            "<ore:oreHarmoniumCrystal>*1.0|<kanake:harmonium_crystal>*2.0|100",
            "<kanake:harmonium_crystal_ore>*1.0|<kanake:harmonium_crystal>*2.0|100",
            "<ore:oreDesh>*1.0|<ore:ingotDesh>*2.0|100",
            "<ore:oreIlmenite>*1.0|<ore:ingotTitanium>*1.0,<ore:ingotIron>*1.0|100",
            "<ore:oreFirestone>*1.0|<ore:gemFirestone>*2.0|100",
            "<ore:oreAmber>*1.0|<ore:gemAmber>*2.0|100",
            "<ore:oreCinnabar>*1.0|<ore:quicksilver>*2.0|100",
            "<ore:oreCinnabar>*1.0|<ore:ingotQuicksilver>*2.0|100",
            "<ore:oreCertusQuartz>*1.0|<ore:crystalCertusQuartz>*4.0|100",
            "<ore:oreShardElemental>*1.0|<ore:gemElemental>*4.0|100",
            "<ore:oreShardAir>*1.0|<ore:gemAirElemental>*4.0|100",
            "<ore:oreShardEarth>*1.0|<ore:gemEarthElemental>*4.0|100",
            "<ore:oreShardWater>*1.0|<ore:gemWaterElemental>*4.0|100",
            "<ore:oreShardFire>*1.0|<ore:gemFireElemental>*4.0|100",
            // Elemental gem ores.
            "<ore:oreElemental>*1.0|<ore:gemElemental>*4.0|100",
            "<ore:oreFireElemental>*1.0|<ore:gemFireElemental>*4.0|100",
            "<ore:oreAirElemental>*1.0|<ore:gemAirElemental>*4.0|100",
            "<ore:oreEarthElemental>*1.0|<ore:gemEarthElemental>*4.0|100",
            "<ore:oreWaterElemental>*1.0|<ore:gemWaterElemental>*4.0|100",
            "<ore:oreOrderElemental>*1.0|<ore:gemOrderElemental>*4.0|100",
            "<ore:oreEntropyElemental>*1.0|<ore:gemEntropyElemental>*4.0|100",
            "<ore:oreIceElemental>*1.0|<ore:gemIceElemental>*4.0|100",
            "<ore:oreAquamarine>*1.0|<ore:gemAquamarine>*3.0|100",
            "<ore:gemElemental>*1.0|<ore:gemAquamarine>*3.0|100",
            "<ore:oreAstralStarmetal>*1.0|<ore:ingotAstralStarmetal>*2.0|100",
            "<ore:oreCoralium>*1.0|<ore:gemCoralium>*6.0|100",
            "<ore:oreAbyssalnite>*1.0|<ore:ingotAbyssalnite>*2.0|100",
            "<ore:oreGraphite>*1.0|<ore:ingotGraphite>*2.0|100",
            "<ore:oreFluorite>*1.0|<ore:gemFluorite>*2.0|100",
            "<ore:oreApatite>*1.0|<ore:gemApatite>*8.0|100",
            "<ore:oreRockSalt>*1.0|<ore:gemRockSalt>*2.0|100",
            "<ore:oreRockSalt>*1.0|<ore:dustRockSalt>*2.0|100",
            "<ore:oreSalt>*1.0|<ore:gemSalt>*2.0|100",
            "<ore:oreSalt>*1.0|<ore:dustSalt>*2.0|100",
            "<ore:oreMonazite>*1.0|<ore:gemMonazite>*2.0|100",
            "<ore:oreTopaz>*1.0|<ore:gemTopaz>*2.0|100",
            "<ore:oreBarite>*1.0|<ore:gemBarite>*2.0|100",

            // Light and refractory metals.
            "<ore:oreLithium>*1.0|<ore:ingotLithium>*2.0|100",
            "<ore:oreBeryllium>*1.0|<ore:ingotBeryllium>*2.0|100",
            "<ore:oreBoron>*1.0|<ore:ingotBoron>*2.0|100",
            "<ore:oreSodium>*1.0|<ore:ingotSodium>*2.0|100",
            "<ore:oreMagnesium>*1.0|<ore:ingotMagnesium>*2.0|100",
            "<ore:oreSilicon>*1.0|<ore:ingotSilicon>*2.0|100",
            "<ore:orePhosphorus>*1.0|<ore:ingotPhosphorus>*2.0|100",
            "<ore:oreCalcium>*1.0|<ore:ingotCalcium>*2.0|100",
            "<ore:oreVanadium>*1.0|<ore:ingotVanadium>*2.0|100",
            "<ore:oreGallium>*1.0|<ore:ingotGallium>*2.0|100",
            "<ore:oreGermanium>*1.0|<ore:ingotGermanium>*2.0|100",
            "<ore:oreArsenic>*1.0|<ore:ingotArsenic>*2.0|100",
            "<ore:oreSelenium>*1.0|<ore:ingotSelenium>*2.0|100",
            // Dust fallbacks for packs that do not register ingots.
            "<ore:oreLithium>*1.0|<ore:dustLithium>*2.0|100",
            "<ore:oreBeryllium>*1.0|<ore:dustBeryllium>*2.0|100",
            "<ore:oreBoron>*1.0|<ore:dustBoron>*2.0|100",
            "<ore:oreSodium>*1.0|<ore:dustSodium>*2.0|100",
            "<ore:oreMagnesium>*1.0|<ore:dustMagnesium>*2.0|100",
            "<ore:oreSilicon>*1.0|<ore:dustSilicon>*2.0|100",
            "<ore:orePhosphorus>*1.0|<ore:dustPhosphorus>*2.0|100",
            "<ore:oreCalcium>*1.0|<ore:dustCalcium>*2.0|100",
            "<ore:oreVanadium>*1.0|<ore:dustVanadium>*2.0|100",
            "<ore:oreGallium>*1.0|<ore:dustGallium>*2.0|100",
            "<ore:oreGermanium>*1.0|<ore:dustGermanium>*2.0|100",
            "<ore:oreArsenic>*1.0|<ore:dustArsenic>*2.0|100",
            "<ore:oreSelenium>*1.0|<ore:dustSelenium>*2.0|100"
    };

    /**
     * Recipes derived from GregTech 1.12's generated ores. GT registers ore
     * dictionary entries as {@code ore<Material>} and products as
     * {@code ingot/gem/dust<Material>}. The primary output follows GT's
     * direct-smelting metal where available, otherwise the material's own
     * product; a few ores use the metal they are a primary source for
     * (bauxite to aluminium, chromite to chrome, rutile to titanium and so on).
     * Composite ores additionally yield one representative GT byproduct.
     * Unavailable products are omitted by the parser, so a pack that lacks one
     * byproduct still gets the remaining outputs.
     */
    private static final String[] GREG_TECH_RECIPE_LINES = {
            // Metals and direct-smelting ores.
            "<ore:oreMolybdenum>*1.0|<ore:ingotMolybdenum>*2.0|100",
            "<ore:oreNeodymium>*1.0|<ore:ingotNeodymium>*2.0|100",
            "<ore:oreNiobium>*1.0|<ore:ingotNiobium>*2.0|100",
            "<ore:oreThorium>*1.0|<ore:ingotThorium>*2.0|100",
            "<ore:oreUranium235>*1.0|<ore:ingotUranium235>*2.0|100",
            "<ore:oreNaquadah>*1.0|<ore:ingotNaquadah>*2.0|100",
            "<ore:oreNaquadahEnriched>*1.0|<ore:ingotNaquadahEnriched>*2.0,<ore:ingotNaquadah>*1.0|100",
            "<ore:oreBauxite>*1.0|<ore:ingotAluminium>*2.0|100",
            "<ore:oreRutile>*1.0|<ore:ingotTitanium>*2.0|100",
            "<ore:oreChromite>*1.0|<ore:ingotChrome>*2.0,<ore:ingotIron>*1.0|100",
            "<ore:oreScheelite>*1.0|<ore:ingotTungsten>*2.0,<ore:dustManganese>*1.0|100",
            "<ore:oreTungstate>*1.0|<ore:ingotTungsten>*2.0,<ore:dustManganese>*1.0|100",
            "<ore:oreTantalite>*1.0|<ore:ingotTantalum>*2.0,<ore:ingotNiobium>*1.0|100",
            "<ore:oreGalena>*1.0|<ore:ingotLead>*2.0,<ore:ingotSilver>*1.0|100",
            "<ore:oreUraninite>*1.0|<ore:ingotUranium>*2.0,<ore:ingotThorium>*1.0|100",
            "<ore:orePitchblende>*1.0|<ore:ingotUranium>*2.0,<ore:ingotThorium>*1.0,<ore:ingotLead>*1.0|100",
            "<ore:oreBastnasite>*1.0|<ore:ingotNeodymium>*2.0|100",
            "<ore:oreSpodumene>*1.0|<ore:ingotLithium>*2.0,<ore:ingotAluminium>*1.0|100",
            "<ore:oreLepidolite>*1.0|<ore:ingotLithium>*2.0,<ore:ingotCaesium>*1.0|100",
            "<ore:oreVanadiumMagnetite>*1.0|<ore:ingotVanadium>*2.0,<ore:ingotIron>*1.0|100",
            "<ore:orePentlandite>*1.0|<ore:ingotNickel>*2.0,<ore:ingotIron>*1.0|100",
            "<ore:oreCooperite>*1.0|<ore:ingotPlatinum>*2.0,<ore:ingotPalladium>*1.0|100",
            "<ore:oreChalcopyrite>*1.0|<ore:ingotCopper>*2.0,<ore:dustPyrite>*1.0|100",
            "<ore:oreTetrahedrite>*1.0|<ore:ingotCopper>*2.0,<ore:ingotAntimony>*1.0|100",
            "<ore:oreMalachite>*1.0|<ore:ingotCopper>*2.0,<ore:dustCalcite>*1.0|100",
            "<ore:oreTenorite>*1.0|<ore:ingotCopper>*2.0,<ore:ingotIron>*1.0|100",
            "<ore:oreCuprite>*1.0|<ore:ingotCopper>*2.0,<ore:ingotAntimony>*1.0|100",
            "<ore:oreBornite>*1.0|<ore:ingotCopper>*2.0,<ore:ingotCobalt>*1.0|100",
            "<ore:oreChalcocite>*1.0|<ore:ingotCopper>*2.0,<ore:ingotSilver>*1.0|100",
            "<ore:oreEnargite>*1.0|<ore:ingotCopper>*2.0,<ore:ingotZinc>*1.0|100",
            "<ore:oreTennantite>*1.0|<ore:ingotCopper>*2.0,<ore:ingotAntimony>*1.0|100",
            "<ore:oreSphalerite>*1.0|<ore:ingotZinc>*2.0,<ore:ingotGallium>*1.0|100",
            "<ore:oreStibnite>*1.0|<ore:ingotAntimony>*2.0|100",
            "<ore:oreCobaltite>*1.0|<ore:ingotCobalt>*2.0|100",
            "<ore:oreGarnierite>*1.0|<ore:ingotNickel>*2.0|100",
            "<ore:orePyrite>*1.0|<ore:ingotIron>*2.0,<ore:dustSulfur>*1.0|100",
            "<ore:oreMagnetite>*1.0|<ore:ingotIron>*2.0|100",
            "<ore:oreBandedIron>*1.0|<ore:ingotIron>*2.0|100",
            "<ore:oreYellowLimonite>*1.0|<ore:ingotIron>*2.0,<ore:ingotNickel>*1.0|100",
            "<ore:oreBrownLimonite>*1.0|<ore:ingotIron>*2.0|100",
            "<ore:oreCassiterite>*1.0|<ore:ingotTin>*2.0,<ore:ingotBismuth>*1.0|100",
            "<ore:oreCassiteriteSand>*1.0|<ore:ingotTin>*2.0|100",
            "<ore:orePyrolusite>*1.0|<ore:ingotManganese>*2.0|100",
            "<ore:oreMagnesite>*1.0|<ore:ingotMagnesium>*2.0|100",
            "<ore:oreMolybdenite>*1.0|<ore:ingotMolybdenum>*2.0|100",
            // Gem and crystal ores.
            "<ore:oreAlmandine>*1.0|<ore:gemAlmandine>*2.0|100",
            "<ore:oreBlueTopaz>*1.0|<ore:gemBlueTopaz>*2.0|100",
            "<ore:oreGreenSapphire>*1.0|<ore:gemGreenSapphire>*2.0|100",
            "<ore:oreLazurite>*1.0|<ore:gemLazurite>*2.0|100",
            "<ore:oreSodalite>*1.0|<ore:gemSodalite>*2.0|100",
            "<ore:oreTanzanite>*1.0|<ore:gemTanzanite>*2.0|100",
            "<ore:oreQuartzite>*1.0|<ore:gemQuartzite>*2.0|100",
            "<ore:oreJasper>*1.0|<ore:gemJasper>*2.0|100",
            "<ore:oreOlivine>*1.0|<ore:gemOlivine>*2.0|100",
            "<ore:oreOpal>*1.0|<ore:gemOpal>*2.0|100",
            "<ore:oreAmethyst>*1.0|<ore:gemAmethyst>*2.0|100",
            "<ore:oreGarnetRed>*1.0|<ore:gemGarnetRed>*2.0|100",
            "<ore:oreGarnetYellow>*1.0|<ore:gemGarnetYellow>*2.0|100",
            "<ore:oreVinteum>*1.0|<ore:gemVinteum>*2.0|100",
            "<ore:oreLignite>*1.0|<ore:gemLignite>*2.0|100",
            // Industrial and mineral ores.
            "<ore:oreCalcite>*1.0|<ore:dustCalcite>*2.0|100",
            "<ore:oreGrossular>*1.0|<ore:dustGrossular>*2.0|100",
            "<ore:orePyrope>*1.0|<ore:dustPyrope>*2.0|100",
            "<ore:oreSpessartine>*1.0|<ore:dustSpessartine>*2.0|100",
            "<ore:orePhosphate>*1.0|<ore:dustPhosphate>*2.0|100",
            "<ore:orePowellite>*1.0|<ore:dustPowellite>*2.0|100",
            "<ore:oreWulfenite>*1.0|<ore:dustWulfenite>*2.0|100",
            "<ore:orePhosphor>*1.0|<ore:dustPhosphor>*2.0|100",
            "<ore:oreGlauconite>*1.0|<ore:dustGlauconite>*2.0|100",
            "<ore:oreBentonite>*1.0|<ore:dustBentonite>*2.0|100",
            "<ore:oreTalc>*1.0|<ore:dustTalc>*2.0|100",
            "<ore:oreSoapstone>*1.0|<ore:dustSoapstone>*2.0|100",
            "<ore:oreOilsands>*1.0|<ore:dustOilsands>*2.0|100",

            // Compatibility lines for GT's own product names. The older
            // defaults above target AE/Thaumcraft-style outputs and are
            // skipped when those ore dictionaries are absent.
            "<ore:oreCertusQuartz>*1.0|<ore:gemCertusQuartz>*4.0|100",
            "<ore:oreCinnabar>*1.0|<ore:gemCinnabar>*2.0|100",
            "<ore:oreNetherQuartz>*1.0|<ore:gemNetherQuartz>*2.0|100",
            "<ore:oreBarite>*1.0|<ore:dustBarite>*2.0|100",
    };

    /**
     * Complete default list: the original vanilla/modded recipes followed by
     * the GregTech-derived batch. Keeping the groups separate makes it clear
     * which lines came from the GT material registry.
     */
    public static final String[] DEFAULT_RECIPE_LINES =
            combineRecipeLines(BASE_RECIPE_LINES, GREG_TECH_RECIPE_LINES);

    /**
     * Concatenates recipe groups while preserving declaration order.
     */
    private static String[] combineRecipeLines(String[]... groups) {
        int length = 0;
        for (String[] group : groups) {
            length += group.length;
        }
        String[] combined = new String[length];
        int offset = 0;
        for (String[] group : groups) {
            System.arraycopy(group, 0, combined, offset, group.length);
            offset += group.length;
        }
        return combined;
    }

    private ManaRefineryRecipes() {
    }

    /**
     * Converts the old four-quartz default to the intended harmonium-crystal
     * recipe. Other user-authored lines are left untouched.
     */
    public static String[] migrateLegacyLines(String[] lines) {
        if (lines == null) {
            return null;
        }
        for (int i = 0; i < lines.length; ++i) {
            if (lines[i] == null) {
                continue;
            }
            String line = lines[i].trim();
            if (LEGACY_QUARTZ_TO_PURE.equals(line)) {
                lines[i] = QUARTZ_TO_HARMONIUM;
            } else if (LEGACY_COAL_OUTPUT.equals(line)) {
                lines[i] = COAL_OUTPUT;
            }
        }
        return lines;
    }

    public static void reload() {
        ManaRefineryRecipeManager.clear();
        String[] migrated = migrateLegacyLines(ConfigLoader.manaRefineryRecipeLines);
        List<String> lines = migrated == null
                ? new ArrayList<>(Arrays.asList(DEFAULT_RECIPE_LINES))
                : new ArrayList<>(Arrays.asList(migrated));
        // Keep existing configs working when the new ore recipe is introduced.
        // The config file itself is not rewritten.
        if (!lines.contains(POLLUTE_SALT_ORE_TO_SALT)) {
            lines.add(POLLUTE_SALT_ORE_TO_SALT);
        }
        for (String line : lines) {
            ManaRefineryRecipeManager.addStringRecipe(line);
        }
        Kanake.logger.info("Loaded " + ManaRefineryRecipeManager.size()
                + " mana refinery recipes from config.");
    }
}
