/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.config;

import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.entities.PSEntityList;
import ivorius.psychedelicraft.fluids.FluidAlcohol;
import ivorius.psychedelicraft.worldgen.PlantHabitat;
import net.minecraftforge.common.config.Configuration;

import java.util.HashMap;
import java.util.Map;

import static ivorius.psychedelicraft.Psychedelicraft.config;

/**
 * Created by lukas on 31.07.14.
 */
public class PSConfig
{
    public static final String CATEGORY_BALANCING = "balancing";
    public static final String CATEGORY_VISUAL = "visual";
    public static final String CATEGORY_AUDIO = "audio";

    private static final int MINUTE = 20 * 60;

    public static int randomTicksUntilRiftSpawn;
    public static boolean enableHarmonium;
    public static boolean enableRiftJars;

    public static boolean genJuniper;
    public static boolean genCannabis;
    public static boolean genHop;
    public static boolean genTobacco;
    public static boolean genCoffea;
    public static boolean genCoca;
    public static boolean genPeyote;
    public static boolean genBelladonna;
    public static boolean genJimsonweed;
    public static boolean genMorningGlory;
    public static int[] genDimensions;

    public static boolean dungeonChests;
    public static boolean villageChests;

    public static boolean farmerDrugDeals;
    public static boolean betterSleeping;
    public static boolean growthcraftGrapes;

    public static int dryingTableTickDuration;
    public static int ironDryingTableTickDuration;

    public static final Map<String, Boolean> drugBGM = new HashMap<>();

    public static final FluidAlcohol.TickInfo alcInfoWheatHop = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoWheat = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoCorn = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoPotato = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoRedGrapes = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoRice = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoJuniper = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoSugarCane = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoHoney = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoApple = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoPineapple = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoBanana = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoMilk = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoAgave = new FluidAlcohol.TickInfo();
    public static final FluidAlcohol.TickInfo alcInfoTomato = new FluidAlcohol.TickInfo();

    public static int slurryHardeningTime;

    public static boolean distortIncomingMessages;
    public static boolean distortOutgoingMessages;
    public static boolean logDistortOutgoingMessageFailures;

