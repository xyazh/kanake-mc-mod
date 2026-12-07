package com.xyazh.kanake.item;


import com.xyazh.kanake.init.ModCreativeTab;
import com.xyazh.kanake.item.armor.ItemSetArmor;
import com.xyazh.kanake.item.axe.ItemHarmoniumCrystalAxe;
import com.xyazh.kanake.item.bauble.ItemFlyNecklace;
import com.xyazh.kanake.item.bauble.ItemGuardBelt;
import com.xyazh.kanake.item.bauble.ItemManaCapacityRing;
import com.xyazh.kanake.item.bauble.ItemManaRegenRing;
import com.xyazh.kanake.item.bauble.ItemManaRingHigh;
import com.xyazh.kanake.item.bauble.ItemManaRingLow;
import com.xyazh.kanake.item.hoe.ItemHarmoniumCrystalHoe;
import com.xyazh.kanake.item.items.*;
import com.xyazh.kanake.item.pickaxe.ItemHarmoniumCrystalPickaxe;
import com.xyazh.kanake.item.potion.ItemPotionMp;
import com.xyazh.kanake.item.spade.ItemHarmoniumCrystalSpade;
import com.xyazh.kanake.item.storage.ItemManaContainer;
import com.xyazh.kanake.item.swords.ItemHarmoniumCrystalSword;
import com.xyazh.kanake.item.wsitem.ItemWSMagicSword;
import com.xyazh.kanake.item.wsitem.ItemWSSword;
import com.xyazh.kanake.magic.Magic;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Item registry. Declarations are grouped by purpose so items that belong
 * together also appear together in the creative tabs and registry order.
 */
public class ModItems {
    public static final List<Item> ITEMS = new ArrayList<Item>();
    public static final Map<Integer, ItemEmblem> EMBLEM_MAP = new HashMap<>();

    public static ItemEmblem getEmblem(int commandId) {
        return EMBLEM_MAP.get(commandId);
    }

    // ------------------------------------------------------------------
    // Debug
    // ------------------------------------------------------------------
    public static final Item TEST_ITEM = new ItemTestItem("test").setCreativeTab(ModCreativeTab.KNK_ITEMS);

