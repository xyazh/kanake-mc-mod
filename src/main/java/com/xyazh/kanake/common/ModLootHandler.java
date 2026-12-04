package com.xyazh.kanake.common;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.entity.EntityMagicWitch;
import com.xyazh.kanake.item.ModItems;
import com.xyazh.kanake.item.items.ItemEmblem;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryEmpty;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTable;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Adds runes and emblems to chest loot and magic-witch drops.
 *
 * <p>Every chest loot table (any table whose path contains "chest") receives
 * one pool per rarity. Each pool rolls once, so the configured chance is the
 * chance that a chest contains one item of that rarity. A table with several
 * pools can therefore contain more than one item, but each rarity is capped at
 * one roll.</p>
 */
@Mod.EventBusSubscriber(modid = Kanake.MODID)
public final class ModLootHandler {
    private static final Map<ModRarities.Tier, List<Item>> ITEMS_BY_TIER =
            new EnumMap<>(ModRarities.Tier.class);
    private static boolean initialized = false;

    private ModLootHandler() {
    }

    private static void ensureInitialized() {
        if (initialized) {
            return;
        }
        initialized = true;
        for (ModRarities.Tier tier : ModRarities.Tier.values()) {
            ITEMS_BY_TIER.put(tier, new ArrayList<Item>());
        }

        for (Item item : ModItems.ITEMS) {
            if (item == null) {
                continue;
            }
            ResourceLocation name = item.getRegistryName();
            if (name == null) {
                continue;
            }
            ModRarities.Tier tier = null;
            if (item instanceof ItemEmblem) {
                ModRarities.EmblemInfo info =
                        ModRarities.getEmblem(((ItemEmblem) item).commandId);
                if (info != null) {
                    tier = info.getTier();
                }
            } else {
                tier = ModRarities.getRune(name.getResourcePath());
            }
            if (tier != null) {
                ITEMS_BY_TIER.get(tier).add(item);
            }
        }

        Kanake.logger.info("Loaded loot rarity pools: common="
                + ITEMS_BY_TIER.get(ModRarities.Tier.COMMON).size()
                + ", uncommon=" + ITEMS_BY_TIER.get(ModRarities.Tier.UNCOMMON).size()
                + ", rare=" + ITEMS_BY_TIER.get(ModRarities.Tier.RARE).size()
                + ", epic=" + ITEMS_BY_TIER.get(ModRarities.Tier.EPIC).size());
    }

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        if (!ConfigLoader.chestLootEnabled) {
            return;
        }
        ResourceLocation name = event.getName();
        if (name == null) {
            return;
        }
        String path = name.getResourcePath().toLowerCase(Locale.ROOT);
        // Chest loot only; the jungle temple dispenser table also contains
        // "chest" in its path but is not a chest.
        if (!path.contains("chest") || path.contains("dispenser")) {
            return;
        }
        LootTable table = event.getTable();
        if (table == null) {
            return;
        }
        ensureInitialized();
        for (ModRarities.Tier tier : ModRarities.Tier.values()) {
            addRarityPool(table, tier, chestChance(tier),
                    "kanake_chest_" + tier.id());
        }
    }
    private static void addRarityPool(LootTable table, ModRarities.Tier tier,
                                      double chance, String poolName) {
        if (chance <= 0.0D || table.getPool(poolName) != null) {
            return;
        }
        List<Item> items = ITEMS_BY_TIER.get(tier);
        if (items == null || items.isEmpty()) {
            return;
        }
        double probability = Math.min(1.0D, Math.max(0.0D, chance));
        List<LootEntry> entries = new ArrayList<>();
        for (int i = 0; i < items.size(); ++i) {
            entries.add(new LootEntryItem(items.get(i), 1, 0,
                    new LootFunction[0], new LootCondition[0],
                    poolName + "_item_" + i));
        }
        if (probability < 1.0D) {
            double rawEmpty = items.size() * (1.0D - probability) / probability;
            int emptyWeight = (int) Math.max(1.0D,
                    Math.min(1000000.0D, Math.round(rawEmpty)));
            entries.add(new LootEntryEmpty(emptyWeight, 0,
                    new LootCondition[0], poolName + "_empty"));
        }
        LootPool pool = new LootPool(
                entries.toArray(new LootEntry[0]),
                new LootCondition[0],
                new RandomValueRange(1.0F, 1.0F),
                new RandomValueRange(0.0F, 0.0F),
                poolName);
        table.addPool(pool);
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!ConfigLoader.witchLootEnabled
                || !(event.getEntityLiving() instanceof EntityMagicWitch)) {
            return;
        }
        EntityMagicWitch witch = (EntityMagicWitch) event.getEntityLiving();
        if (witch.world == null || witch.world.isRemote
                || !witch.world.getGameRules().getBoolean("doMobLoot")) {
            return;
        }
        ensureInitialized();
        for (ModRarities.Tier tier : ModRarities.Tier.values()) {
            double chance = witchChance(tier);
            if (chance <= 0.0D || witch.world.rand.nextDouble() >= chance) {
                continue;
            }
            List<Item> items = ITEMS_BY_TIER.get(tier);
            if (items == null || items.isEmpty()) {
                continue;
            }
            Item item = items.get(witch.world.rand.nextInt(items.size()));
            EntityItem drop = new EntityItem(witch.world,
                    witch.posX, witch.posY + 0.5D, witch.posZ,
                    new ItemStack(item));
            drop.setDefaultPickupDelay();
            event.getDrops().add(drop);
        }
    }

    private static double chestChance(ModRarities.Tier tier) {
        switch (tier) {
            case UNCOMMON:
                return ConfigLoader.chestChanceUncommon;
            case RARE:
                return ConfigLoader.chestChanceRare;
            case EPIC:
                return ConfigLoader.chestChanceEpic;
            case COMMON:
            default:
                return ConfigLoader.chestChanceCommon;
        }
    }

    private static double witchChance(ModRarities.Tier tier) {
        switch (tier) {
            case UNCOMMON:
                return ConfigLoader.witchChanceUncommon;
            case RARE:
                return ConfigLoader.witchChanceRare;
            case EPIC:
                return ConfigLoader.witchChanceEpic;
            case COMMON:
            default:
                return ConfigLoader.witchChanceCommon;
        }
    }
}