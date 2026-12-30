/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.client.rendering;

import ivorius.psychedelicraft.entities.drugs.Drug;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import net.minecraft.util.MathHelper;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Random;

/**
 * Created by lukas on 25.02.14.
 */
@ParametersAreNonnullByDefault
public class DrugEffectInterpreter
{
    public static float getSmoothVision(DrugProperties drugProperties)
    {
        if (!drugProperties.hasActiveDrugs())
            return 1.0f;

        float smoothVision = 0.0f;
        for (Drug drug : drugProperties.getAllDrugs())
            smoothVision += drug.headMotionInertness();
        return  1.0f / (1.0f + smoothVision);
    }

    public static float getCameraShiftY(DrugProperties drugProperties, float ticks)
    {
        if (!drugProperties.hasActiveDrugs())
            return 0.0f;

        float amplitude = 0.0f;

        for (Drug drug : drugProperties.getAllDrugs())
            amplitude += (1.0f - amplitude) * drug.viewTrembleStrength();

        if (amplitude > 0.0f)
            return MathHelper.sin(ticks / 3.0f) * MathHelper.sin(ticks / 3.0f) * amplitude * 0.1f;

        return 0.0f;
    }

    private static final Random shiftRandom = new Random();

    public static float getCameraShiftX(DrugProperties drugProperties, float ticks)
    {
        if (!drugProperties.hasActiveDrugs())
            return 0.0f;

        float amplitude = 0.0f;

        for (Drug drug : drugProperties.getAllDrugs())
            amplitude += (1.0f - amplitude) * drug.viewTrembleStrength();

        if (amplitude > 0.0f)
        {
            shiftRandom.setSeed((long) (ticks * 1000.0f));
            return (shiftRandom.nextFloat() - 0.5f) * 0.05f * amplitude;
        }

        return 0.0f;
    }

    public static float getHandShiftY(DrugProperties drugProperties, float ticks)
    {
        return getCameraShiftY(drugProperties, ticks) * 0.3f;
    }

    public static float getHandShiftX(DrugProperties drugProperties, float ticks)
    {
        if (!drugProperties.hasActiveDrugs())
            return 0.0f;

        float amplitude = 0.0f;

        for (Drug drug : drugProperties.getAllDrugs())
            amplitude += (1.0f - amplitude) * drug.handTrembleStrength();

        if (amplitude > 0.0f)
        {
            shiftRandom.setSeed((long) (ticks * 1000.0f));
            return (shiftRandom.nextFloat() - 0.5f) * 0.015f * amplitude;
        }

        return 0.0f;
    }
}
