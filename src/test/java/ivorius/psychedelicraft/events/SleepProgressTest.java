package ivorius.psychedelicraft.events;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class SleepProgressTest
{
    @Test
    public void timeToFallAsleepTracksTheDose()
    {
        assertEquals(100, 100 / SleepProgress.perTick(0, 0, 0), 0.001);
        assertEquals(150, 100 / SleepProgress.perTick(1, 0, 0), 0.001);
        assertEquals(200, 100 / SleepProgress.perTick(1, 1, 0), 0.001);
        assertEquals(10, 100 / SleepProgress.perTick(0, 0, 1), 0.001);
        assertEquals(60, 100 / SleepProgress.perTick(1, 0, 1), 0.001);
    }
}
