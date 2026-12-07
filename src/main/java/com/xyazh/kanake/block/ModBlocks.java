package com.xyazh.kanake.block;

import com.xyazh.kanake.block.blocks.*;
import com.xyazh.kanake.block.blocks.clean.BlockClean;
import com.xyazh.kanake.block.blocks.crystaler.BlockCrystaler;
import com.xyazh.kanake.block.blocks.crystaler.TileCrystaler;
import com.xyazh.kanake.block.blocks.manastorage.BlockInfManaStorage;
import com.xyazh.kanake.block.blocks.manastorage.BlockManaStorage;
import com.xyazh.kanake.block.blocks.manaconnector.BlockManaConnector;
import com.xyazh.kanake.block.blocks.manaconnector.ManaConnectorTier;
import com.xyazh.kanake.block.blocks.manaconnector.ManaConnectorType;
import com.xyazh.kanake.block.blocks.analyzer.BlockManaAnalyzer;
import com.xyazh.kanake.block.blocks.manaconverter.BlockManaConverter;
import com.xyazh.kanake.block.blocks.refinery.BlockManaRefinery;
import com.xyazh.kanake.block.blocks.inscriber.BlockManaInscriber;
import com.xyazh.kanake.block.blocks.shaper.BlockManaShaper;
import com.xyazh.kanake.block.blocks.plantaccelerator.BlockPlantAccelerator;
import com.xyazh.kanake.block.blocks.praisealtar.BlockPraiseAltar;
import com.xyazh.kanake.block.blocks.sifter.BlockSandSifter;
import com.xyazh.kanake.block.blocks.manastove.BlockManaStove;
import com.xyazh.kanake.block.blocks.machineframe.BlockMachineFrame;
import com.xyazh.kanake.block.blocks.solarmana.BlockSolarManaFurnace;
import com.xyazh.kanake.block.blocks.manatable.*;
import com.xyazh.kanake.block.blocks.rail.WSRailBase;
import com.xyazh.kanake.block.blocks.rail.WSRailPoweredBase;
import com.xyazh.kanake.block.blocks.teleportation.BlockTeleportation;
import com.xyazh.kanake.block.blocks.unstableteleportation.BlockUnstableTeleportation;
import com.xyazh.kanake.init.ModCreativeTab;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;

import java.util.ArrayList;
import java.util.List;

public class ModBlocks {
	public static final List<Block> BLOCKS = new ArrayList<Block>();

	public static final Block N_FIRE = new BlockNFire("n_fire");
	public static final Block N_ICE = new BlockNIce("n_ice");
	public static final Block TP = new BlockTeleportation("tp");
	public static final Block UN_YP = new BlockUnstableTeleportation("un_yp")
			.setCreativeTab(ModCreativeTab.KNK_BLOCKS);

	public static final Block CLEAN = new BlockClean("clean")
			.setCreativeTab(ModCreativeTab.KNK_BLOCKS);

	public static final Block HARMONIUM_CRYSTAL_ORE =  new BlockHarmoniumCrystalOre("harmonium_crystal_ore")
			.setOreDict(new String[]{"oreHarmoniumCrystal"})
			.setCreativeTab(ModCreativeTab.KNK_BLOCKS);
	public static final Block POLLUTE_SALT_ORE = new BlockPolluteSaltOre("pollute_salt_ore")
			.setOreDict(new String[]{"orePolluteSalt"})
			.setCreativeTab(ModCreativeTab.KNK_BLOCKS);



	public static final Block MANA_TABLE_SHOW = new BlockShowcase("mono_table", Material.ROCK, TileManaWithForeverEntity.class)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block T_MONO = new BlockTableMono("t_mono", Material.ROCK, TileTableMono.class)
			.setOreDict(new String[]{"blockQuartz"})
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block MONO = new BlockTableCoreMono("mono", Material.ROCK, TileTableCoreMono.class)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block CRYSTALER = new BlockCrystaler("crystaler", Material.ROCK, TileCrystaler.class)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block COMPRESSED1X_QUARTZ_BLOCK = new BlockBase("compressed1x_quartz_block", Material.ROCK)
			.setOreDict(new String[]{"compressed1xQuartzBlock"})
			.setCreativeTab(ModCreativeTab.KNK_BLOCKS);

	public static final Block HARMONIUM_CRYSTAL_BLOCK = new BlockBase("harmonium_crystal_block", Material.ROCK)
			.setOreDict(new String[]{"blockHarmoniumCrystal", "blockGemHarmoniumCrystal"})
			.setCreativeTab(ModCreativeTab.KNK_BLOCKS);

	public static final Block HARMONIUM_CRYSTAL_PURE_BLOCK = new BlockBase("harmonium_crystal_pure_block", Material.ROCK)
			.setOreDict(new String[]{"blockPureHarmoniumCrystal", "blockGemPureHarmoniumCrystal"})
			.setCreativeTab(ModCreativeTab.KNK_BLOCKS);

