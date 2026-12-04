package com.xyazh.kanake.common;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.recipes.analyzer.AnalyzerRecipes;
import com.xyazh.kanake.recipes.mono.MonoRecipes;
import com.xyazh.kanake.recipes.inscriber.InscriberRecipes;
import com.xyazh.kanake.recipes.refinery.ManaRefineryRecipes;
import com.xyazh.kanake.recipes.shaper.ShaperRecipes;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

public class ConfigLoader
{
    private static Configuration config;
    public static int diamondBurnTime;
    /**
     * 魔法渲染模式：
     * legacy   = 保持原来的方式，直接把粒子画进世界（会经过 OptiFine 光影管线）
     * offscreen= 把魔法画到独立帧缓冲，在世界渲染结束后再合成（绕过光影，保留世界深度遮挡）
     * auto     = 优先使用 offscreen，初始化失败或运行时报错时自动回退到 legacy
     */
    public static String magicRenderMode = "auto";

    /** 是否启用离屏泛光（legacy 模式始终没有泛光）。 */
    public static boolean bloomEnabled = true;
    /** 泛光叠加强度。 */
    public static float bloomIntensity = 1.0f;
    /** 泛光模糊半径倍率。 */
    public static float bloomRadius = 1.0f;
    /** 泛光模糊迭代次数。 */
    public static int bloomIterations = 10;
    /** 魔法颜色亮度倍率（离屏层/legacy 提亮共用）。 */
    public static float magicBrightness = 2.3f;
    /** 没有泛光时（legacy 或关闭泛光）是否自动提高魔法亮度。 */
    public static boolean brightenWhenNoBloom = true;
    /** 没有泛光时的额外亮度倍率。 */
    public static float noBloomBrightness = 2.0f;
    /** 魔法层是否以加法方式叠加到世界（自发光），而不是覆盖世界。默认覆盖，避免叠加世界颜色。 */
    public static boolean magicAdditive = false;

    /** 超位卷轴物品栏图标是否播放法阵/法术核心动画。 */
    public static boolean scrollIconAnimated = true;
    /** 超位卷轴物品栏图标动画速度倍率。 */
    public static float scrollIconAnimationSpeed = 1.0f;

    /**
     * 魔力分析仪配方列表。格式：
     * {@code <输入>|<产物>*数量,<产物>*数量}。
     * 输入可为 {@code <mod:item>} 或 {@code <ore:oreName>}。
     * 数量整数部分必定产出，小数部分为额外产出一个的概率。
     */
    public static String[] analyzerRecipeLines = AnalyzerRecipes.DEFAULT_RECIPE_LINES;

    /**
     * 魔力精炼炉配方列表。格式：
     * {@code <输入>*数量|<输出>*数量|耗能}。
     * 输入/输出均支持 {@code <mod:item>} 或 {@code <ore:oreName>}。
     * 矿辞产物会选择带矿辞最少的候选物品；缺失的产物项会被跳过，
     * 只要至少还有一个产物存在，该配方就会保留。
     */
    public static String[] manaRefineryRecipeLines = ManaRefineryRecipes.DEFAULT_RECIPE_LINES;

    /**
     * 台座（Mono）配方列表。格式：
     * {@code <核心>|<输入1>,<输入2>...|<输出>}。
     * 该列表是完整配方表，可增删改；修改后重启生效。
     */
    public static String[] monoRecipeLines = MonoRecipes.DEFAULT_RECIPE_LINES;

    /**
     * Magic inscriber recipes. Format:
     * {@code <template>*breakChance|<input>*count,<input>*count|<product>*count|energy}.
     * The template is not consumed unless its break chance triggers.
     */
    public static String[] manaInscriberRecipeLines = InscriberRecipes.DEFAULT_RECIPE_LINES;

    /**
     * Magic shaper recipes. Format:
     * {@code <mold>*breakChance|<input>*count,<input>*count|<product>*count|energy}.
     */
    public static String[] shaperRecipeLines = ShaperRecipes.DEFAULT_RECIPE_LINES;

