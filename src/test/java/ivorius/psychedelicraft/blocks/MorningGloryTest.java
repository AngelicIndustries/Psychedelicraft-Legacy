package ivorius.psychedelicraft.blocks;

import org.junit.Test;

import static org.junit.Assert.*;

public class MorningGloryTest
{
    @Test
    public void silkTouchAgeSurvivesDecorativePlacementOnEitherAxis()
    {
        for (int meta = 0; meta < 8; meta++)
        {
            assertFalse(HerbPlants.isDecorative(meta));
            int age = HerbPlants.latticeAge(meta);
            assertEquals(meta / 2, age);
            for (int axis = 0; axis < 2; axis++)
            {
                int placed = HerbPlants.decorativeLattice(age, axis);
                assertTrue(HerbPlants.isDecorative(placed));
                assertEquals(axis, placed & 1);
                assertEquals(age, HerbPlants.latticeAge(placed));
            }
        }
    }
}
