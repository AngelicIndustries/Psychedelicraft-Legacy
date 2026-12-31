package ivorius.psychedelicraft.blocks;

import org.junit.Test;

import static org.junit.Assert.*;

public class BarrelOrientationTest
{
    @Test
    public void onlyTheBackOfAHorizontalBarrelProvidesPower()
    {
        // Side IDs are measured from the receiver towards the barrel.
        int[] sides = {2, 5, 3, 4};
        TileEntityBarrel barrel = new TileEntityBarrel();
        for (int rotation = 0; rotation < 4; rotation++)
        {
            barrel.blockMetadata = rotation;
            assertFalse(barrel.isUpright());
            assertEquals(rotation, barrel.getBlockRotation());

            barrel.blockMetadata |= BlockBarrel.UPRIGHT;
            assertTrue(barrel.isUpright());
            assertEquals(rotation, barrel.getBlockRotation());
            for (int side = 0; side < 6; side++)
            {
                assertEquals(side == sides[rotation], BlockBarrel.powersSide(rotation, side));
                assertFalse(BlockBarrel.powersSide(barrel.blockMetadata, side));
            }
        }
    }

    @Test
    public void activeProgressStartsAtOneAndEndsAtFifteen()
    {
        assertEquals(0, TileEntityBarrel.signal(0, 100));
        assertEquals(0, TileEntityBarrel.signal(50, -1));
        assertEquals(1, TileEntityBarrel.signal(1, 100));
        assertEquals(7, TileEntityBarrel.signal(50, 100));
        assertEquals(15, TileEntityBarrel.signal(100, 100));
        assertEquals(15, TileEntityBarrel.signal(Integer.MAX_VALUE, Integer.MAX_VALUE));
    }

    @Test
    public void tapPulseLastsTwentyTicksAndClosingCancelsIt()
    {
        TileEntityBarrel barrel = new TileEntityBarrel();
        barrel.openTap();
        for (int tick = 0; tick < 19; tick++)
            barrel.updateEntity();

        assertEquals(1, barrel.timeLeftTapOpen);
        barrel.updateEntity();
        assertEquals(0, barrel.timeLeftTapOpen);

        barrel.openTap();
        barrel.closeTap();
        assertEquals(0, barrel.timeLeftTapOpen);
        assertEquals(0.0f, barrel.getTapRotation(), 0.0f);
    }
}
