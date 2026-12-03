package com.xyazh.kanake.item;

import com.xyazh.kanake.util.IHasOreDict;
import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;

public class ItemBlockBase extends ItemBlock implements IHasOreDict {
    public String[] oreDictName = {};

    public ItemBlockBase(Block block) {
        super(block);
    }

    public ItemBlockBase setOreDict(String[] oreDictName){
        this.oreDictName = oreDictName;
        return this;
    }

    @Override
    public String[] getOreDictNames() {
        return this.oreDictName == null ? new String[0] : this.oreDictName;
    }
}
