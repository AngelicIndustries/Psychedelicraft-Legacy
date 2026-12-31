package ivorius.psychedelicraft.entities.drugs.effects;

import ivorius.ivtoolkit.math.IvMathHelper;
import ivorius.psychedelicraft.entities.drugs.Drug;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

public class DrugLsd extends DrugSimple
{
    public DrugLsd(double decSpeed, double decSpeedPlus)
    {
        super(decSpeed, decSpeedPlus);
    }

    @Override
    public boolean tickSideEffects(EntityLivingBase entity, DrugProperties properties, float pulse, float volume)
    {
        if (getActiveValue() >= 0.99)
        {
            Drug caffeine = properties.getDrug("Caffeine");
            if (caffeine.getActiveValue() > 0)
            {
                properties.addToDrug("Caffeine", -0.5);
                if (!locked)
                    effect /= 2;
            }
            else if (entity.getRNG().nextInt(1000) == 0)
                return properties.rollStroke(entity);
        }
        return false;
    }

    @Override
    public float handTrembleStrength() { return IvMathHelper.zeroToOne((float) getActiveValue(), 0.6f, 1); }

    @Override
    public float viewTrembleStrength() { return IvMathHelper.zeroToOne((float) getActiveValue(), 0.8f, 1); }

    @Override
    public float speedModifier() { return 1 + (float) getActiveValue() * 0.1f; }

    @Override
    public float digSpeedModifier() { return speedModifier(); }

    @Override
    public float soundVolumeModifier()
    {
        return 1 + (float) getActiveValue() * 1.75f * (MathHelper.clamp_int(ticksActive, 50, 250) - 50) / 200;
    }

    @Override
    public float colorHallucinationStrength() { return Math.max(0, (float) getActiveValue() - 0.6f) * 0.8f; }

    @Override
    public float movementHallucinationStrength() { return Math.max(0, (float) getActiveValue() - 0.6f) * 0.9f; }

    @Override
    public float bloomHallucinationStrength() { return (float) getActiveValue() * 0.12f; }

    @Override
    public float superSaturationHallucinationStrength() { return (float) getActiveValue() * 0.8f; }

    @Override
    public float hungerSuppression() { return (float) getActiveValue() * 0.2f; }

    @Override
    public float weightlessness() { return viewTrembleStrength(); }

    @Override
    public float shatteringWaves() { return (float) getActiveValue() * 0.006f; }

    @Override
    public float bubblingWaves()
    {
        return bubblingWaves(ticksActive);
    }

    public float bubblingWaves(float ticks)
    {
        float value = (float) getActiveValue();
        float waves = Math.abs(MathHelper.sin(ticks / 30f)) + Math.abs(MathHelper.cos((ticks + 15) / 30f));
        return value * 0.1f + waves * 0.02f * IvMathHelper.zeroToOne(value, 0, 0.3f);
    }

    @Override
    public float rainbowWaves() { return (float) getActiveValue(); }
}
