package com.xyazh.kanake.init;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.block.ModBlocks;
import com.xyazh.kanake.item.ModItems;
import com.xyazh.kanake.util.IHasModel;
import com.xyazh.kanake.util.IHasOreDict;
import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSeedFood;
import net.minecraft.item.ItemSeeds;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldType;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.OreDictionary;

@EventBusSubscriber(modid = Kanake.MODID)
public class RegistryHandler {
	public static WorldType TYPE_ONE;
	public static final int WILDCARD_VALUE = Short.MAX_VALUE;


	@SubscribeEvent
	public static void onItemRegister(RegistryEvent.Register<Item> event)
	{
		event.getRegistry().registerAll(ModItems.ITEMS.toArray(new Item[0]));
	}

	/**
	 * Keeps existing worlds working after the scroll items were renamed to
	 * runes. Old item ids are remapped to their new registry names.
	 */
	@SubscribeEvent
	public static void onMissingItemMappings(RegistryEvent.MissingMappings<Item> event)
	{
		for (RegistryEvent.MissingMappings.Mapping<Item> mapping : event.getMappings()) {
			if (!Kanake.MODID.equals(mapping.key.getResourceDomain())) {
				continue;
			}
			String path = mapping.key.getResourcePath();
			if ("scroll_ender".equals(path)) {
				mapping.remap(ModItems.RUNE_ENDER);
			} else if ("scroll_life_drain".equals(path)) {
				mapping.remap(ModItems.RUNE_LIFE_DRAIN);
			} else if ("scroll_magic_cannon".equals(path)) {
				mapping.remap(ModItems.RUNE_MAGIC_CANNON);
			} else if ("scroll_guardian_beam".equals(path)) {
				mapping.remap(ModItems.RUNE_GUARDIAN_BEAM);
			} else if ("scroll_destroy_sphere".equals(path)) {
				mapping.remap(ModItems.RUNE_DESTROY_SPHERE);
			}
		}
	}

	/**
	 * Registers ore dictionary names after the block and item registry events
	 * have finished. Doing this during Register<Item> is too early for blocks
	 * and item blocks, and also skipped item classes such as ItemEmblem and
	 * ItemToolBase even though they carry ore dictionary names.
	 */
	public static void registerOreDictionary() {
		int count = 0;
		for (Item item : ModItems.ITEMS) {
			if (!(item instanceof IHasOreDict)) {
				continue;
			}
			String[] names = ((IHasOreDict) item).getOreDictNames();
			if (names == null) {
				continue;
			}
			for (String name : names) {
				try {
					OreDictionary.registerOre(name.trim(), item);
					++count;
				} catch (RuntimeException e) {
					// Some Forge builds reject legacy prefixes such as "shard".
					// Keep going so the legal gem* aliases are still registered.
					Kanake.logger.warn("Failed to register ore dictionary entry '" + name + "' for " + item.getRegistryName(), e);
				}
			}
		}
        registerPlantOres();
        registerWoolOres();
        registerVanillaOres();



		Kanake.logger.info("Registered " + count + " ore dictionary entries.");
	}

    private static void registerWoolOres() {
        Item wool = Item.getItemFromBlock(Blocks.WOOL);
        if (wool != null) {
            for (int meta = 0; meta < 16; ++meta) {
                OreDictionary.registerOre("wool", new ItemStack(wool, 1, meta));
            }
        }
    }