    public static void loadConfig(String configID)
    {
        if (configID == null || configID.equals(Configuration.CATEGORY_GENERAL))
        {
            config.getCategory(Configuration.CATEGORY_GENERAL).setRequiresMcRestart(true);
            PSEntityList.villagerDealerProfessionID = config.get(Configuration.CATEGORY_GENERAL, "villagerDealerProfessionID", 87, "Internal ID for the drug dealer villager. Enter a negative number to disable.").getInt();
        }

        if (configID == null || configID.equals(CATEGORY_BALANCING))
        {
            config.getCategory(CATEGORY_BALANCING).setRequiresMcRestart(true);
            randomTicksUntilRiftSpawn = config.get(CATEGORY_BALANCING, "randomTicksUntilRiftSpawn", MINUTE * 180, "Approximate number of ticks until a rift spawns. Enter a negative number to disable.").getInt();

            enableHarmonium = config.get(CATEGORY_BALANCING, "enableHarmonium", false, "Enable the Harmonium crafting recipe. Creative mode always includes Harmonium.").getBoolean();
            enableRiftJars = config.get(CATEGORY_BALANCING, "enableRiftJars", false, "Enable the rift jar crafting recipe. Creative mode always includes rift jars.").getBoolean();

            genJuniper = config.get(CATEGORY_BALANCING, "generateJuniper", true).getBoolean();
            genCannabis = config.get(CATEGORY_BALANCING, "generateCannabis", true).getBoolean();
            genHop = config.get(CATEGORY_BALANCING, "genHop", true).getBoolean();
            genTobacco = config.get(CATEGORY_BALANCING, "generateTobacco", true).getBoolean();
            genCoffea = config.get(CATEGORY_BALANCING, "generateCoffea", true).getBoolean();
            genCoca = config.get(CATEGORY_BALANCING, "generateCoca", true).getBoolean();
            genPeyote = config.get(CATEGORY_BALANCING, "generatePeyote", true, "Generate peyote and agave.").getBoolean();
            genBelladonna = config.get(CATEGORY_BALANCING, "generateBelladonna", true, "Generate belladonna patches.").getBoolean();
            genJimsonweed = config.get(CATEGORY_BALANCING, "generateJimsonweed", true, "Generate jimsonweed patches.").getBoolean();
            genMorningGlory = config.get(CATEGORY_BALANCING, "generateMorningGlory", true, "Generate morning glory patches.").getBoolean();
            for (PlantHabitat habitat : PlantHabitat.values())
                habitat.load(config, CATEGORY_BALANCING);
            genDimensions = config.get(CATEGORY_BALANCING, "generationDimensions", new int[]{0}, "Dimension IDs where plants and juniper trees generate.").getIntList();

            dungeonChests = config.get(CATEGORY_BALANCING, "dungeonChests", true).getBoolean();
            villageChests = config.get(CATEGORY_BALANCING, "villageChests", true).getBoolean();

            growthcraftGrapes = config.get(CATEGORY_BALANCING, "growthcraftGrapes", false,
                    "Use Growthcraft grapes for harvests, loot, trades and mashing when installed. Requires a restart.").getBoolean();
            betterSleeping = config.get(CATEGORY_BALANCING, "betterSleeping", true,
                    "Let stimulants affect fatigue when Better Sleeping is installed. Shared drinkware also enables alcohol drowsiness.").getBoolean();
            farmerDrugDeals = config.get(CATEGORY_BALANCING, "farmerDrugDeals", true).getBoolean();

            dryingTableTickDuration = config.get(CATEGORY_BALANCING, "dryingTableTickDuration", MINUTE * 16, "Time until plants in the drying table finish the drying process.").getInt();
            ironDryingTableTickDuration = config.get(CATEGORY_BALANCING, "ironDryingTableTickDuration", MINUTE * 12, "Time until plants in the iron drying table finish the drying process.").getInt();

            readTickInfo(alcInfoWheatHop, "wheatHop", MINUTE * 30, MINUTE * 60, MINUTE * 100, MINUTE * 30, config);
            readTickInfo(alcInfoWheat, "wheat", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoCorn, "corn", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoPotato, "potato", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoRedGrapes, "redGrapes", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoRice, "rice", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoJuniper, "juniper", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoSugarCane, "sugarCane", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoHoney, "honey", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoApple, "apple", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoPineapple, "pineapple", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoBanana, "banana", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoMilk, "milk", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);
            readTickInfo(alcInfoAgave, "agave", MINUTE * 30, MINUTE * 80, MINUTE * 40, MINUTE * 90, config);
            readTickInfo(alcInfoTomato, "tomato", MINUTE * 40, MINUTE * 40, MINUTE * 30, MINUTE * 30, config);

            slurryHardeningTime = config.get(CATEGORY_BALANCING, "slurryHardeningTime", MINUTE * 30, "Ticks until slurry separates into water and mud, or dirt if mud is unavailable.").getInt();

            distortOutgoingMessages = config.getBoolean("distortOutgoingMessages", CATEGORY_BALANCING, true, "Whether the mod should distort chat messages when drugs have been consumed ('slurred speech').");
            logDistortOutgoingMessageFailures = config.getBoolean("logDistortOutgoingMessageFailures", CATEGORY_BALANCING, true, "Whether to log a warning when an outgoing chat message cannot be distorted (e.g. when another mod replaces the chat component format).");
        }

        Psychedelicraft.proxy.loadConfig(configID);
    }

    public static void readTickInfo(FluidAlcohol.TickInfo tickInfo, String fluidName, int defaultFermentation, int defaultDistillation, int defaultMaturation, int defaultAcetification, Configuration config)
    {
        tickInfo.ticksPerFermentation = config.get(CATEGORY_BALANCING, fluidName + "_ticksPerFermentation", defaultFermentation, String.format("Time until %s wort ferments to the next step.", fluidName)).getInt();
        tickInfo.ticksPerDistillation = config.get(CATEGORY_BALANCING, fluidName + "_ticksPerDistillation", defaultDistillation, String.format("Time until %s distills to the next step.", fluidName)).getInt();
        tickInfo.ticksPerMaturation = config.get(CATEGORY_BALANCING, fluidName + "_ticksPerMaturation", defaultMaturation, String.format("Time until %s matures to the next step.", fluidName)).getInt();
        String result = "tomato".equals(fluidName) ? "ketchup" : "vinegar";
        tickInfo.ticksUntilAcetification = config.get(CATEGORY_BALANCING, fluidName + "_ticksUntilAcetification", defaultAcetification, String.format("Time until %s acetifies to form %s. Enter -1 to disable.", fluidName, result)).getInt();
    }

    public static void readHasBGM(String drugName, Configuration config)
    {
        drugBGM.put(drugName, config.get(CATEGORY_AUDIO, "bgm_" + drugName, false, "Indicates if the drug is supposed to have background music when active (refer to the wiki for instructions).").getBoolean());
    }

    public static boolean hasBGM(String drugName)
    {
        Boolean bool = drugBGM.get(drugName);
        return bool != null && bool;
    }
}
