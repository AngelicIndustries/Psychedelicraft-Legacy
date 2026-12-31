package ivorius.psychedelicraft.entities.drugs.effects;

/** Sugar has caffeine's effects without changing breathing or heartbeat. */
public class DrugSugar extends DrugCaffeine
{
    public DrugSugar(double decSpeed, double decSpeedPlus)
    {
        super(decSpeed, decSpeedPlus);
    }

    @Override
    public float heartbeatVolume() { return 0; }

    @Override
    public float heartbeatSpeed() { return 0; }

    @Override
    public float breathVolume() { return 0; }

    @Override
    public float breathSpeed() { return 0; }
}
