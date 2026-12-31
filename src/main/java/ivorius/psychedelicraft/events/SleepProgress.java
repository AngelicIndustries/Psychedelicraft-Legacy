package ivorius.psychedelicraft.events;

public final class SleepProgress
{
    private SleepProgress() {}

    public static double perTick(float caffeine, float cocaine, float alcohol)
    {
        double stimulants = Math.max(0, Math.min(1, (caffeine + cocaine) / 2));
        return 1 / Math.max(0.1, 1 + stimulants - 0.9 * Math.max(0, alcohol));
    }
}
