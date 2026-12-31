package ivorius.psychedelicraft.entities.drugs;

import ivorius.ivtoolkit.math.IvMathHelper;
import ivorius.psychedelicraft.client.Hallucinations;
import ivorius.psychedelicraft.network.HallucinationMessage.Type;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

import java.util.*;

/**
 * Created by lukas on 14.11.14.
 */
public class DrugHallucinationManager
{
    public static final int HALLUCATION_ENTITIES = 0;
    public static final int HALLUCATION_DESATURATION = 1;
    public static final int HALLUCATION_SUPER_SATURATION = 2;
    public static final int HALLUCATION_SLOW_COLOR_ROTATION = 3;
    public static final int HALLUCATION_QUICK_COLOR_ROTATION = 4;
    public static final int HALLUCATION_BIG_WAVES = 5;
    public static final int HALLUCATION_SMALL_WAVES = 6;
    public static final int HALLUCATION_WIGGLE_WAVES = 7;
    public static final int HALLUCATION_PULSES = 8;
    public static final int HALLUCATION_SURFACE_FRACTALS = 9;
    public static final int HALLUCATION_DISTANT_WORLD_DEFORMATION = 10;
    public static final int HALLUCATION_BLOOM = 11;
    public static final int HALLUCATION_COLOR_BLOOM = 12;
    public static final int HALLUCATION_COLOR_CONTRAST = 13;

    private final MindColor pulse = new MindColor(1.0f, 0.0f);
    private final MindColor bloom = new MindColor(1.37f, 2.094395f);
    private final MindColor contrast = new MindColor(0.79f, 4.18879f);

    /** Independent oscillators for each tint and each channel. All passes interpolate the same tick pair. */
    static final class MindColor
    {
        private final float rate;
        private final float phase;
        private final float[] previous = {1, 1, 1};
        private final float[] current = {1, 1, 1};
        private final float[] sampled = new float[3];
        private boolean initialized;

        MindColor(float rate, float phase)
        {
            this.rate = rate;
            this.phase = phase;
        }

        void update(int ticks)
        {
            updateChannel(0, ticks, 0.0012371f, 0.0017412f);
            updateChannel(1, ticks, 0.0011239f, 0.0019321f);
            updateChannel(2, ticks, 0.0011541f, 0.0018682f);
            initialized = true;
        }

        private void updateChannel(int index, int ticks, float frequency, float harmonic)
        {
            float offset = phase + index * 2.094395f;
            float target = 0.5f * (1 + MathHelper.sin(ticks * (frequency * rate) + offset) * 0.5f)
                    * (1 + MathHelper.sin(ticks * (harmonic * rate) + offset) * 0.5f);
            target = Math.min(1, target);
            previous[index] = initialized ? current[index] : target;
            current[index] = IvMathHelper.nearValue(previous[index], target, 0.002f, 0.002f);
        }

        float[] sample(float partialTicks)
        {
            float t = MathHelper.clamp_float(partialTicks, 0, 1);
            for (int i = 0; i < 3; i++)
                sampled[i] = previous[i] + t * (current[i] - previous[i]);
            return sampled;
        }
    }

    public static void mixColorsDynamic(float[] color, float[] colorBase, float alpha)
    {
        if (alpha > 0.0f)
        {
            float max = alpha + colorBase[3];
            colorBase[0] = (float) IvMathHelper.mix(colorBase[0], color[0], alpha / max);
            colorBase[1] = (float) IvMathHelper.mix(colorBase[1], color[1], alpha / max);
            colorBase[2] = (float) IvMathHelper.mix(colorBase[2], color[2], alpha / max);
            colorBase[3] = max;
        }
    }

    public static float randomColor(Random random, int ticksExisted, float base, float sway, float... speed)
    {
        for (float s : speed)
            base *= 1.0f + MathHelper.sin(ticksExisted * s) * sway;
        return base;
    }

    private static float randomColor(int ticksExisted, float base, float sway, float speed1, float speed2)
    {
        base *= 1.0f + MathHelper.sin(ticksExisted * speed1) * sway;
        base *= 1.0f + MathHelper.sin(ticksExisted * speed2) * sway;
        return base;
    }

