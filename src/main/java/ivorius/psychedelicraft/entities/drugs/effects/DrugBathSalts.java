package ivorius.psychedelicraft.entities.drugs.effects;

import ivorius.ivtoolkit.math.IvMathHelper;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import ivorius.psychedelicraft.entities.drugs.DrugSideEffects;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;

import java.util.Random;

public class DrugBathSalts extends DrugSimple
{
    public DrugBathSalts(double decSpeed, double decSpeedPlus)
    {
        super(decSpeed, decSpeedPlus);
    }

    @Override
    public boolean tickSideEffects(EntityLivingBase entity, DrugProperties properties, float pulse, float volume)
    {
        Random random = entity.getRNG();
        if (entity.ticksExisted % 20 != 0 || random.nextFloat() >= (getActiveValue() - 0.8) * 0.051)
            return false;
        if (random.nextFloat() < 0.4f && properties.rollStroke(entity))
            return true;

        DamageSource source;
        if (random.nextBoolean())
            source = Psychedelicraft.heartFailure;
        else if (random.nextBoolean())
            source = Psychedelicraft.respiratoryFailure;
        else if (random.nextBoolean())
            source = DrugSideEffects.KIDNEY_FAILURE;
        else
            return false;
        DrugSideEffects.damage(entity, source, Integer.MAX_VALUE);
        return true;
    }

    @Override
    public void onWakeUp(EntityLivingBase entity, DrugProperties properties)
    {
        if (getActiveValue() > 0 && !entity.worldObj.isRemote)
        {
            if (entity.getRNG().nextBoolean())
                DrugSideEffects.damage(entity, entity.getRNG().nextFloat() < 0.002f
                        ? DrugSideEffects.KIDNEY_FAILURE : DrugSideEffects.IN_SLEEP, Integer.MAX_VALUE);
            else
                entity.addPotionEffect(new PotionEffect(Potion.confusion.id, 300, 0, false));
        }
        super.onWakeUp(entity, properties);
    }

    @Override
    public float randomJumpChance() { return IvMathHelper.zeroToOne((float) getActiveValue(), 0.6f, 1) * 0.03f; }

    @Override
    public float randomPunchChance() { return IvMathHelper.zeroToOne((float) getActiveValue(), 0.5f, 1) * 0.02f; }

    @Override
    public float colorHallucinationStrength() { return (float) getActiveValue() * 0.8f; }

    @Override
    public float movementHallucinationStrength() { return (float) getActiveValue(); }

    @Override
    public float bloomHallucinationStrength() { return (float) getActiveValue() * 0.12f; }

    @Override
    public float inversionHallucinationStrength()
    {
        float value = (float) getActiveValue();
        return Math.min(1.5f, value * value * 5.3f);
    }
}
