package ivorius.psychedelicraft.entities.drugs;

import ivorius.psychedelicraft.entities.drugs.effects.DrugCannabis;
import ivorius.psychedelicraft.entities.drugs.effects.DrugRedShrooms;
import net.minecraft.entity.passive.EntityPig;
import org.junit.Test;

import static org.junit.Assert.*;

public class DrugActivityTest {
    @Test
    public void hallucinationsStartFromIdleAndRestartAfterDecay() {
        EntityPig entity = new EntityPig(null);
        entity.getRNG().setSeed(123);
        DrugProperties properties = new DrugProperties(entity);
        DrugHallucinationManager manager = properties.hallucinationManager;
        DrugRedShrooms shrooms = new DrugRedShrooms(1, 0.0002);
        properties.addDrug("RedShrooms", shrooms);

        manager.update(entity, properties);
        assertTrue(manager.activeHallucinations.isEmpty());

        for (int dose = 0; dose < 2; dose++) {
            properties.setDrugValue("RedShrooms", 1);
            for (int tick = 0; tick < 100; tick++) {
                shrooms.update(entity, properties);
                manager.update(entity, properties);
                properties.ticksExisted++;
            }
            assertFalse(manager.activeHallucinations.isEmpty());

            shrooms.setActiveValue(0);
            properties.wakeUp(entity);
            assertFalse(properties.hasActiveDrugs());
            for (int tick = 0; tick < 600; tick++) {
                manager.update(entity, properties);
                properties.ticksExisted++;
            }
            assertTrue(manager.activeHallucinations.isEmpty());
            for (float value : manager.hallucinationValues.values())
                assertEquals(0.0f, value, 0.0f);
        }
    }

    @Test
    public void wakingUpPreservesLockedDrugModifiersImmediately() {
        DrugProperties properties = new DrugProperties(null);
        DrugCannabis cannabis = new DrugCannabis(1, 0.0002);
        cannabis.setDesiredValue(0.8);
        cannabis.setActiveValue(0.8);
        cannabis.setLocked(true);
        properties.addDrug("Cannabis", cannabis);

        properties.wakeUp(null);

        assertTrue(properties.hasActiveDrugs());
        assertEquals(0.6f, properties.getSpeedModifier(null), 0.00001f);
    }
}
