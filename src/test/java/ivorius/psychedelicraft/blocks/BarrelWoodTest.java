package ivorius.psychedelicraft.blocks;

import org.junit.Test;

import static ivorius.psychedelicraft.blocks.BarrelWood.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

public class BarrelWoodTest
{
    @Test
    public void savedWoodsKeepTheirMetadata()
    {
        BarrelWood[] saved = {OAK, SPRUCE, BIRCH, JUNGLE, ACACIA, DARK_OAK,
                JUNIPER, CHERRY, MANGROVE, BAMBOO, CRIMSON, WARPED};
        for (int meta = 0; meta < saved.length; meta++)
        {
            assertSame(saved[meta], byMetadata(meta));
            assertEquals(meta, saved[meta].metadata);
        }
    }

    @Test
    public void unknownWoodsUseOakForDisplay()
    {
        assertSame(OAK, byMetadata(-1));
        assertSame(OAK, byMetadata(Short.MAX_VALUE));
    }
}