    // ------------------------------------------------------------------
    // Crafting materials and rune paper
    // ------------------------------------------------------------------
    public static final Item RUNE = new ItemBase("rune").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item RUNE_EMPTY = new ItemBase("rune_empty").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item RUNE_EMPTY_MAGIC = new ItemEmptyMagicRune("rune_empty_magic").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_CIRCUIT = new ItemBase("mana_circuit")
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);

    // ------------------------------------------------------------------
    // Runes, ordered from the cheapest to the most powerful
    // ------------------------------------------------------------------
    public static final Item RUNE_BLOCKING_LOOK_AT = new ItemBlockingLookAtRune("rune_blocking_look_at").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_FIRE_BALL = new ItemFireBallRune("rune_fire_ball").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_FIRE_BALL_LOOK_AT = new ItemFireBallLookAtRune("rune_fire_ball_look_at").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_ICE_BOLT = new ItemIceBoltRune("rune_ice_bolt").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_MAGIC = new ItemMagicRune("rune_magic").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_ENDER = new ItemEnderRune("rune_ender").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_FIRE_CURSE = new ItemFireCurseRune("rune_fire_curse").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_ICE_FROST = new ItemIceFrostRune("rune_ice_frost").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_LAUNCH = new ItemLaunchRune("rune_launch").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_LIFE_DRAIN = new ItemLifeDrainRune("rune_life_drain").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_EXPLOSION = new ItemExplosionRune("rune_explosion").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_EXPLOSION_LOOK_AT = new ItemExplosionLookAtRune("rune_explosion_look_at").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_GUARDIAN_BEAM = new ItemGuardianBeamRune("rune_guardian_beam").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_TP = new ItemTpRune("rune_tp").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_MAGIC_CANNON = new ItemMagicCannonRune("rune_magic_cannon").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item RUNE_DESTROY_SPHERE = new ItemDestroySphereRune("rune_destroy_sphere").setCreativeTab(ModCreativeTab.KNK_ITEMS);

    // ------------------------------------------------------------------
    // Super-tier scrolls
    // ------------------------------------------------------------------
    public static final Item SCROLL_SKY_STRIKE = new ItemSkyStrikeScroll("scroll_sky_strike").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item SCROLL_HEAVEN_STRIKE = new ItemHeavenStrikeScroll("scroll_heaven_strike").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item SCROLL_SILENT_RAIN = new ItemSilentRainScroll("scroll_silent_rain").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item SCROLL_GOD_WRATH = new ItemGodWrathScroll("scroll_god_wrath").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item SCROLL_NUCLEAR_STRIKE = new ItemNuclearStrikeScroll("scroll_nuclear_strike").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item SCROLL_BLACK_HOLE = new ItemBlackHoleScroll("scroll_black_hole").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item SCROLL_STAR = new ItemStarScroll("scroll_star").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item SCROLL_WIDE_LIGHTNING = new ItemWideLightningScroll("scroll_wide_lightning").setCreativeTab(ModCreativeTab.KNK_ITEMS);

    // ------------------------------------------------------------------
    // Crystals, slime cores and other materials
    // ------------------------------------------------------------------
    public static final Item HARMONIUM_CRYSTAL = new ItemBase("harmonium_crystal")
            .setOreDict(new String[]{"gemCrystal", "gemQuartz", "gemHarmoniumCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item HARMONIUM_CRYSTAL_FIRE = new ItemBase("harmonium_crystal_fire").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item HARMONIUM_CRYSTAL_ICE = new ItemBase("harmonium_crystal_ice").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item HARMONIUM_CRYSTAL_MAGIC = new ItemBase("harmonium_crystal_magic").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item HARMONIUM_CRYSTAL_END = new ItemBase("harmonium_crystal_end").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item PURE_HARMONIUM_CRYSTAL = new ItemBase("harmonium_crystal_pure")
            .setOreDict(new String[]{"gemPureCrystal", "gemPureQuartz", "gemPureHarmoniumCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item SLIME_CORE = new ItemBase("slime_core")
            .setOreDict(new String[]{"slimeCore", "coreSlime", "gemSlime", "gemCoreSlime"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item SLIME_CORE_FIRE = new ItemBase("slime_core_fire").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item SLIME_CORE_ICE = new ItemBase("slime_core_ice").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item SLIME_CORE_MAGIC = new ItemBase("slime_core_magic").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item SLIME_CORE_END = new ItemBase("slime_core_end").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item CRYSTAL_FIRE = new ItemBase("crystal_fire")
            .setOreDict(new String[]{"shardFire", "gemFire", "gemFireElemental"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item CRYSTAL_ICE = new ItemBase("crystal_ice")
            .setOreDict(new String[]{"shardIce", "gemIce", "gemWaterElemental", "gemIceElemental"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item CRYSTAL_MAGIC = new ItemBase("crystal_magic")
            .setOreDict(new String[]{"shardMagic", "gemMagic", "gemElemental", "gemMagicElemental"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item CRYSTAL_END = new ItemBase("crystal_end")
            .setOreDict(new String[]{"shardEnder", "gemEnder", "gemEnderElemental"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item WS_POLLUTE_SALT = new ItemBase("pollute_salt")
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item DUST_MAGIC = new ItemBase("dust_magic")
            .setOreDict(new String[]{"dustMagic"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item WS_WS_KAKERA = new ItemBase("ws_kakera").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item WS_WS_INGOT = new ItemBase("ws_ingot")
            .setOreDict(new String[]{"ingotWs", "ingotWasteIron"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item WS_MAGIC_INGOT = new ItemBase("ws_magic_ingot")
            .setOreDict(new String[]{"ingotThaumium", "ingotMagicIron"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item WS_WS_NUGGET = new ItemBase("ws_nugget")
            .setOreDict(new String[]{"nuggetWs", "nuggetWasteIron"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item WS_MAGIC_NUGGET = new ItemBase("ws_magic_nugget")
            .setOreDict(new String[]{"nuggetThaumium", "nuggetMagicIron"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item WS_WS_PLATE = new ItemBase("ws_plate")
            .setOreDict(new String[]{"plateWs", "plateWasteIron"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item WS_MAGIC_PLATE = new ItemBase("ws_magic_plate")
            .setOreDict(new String[]{"plateThaumium", "plateMagicIron"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item GOLD_PLATE = new ItemBase("gold_plate")
            .setOreDict(new String[]{"plateGold"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item NETHER_QUARTZ_PLATE = new ItemBase("nether_quartz_plate")
            .setOreDict(new String[]{"plateNetherQuartz", "plateQuartz", "plateCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item HARMONIUM_CRYSTAL_PLATE = new ItemBase("harmonium_crystal_plate")
            .setOreDict(new String[]{"plateHarmoniumCrystal", "plateQuartz", "plateCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item HARMONIUM_CRYSTAL_PURE_PLATE = new ItemBase("harmonium_crystal_pure_plate")
            .setOreDict(new String[]{"platePureHarmoniumCrystal", "platePureCrystal","plateHarmoniumCrystal", "plateQuartz", "plateCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item WS_ROD = new ItemBase("ws_rod")
            .setOreDict(new String[]{"rodWs", "stickWs", "rodWasteIron", "stickWasteIron"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item WS_MAGIC_ROD = new ItemBase("ws_magic_rod")
            .setOreDict(new String[]{"rodThaumium", "stickThaumium", "rodMagicIron", "stickMagicIron"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item NETHER_QUARTZ_ROD = new ItemBase("nether_quartz_rod")
            .setOreDict(new String[]{"rodNetherQuartz", "stickNetherQuartz", "stickQuartz", "rodQuartz", "stickCrystal", "rodCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item HARMONIUM_CRYSTAL_ROD = new ItemBase("harmonium_crystal_rod")
            .setOreDict(new String[]{"rodHarmoniumCrystal", "stickHarmoniumCrystal", "stickQuartz", "rodQuartz", "stickCrystal", "rodCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item HARMONIUM_CRYSTAL_PURE_ROD = new ItemBase("harmonium_crystal_pure_rod")
            .setOreDict(new String[]{"rodPureHarmoniumCrystal", "stickPureHarmoniumCrystal","rodHarmoniumCrystal", "stickHarmoniumCrystal", "stickQuartz", "rodQuartz", "stickCrystal", "rodCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item MOLD_PLATE = new ItemBase("mold_plate").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item MOLD_ROD = new ItemBase("mold_rod").setCreativeTab(ModCreativeTab.KNK_MATERIALS);

    // ------------------------------------------------------------------
    // Tools and weapons
    // ------------------------------------------------------------------
    public static final Item HARMONIUM_CRYSTAL_AXE = new ItemHarmoniumCrystalAxe("harmonium_crystal_axe").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item HARMONIUM_CRYSTAL_HOE = new ItemHarmoniumCrystalHoe("harmonium_crystal_hoe").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item HARMONIUM_CRYSTAL_PICKAXE = new ItemHarmoniumCrystalPickaxe("harmonium_crystal_pickaxe").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item HARMONIUM_CRYSTAL_SHOVEL = new ItemHarmoniumCrystalSpade("harmonium_crystal_shovel").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item HARMONIUM_CRYSTAL_SWORD = new ItemHarmoniumCrystalSword("harmonium_crystal_sword").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item WS_SWORD = new ItemWSSword("ws_sword").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item WS_MAGIC_SWORD = new ItemWSMagicSword("ws_magic_sword").setCreativeTab(ModCreativeTab.KNK_ITEMS);

    // ------------------------------------------------------------------
    // Mana storage, potions and utility items
    // ------------------------------------------------------------------
    public static final Item POTION_MP = new ItemPotionMp("potion_mp", 40).setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item POTION_SMALL_MP = new ItemPotionMp("potion_small_mp", 10).setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item BOTTLE_SMALL = new ItemBase("bottle_small").setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_CONTAINER_BIG = new ItemManaContainer("mana_container_big", 1200)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_CONTAINER = new ItemManaContainer("mana_container")
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_GEM = new ItemManaContainer("mana_gem", 20)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item BINDING_CRYSTAL = new ItemBindingCrystal("binding_crystal")
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_LOW = new ItemManaRingLow("mana_ring_low")
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_MID = new ItemManaCapacityRing("mana_ring_mid", 512)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_HIGH = new ItemManaRingHigh("mana_ring_high")
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_SUPER = new ItemManaCapacityRing("mana_ring_super", 2048)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_HOLY = new ItemManaCapacityRing("mana_ring_holy", 4096)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_ULTIMATE = new ItemManaCapacityRing("mana_ring_ultimate", 8192)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_REGEN_LOW = new ItemManaRegenRing("mana_ring_regen_low", 4)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_REGEN_MID = new ItemManaRegenRing("mana_ring_regen_mid", 8)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_REGEN_HIGH = new ItemManaRegenRing("mana_ring_regen_high", 16)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_REGEN_SUPER = new ItemManaRegenRing("mana_ring_regen_super", 32)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_REGEN_HOLY = new ItemManaRegenRing("mana_ring_regen_holy", 64)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MANA_RING_REGEN_ULTIMATE = new ItemManaRegenRing("mana_ring_regen_ultimate", 128)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);

    public static final Item GUARD_BELT_LOW = new ItemGuardBelt("guard_belt_low", 0.30F, 0.70F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item GUARD_BELT_MID = new ItemGuardBelt("guard_belt_mid", 0.45F, 0.55F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item GUARD_BELT_HIGH = new ItemGuardBelt("guard_belt_high", 0.60F, 0.40F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item GUARD_BELT_SUPER = new ItemGuardBelt("guard_belt_super", 0.75F, 0.25F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item GUARD_BELT_HOLY = new ItemGuardBelt("guard_belt_holy", 0.85F, 0.13F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item GUARD_BELT_ULTIMATE = new ItemGuardBelt("guard_belt_ultimate", 1.00F, 0.00F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);

    // Waste-iron and magic-iron armor. Diamond armor values/toughness come
    // from ItemArmor.ArmorMaterial.DIAMOND.
    public static final Item WS_HELMET = new ItemSetArmor("ws_helmet",
            EntityEquipmentSlot.HEAD, "ws", 0.02F, 0.05F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item WS_CHESTPLATE = new ItemSetArmor("ws_chestplate",
            EntityEquipmentSlot.CHEST, "ws", 0.02F, 0.05F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item WS_LEGGINGS = new ItemSetArmor("ws_leggings",
            EntityEquipmentSlot.LEGS, "ws", 0.02F, 0.05F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item WS_BOOTS = new ItemSetArmor("ws_boots",
            EntityEquipmentSlot.FEET, "ws", 0.02F, 0.05F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);

    public static final Item WS_MAGIC_HELMET = new ItemSetArmor("ws_magic_helmet",
            EntityEquipmentSlot.HEAD, "ws_magic", 0.04F, 0.10F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item WS_MAGIC_CHESTPLATE = new ItemSetArmor("ws_magic_chestplate",
            EntityEquipmentSlot.CHEST, "ws_magic", 0.04F, 0.10F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item WS_MAGIC_LEGGINGS = new ItemSetArmor("ws_magic_leggings",
            EntityEquipmentSlot.LEGS, "ws_magic", 0.04F, 0.10F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item WS_MAGIC_BOOTS = new ItemSetArmor("ws_magic_boots",
            EntityEquipmentSlot.FEET, "ws_magic", 0.04F, 0.10F)
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);

    public static final Item FLY_NECKLACE = new ItemFlyNecklace("fly_necklace")
            .setCreativeTab(ModCreativeTab.KNK_ITEMS);
    public static final Item MONO_SP = new ItemMonoSP("mono_sp").setCreativeTab(ModCreativeTab.KNK_MACHINES);
    public static final Item PRAISE_ALTAR_SP = new ItemPraiseAltarSP("praise_altar_sp").setCreativeTab(ModCreativeTab.KNK_MACHINES);
    public static final Item MONO_SUB = new ItemBase("mono_sub").setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item MONO_FRAME = new ItemBase("mono_frame").setCreativeTab(ModCreativeTab.KNK_MATERIALS);

    // ------------------------------------------------------------------
    // Concepts and magic crystals
    // ------------------------------------------------------------------
    public static final Item ICE_CONCEPT = new ItemBase("ice_concept")
            .setOreDict(new String[]{"conceptIce"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item FIRE_CONCEPT = new ItemBase("fire_concept")
            .setOreDict(new String[]{"conceptFire"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item SPEED_CONCEPT = new ItemBase("speed_concept")
            .setOreDict(new String[]{"conceptSpeed"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item MAGIC_CONCEPT = new ItemBase("magic_concept")
            .setOreDict(new String[]{"conceptMagic"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item SPACETIME_CONCEPT = new ItemBase("spacetime_concept")
            .setOreDict(new String[]{"conceptSpacetime"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item QUANTITY_CONCEPT = new ItemBase("quantity_concept")
            .setOreDict(new String[]{"conceptQuantity"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item OPPOSITE_CONCEPT = new ItemBase("opposite_concept")
            .setOreDict(new String[]{"conceptOpposite"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item MAGIC_CRYSTAL_1 = new ItemMagicCrystal("magic_crystal_1", ItemMagicCrystal.ENHANCE)
            .setOreDict(new String[]{"magicCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item MAGIC_CRYSTAL_2 = new ItemMagicCrystal("magic_crystal_2", ItemMagicCrystal.QUICKEN)
            .setOreDict(new String[]{"magicCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item MAGIC_CRYSTAL_3 = new ItemMagicCrystal("magic_crystal_3", ItemMagicCrystal.DELAY)
            .setOreDict(new String[]{"magicCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);
    public static final Item MAGIC_CRYSTAL_4 = new ItemMagicCrystal("magic_crystal_4", ItemMagicCrystal.DIRECTION)
            .setOreDict(new String[]{"magicCrystal"})
            .setCreativeTab(ModCreativeTab.KNK_MATERIALS);


    // ------------------------------------------------------------------
    // Emblem base and emblems, ordered by command id
    // ------------------------------------------------------------------
    public static final Item EMBLEM_BASE = new ItemBase("emblem_base")
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_RANDOM_SPEED_LOW = new ItemEmblem(Magic.RANDOM_SPEED_LOW.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_RANDOM_SPEED_MEDIUM = new ItemEmblem(Magic.RANDOM_SPEED_MEDIUM.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_RANDOM_SPEED_HIGH = new ItemEmblem(Magic.RANDOM_SPEED_HIGH.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_CONCURRENT = new ItemEmblem(Magic.CONCURRENT.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_HEAT = new ItemEmblem(Magic.HEAT.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_COOL = new ItemEmblem(Magic.COOL.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_STOP = new ItemEmblem(Magic.STOP.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_NO_GRAVITY = new ItemEmblem(Magic.GRAVITY.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_SET_SUB = new ItemEmblem(Magic.SET_SUB.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_SET_NOT_SUB = new ItemEmblem(Magic.SET_NOT_SUB.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_SPAWN_CROSS = new ItemEmblem(Magic.SPAWN_CROSS.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_SUB_JMP = new ItemEmblem(Magic.SUB_JMP.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_SUB_JMP_10 = new ItemEmblem(Magic.SUB_JMP_10.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_JMP = new ItemEmblem(Magic.JMP.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_JMP_10 = new ItemEmblem(Magic.JMP_10.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_NOT_STOP = new ItemEmblem(Magic.NOT_STOP.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_CLEAR = new ItemEmblem(Magic.CLEAR.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_OPPOSITE_VELOCITY = new ItemEmblem(Magic.OPPOSITE_VELOCITY.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_RIDE = new ItemEmblem(Magic.RIDE.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_ADD_GRAVITY = new ItemEmblem(Magic.ADD_GRAVITY.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_SUB_GRAVITY = new ItemEmblem(Magic.SUB_GRAVITY.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_KEEP_EXPLODE = new ItemEmblem(Magic.KEEP_EXPLODE.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_ADD_LIFE_LOW = new ItemEmblem(Magic.ADD_LIFE_LOW.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_ADD_LIFE_MEDIUM = new ItemEmblem(Magic.ADD_LIFE_MEDIUM.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_ADD_LIFE_HIGH = new ItemEmblem(Magic.ADD_LIFE_HIGH.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_LOOK_AT_1 = new ItemEmblem(Magic.LOOK_AT_1.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_LOOK_AT_2 = new ItemEmblem(Magic.LOOK_AT_2.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_HIDDEN = new ItemEmblem(Magic.HIDDEN.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_REMOTE_CAST = new ItemEmblem(Magic.REMOTE_CAST.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_LAUNCH_CAST = new ItemEmblem(Magic.LAUNCH_CAST.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_PLACE_CAST = new ItemEmblem(Magic.PLACE_CAST.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_DOWN_CAST = new ItemEmblem(Magic.DOWN_CAST.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_FLY_UP = new ItemEmblem(Magic.FLY_UP.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_ORBIT = new ItemEmblem(Magic.ORBIT.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_LAUNCH_MOVE = new ItemEmblem(Magic.LAUNCH_MOVE.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_FLY_DOWN = new ItemEmblem(Magic.FLY_DOWN.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_DELAY_CAST = new ItemEmblem(Magic.DELAY_CAST.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_MULTI_CAST = new ItemEmblem(Magic.MULTI_CAST.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_COLOR_FLASH = new ItemEmblem(Magic.COLOR_FLASH.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_NO_INHERIT = new ItemEmblem(Magic.NO_INHERIT.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_TERMINATE = new ItemEmblem(Magic.TERMINATE.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_FINAL = new ItemEmblem(Magic.FINAL.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_DEATH_CROSS = new ItemEmblem(Magic.DEATH_CROSS.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_EXPLODE_MAGIC = new ItemEmblem(Magic.EXPLODE_MAGIC.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_MULTI_EXPLODE = new ItemEmblem(Magic.MULTI_EXPLODE.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);
    public static final ItemEmblem EMBLEM_IGNITE = new ItemEmblem(Magic.IGNITE.order)
            .setCreativeTab(ModCreativeTab.KNK_EMBLEMS);

}
