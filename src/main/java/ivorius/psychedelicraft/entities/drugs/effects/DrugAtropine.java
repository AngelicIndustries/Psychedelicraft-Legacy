package ivorius.psychedelicraft.entities.drugs.effects;

import ivorius.ivtoolkit.math.IvMathHelper;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import net.minecraft.entity.EntityLivingBase;

import java.util.Random;

public class DrugAtropine extends DrugSimple
{
    public DrugAtropine(double decSpeed, double decSpeedPlus)
    {
        super(decSpeed, decSpeedPlus);
    }

    static boolean checkOverdose(EntityLivingBase entity, DrugProperties properties, double level)
    {
        Random random = entity.getRNG();
        if (level > 0.8 && entity.ticksExisted % 20 == 0 && random.nextFloat() < (level - 0.8) * 0.051)
        {
            if (random.nextFloat() < 0.8f && properties.rollStroke(entity))
                return true;
            if (random.nextBoolean())
            {
                properties.increaseCardiacArrest();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean tickSideEffects(EntityLivingBase entity, DrugProperties properties, float pulse, float volume)
    {
        return checkOverdose(entity, properties, getActiveValue());
    }

    @Override
    public float heartbeatVolume()
    {
        return IvMathHelper.zeroToOne((float) getActiveValue(), 0.4f, 1) + ticksActive * 0.00012f;
    }

    @Override
    public float heartbeatSpeed() { return (float) getActiveValue() * 0.1f + ticksActive * 0.0001f; }

    @Override
    public float colorHallucinationStrength() { return (float) getActiveValue() * 1.4f; }

    @Override
    public float movementHallucinationStrength() { return (float) getActiveValue() * 0.7f; }

    @Override
    public float contextualHallucinationStrength() { return (float) getActiveValue() * 1.2f; }

    @Override
    public float handTrembleStrength() { return (float) getActiveValue() * 0.3f; }

    @Override
    public float viewTrembleStrength() { return (float) getActiveValue() * 0.4f; }

    @Override
    public float viewWobblyness() { return (float) getActiveValue() * 0.003f; }

    @Override
    public float hungerSuppression() { return (float) getActiveValue() * 0.1f; }
}
