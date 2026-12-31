/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.worldgen;

import ivorius.psychedelicraft.blocks.PSBlocks;

public class WorldGenPeyote extends WorldGenWildPatch
{
    public WorldGenPeyote(boolean notify)
    {
        super(PlantHabitat.PEYOTE, PSBlocks.peyote, 3, notify);
    }
}
