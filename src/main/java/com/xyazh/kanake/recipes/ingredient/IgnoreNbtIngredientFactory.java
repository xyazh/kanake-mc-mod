package com.xyazh.kanake.recipes.ingredient;

import com.google.gson.JsonObject;
import net.minecraft.item.Item;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.IIngredientFactory;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nonnull;

/**
 * Recipe ingredient type: {@code {"type":"kanake:ignore_nbt","item":"..."}}.
 * It matches the item id regardless of item damage/NBT.
 */
public final class IgnoreNbtIngredientFactory implements IIngredientFactory {
    @Nonnull
    @Override
    public Ingredient parse(@Nonnull JsonContext context, @Nonnull JsonObject json) {
        if (!json.has("item")) {
            throw new com.google.gson.JsonSyntaxException(
                    "kanake:ignore_nbt requires an 'item' field");
        }
        String itemName = context.appendModId(json.get("item").getAsString());
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemName));
        if (item == null) {
            throw new com.google.gson.JsonSyntaxException(
                    "Unknown item '" + itemName + "' in kanake:ignore_nbt");
        }
        return new IgnoreNbtIngredient(item);
    }
}