    /** Whether runes and emblems are added to chest loot tables. */
    public static boolean chestLootEnabled = true;
    /** Per-rarity chance that a chest contains one rune or emblem. */
    public static double chestChanceCommon = 0.20D;
    public static double chestChanceUncommon = 0.08D;
    public static double chestChanceRare = 0.03D;
    public static double chestChanceEpic = 0.01D;

    /** Whether magic witches can drop runes and emblems. */
    public static boolean witchLootEnabled = true;
    /** Per-rarity chance that a magic witch drops one rune or emblem. */
    public static double witchChanceCommon = 0.06D;
    public static double witchChanceUncommon = 0.03D;
    public static double witchChanceRare = 0.01D;
    public static double witchChanceEpic = 0.003D;

    private static float clampFloat(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clampChance(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    /**
     * Writes a recipe list back to the property created by
     * {@link Configuration#getStringList(String, String, String[], String)}.
     */
    private static void saveStringList(Configuration config, String category,
                                       String key, String[] lines) {
        ConfigCategory configCategory = config.getCategory(category);
        Property property = configCategory.get(key);
        if (property != null) {
            property.set(lines);
        }
    }

    public static void init(FMLPreInitializationEvent event){
        config = new Configuration(event.getSuggestedConfigurationFile());
        config.load();
        load();
    }

    public static void load()
    {
        Kanake.logger.info("Started loading config. ");
        String comment;
        comment = "How many seconds can acceleration diamond burn in acceleration furnace. ";
        diamondBurnTime = config.get("pedestal_recipes", "diamondBurnTime", 640, comment).getInt();
        comment = "Magic rendering mode: legacy = draw magic in the world (affected by OptiFine shaders); "
                + "offscreen = draw magic into a separate framebuffer and composite it after world rendering "
                + "(bypasses shaders, keeps world depth occlusion); auto = prefers offscreen and falls back "
                + "to legacy if the offscreen layer fails to initialize or throws at runtime.";
        magicRenderMode = config.get("render", "magicRenderMode", "auto", comment).getString();
        if (!"legacy".equalsIgnoreCase(magicRenderMode)
                && !"offscreen".equalsIgnoreCase(magicRenderMode)
                && !"auto".equalsIgnoreCase(magicRenderMode)) {
            magicRenderMode = "auto";
        }
        bloomEnabled = config.get("render", "bloomEnabled", true,
                "Enable the offscreen bloom layer (legacy mode never uses bloom).").getBoolean();
        bloomIntensity = clampFloat((float) config.get("render", "bloomIntensity", 1.0,
                "Bloom overlay intensity (0.0 - 3.0).").getDouble(), 0.0f, 3.0f);
        bloomRadius = clampFloat((float) config.get("render", "bloomRadius", 1.0,
                "Bloom blur radius multiplier (0.5 - 3.0).").getDouble(), 0.5f, 3.0f);
        bloomIterations = Math.max(1, Math.min(16, config.get("render", "bloomIterations", 10,
                "Bloom ping-pong blur iterations (1 - 16).").getInt()));
        magicBrightness = clampFloat((float) config.get("render", "magicBrightness", 2.3,
                "Magic color brightness multiplier (0.5 - 3.0).").getDouble(), 0.5f, 3.0f);
        brightenWhenNoBloom = config.get("render", "brightenWhenNoBloom", true,
                "Automatically brighten magic when bloom is not used (legacy mode or bloomEnabled=false).").getBoolean();
        noBloomBrightness = clampFloat((float) config.get("render", "noBloomBrightness", 2.0,
                "Extra magic brightness multiplier when bloom is not used (1.0 - 3.0).").getDouble(), 1.0f, 3.0f);
        magicAdditive = config.get("render", "magicAdditive", false,
                "Composite the magic layer additively over the scene (emissive) instead of alpha-covering it. Default false to avoid adding world color.").getBoolean();
        scrollIconAnimated = config.get("render", "scrollIconAnimated", true,
                "Animate the super-tier scroll item icons (rotating arrays, pulsing spell cores).").getBoolean();
        scrollIconAnimationSpeed = clampFloat((float) config.get("render", "scrollIconAnimationSpeed", 1.0,
                "Animation speed multiplier for the super-tier scroll item icons (0.0 - 3.0).").getDouble(), 0.0f, 3.0f);
        analyzerRecipeLines = config.getStringList("recipes", "mana_analyzer",
                AnalyzerRecipes.DEFAULT_RECIPE_LINES,
                "Mana analyzer recipes. Format: <input>|<product>*amount,<product>*amount. "
                        + "Input may be <mod:item> or <ore:oreName>. The integer part of amount is guaranteed; "
                        + "the fractional part is the chance of one extra output (0.5 = 50%). "
                        + "This list is authoritative: add, edit or delete lines to change recipes.");
        analyzerRecipeLines = OreDictMigration.replaceLegacyNames(analyzerRecipeLines);
        saveStringList(config, "mana_analyzer", "recipes", analyzerRecipeLines);
        // Remove only the migration markers left by older builds. The real
        // recipe list lives in the "mana_refinery" category and must be read
        // below instead of being deleted here.
        if (config.hasCategory("mana_refinery_version")) {
            config.removeCategory(config.getCategory("mana_refinery_version"));
        }
        if (config.hasCategory("recipes")
                && config.getCategory("recipes").containsKey("mana_refinery_version")) {
            config.getCategory("recipes").remove("mana_refinery_version");
        }
        manaRefineryRecipeLines = config.getStringList("recipes", "mana_refinery",
                ManaRefineryRecipes.DEFAULT_RECIPE_LINES,
                "Mana refinery recipes. Format: <input>*amount|<output>*amount[,<output>*amount...]|energy. "
                        + "Input and output may be <mod:item> or <ore:oreName>; multiple outputs are comma-separated. "
                        + "The machine stores 200 mana and consumes 1 mana per tick; "
                        + "energy is therefore the run duration in ticks. "
                        + "For an ore output, the candidate with the fewest ore-dictionary "
                        + "names is selected. A missing input skips the line; unavailable "
                        + "output entries are omitted, and the line is kept when at least "
                        + "one product is available. This list is authoritative; changes "
                        + "take effect after restarting the game/server.");
        manaRefineryRecipeLines = ManaRefineryRecipes.migrateLegacyLines(
                manaRefineryRecipeLines);
        manaRefineryRecipeLines = OreDictMigration.replaceLegacyNames(manaRefineryRecipeLines);
        // Persist corrected/migrated recipe data back to the config file.
        saveStringList(config, "mana_refinery", "recipes", manaRefineryRecipeLines);
        monoRecipeLines = config.getStringList("recipes", "mono_recipes",
                MonoRecipes.DEFAULT_RECIPE_LINES,
                "Mono recipes. Format: <core>|<input>,<input>,...|<output>. "
                        + "This list is authoritative: add, edit or delete lines to change recipes. "
                        + "Changes take effect after restarting the game/server.");
        monoRecipeLines = OreDictMigration.replaceLegacyNames(monoRecipeLines);
        saveStringList(config, "mono_recipes", "recipes", monoRecipeLines);
        manaInscriberRecipeLines = config.getStringList("recipes", "mana_inscriber",
                InscriberRecipes.DEFAULT_RECIPE_LINES,
                "Magic inscriber recipes. Format: "
                        + "<template>*breakChance|<input>*count,<input>*count|<product>*count|energy. "
                        + "The template's number is its break chance per craft (0.0 - 1.0); "
                        + "the template is otherwise kept. Inputs and products may be "
                        + "<mod:item> or <ore:oreName>. An ore product uses the candidate "
                        + "with the fewest ore-dictionary names; a line whose output ore "
                        + "dictionary has no item is skipped silently. Energy is the total "
                        + "mana cost and the machine consumes 4 mana per second. "
                        + "This list is authoritative; changes take effect after restarting "
                        + "the game/server.");
        // Normalize the legacy magicCrystal ore token before matching legacy
        // lines, so old configs still receive the latest copy-recipe layout.
        manaInscriberRecipeLines = OreDictMigration.replaceLegacyNames(
                manaInscriberRecipeLines);
        manaInscriberRecipeLines = InscriberRecipes.migrateLegacyLines(
                manaInscriberRecipeLines);
        // getStringList(name, category, ...) stores the list in the
        // "mana_inscriber" category under the "recipes" key. getStringList()
        // returns a copy, so write the migrated list back to that property to
        // upgrade the config file itself as well.
        saveStringList(config, "mana_inscriber", "recipes", manaInscriberRecipeLines);
        shaperRecipeLines = config.getStringList("recipes", "mana_shaper",
                ShaperRecipes.DEFAULT_RECIPE_LINES,
                "Magic shaper recipes. Format: "
                        + "<mold>*breakChance|<input>*count,<input>*count|<product>*count|energy. "
                        + "The mold is kept unless its break chance triggers. Inputs and "
                        + "products may be <mod:item> or <ore:oreName>. An ore product uses "
                        + "the candidate with the fewest ore-dictionary names; a line whose "
                        + "output ore has no item is skipped silently. The machine consumes "
                        + "1 mana per tick, so energy is the run duration in ticks. "
                        + "This list is authoritative; changes take effect after restarting "
                        + "the game/server.");
        shaperRecipeLines = OreDictMigration.replaceLegacyNames(shaperRecipeLines);
        shaperRecipeLines = ShaperRecipes.migrateLegacyLines(shaperRecipeLines);
        saveStringList(config, "mana_shaper", "recipes", shaperRecipeLines);
        chestLootEnabled = config.get("loot", "chestLootEnabled", true,
                "Add runes and emblems to chest loot tables.").getBoolean();
        chestChanceCommon = clampChance(config.get("loot", "chestChanceCommon", 0.20D,
                "Chance per chest for one common rune or emblem (0.0 - 1.0).").getDouble());
        chestChanceUncommon = clampChance(config.get("loot", "chestChanceUncommon", 0.08D,
                "Chance per chest for one uncommon rune or emblem (0.0 - 1.0).").getDouble());
        chestChanceRare = clampChance(config.get("loot", "chestChanceRare", 0.03D,
                "Chance per chest for one rare rune or emblem (0.0 - 1.0).").getDouble());
        chestChanceEpic = clampChance(config.get("loot", "chestChanceEpic", 0.01D,
                "Chance per chest for one epic rune or emblem (0.0 - 1.0).").getDouble());
        witchLootEnabled = config.get("loot", "witchLootEnabled", true,
                "Allow magic witches to drop runes and emblems.").getBoolean();
        witchChanceCommon = clampChance(config.get("loot", "witchChanceCommon", 0.06D,
                "Chance for a magic witch to drop one common rune or emblem (0.0 - 1.0).").getDouble());
        witchChanceUncommon = clampChance(config.get("loot", "witchChanceUncommon", 0.03D,
                "Chance for a magic witch to drop one uncommon rune or emblem (0.0 - 1.0).").getDouble());
        witchChanceRare = clampChance(config.get("loot", "witchChanceRare", 0.01D,
                "Chance for a magic witch to drop one rare rune or emblem (0.0 - 1.0).").getDouble());
        witchChanceEpic = clampChance(config.get("loot", "witchChanceEpic", 0.003D,
                "Chance for a magic witch to drop one epic rune or emblem (0.0 - 1.0).").getDouble());
        config.save();
        Kanake.logger.info("Finished loading config. magicRenderMode=" + magicRenderMode
                + ", bloomEnabled=" + bloomEnabled
                + ", bloomIntensity=" + bloomIntensity
                + ", bloomRadius=" + bloomRadius
                + ", bloomIterations=" + bloomIterations
                + ", magicBrightness=" + magicBrightness
                + ", brightenWhenNoBloom=" + brightenWhenNoBloom
                + ", noBloomBrightness=" + noBloomBrightness
                + ", magicAdditive=" + magicAdditive
                + ", scrollIconAnimated=" + scrollIconAnimated
                + ", scrollIconAnimationSpeed=" + scrollIconAnimationSpeed
                + ", analyzerRecipes=" + analyzerRecipeLines.length
                + ", manaRefineryRecipes=" + manaRefineryRecipeLines.length
                + ", manaInscriberRecipes=" + manaInscriberRecipeLines.length
                + ", shaperRecipes=" + shaperRecipeLines.length
                + ", monoRecipes=" + monoRecipeLines.length
                + ", chestLootEnabled=" + chestLootEnabled
                + ", witchLootEnabled=" + witchLootEnabled);
    }
}