/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.worldgen;

import ivorius.psychedelicraft.mods.GrowthcraftGrapes;
import ivorius.psychedelicraft.blocks.HerbPlants;
import ivorius.psychedelicraft.config.PSConfig;
import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.items.Drinkware;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import static cpw.mods.fml.common.registry.GameRegistry.registerWorldGenerator;
import static ivorius.psychedelicraft.blocks.PSBlocks.*;
import static ivorius.psychedelicraft.items.PSItems.*;
import static ivorius.psychedelicraft.worldgen.PlantHabitat.*;
import static net.minecraftforge.common.ChestGenHooks.*;

/**
 * Created by lukas on 25.04.14.
 */
public class PSWorldGen
{
    private static void registerWildPlant(PlantHabitat habitat, Block plant, int maxAge)
    {
        registerWorldGenerator(new GeneratorGeneric(habitat, new WorldGenWildPatch(habitat, plant, maxAge)), 10);
    }

    public static void initWorldGen()
    {
        if (PSConfig.genJuniper)
            registerWorldGenerator(new GeneratorGeneric(JUNIPER, new WorldGenJuniperTrees(false)), 10);
        if (PSConfig.genCannabis)
            registerWorldGenerator(new GeneratorGeneric(CANNABIS, new WorldGenTilledPatch(false, false, cannabisPlant, CANNABIS)), 10);
        if (PSConfig.genHop)
            registerWorldGenerator(new GeneratorGeneric(HOP, new WorldGenTilledPatch(false, false, hopPlant, HOP)), 10);
        if (PSConfig.genTobacco)
            registerWorldGenerator(new GeneratorGeneric(TOBACCO, new WorldGenTilledPatch(false, false, tobaccoPlant, TOBACCO)), 10);
        if (PSConfig.genCoffea)
            registerWorldGenerator(new GeneratorGeneric(COFFEA, new WorldGenTilledPatch(false, false, coffea, COFFEA)), 10);
        if (PSConfig.genCoca)
            registerWorldGenerator(new GeneratorGeneric(COCA, new WorldGenTilledPatch(false, true, cocaPlant, COCA)), 10);

        if (PSConfig.genPeyote)
        {
            registerWorldGenerator(new GeneratorGeneric(PEYOTE, new WorldGenPeyote(false)), 10);
            registerWorldGenerator(new GeneratorGeneric(AGAVE, new WorldGenAgave()), 10);
        }
        if (PSConfig.genBelladonna)
            registerWildPlant(BELLADONNA, HerbPlants.belladonna, 7);
        if (PSConfig.genJimsonweed)
            registerWildPlant(JIMSONWEED, HerbPlants.jimsonweed, 7);
        if (PSConfig.genMorningGlory)
            registerWildPlant(MORNING_GLORY, HerbPlants.morningGlory, 4);

        if (PSConfig.dungeonChests)
        {
            addItem(DUNGEON_CHEST, new WeightedRandomChestContent(GrowthcraftGrapes.fruit(), 0, 1, 8, 10));
            addItem(DUNGEON_CHEST, new WeightedRandomChestContent(Drinkware.shared() ? net.minecraft.init.Items.glass_bottle : glassChalice, 0, 1, 4, 5));
            addItem(DUNGEON_CHEST, new WeightedRandomChestContent(woodenMug, 0, 1, 16, 5));
            addItem(DUNGEON_CHEST, new WeightedRandomChestContent(juniperBerries, 0, 1, 8, 10));
            addItem(DUNGEON_CHEST, new WeightedRandomChestContent(driedTobacco, 0, 1, 16, 5));

            addItem(MINESHAFT_CORRIDOR, new WeightedRandomChestContent(GrowthcraftGrapes.fruit(), 0, 1, 8, 10));
            addItem(MINESHAFT_CORRIDOR, new WeightedRandomChestContent(woodenMug, 0, 1, 16, 5));
            addItem(MINESHAFT_CORRIDOR, new WeightedRandomChestContent(juniperBerries, 0, 1, 8, 10));
            addItem(MINESHAFT_CORRIDOR, new WeightedRandomChestContent(driedTobacco, 0, 1, 16, 5));
            addItem(MINESHAFT_CORRIDOR, new WeightedRandomChestContent(pipe, 0, 1, 1, 3));
            addItem(MINESHAFT_CORRIDOR, new WeightedRandomChestContent(cigarette, 0, 1, 8, 5));
        }

        if (PSConfig.villageChests)
        {
            addItem(VILLAGE_BLACKSMITH, new WeightedRandomChestContent(GrowthcraftGrapes.fruit(), 0, 1, 8, 10));
            addItem(VILLAGE_BLACKSMITH, new WeightedRandomChestContent(juniperBerries, 0, 1, 8, 10));
            addItem(VILLAGE_BLACKSMITH, new WeightedRandomChestContent(woodenMug, 0, 1, 16, 5));
            addItem(VILLAGE_BLACKSMITH, new WeightedRandomChestContent(cigarette, 0, 1, 16, 1));
            addItem(VILLAGE_BLACKSMITH, new WeightedRandomChestContent(cigar, 0, 1, 1, 1));
            addItem(VILLAGE_BLACKSMITH, new WeightedRandomChestContent(joint, 0, 1, 1, 1));

            ItemStack coffeeStack = filled(woodenMug, PSFluids.coffee);
            addItem(VILLAGE_BLACKSMITH, new WeightedRandomChestContent(coffeeStack, 1, 4, 1));

            ItemStack peyoteStack = Drinkware.shared() ? Drinkware.sample(new FluidStack(PSFluids.peyoteJuice, Drinkware.BOTTLE_VOLUME)) : filled(stoneCup, PSFluids.peyoteJuice);
            addItem(VILLAGE_BLACKSMITH, new WeightedRandomChestContent(peyoteStack, 1, 1, 1));

            ItemStack cocaineStack = filled(syringe, PSFluids.cocaineFluid);
            addItem(VILLAGE_BLACKSMITH, new WeightedRandomChestContent(cocaineStack, 1, 1, 1));

            ItemStack caffeineStack = filled(syringe, PSFluids.caffeineFluid);
            addItem(VILLAGE_BLACKSMITH, new WeightedRandomChestContent(caffeineStack, 1, 1, 1));

            addItem(VILLAGE_BLACKSMITH, new WeightedRandomChestContent(hashMuffin, 0, 1, 8, 1));
        }
    }

    /** A full container of the fluid. */
    private static ItemStack filled(IFluidContainerItem item, Fluid fluid)
    {
        ItemStack stack = new ItemStack((Item) item);
        item.fill(stack, new FluidStack(fluid, item.getCapacity(stack)), true);
        return stack;
    }
}