	public static final Block HARMONIUM_CRYSTAL_MAGIC_BLOCK = new BlockBase("harmonium_crystal_magic_block", Material.ROCK)
			.setOreDict(new String[]{"blockMagicHarmoniumCrystal", "blockGemMagicHarmoniumCrystal"})
			.setCreativeTab(ModCreativeTab.KNK_BLOCKS);

	public static final Block BLOOD_CRYSTAL_BLOCK = new BlockBase("blood_crystal_block", Material.ROCK)
			.setOreDict(new String[]{"blockBloodCrystal", "blockGemBloodCrystal"})
			.setCreativeTab(ModCreativeTab.KNK_BLOCKS);

	public static final Block PRAISE_ALTAR = new BlockPraiseAltar("praise_altar");

	public static final Block MANA_STORAGE = new BlockManaStorage("mana_storage", Material.ROCK)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block MANA_RECEIVER_1 = new BlockManaConnector("mana_receiver_1", Material.ROCK,
			ManaConnectorType.RECEIVER, ManaConnectorTier.TIER_1)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);
	public static final Block MANA_RECEIVER_2 = new BlockManaConnector("mana_receiver_2", Material.ROCK,
			ManaConnectorType.RECEIVER, ManaConnectorTier.TIER_2)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);
	public static final Block MANA_RECEIVER_3 = new BlockManaConnector("mana_receiver_3", Material.ROCK,
			ManaConnectorType.RECEIVER, ManaConnectorTier.TIER_3)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);
	public static final Block MANA_TRANSMITTER_1 = new BlockManaConnector("mana_transmitter_1", Material.ROCK,
			ManaConnectorType.TRANSMITTER, ManaConnectorTier.TIER_1)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);
	public static final Block MANA_TRANSMITTER_2 = new BlockManaConnector("mana_transmitter_2", Material.ROCK,
			ManaConnectorType.TRANSMITTER, ManaConnectorTier.TIER_2)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);
	public static final Block MANA_TRANSMITTER_3 = new BlockManaConnector("mana_transmitter_3", Material.ROCK,
			ManaConnectorType.TRANSMITTER, ManaConnectorTier.TIER_3)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block INF_MANA_STORAGE = new BlockInfManaStorage("inf_mana_storage", Material.ROCK)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block MANA_STOVE = new BlockManaStove("mana_stove", Material.ROCK)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block SOLAR_MANA_FURNACE = new BlockSolarManaFurnace("solar_mana_furnace", Material.ROCK)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block MANA_ANALYZER = new BlockManaAnalyzer("mana_analyzer", Material.ROCK)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block MANA_CONVERTER = new BlockManaConverter("mana_converter", Material.ROCK)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block MANA_REFINERY = new BlockManaRefinery("mana_refinery", Material.ROCK)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block MANA_INSCRIBER = new BlockManaInscriber("mana_inscriber", Material.ROCK)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block MANA_SHAPER = new BlockManaShaper("mana_shaper", Material.ROCK)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);
    public static final Block MACHINE_FRAME = new BlockMachineFrame("machine_frame")
            .setCreativeTab(ModCreativeTab.KNK_MACHINES);



	public static final Block PLANT_ACCELERATOR = new BlockPlantAccelerator("plant_accelerator", Material.ROCK)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block SAND_SIFTER = new BlockSandSifter("sand_sifter", Material.ROCK)
			.setCreativeTab(ModCreativeTab.KNK_MACHINES);

	public static final Block PURE_HANA = new BlockPureHana("pure_hana")
			.setCreativeTab(ModCreativeTab.KNK_MATERIALS);

	public static final Block WS_WOOD_RAIL = new WSRailBase("wooden_rail")
			.setISoundType(SoundType.WOOD)
			.setRailMaxSpeed(0.3f)
			.setCreativeTab(CreativeTabs.TRANSPORTATION);
	public static final Block WS_WS_RAIL = new WSRailBase("ws_rail")
			.setISoundType(SoundType.METAL)
			.setRailMaxSpeed(1.5f)
			.setCreativeTab(CreativeTabs.TRANSPORTATION);
	public static final Block WS_WS_POWERED_RAIL = new WSRailPoweredBase("ws_powered_rail")
			.setISoundType(SoundType.METAL)
			.setRailMaxSpeed(1.5f)
			.setCreativeTab(CreativeTabs.TRANSPORTATION);
	public static final Block WS_MAGIC_RAIL = new WSRailBase("ws_magic_rail")
			.setISoundType(SoundType.METAL)
			.setRailMaxSpeed(4.5f)
			.setCreativeTab(CreativeTabs.TRANSPORTATION);
	public static final Block WS_MAGIC_POWERED_RAIL = new WSRailPoweredBase("ws_magic_powered_rail")
			.setISoundType(SoundType.METAL)
			.setRailMaxSpeed(4.5f)
			.setCreativeTab(CreativeTabs.TRANSPORTATION);
}
