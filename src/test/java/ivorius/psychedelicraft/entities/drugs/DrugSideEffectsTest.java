package ivorius.psychedelicraft.entities.drugs;

import ivorius.psychedelicraft.entities.drugs.effects.DrugSimple;
import ivorius.psychedelicraft.entities.drugs.effects.DrugSleepDeprivation;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class DrugSideEffectsTest
{
    private static DrugProperties properties()
    {
        DrugProperties properties = new DrugProperties(null);
        List<Pair<String, Drug>> drugs = new ArrayList<>();
        new DrugFactoryPsychedelicraft().createDrugs(null, drugs);
        for (Pair<String, Drug> pair : drugs)
            properties.addDrug(pair.getKey(), pair.getValue());
        return properties;
    }

    private static void activate(DrugProperties properties, String name, double level)
    {
        properties.setDrugValue(name, level);
        ((DrugSimple) properties.getDrug(name)).setActiveValue(level);
    }

    @Test
    public void morphineReducesPulseAndOrdinaryDamage()
    {
        DrugProperties properties = properties();
        activate(properties, "Morphine", 0.75);
        assertTrue(1 + properties.getDrug("Morphine").heartbeatSpeed() <= 0.5f);
        EntityPig pig = new EntityPig(null);
        pig.registerExtendedProperties(DrugProperties.EEP_KEY, properties);
        DrugSideEffects handler = new DrugSideEffects();
        LivingHurtEvent hit = new LivingHurtEvent(pig, DamageSource.fall, 10);
        handler.onHurt(hit);
        assertEquals(5.5f, hit.ammount, 0.0001f);
        LivingHurtEvent voidDamage = new LivingHurtEvent(pig, DamageSource.outOfWorld, 10);
        handler.onHurt(voidDamage);
        assertEquals(10, voidDamage.ammount, 0);
    }

    @Test
    public void cardiacRiskSurvivesReloadAndCureRespectsLocks()
    {
        DrugProperties properties = properties();
        activate(properties, "BathSalts", 0.8);
        activate(properties, "Atropine", 0.3);
        properties.getDrug("Atropine").setLocked(true);
        for (int i = 0; i < 1000; i++)
            properties.increaseCardiacArrest();
        DrugProperties restored = properties();
        restored.readFromNBT(properties.createNBTTagCompound(), false);
        assertEquals(0.875f, restored.getSpeedModifier(null), 0.0001f);
        assertEquals(1.5f, restored.getDrug("BathSalts").inversionHallucinationStrength(), 0);
        restored.cureAll(null);
        assertEquals(0, restored.getCardiacArrestProgress(), 0);
        assertEquals(0, restored.getDrugValue("BathSalts"), 0);
        assertEquals(0.3f, restored.getDrugValue("Atropine"), 0);
        assertTrue(restored.hasActiveDrugs());
    }

    @Test
    public void fatigueSavesItsUnmaskedLevelAndClearsOnWakeUp()
    {
        DrugSleepDeprivation fatigue = new DrugSleepDeprivation();
        NBTTagCompound state = new NBTTagCompound();
        state.setDouble("effectActive", 0.75);
        state.setFloat("storedEnergy", 0.25f);
        fatigue.readFromNBT(state);
        assertEquals(0.5f, fatigue.drowsiness(), 0);
        NBTTagCompound copy = new NBTTagCompound();
        fatigue.writeToNBT(copy);
        fatigue.readFromNBT(copy);
        assertEquals(0.5f, fatigue.drowsiness(), 0);
        fatigue.onWakeUp(null, null);
        assertEquals(0, fatigue.drowsiness(), 0);
        fatigue.setActiveValue(0.25);
        assertEquals(0.25f, fatigue.drowsiness(), 0);
    }
}
