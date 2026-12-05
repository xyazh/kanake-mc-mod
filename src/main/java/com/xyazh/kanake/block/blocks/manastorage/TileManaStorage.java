package com.xyazh.kanake.block.blocks.manastorage;

import com.xyazh.kanake.block.blocks.TileManaStorageBase;
import com.xyazh.kanake.common.ConfigLoader;

public class TileManaStorage extends TileManaStorageBase {
    public TileManaStorage(){
        super();
        this.maxManaStored = ConfigLoader.manaStorageMaxMana;
    }
}
