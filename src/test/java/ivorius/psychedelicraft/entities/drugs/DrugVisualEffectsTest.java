package ivorius.psychedelicraft.entities.drugs;

import ivorius.psychedelicraft.entities.drugs.effects.DrugBathSalts;
import ivorius.psychedelicraft.entities.drugs.effects.DrugHarmonium;
import net.minecraft.entity.passive.EntityPig;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class DrugVisualEffectsTest
{
    @Test
    public void tintsUseSeparateInterpolatedColoursAndStackWithHarmonium()
    {
        EntityPig pig = new EntityPig(null);
        DrugProperties properties = new DrugProperties(pig);
        DrugBathSalts salts = new DrugBathSalts(1, 0);
        salts.setActiveValue(1);
        properties.addDrug("BathSalts", salts);
        DrugHallucinationManager manager = properties.hallucinationManager;
        manager.update(pig, properties);
        properties.ticksExisted++;
        manager.update(pig, properties);
        manager.hallucinationTypes.get(0).currentValue = 1;
        manager.hallucinationValues.put(DrugHallucinationManager.HALLUCATION_PULSES, 1f);
        manager.hallucinationValues.put(DrugHallucinationManager.HALLUCATION_COLOR_BLOOM, 1f);
        manager.hallucinationValues.put(DrugHallucinationManager.HALLUCATION_COLOR_CONTRAST, 1f);

        float[] start = new float[4];
        float[] mid = new float[4];
        float[] end = new float[4];
        manager.applyPulseColor(properties, start, 0);
        manager.applyPulseColor(properties, mid, 0.5f);
        manager.applyPulseColor(properties, end, 1);
        assertFalse(Arrays.equals(start, end));
        for (int i = 0; i < 3; i++)
            assertEquals((start[i] + end[i]) / 2, mid[i], 0.00001f);

        float[] bloom = new float[4];
        float[] contrast = new float[4];
        manager.applyColorBloom(properties, bloom, 0.5f);
        manager.applyContrastColorization(properties, contrast, 0.5f);
        assertNotEquals(mid[0], bloom[0], 0.01f);
        assertNotEquals(mid[0], contrast[0], 0.01f);
        assertNotEquals(bloom[0], contrast[0], 0.01f);

        DrugHarmonium harmonium = new DrugHarmonium(1, 0);
        harmonium.setActiveValue(0.5);
        properties.addDrug("Harmonium", harmonium);
        float[] combined = new float[4];
        manager.applyColorBloom(properties, combined, 0.5f);
        assertEquals(3, combined[3], 0.00001f);
        assertEquals((1 + bloom[0]) / 2, combined[0], 0.00001f);
        assertEquals(1.5f, manager.getInversion(properties), 0);
        properties.cureAll(pig);
        assertEquals(0, manager.getInversion(properties), 0);
    }
}
