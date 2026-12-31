package ivorius.psychedelicraft.entities.drugs.effects;

import ivorius.psychedelicraft.Psychedelicraft;
import net.minecraft.entity.player.EntityPlayer;

/** Sugar has caffeine's effects without changing breathing or heartbeat. */
public class DrugSugar extends DrugCaffeine
{
    public DrugSugar(double decSpeed, double decSpeedPlus)
    {
        super(decSpeed, decSpeedPlus);
    }

    @Override
    public EntityPlayer.EnumStatus getSleepStatus()
    {
        return getActiveValue() > 0.1 ? Psychedelicraft.sleepStatusDrugs : null;
    }

    @Override
    public float hungerSuppression() { return 0; }

    @Override
    public float heartbeatVolume() { return 0; }

    @Override
    public float heartbeatSpeed() { return 0; }

    @Override
    public float breathVolume() { return 0; }

    @Override
    public float breathSpeed() { return 0; }
}