    public final List<DrugHallucination> entities = new ArrayList<>();

    public final List<HallucinationType> hallucinationTypes = new ArrayList<>();
    public final List<Integer> activeHallucinations = new ArrayList<>();
    public final Map<Integer, Float> hallucinationValues = new HashMap<>();

    private boolean needsDecay;

    public DrugHallucinationManager()
    {
        HallucinationType colorHallucinationType = new HallucinationType()
        {
            @Override
            public float getDesiredValue(DrugProperties drugProperties)
            {
                float val = 0.0f;
                for (Drug drug : drugProperties.getAllDrugs())
                    val += drug.colorHallucinationStrength();
                return val;
            }
        };
        hallucinationTypes.add(colorHallucinationType);
        Collections.addAll(colorHallucinationType.hallucinations, HALLUCATION_DESATURATION, HALLUCATION_SUPER_SATURATION, HALLUCATION_SLOW_COLOR_ROTATION, HALLUCATION_QUICK_COLOR_ROTATION, HALLUCATION_PULSES, HALLUCATION_SURFACE_FRACTALS, HALLUCATION_BLOOM, HALLUCATION_COLOR_BLOOM, HALLUCATION_COLOR_CONTRAST);

        HallucinationType movementHallucinationType = new HallucinationType()
        {
            @Override
            public float getDesiredValue(DrugProperties drugProperties)
            {
                float val = 0.0f;
                for (Drug drug : drugProperties.getAllDrugs())
                    val += drug.movementHallucinationStrength();
                return val;
            }
        };
        hallucinationTypes.add(movementHallucinationType);
        Collections.addAll(movementHallucinationType.hallucinations, HALLUCATION_BIG_WAVES, HALLUCATION_SMALL_WAVES, HALLUCATION_WIGGLE_WAVES, HALLUCATION_DISTANT_WORLD_DEFORMATION);

        HallucinationType contextualHallucinationType = new HallucinationType()
        {
            @Override
            public float getDesiredValue(DrugProperties drugProperties)
            {
                float val = 0.0f;
                for (Drug drug : drugProperties.getAllDrugs())
                    val += drug.contextualHallucinationStrength();
                return val;
            }
        };
        hallucinationTypes.add(contextualHallucinationType);
        Collections.addAll(contextualHallucinationType.hallucinations, HALLUCATION_ENTITIES);

        hallucinationValues.put(HALLUCATION_ENTITIES, 0.0f);
        hallucinationValues.put(HALLUCATION_DESATURATION, 0.0f);
        hallucinationValues.put(HALLUCATION_SUPER_SATURATION, 0.0f);
        hallucinationValues.put(HALLUCATION_SLOW_COLOR_ROTATION, 0.0f);
        hallucinationValues.put(HALLUCATION_QUICK_COLOR_ROTATION, 0.0f);
        hallucinationValues.put(HALLUCATION_BIG_WAVES, 0.0f);
        hallucinationValues.put(HALLUCATION_SMALL_WAVES, 0.0f);
        hallucinationValues.put(HALLUCATION_WIGGLE_WAVES, 0.0f);
        hallucinationValues.put(HALLUCATION_PULSES, 0.0f);
        hallucinationValues.put(HALLUCATION_SURFACE_FRACTALS, 0.0f);
        hallucinationValues.put(HALLUCATION_DISTANT_WORLD_DEFORMATION, 0.0f);
        hallucinationValues.put(HALLUCATION_BLOOM, 0.0f);
        hallucinationValues.put(HALLUCATION_COLOR_BLOOM, 0.0f);
        hallucinationValues.put(HALLUCATION_COLOR_CONTRAST, 0.0f);
    }

