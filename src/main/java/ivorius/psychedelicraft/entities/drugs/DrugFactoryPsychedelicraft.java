/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.entities.drugs;

import ivorius.psychedelicraft.entities.drugs.effects.*;
import net.minecraft.entity.EntityLivingBase;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Collections;
import java.util.List;

/**
 * Created by lukas on 01.11.14.
 */
public class DrugFactoryPsychedelicraft implements DrugFactory
{
    @Override
    public void createDrugs(EntityLivingBase entity, List<Pair<String, Drug>> drugs)
    {
        addDrug("Alcohol", new DrugAlcohol(1, 0.0002d), drugs);
        addDrug("Cannabis", new DrugCannabis(1, 0.0002d), drugs);
        addDrug("BrownShrooms", new DrugBrownShrooms(1, 0.0002d), drugs);
        addDrug("RedShrooms", new DrugRedShrooms(1, 0.0002d), drugs);
        addDrug("Tobacco", new DrugTobacco(1, 0.003d), drugs);
        addDrug("Cocaine", new DrugCocaine(1, 0.0003d), drugs);
        addDrug("Caffeine", new DrugCaffeine(1, 0.0002d), drugs);
        addDrug("Sugar", new DrugSugar(1, 0.0002d), drugs);
        addDrug("BathSalts", new DrugBathSalts(1, 0.00012d), drugs);
        addDrug("SleepDeprivation", new DrugSleepDeprivation(), drugs);
        addDrug("Lsd", new DrugLsd(1, 0.0003d), drugs);
        addDrug("Atropine", new DrugAtropine(1, 0.0003d), drugs);
        addDrug("Morphine", new DrugMorphine(1, 0.0003d, false), drugs);
        addDrug("Methamphetamine", new DrugMorphine(1, 0.0003d, true), drugs);
        addDrug("Warmth", new DrugWarmth(1, 0.004d), drugs);
        addDrug("Peyote", new DrugPeyote(1, 0.0002d), drugs);
        addDrug("Zero", new DrugZero(1, 0.0001d), drugs);
        addDrug("Power", new DrugPower(0.95, 0.0001d), drugs);
        addDrug("Harmonium", new DrugHarmonium(1, 0.0003d), drugs);
        addDrug("Kava", new DrugKava(1, 0.0002d), drugs);
    }

    @Override
    public void addManagedDrugNames(List<String> drugNames)
    {
        Collections.addAll(drugNames, "Alcohol", "Cannabis", "BrownShrooms", "RedShrooms",
                "Tobacco", "Cocaine", "Caffeine", "Sugar", "BathSalts", "SleepDeprivation",
                "Lsd", "Atropine", "Morphine", "Methamphetamine", "Warmth", "Peyote", "Zero", "Power", "Harmonium", "Kava");
    }

    public void addDrug(String key, Drug drug, List<Pair<String, Drug>> drugs)
    {
        drugs.add(new ImmutablePair<>(key, drug));
    }
}
