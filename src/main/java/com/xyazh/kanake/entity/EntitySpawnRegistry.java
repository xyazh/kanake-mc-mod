package com.xyazh.kanake.entity;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fml.common.registry.EntityRegistry;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Natural spawns for the four wandering creatures.
 *
 * <p>Registration is performed once on the server. BiomeDictionary is used so
 * modded forest/swamp/spooky biomes receive the same spawns as vanilla ones.</p>
 */
public final class EntitySpawnRegistry {
    private static boolean registered;

    private EntitySpawnRegistry() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;

        Biome[] knightBiomes = biomes(
                BiomeDictionary.Type.FOREST,
                BiomeDictionary.Type.PLAINS,
                BiomeDictionary.Type.HILLS,
                BiomeDictionary.Type.MOUNTAIN,
                BiomeDictionary.Type.CONIFEROUS,
                BiomeDictionary.Type.SPOOKY);
        EntityRegistry.addSpawn(EntityWSKnight.class, 2, 1, 2,
                EnumCreatureType.MONSTER, knightBiomes);

        Biome[] witchBiomes = biomes(
                BiomeDictionary.Type.SWAMP,
                BiomeDictionary.Type.FOREST,
                BiomeDictionary.Type.SPOOKY);
        EntityRegistry.addSpawn(EntityMagicWitch.class, 1, 1, 1,
                EnumCreatureType.MONSTER, witchBiomes);

        // The wandering soul is explicitly required in every Overworld and
        // Nether biome. The maze dimension adds its doubled-weight entries in
        // ChunkGeneratorMaze.
        Biome[] soulBiomes = allSoulBiomes();
        EntityRegistry.addSpawn(EntityWSSoul.class, 1, 1, 1,
                EnumCreatureType.MONSTER, soulBiomes);

        Biome[] treeManBiomes = biomes(
                BiomeDictionary.Type.FOREST,
                BiomeDictionary.Type.CONIFEROUS,
                BiomeDictionary.Type.JUNGLE,
                BiomeDictionary.Type.PLAINS);
        EntityRegistry.addSpawn(EntityTreeMan.class, 2, 1, 2,
                EnumCreatureType.CREATURE, treeManBiomes);
    }

    private static Biome[] biomes(BiomeDictionary.Type... types) {
        Set<Biome> result = new LinkedHashSet<>();
        for (BiomeDictionary.Type type : types) {
            result.addAll(BiomeDictionary.getBiomes(type));
        }
        return result.toArray(new Biome[0]);
    }

    private static Biome[] allSoulBiomes() {
        Set<Biome> result = new LinkedHashSet<>();
        for (Biome biome : Biome.REGISTRY) {
            if (!BiomeDictionary.hasType(biome, BiomeDictionary.Type.NETHER)
                    && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.END)) {
                result.add(biome);
            }
        }
        result.addAll(BiomeDictionary.getBiomes(BiomeDictionary.Type.NETHER));
        return result.toArray(new Biome[0]);
    }
}
