package com.xyazh.kanake.init;


import com.xyazh.kanake.block.ModBlocks;
import com.xyazh.kanake.item.ModItems;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;

/**
 * Five focused creative tabs: items and spells, machines, materials, blocks,
 * and emblems. Keeping the categories separate makes the creative inventory
 * much easier to browse than a single mixed tab.
 */
public class ModCreativeTab {
    public static final CreativeTabs KNK_ITEMS = new CreativeTabs(CreativeTabs.getNextID(), "knk_items")
    {
        @Nonnull
        @Override
        @SideOnly(Side.CLIENT)
        public ItemStack getTabIconItem()
        {
            return new ItemStack(ModItems.RUNE_MAGIC_CANNON);
        }
    };

    public static final CreativeTabs KNK_MACHINES = new CreativeTabs(CreativeTabs.getNextID(), "knk_machines")
    {
        @Nonnull
        @Override
        @SideOnly(Side.CLIENT)
        public ItemStack getTabIconItem()
        {
            return new ItemStack(ModBlocks.MANA_INSCRIBER);
        }
    };

    public static final CreativeTabs KNK_MATERIALS = new CreativeTabs(CreativeTabs.getNextID(), "knk_materials")
    {
        @Nonnull
        @Override
        @SideOnly(Side.CLIENT)
        public ItemStack getTabIconItem()
        {
            return new ItemStack(ModItems.HARMONIUM_CRYSTAL);
        }
    };

    public static final CreativeTabs KNK_BLOCKS = new CreativeTabs(CreativeTabs.getNextID(), "knk_blocks")
    {
        @Nonnull
        @Override
        @SideOnly(Side.CLIENT)
        public ItemStack getTabIconItem()
        {
            return new ItemStack(ModBlocks.HARMONIUM_CRYSTAL_BLOCK);
        }
    };

    public static final CreativeTabs KNK_EMBLEMS = new CreativeTabs(CreativeTabs.getNextID(), "knk_emblems")
    {
        @Nonnull
        @Override
        @SideOnly(Side.CLIENT)
        public ItemStack getTabIconItem()
        {
            return new ItemStack(ModItems.EMBLEM_REMOTE_CAST);
        }
    };
}