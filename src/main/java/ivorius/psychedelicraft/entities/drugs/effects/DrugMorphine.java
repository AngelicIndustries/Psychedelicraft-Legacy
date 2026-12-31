package ivorius.psychedelicraft.entities.drugs.effects;

import ivorius.ivtoolkit.math.IvMathHelper;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import net.minecraft.entity.EntityLivingBase;

public class DrugMorphine extends DrugSimple
{
    private final boolean methamphetamine;

    public DrugMorphine(double decSpeed, double decSpeedPlus, boolean methamphetamine)
    {
        super(decSpeed, decSpeedPlus);
        this.methamphetamine = methamphetamine;
    }

    @Override
    public boolean tickSideEffects(EntityLivingBase entity, DrugProperties properties, float pulse, float volume)
    {
        if (methamphetamine && DrugAtropine.checkOverdose(entity, properties, getActiveValue()))
            return true;

        if (ticksActive < 10)
            entity.hurtResistantTime = 100;

        if (pulse < 0.3f && volume > 0.8f)
        {
            if (entity.getRNG().nextFloat() < 0.08f && properties.rollStroke(entity))
                return true;
            if (entity.getRNG().nextFloat() < 0.05f)
            {
                properties.increaseCardiacArrest();
                return true;
            }
        }
        return false;
    }

    @Override
    public float heartbeatVolume()
    {
        float volume = IvMathHelper.zeroToOne((float) getActiveValue(), 0.4f, 1);
        return methamphetamine ? -volume + ticksActive * 0.00012f : volume;
    }

    @Override
    public float heartbeatSpeed()
    {
        float value = (float) getActiveValue();
        return methamphetamine ? -value * 0.1f - ticksActive * 0.0001f : -value * 0.8f;
    }

    @Override
    public float handTrembleStrength() { return (float) getActiveValue() * (methamphetamine ? 0.1f : 0.001f); }

    @Override
    public float viewTrembleStrength() { return handTrembleStrength() * 2; }

    @Override
    public float painMultiplier() { return 1 - (float) getActiveValue() * (methamphetamine ? 0.9f : 0.6f); }
}
