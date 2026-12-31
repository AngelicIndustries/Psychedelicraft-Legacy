package ivorius.psychedelicraft.worldgen;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;

import java.util.Random;

/** Five planting attempts within seven blocks of the patch centre. */
public class WorldGenWildPatch extends WorldGenerator
{
    private final PlantHabitat habitat;
    private final Block plant;
    private final int maxAge;

    public WorldGenWildPatch(PlantHabitat habitat, Block plant, int maxAge)
    {
        this(habitat, plant, maxAge, false);
    }

    protected WorldGenWildPatch(PlantHabitat habitat, Block plant, int maxAge, boolean notify)
    {
        super(notify);
        this.habitat = habitat;
        this.plant = plant;
        this.maxAge = maxAge;
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z)
    {
        boolean planted = false;
        for (int attempt = 0; attempt < 5; attempt++)
        {
            int px = x + random.nextInt(8) - random.nextInt(8);
            int pz = z + random.nextInt(8) - random.nextInt(8);
            int py = GeneratorGeneric.surfaceY(world, px, pz);
            if (py <= 0 || py >= world.getActualHeight() || !world.isAirBlock(px, py, pz))
                continue;

            if (habitat.chance(world.getBiomeGenForCoords(px, pz)) > 0 && plant.canBlockStay(world, px, py, pz))
            {
                setBlockAndNotifyAdequately(world, px, py, pz, plant, random.nextInt(maxAge + 1));
                planted = true;
            }
        }
        return planted;
    }
}
