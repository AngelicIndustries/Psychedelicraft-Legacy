package ivorius.psychedelicraft.worldgen;

import ivorius.psychedelicraft.blocks.BlockAgave;
import ivorius.psychedelicraft.blocks.PSBlocks;

public class WorldGenAgave extends WorldGenWildPatch
{
    public WorldGenAgave()
    {
        super(PlantHabitat.AGAVE, PSBlocks.agavePlant, BlockAgave.MAX_AGE);
    }
}
