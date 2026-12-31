package ivorius.psychedelicraft.entities.drugs.effects;

import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;

public class DrugSleepDeprivation extends DrugSimple
{
    private static final double PER_TICK = 1.0 / (24000 * 3 * 3);
    private float storedEnergy;

    public DrugSleepDeprivation()
    {
        super(1, 0);
    }

    static boolean enabled(EntityLivingBase entity)
    {
        return entity.worldObj.getGameRules().getGameRuleBooleanValue("doSleepDeprivation");
    }

    @Override
    public void update(EntityLivingBase entity, DrugProperties properties)
    {
        // 1.7.10 does not sync custom game rules. Only the server accrues fatigue.
        if (!locked && !entity.worldObj.isRemote)
        {
            boolean accumulate = enabled(entity);
            if (accumulate || effect > 0 || effectActive > 0 || storedEnergy > 0)
            {
                float stimulant = properties.getDrugValue("Caffeine") + 3 * properties.getDrugValue("Cocaine");
                float target = accumulate ? Math.min(1, stimulant * 10) : 0;
                storedEnergy += Math.max(-0.02f, Math.min(0.02f, target - storedEnergy));
                boolean clear = !accumulate || stimulant > 0.1f;
                if ((clear && effect > 0) || (properties.ticksExisted % 200 == 0 && effect < 1))
                    properties.hasChanges = true;
                effect = clear ? 0 : effect + PER_TICK;
            }
        }
        super.update(entity, properties);
    }

    @Override
    public double getActiveValue()
    {
        return Math.max(0, effectActive - storedEnergy);
    }

    @Override
    public void reset(EntityLivingBase entity, DrugProperties properties)
    {
        super.reset(entity, properties);
        if (!locked)
        {
            storedEnergy = 0;
            setActiveValue(0);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag)
    {
        super.readFromNBT(tag);
        storedEnergy = tag.getFloat("storedEnergy");
    }

    @Override
    public void writeToNBT(NBTTagCompound tag)
    {
        super.writeToNBT(tag);
        tag.setFloat("storedEnergy", storedEnergy);
    }

    @Override
    public float movementHallucinationStrength() { return Math.max(0, drowsiness() - 0.8f) * 3; }

    @Override
    public float contextualHallucinationStrength() { return Math.max(0, drowsiness() - 0.8f) * 4; }

    @Override
    public float soundVolumeModifier() { return 1 + desaturationHallucinationStrength(); }

    @Override
    public float desaturationHallucinationStrength() { return Math.max(0, drowsiness() - 0.5f) * 2; }

    @Override
    public float drowsiness() { return (float) getActiveValue(); }

    @Override
    public float motionBlur() { return Math.max(0, drowsiness() - 0.6f) * 3; }

    @Override
    public float digSpeedModifier() { return 1 - Math.max(0, drowsiness() * 0.9f - 0.4f); }

    @Override
    public float speedModifier() { return digSpeedModifier(); }
}
