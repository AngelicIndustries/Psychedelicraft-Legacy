package ivorius.psychedelicraft.client.rendering;

/** Attack and decay advance once per client tick, independent of frame rate and render passes. */
final class HeartbeatVignette
{
    private float previous;
    private float strength;
    private float target;

    void tick(boolean heartbeat, float painMultiplier)
    {
        previous = strength;
        if (heartbeat)
            target = Math.max(0, 2 - painMultiplier);
        strength += Math.max(-0.2f, Math.min(0.2f, target - strength));
        target = Math.max(0, target - 0.02f);
    }

    float alpha(float partialTicks, int hurtTime, int maxHurtTime, float health, float cardiacArrest)
    {
        float pulse = previous + (strength - previous) * partialTicks + cardiacArrest;
        float damage = maxHurtTime > 0 ? (float) hurtTime / maxHurtTime : 0;
        float flash = Math.max(damage, pulse);
        return Math.min(1, flash > 0 ? flash : Math.max(0, (5 - health) / 6));
    }
}