    public void update(EntityLivingBase entity, DrugProperties drugProperties)
    {
        if (!drugProperties.hasActiveDrugs() && !needsDecay && entities.isEmpty() && activeHallucinations.isEmpty())
        {
            return;
        }

        Random random = entity.getRNG();

        updateEntities(entity, drugProperties, random);

        float totalHallucinationValue = 0.0f;
        for (HallucinationType type : hallucinationTypes)
        {
            float desiredValue = type.getDesiredValue(drugProperties);
            type.currentValue = IvMathHelper.nearValue(type.currentValue, desiredValue, 0.01f, 0.01f);
            totalHallucinationValue += type.currentValue;
        }

        int desiredHallucinations = MathHelper.floor_float(totalHallucinationValue * 8.0f + 0.9f);

        if (activeHallucinations.size() > 0)
        {
            while (random.nextFloat() < 1.0f / (20 * 60 * 5 / activeHallucinations.size()))
            {
                removeRandomHallucination(random);
                addRandomHallucination(random);
            }
        }

        while (activeHallucinations.size() > desiredHallucinations)
            removeRandomHallucination(random);
        while (activeHallucinations.size() < desiredHallucinations)
        {
            if (!addRandomHallucination(random))
                break;
        }

        boolean anyValueActive = false;
        for (Map.Entry<Integer, Float> entry : hallucinationValues.entrySet())
        {
            Integer hKey = entry.getKey();
            float val = entry.getValue();

            if (activeHallucinations.contains(hKey))
            {
                float desiredValue = randomColor(drugProperties.ticksExisted, getHallucinationMultiplier(hKey), 0.5f, 0.00121f, 0.0019318f);

                val = IvMathHelper.nearValue(val, desiredValue, 0.002f, 0.002f);
                entry.setValue(val);
            }
            else if (val != 0.0f)
            {
                val = IvMathHelper.nearValue(val, 0.0f, 0.002f, 0.002f);
                entry.setValue(val);
            }

            if (val != 0.0f)
            {
                anyValueActive = true;
            }
        }

        pulse.update(drugProperties.ticksExisted);
        bloom.update(drugProperties.ticksExisted);
        contrast.update(drugProperties.ticksExisted);

        needsDecay = totalHallucinationValue > 0.0f || anyValueActive || !entities.isEmpty() || !activeHallucinations.isEmpty();
    }

    public void updateEntities(EntityLivingBase entity, DrugProperties drugProperties, Random random)
    {
        float hallucinationChance = getHallucinationStrength(drugProperties, 1.0f) * 0.05f;
        if (hallucinationChance > 0.0f)
        {
            if (random.nextInt((int) (1F / hallucinationChance)) == 0)
            {
                if (entity instanceof EntityPlayer)
                {
                    addRandomEntityHallucination((EntityPlayer) entity, drugProperties, random);
                }
            }
        }

        if (!entities.isEmpty())
        {
            for (Iterator<DrugHallucination> iterator = entities.iterator(); iterator.hasNext(); )
            {
                DrugHallucination hallucination = iterator.next();
                hallucination.update();

                if (hallucination.isDead())
                    iterator.remove();
            }
        }
    }

    public void addRandomEntityHallucination(EntityPlayer player, DrugProperties drugProperties, Random random)
    {
        if (!player.worldObj.isRemote)
        {
            return;
        }

        if (entities.size() >= 64)
            return;
        if (getHallucinationStrength(drugProperties, 1) >= 0.8f && random.nextInt(5) == 0)
        {
            Hallucinations.show(player, random.nextBoolean() ? Type.HOSTILE_VILLAGERS : Type.FRIENDLY_ZOMBIES, null, false);
        }
        else if (getNumberOfHallucinations(DrugHallucinationRastaHead.class) == 0 && (random.nextFloat() < 0.1f && drugProperties.getDrugValue("Cannabis") > 0.4f))
        {
            entities.add(new DrugHallucinationRastaHead(player));
        }
        else
        {
            Hallucinations.show(player, random.nextBoolean() ? Type.MULTIPLE_ENTITY : Type.SINGLE_ENTITY, null, false);
        }
    }

    public int getNumberOfHallucinations(Class<? extends DrugHallucination> aClass)
    {
        int count = 0;
        for (DrugHallucination hallucination : entities)
        {
            if (aClass.isAssignableFrom(hallucination.getClass()))
                count++;
        }

        return count;
    }

