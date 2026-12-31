package ivorius.psychedelicraft.blocks;

import org.junit.Test;

import static ivorius.psychedelicraft.blocks.TileEntityBottleRack.slotForHit;
import static org.junit.Assert.assertEquals;

public class BottleRackTest
{
    @Test
    public void bottleCentersKeepTheirSlotsWhenRotatedOrMounted()
    {
        for (float front : new float[]{0.4f, 0.4f - 3f / 16f})
        {
            for (int slot = 0; slot < 9; slot++)
            {
                float across = (3 + 5 * (slot % 3)) / 16f;
                float height = (13 - 5 * (slot / 3)) / 16f;
                assertEquals(slot, slotForHit(0, 2, 1 - across, height, front));
                assertEquals(slot, slotForHit(1, 5, 1 - front, height, 1 - across));
                assertEquals(slot, slotForHit(2, 3, across, height, 1 - front));
                assertEquals(slot, slotForHit(3, 4, front, height, across));
            }
        }
    }

    @Test
    public void topAndBottomStayInRangeAndSideAndBackPassThrough()
    {
        assertEquals(0, slotForHit(0, 1, 1, 1, 0.5f));
        assertEquals(8, slotForHit(0, 0, 0, 0, 0.5f));
        assertEquals(-1, slotForHit(0, 3, 0.5f, 0.5f, 1));
        assertEquals(-1, slotForHit(0, 4, 0, 0.5f, 0.5f));
    }
}
