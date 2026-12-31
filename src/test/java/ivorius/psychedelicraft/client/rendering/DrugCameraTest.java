package ivorius.psychedelicraft.client.rendering;

import net.minecraft.util.Vec3;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DrugCameraTest
{
    @Test
    public void heartbeatStartsOnSoundAndDecaysBetweenBeats()
    {
        HeartbeatVignette pulse = new HeartbeatVignette();
        assertEquals(0, pulse.alpha(1, 0, 0, 20, 0), 0.001);
        pulse.tick(true, 1);
        assertEquals(0, pulse.alpha(0, 0, 0, 20, 0), 0.001);
        assertEquals(0.1, pulse.alpha(0.5f, 0, 0, 20, 0), 0.001);
        assertEquals(0.2, pulse.alpha(1, 0, 0, 20, 0), 0.001);
        assertEquals(1, pulse.alpha(1, 0, 0, 20, 0.95f), 0.001);
        assertEquals(0.5, pulse.alpha(1, 5, 10, 20, 0), 0.001);
        for (int i = 0; i < 60; i++)
            pulse.tick(false, 1);
        assertEquals(0, pulse.alpha(1, 0, 0, 20, 0), 0.001);
        assertEquals(0.5, pulse.alpha(1, 0, 0, 2, 0), 0.001);
    }

    @Test
    public void cameraDriftsAboveThePlayerWithBoundedMotion()
    {
        DriftingCamera camera = new DriftingCamera();
        Vec3 last = camera.offsetAt(1);
        boolean detached = false;
        for (int age = 0; age < 2000; age++)
        {
            camera.tick(1, age, age, 0, 0);
            Vec3 next = camera.offsetAt(1);
            assertEquals(0, last.distanceTo(camera.offsetAt(0)), 0.0001);
            assertTrue(last.distanceTo(next) <= 0.5001);
            assertTrue(next.yCoord <= 0);
            assertTrue(next.lengthVector() <= 4.0001);
            detached |= next.lengthVector() > 0.5;
            last = next;
        }
        assertTrue(detached);
        camera.tick(0, 2000, 2000, 0, 0);
        assertEquals(0, camera.offsetAt(1).lengthVector(), 0.0001);
    }
}