    public void removeRandomHallucination(Random random)
    {
        activeHallucinations.remove(activeHallucinations.get(random.nextInt(activeHallucinations.size())));
    }

    public boolean addRandomHallucination(Random random)
    {
        float maxValue = 0.0f;
        int currentHallucination = -1;

        for (int hKey : hallucinationValues.keySet())
        {
            if (!activeHallucinations.contains(hKey))
            {
                float value = random.nextFloat() * getHallucinationMultiplier(hKey);

                if (value > maxValue)
                {
                    currentHallucination = hKey;
                    maxValue = value;
                }
            }
        }

        if (currentHallucination >= 0)
            activeHallucinations.add(currentHallucination);
        return currentHallucination >= 0;
    }

    public float getHallucinationMultiplier(int hallucination)
    {
        float value = 1.0f;
        for (int i = 0, n = hallucinationTypes.size(); i < n; i++)
        {
            HallucinationType type = hallucinationTypes.get(i);
            if (type.hallucinations.contains(hallucination))
                value *= IvMathHelper.zeroToOne(type.currentValue, 0.0f, 0.5f);
        }
        return value;
    }

    public void receiveChatMessage(EntityLivingBase entity, String message)
    {
        for (int i = 0, n = entities.size(); i < n; i++)
        {
            entities.get(i).receiveChatMessage(message, entity);
        }
    }

    public float getHallucinationStrength(DrugProperties drugProperties, float partialTicks)
    {
        if (!needsDecay)
            return 0.0f;
        return 0.4f * getHallucinationMultiplier(HALLUCATION_ENTITIES) * hallucinationValues.get(HALLUCATION_ENTITIES);
    }

    public float getDesaturation(DrugProperties drugProperties, float partialTicks)
    {
        float value = needsDecay ? getHallucinationMultiplier(HALLUCATION_DESATURATION) * hallucinationValues.get(HALLUCATION_DESATURATION) : 0.0f;
        if (drugProperties.hasActiveDrugs())
        {
            for (Drug drug : drugProperties.getAllDrugs())
                value += (1.0f - value) * drug.desaturationHallucinationStrength();
        }
        return value;
    }

    public float getColorIntensification(DrugProperties drugProperties, float partialTicks)
    {
        float value = needsDecay ? getHallucinationMultiplier(HALLUCATION_SUPER_SATURATION) * hallucinationValues.get(HALLUCATION_SUPER_SATURATION) : 0.0f;
        if (drugProperties.hasActiveDrugs())
        {
            for (Drug drug : drugProperties.getAllDrugs())
                value += (1.0f - value) * drug.superSaturationHallucinationStrength();
        }
        return value;
    }

    public float getSlowColorRotation(DrugProperties drugProperties, float partialTicks)
    {
        if (!needsDecay)
            return 0.0f;
        return getHallucinationMultiplier(HALLUCATION_SLOW_COLOR_ROTATION) * hallucinationValues.get(HALLUCATION_SLOW_COLOR_ROTATION);
    }

    public float getQuickColorRotation(DrugProperties drugProperties, float partialTicks)
    {
        if (!needsDecay)
            return 0.0f;
        return getHallucinationMultiplier(HALLUCATION_QUICK_COLOR_ROTATION) * hallucinationValues.get(HALLUCATION_QUICK_COLOR_ROTATION);
    }

    public float getBigWaveStrength(DrugProperties drugProperties, float partialTicks)
    {
        if (!needsDecay)
            return 0.0f;
        return 0.6f * getHallucinationMultiplier(HALLUCATION_BIG_WAVES) * hallucinationValues.get(HALLUCATION_BIG_WAVES);
    }

    public float getSmallWaveStrength(DrugProperties drugProperties, float partialTicks)
    {
        if (!needsDecay)
            return 0.0f;
        return 0.5f * getHallucinationMultiplier(HALLUCATION_SMALL_WAVES) * hallucinationValues.get(HALLUCATION_SMALL_WAVES);
    }

