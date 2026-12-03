package com.xyazh.kanake.util;

/**
 * Implemented by items and item blocks that expose one or more ore dictionary
 * names. Entries are registered after the block/item registry events finish.
 */
public interface IHasOreDict {
    String[] getOreDictNames();
}
