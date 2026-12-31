/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.worldgen;

import cpw.mods.fml.common.IWorldGenerator;
import ivorius.psychedelicraft.config.PSConfig;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.feature.WorldGenerator;
import net.minecraftforge.common.BiomeDictionary;
import org.apache.commons.lang3.ArrayUtils;

import java.util.*;
import java.util.function.IntPredicate;

/**
 * Created by lukas on 11.03.14.
 */
public class GeneratorGeneric implements IWorldGenerator
{
    public WorldGenerator generator;
    public List<Entry> biomeEntries;

    public GeneratorGeneric(WorldGenerator worldGen, Entry... biomeEntries)
    {
        this.generator = worldGen;

        this.biomeEntries = Arrays.asList(biomeEntries);
    }

    public GeneratorGeneric(PlantHabitat habitat, WorldGenerator generator)
    {
        this(generator, (random, chunkX, chunkZ, world, provider, chunks, biome) ->
        {
            float roll = random.nextFloat();
            return roll < habitat.maxChance() && roll < habitat.chance(biome) ? 1 : 0;
        });
    }

    /** Start at the heightmap and look through the canopy and the air underneath it. */
    static int surfaceY(World world, int x, int z)
    {
        return surfaceY(world.getHeightValue(x, z), world.getActualHeight(), y ->
        {
            Block block = world.getBlock(x, y, z);
            return block.isLeaves(world, x, y, z) || block.isAir(world, x, y, z);
        });
    }

    static int surfaceY(int heightMap, int worldHeight, IntPredicate skip)
    {
        int y = Math.min(heightMap, worldHeight);
        while (y > 0 && skip.test(y - 1))
            y--;
        return y;
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator, IChunkProvider chunkProvider)
    {
        // Other dimensions reuse the overworld's biome types, so only generate where the config allows.
        if (!ArrayUtils.contains(PSConfig.genDimensions, world.provider.dimensionId))
            return;

        int genX = chunkX * 16 + random.nextInt(16) + 8;
        int genZ = chunkZ * 16 + random.nextInt(16) + 8;
        BiomeGenBase biomeGen = world.getBiomeGenForCoords(genX, genZ);

        int generate = -1;

        for (Entry biomeEntry : biomeEntries)
        {
            generate = biomeEntry.numberGenerated(random, chunkX, chunkZ, world, chunkGenerator, chunkProvider, biomeGen);
            if (generate >= 0)
                break;
        }

        for (int i = 0; i < generate; i++)
        {
            if (i > 0)
            {
                genX = chunkX * 16 + random.nextInt(16) + 8;
                genZ = chunkZ * 16 + random.nextInt(16) + 8;
            }
            int genY = surfaceY(world, genX, genZ);
            if (genY > 0 && genY < world.getActualHeight())
                generator.generate(world, random, genX, genY, genZ);
        }
    }

    public static Entry[] simpleEntryList(float chance, int number, BiomeGenBase... biomes)
    {
        Entry[] list = new Entry[biomes.length];

        for (int i = 0; i < list.length; i++)
        {
            list[i] = new EntryBiome(biomes[i], chance, number);
        }

        return list;
    }

    public static interface Entry
    {
        public int numberGenerated(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator, IChunkProvider chunkProvider, BiomeGenBase biomeGen);
    }

    public static class EntryBiome implements Entry
    {
        private BiomeGenBase biome;
        private float chance;
        public int number;

        public EntryBiome(BiomeGenBase biome, float chance)
        {
            this(biome, chance, 1);
        }

        public EntryBiome(BiomeGenBase biome, float chance, int number)
        {
            this.biome = biome;
            this.chance = chance;
            this.number = number;
        }

        public int numberGenerated(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator, IChunkProvider chunkProvider, BiomeGenBase biomeGen)
        {
            if (getBiome() != biomeGen)
                return -1;

            return (random.nextFloat() < getChance()) ? number : 0;
        }

        public float getChance()
        {
            return chance;
        }

        public BiomeGenBase getBiome()
        {
            return biome;
        }
    }

    public static class EntryBiomeTypes implements Entry
    {
        private final List<BiomeDictionary.Type> biomeTypes = new ArrayList<>();
        private float chance;
        public int number;

        public EntryBiomeTypes(float chance, int number, BiomeDictionary.Type... types)
        {
            this.chance = chance;
            this.number = number;
            Collections.addAll(biomeTypes, types);
        }

        public int numberGenerated(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator, IChunkProvider chunkProvider, BiomeGenBase biomeGen)
        {
            for (BiomeDictionary.Type type : biomeTypes)
            {
                if (!BiomeDictionary.isBiomeOfType(biomeGen, type))
                    return -1;
            }

            return random.nextFloat() < getChance() ? number : 0;
        }

        public float getChance()
        {
            return chance;
        }
    }
}