    public float getWiggleWaveStrength(DrugProperties drugProperties, float partialTicks)
    {
        if (!needsDecay)
            return 0.0f;
        return 0.7f * getHallucinationMultiplier(HALLUCATION_WIGGLE_WAVES) * hallucinationValues.get(HALLUCATION_WIGGLE_WAVES);
    }

    public float getSurfaceFractalStrength(DrugProperties drugProperties, float partialTicks)
    {
        if (!needsDecay)
            return 0.0f;
        return getHallucinationMultiplier(HALLUCATION_SURFACE_FRACTALS) * hallucinationValues.get(HALLUCATION_SURFACE_FRACTALS);
    }

    public float getDistantWorldDeformationStrength(DrugProperties drugProperties, float partialTicks)
    {
        if (!needsDecay)
            return 0.0f;
        return getHallucinationMultiplier(HALLUCATION_DISTANT_WORLD_DEFORMATION) * hallucinationValues.get(HALLUCATION_DISTANT_WORLD_DEFORMATION);
    }

    public void applyPulseColor(DrugProperties drugProperties, float[] pulseColor, float partialTicks)
    {
        float val = needsDecay ? getHallucinationMultiplier(HALLUCATION_PULSES) * hallucinationValues.get(HALLUCATION_PULSES) : 0.0f;
        System.arraycopy(pulse.sample(partialTicks), 0, pulseColor, 0, 3);
        pulseColor[3] = IvMathHelper.clamp(0.0f, val, 1.0f);
    }

    public void applyColorBloom(DrugProperties drugProperties, float[] bloomColor, float partialTicks)
    {
        if (drugProperties.hasActiveDrugs())
        {
            for (Drug drug : drugProperties.getAllDrugs())
                drug.applyColorBloom(bloomColor);
        }

        if (needsDecay)
        {
            float val = 1.5f * getHallucinationMultiplier(HALLUCATION_COLOR_BLOOM) * hallucinationValues.get(HALLUCATION_COLOR_BLOOM);
            mixColorsDynamic(bloom.sample(partialTicks), bloomColor, IvMathHelper.clamp(0.0f, val, 1.5f));
        }
    }

    public void applyContrastColorization(DrugProperties drugProperties, float[] contrastColor, float partialTicks)
    {
        if (drugProperties.hasActiveDrugs())
        {
            for (Drug drug : drugProperties.getAllDrugs())
                drug.applyContrastColorization(contrastColor);
        }

        if (needsDecay)
        {
            float val = getHallucinationMultiplier(HALLUCATION_COLOR_CONTRAST) * hallucinationValues.get(HALLUCATION_COLOR_CONTRAST);
            mixColorsDynamic(contrast.sample(partialTicks), contrastColor, IvMathHelper.clamp(0.0f, val, 0.8f));
        }
    }

    public float getBloom(DrugProperties drugProperties, float partialTicks)
    {
        float value = needsDecay ? getHallucinationMultiplier(HALLUCATION_BLOOM) * hallucinationValues.get(HALLUCATION_BLOOM) : 0.0f;
        if (drugProperties.hasActiveDrugs())
        {
            for (Drug drug : drugProperties.getAllDrugs())
                value += drug.bloomHallucinationStrength();
        }
        return value;
    }

    public float getInversion(DrugProperties properties)
    {
        if (!properties.hasActiveDrugs())
            return 0;

        float value = 0;
        for (Drug drug : properties.getAllDrugs())
            value += drug.inversionHallucinationStrength();
        return MathHelper.clamp_float(value, 0, 1.5f);
    }

    public float getMotionBlur(DrugProperties drugProperties, float partialTicks)
    {
        if (!drugProperties.hasActiveDrugs())
            return 0.0f;

        float value = 0.0f;
        for (Drug drug : drugProperties.getAllDrugs())
            value += (1.0f - value) * MathHelper.clamp_float(drug.motionBlur(), 0, 1);
        return value;
    }

    public static abstract class HallucinationType
    {
        public final List<Integer> hallucinations = new ArrayList<>();
        public float currentValue;

        public abstract float getDesiredValue(DrugProperties drugProperties);
    }
}
