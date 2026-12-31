package ivorius.psychedelicraft.worldgen;

import ivorius.psychedelicraft.worldgen.PlantHabitat.Selectors;
import net.minecraftforge.common.BiomeDictionary.Type;
import org.junit.Test;

import java.util.Arrays;
import java.util.function.Predicate;

import static ivorius.psychedelicraft.worldgen.PlantHabitat.*;
import static net.minecraftforge.common.BiomeDictionary.Type.*;
import static org.junit.Assert.*;

public class PlantHabitatTest
{
    private static final Selectors NONE = new Selectors();

    private static Predicate<Type> types(Type... types)
    {
        return Arrays.asList(types)::contains;
    }

    private static float natural(PlantHabitat habitat, String name, Type... types)
    {
        return habitat.chance(42, name, types(types), NONE, NONE);
    }

    @Test
    public void floweringAndDarkForestBiomes()
    {
        assertEquals(0.05F, natural(MORNING_GLORY, "Sunflower Plains", PLAINS), 0);
        assertEquals(0.05F, natural(MORNING_GLORY, "Flower Forest", FOREST), 0);
        assertEquals(0.05F, natural(MORNING_GLORY, "Meadow", PLAINS, LUSH), 0);
        assertEquals(0, natural(MORNING_GLORY, "Swamp", PLAINS, LUSH, SWAMP), 0);
        assertEquals(0, natural(MORNING_GLORY, "Plains", PLAINS), 0);
        assertEquals(0.05F, natural(BELLADONNA, "Flower Forest", FOREST), 0);
        assertEquals(0.05F, natural(BELLADONNA, "Roofed Forest", FOREST, DENSE, SPOOKY), 0);
        assertEquals(0, natural(BELLADONNA, "Forest", FOREST, DENSE), 0);
    }

    @Test
    public void desertAndJungleExclusions()
    {
        for (PlantHabitat plant : new PlantHabitat[]{AGAVE, PEYOTE})
        {
            assertEquals(0.05F, natural(plant, "Savanna", SAVANNA), 0);
            assertEquals(0.05F, natural(plant, "Mesa", MESA), 0);
            assertEquals(0.05F, natural(plant, "Desert", SANDY, HOT), 0);
            assertEquals(0, natural(plant, "Cold desert", SANDY), 0);
            assertEquals(0, natural(plant, "Nether", SANDY, HOT, NETHER), 0);
            assertEquals(0, natural(plant, "Mountain", MOUNTAIN, HOT), 0);
        }
        assertEquals(0.05F, natural(JIMSONWEED, "Jungle", JUNGLE), 0);
        assertEquals(0, natural(JIMSONWEED, "Beach", BEACH, JUNGLE), 0);
        assertEquals(0, natural(JIMSONWEED, "Nether", NETHER, JUNGLE), 0);
    }

    @Test
    public void customSelectorsExtendDefaultsAndExclusionsWin()
    {
        Selectors include = new Selectors(" 42 ", "rain forest", "#forest + #wet");
        Selectors exclude = new Selectors("#COLD", "7");
        assertEquals(0.05F, JIMSONWEED.chance(42, "Field", types(PLAINS), include, exclude), 0);
        assertEquals(0.05F, JIMSONWEED.chance(1, "Rain Forest", types(WET), include, exclude), 0);
        assertEquals(0.05F, JIMSONWEED.chance(1, "Wood", types(FOREST, WET), include, exclude), 0);
        assertEquals(0.05F, JIMSONWEED.chance(1, "Jungle", types(JUNGLE), include, exclude), 0);
        assertEquals(0, JIMSONWEED.chance(1, "Forest", types(FOREST), include, exclude), 0);
        assertEquals(0, JIMSONWEED.chance(42, "Field", types(COLD), include, exclude), 0);
        assertEquals(0, JIMSONWEED.chance(7, "Jungle", types(JUNGLE), include, exclude), 0);
    }

    @Test
    public void existingGenerationRatesAndRestrictions()
    {
        assertEquals(0.1F, natural(JUNIPER, "Hills", HILLS, COLD), 0);
        assertEquals(0.05F, natural(JUNIPER, "Taiga", FOREST, COLD), 0);
        assertEquals(0.06F, natural(HOP, "Plains", PLAINS), 0);
        assertEquals(0, natural(CANNABIS, "Hills", FOREST, HILLS), 0);
        assertEquals(0, natural(COCA, "Savanna", PLAINS, SPARSE), 0);
    }

    @Test
    public void heightmapSkipsCanopyAndAirWithoutAssumingVanillaHeight()
    {
        assertEquals(310, GeneratorGeneric.surfaceY(331, 512, y -> y >= 310));
        assertEquals(256, GeneratorGeneric.surfaceY(331, 256, y -> false));
        assertEquals(0, GeneratorGeneric.surfaceY(12, 512, y -> true));
        assertEquals(0, GeneratorGeneric.surfaceY(0, 512, y -> { throw new AssertionError(); }));
    }
}
