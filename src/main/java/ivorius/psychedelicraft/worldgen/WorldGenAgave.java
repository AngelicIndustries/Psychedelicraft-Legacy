package ivorius.psychedelicraft.worldgen;

import ivorius.psychedelicraft.blocks.BlockAgave;
import ivorius.psychedelicraft.blocks.PSBlocks;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;

import java.util.Random;

public class WorldGenAgave extends WorldGenerator
{
    @Override
    public boolean generate(World world, Random random, int x, int y, int z)
    {
        boolean planted = false;
        for (int attempt = 0; attempt < 5; attempt++)
        {
            int px = x + random.nextInt(8) - random.nextInt(8);
            int pz = z + random.nextInt(8) - random.nextInt(8);
            int py = world.getHeightValue(px, pz);
            if (py <= 0 || py >= world.getActualHeight() || !world.isAirBlock(px, py, pz))
                continue;

            Block ground = world.getBlock(px, py - 1, pz);
            if (!ground.isLeaves(world, px, py - 1, pz) && PSBlocks.agavePlant.canBlockStay(world, px, py, pz))
            {
                setBlockAndNotifyAdequately(world, px, py, pz, PSBlocks.agavePlant, random.nextInt(BlockAgave.MAX_AGE + 1));
                planted = true;
            }
        }
        return planted;
    }
}