    /**
     * Adds the standard ore-dictionary aliases used by the workbench recipes.
     * Forge already registers most of these, but duplicate registration is
     * harmless and this also covers packs that omit a particular alias.
     */
    private static void registerVanillaOres() {
        registerOreBlock("blockGlass", Blocks.GLASS);
        registerOreBlock("paneGlass", Blocks.GLASS_PANE);
        registerOreBlock("dirt", Blocks.DIRT);
        registerOreBlock("obsidian", Blocks.OBSIDIAN);
        registerOreBlock("blockRedstone", Blocks.REDSTONE_BLOCK);
        registerOreBlock("blockGlowstone", Blocks.GLOWSTONE);
        registerOreBlock("blockLapis", Blocks.LAPIS_BLOCK);
        registerOreStack("ingotGold", new ItemStack(Items.GOLD_INGOT));
        registerOreStack("ingotIron", new ItemStack(Items.IRON_INGOT));
        registerOreStack("dustRedstone", new ItemStack(Items.REDSTONE));
        registerOreStack("dustGlowstone", new ItemStack(Items.GLOWSTONE_DUST));
        registerOreStack("gemLapis", new ItemStack(Items.DYE, 1, 4));
        registerOreStack("feather", new ItemStack(Items.FEATHER));
        registerOreStack("slimeball", new ItemStack(Items.SLIME_BALL));
        registerOreStack("enderEye", new ItemStack(Items.ENDER_EYE));
        registerOreBlock("blockQuartz", Blocks.QUARTZ_BLOCK);
        registerOreStack("gemQuartz", new ItemStack(Items.QUARTZ));
        registerOreStack("seed", new ItemStack(Items.WHEAT_SEEDS));
        registerOreStack("seed", new ItemStack(Items.BEETROOT_SEEDS));
        registerOreStack("seed", new ItemStack(Items.MELON_SEEDS));
        registerOreStack("seed", new ItemStack(Items.PUMPKIN_SEEDS));
        for (int meta = 0; meta < 6; ++meta) {
            registerOreStack("boat", new ItemStack(Items.BOAT, 1, meta));
        }
        for (Item item : ForgeRegistries.ITEMS.getValuesCollection()) {
            if (item instanceof ItemSeeds || item instanceof ItemSeedFood) {
                registerOreStack("seed", new ItemStack(item));
            }
        }
    }

    private static void registerOreBlock(String name, Block block) {
        Item item = Item.getItemFromBlock(block);
        if (item != null) {
            registerOreStack(name,
                    new ItemStack(item, 1, OreDictionary.WILDCARD_VALUE));
        }
    }

    private static void registerOreStack(String name, ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            OreDictionary.registerOre(name, stack);
        }
    }



    /**
     * Makes the "plant" ore dictionary useful for the pure crystal flower
     * recipe without depending on another mod. Wildcard metadata registers all
     * colour/subtypes of flowers, saplings and tall grass.
     */
    private static void registerPlantOres() {
        registerPlantBlock(Blocks.SAPLING);
        registerPlantBlock(Blocks.RED_FLOWER);
        registerPlantBlock(Blocks.YELLOW_FLOWER);
        registerPlantBlock(Blocks.DOUBLE_PLANT);
        registerPlantBlock(Blocks.TALLGRASS);
        registerPlantBlock(Blocks.REEDS);
        registerPlantBlock(Blocks.CACTUS);
        registerPlantBlock(Blocks.WATERLILY);
        registerPlantBlock(Blocks.BROWN_MUSHROOM);
        registerPlantBlock(Blocks.RED_MUSHROOM);
        registerPlantBlock(Blocks.DEADBUSH);
        registerPlantStack(new ItemStack(Items.WHEAT_SEEDS));
        registerPlantStack(new ItemStack(Items.BEETROOT_SEEDS));
        registerPlantStack(new ItemStack(Items.MELON_SEEDS));
        registerPlantStack(new ItemStack(Items.PUMPKIN_SEEDS));
    }

    private static void registerPlantBlock(Block block) {
        Item item = Item.getItemFromBlock(block);
        if (item != null) {
            registerPlantStack(new ItemStack(item, 1, OreDictionary.WILDCARD_VALUE));
        }
    }

    private static void registerPlantStack(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            OreDictionary.registerOre("plant", stack);
        }
    }


	@SubscribeEvent
	public static void onBlockRegister(RegistryEvent.Register<Block> event) {
		event.getRegistry().registerAll(ModBlocks.BLOCKS.toArray(new Block[0]));
	}

	@SubscribeEvent
	public static void onEnchantmentRegister(RegistryEvent.Register<Enchantment> event)
	{

	}

	@SideOnly(Side.CLIENT)
	@SubscribeEvent
	public static void onModelRegister(ModelRegistryEvent event)
	{
		for(Item item : ModItems.ITEMS)
		{
			if (item instanceof IHasModel)
			{
				((IHasModel)item).registerModels();
			}
		}

		for(Block block : ModBlocks.BLOCKS)
		{
			if (block instanceof IHasModel)
			{
				((IHasModel)block).registerModels();
			}
		}
	}

	public static void preInitRegistries(FMLPreInitializationEvent event)
	{


		//ModEntityInit.registerEntities();
	}

	public static void postInitReg()
	{
	}

	public static void serverRegistries(FMLServerStartingEvent event)
    {
    }
}
