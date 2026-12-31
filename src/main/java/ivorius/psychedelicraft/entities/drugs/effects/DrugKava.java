package ivorius.psychedelicraft.entities.drugs.effects;

import ivorius.ivtoolkit.math.IvMathHelper;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import ivorius.psychedelicraft.entities.drugs.DrugSideEffects;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

import java.util.Random;

public class DrugKava extends DrugSimple
{
    public DrugKava(double decSpeed, double decSpeedPlus)
    {
        super(decSpeed, decSpeedPlus);
    }

    @Override
    public void update(EntityLivingBase entity, DrugProperties properties)
    {
        super.update(entity, properties);
        if (!entity.worldObj.isRemote || getActiveValue() <= 0)
            return;

        double motion = Math.min(getActiveValue(), 0.8);
        float angle = entity.ticksExisted * (float) Math.PI;
        Random random = entity.getRNG();
        DrugAlcohol.rotateEntityPitch(entity, MathHelper.sin(angle / 600) / 2 * motion * (random.nextFloat() + 0.5));
        DrugAlcohol.rotateEntityYaw(entity, MathHelper.cos(angle / 500) / 1.3 * motion * (random.nextFloat() + 0.5));
        DrugAlcohol.rotateEntityPitch(entity, MathHelper.sin(angle / 180) / 3 * motion * (random.nextFloat() + 0.5));
        DrugAlcohol.rotateEntityYaw(entity, MathHelper.cos(angle / 150) / 2 * motion * (random.nextFloat() + 0.5));
    }

    @Override
    public boolean tickSideEffects(EntityLivingBase entity, DrugProperties properties, float pulse, float volume)
    {
        double value = getActiveValue();
        if (ticksActive > 100 && ticksActive % 20 == 0 && entity.getRNG().nextFloat() < (value - 1.3) * 2)
        {
            DrugSideEffects.damage(entity, Psychedelicraft.heartFailure, (int) ((value - 0.9) * 50 + 4));
            return true;
        }
        return false;
    }

    private float onset() { return MathHelper.clamp_float((ticksActive - 50) / 200f, 0, 1); }

    @Override
    public float heartbeatVolume() { return IvMathHelper.zeroToOne((float) getActiveValue(), 0.4f, 1) * 1.2f * onset(); }

    @Override
    public float desaturationHallucinationStrength() { return (float) getActiveValue() * 0.75f * onset(); }

    @Override
    public float viewWobblyness() { return (float) getActiveValue() * 0.5f; }

    @Override
    public float drowsiness() { return (float) getActiveValue() * 0.4f; }

    @Override
    public float soundVolumeModifier() { return Math.max(0, 1 - (float) getActiveValue()); }

    @Override
    public float speedModifier() { return Math.max(0, 1 - (float) getActiveValue() * 0.2f); }

    @Override
    public float digSpeedModifier() { return speedModifier(); }
}
