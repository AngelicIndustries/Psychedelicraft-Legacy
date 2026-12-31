package ivorius.psychedelicraft.worldgen;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;
import net.minecraftforge.common.config.Configuration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** Extra biomes extend a plant's natural range. The exclusion list always takes precedence. */
public enum PlantHabitat
{
    JUNIPER("juniper", 0.05F, "#HILLS+#COLD", "#FOREST+#COLD", "#SNOWY+#WASTELAND"),
    CANNABIS("cannabis", 0.04F, "#PLAINS", "#FOREST"),
    HOP("hop", 0.06F, "#PLAINS", "#FOREST"),
    TOBACCO("tobacco", 0.04F, "#PLAINS", "#FOREST"),
    COFFEA("coffea", 0.05F, "#PLAINS", "#FOREST"),
    COCA("coca", 0.04F, "#PLAINS", "#FOREST", "#WATER"),
    PEYOTE("peyote", 0.05F, "#SAVANNA", "#MESA", "#SANDY+#HOT"),
    AGAVE("agave", 0.05F, "#SAVANNA", "#MESA", "#SANDY+#HOT"),
    MORNING_GLORY("morningGlory", 0.05F, "Flower Forest", "Sunflower Plains", "#PLAINS+#LUSH"),
    BELLADONNA("belladonna", 0.05F, "Flower Forest", "#FOREST+#DENSE+#SPOOKY"),
    JIMSONWEED("jimsonweed", 0.05F, "#JUNGLE");

    private final String key;
    private final float chance;
    private final Selectors natural;
    private Selectors included = new Selectors();
    private Selectors excluded = new Selectors();

    PlantHabitat(String key, float chance, String... defaults)
    {
        this.key = key;
        this.chance = chance;
        this.natural = new Selectors(defaults);
    }

    public void load(Configuration config, String category)
    {
        String syntax = "Use one biome name, numeric ID or Forge type per line. Join required types with +, e.g. #SANDY+#HOT.";
        included = new Selectors(config.get(category, key + "_includedBiomes", new String[0],
                "Extra biomes for " + key + ". " + syntax).getStringList());
        excluded = new Selectors(config.get(category, key + "_excludedBiomes", new String[0],
                "Prevent " + key + " from generating even if included. " + syntax).getStringList());
    }

    float maxChance()
    {
        return this == JUNIPER ? 0.1F : chance;
    }

    float chance(BiomeGenBase biome)
    {
        return chance(biome.biomeID, biome.biomeName, type -> BiomeDictionary.isBiomeOfType(biome, type), included, excluded);
    }

    float chance(int id, String name, Predicate<Type> hasType, Selectors include, Selectors exclude)
    {
        if (exclude.matches(id, name, hasType))
            return 0;

        boolean nativeBiome = natural.matches(id, name, hasType);
        if (nativeBiome)
        {
            switch (this)
            {
                case JUNIPER:
                    if (hasType.test(Type.HILLS) && hasType.test(Type.COLD))
                        return maxChance();
                    break;
                case PEYOTE:
                case AGAVE:
                    nativeBiome = !hasType.test(Type.NETHER);
                    break;
                case MORNING_GLORY:
                    nativeBiome = !hasType.test(Type.SWAMP);
                    break;
                case JIMSONWEED:
                    nativeBiome = !hasType.test(Type.NETHER) && !hasType.test(Type.BEACH);
                    break;
                case BELLADONNA:
                    break;
                default:
                    nativeBiome = !hasType.test(Type.COLD) && !hasType.test(Type.HILLS)
                            && (this != COCA || !hasType.test(Type.SPARSE));
            }
        }
        return nativeBiome || include.matches(id, name, hasType) ? chance : 0;
    }

    static final class Selectors
    {
        private final List<String> names = new ArrayList<>();
        private final List<Integer> ids = new ArrayList<>();
        private final List<String[]> groups = new ArrayList<>();

        Selectors(String... entries)
        {
            for (String value : entries)
            {
                String entry = value.trim();
                if (entry.startsWith("#"))
                {
                    // Type names also work with modded types registered after preInit.
                    groups.add(entry.substring(1).toUpperCase(Locale.ROOT).split("\\s*\\+\\s*#?", -1));
                }
                else if (!entry.isEmpty())
                {
                    try
                    {
                        ids.add(Integer.parseInt(entry));
                    }
                    catch (NumberFormatException ignored)
                    {
                        names.add(entry);
                    }
                }
            }
        }

        boolean matches(int id, String name, Predicate<Type> hasType)
        {
            if (!ids.isEmpty() && ids.contains(id))
                return true;
            for (String candidate : names)
                if (candidate.equalsIgnoreCase(name))
                    return true;
            for (String[] group : groups)
                if (matchesTypes(group, hasType))
                    return true;
            return false;
        }

        private static boolean matchesTypes(String[] group, Predicate<Type> hasType)
        {
            for (String required : group)
            {
                try
                {
                    if (!hasType.test(Type.valueOf(required)))
                        return false;
                }
                catch (IllegalArgumentException unknownType)
                {
                    return false;
                }
            }
            return true;
        }
    }
}
