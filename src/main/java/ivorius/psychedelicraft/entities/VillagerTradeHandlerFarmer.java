/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.entities;

import ivorius.psychedelicraft.items.PSItems;
import ivorius.psychedelicraft.mods.GrowthcraftGrapes;

/**
 * Created by lukas on 23.02.14.
 */
public class VillagerTradeHandlerFarmer extends VillagerSales
{
    @Override
    protected void sales(Offers offers)
    {
        offers.add(GrowthcraftGrapes.fruit(), 0.5f, 1, 1);
        offers.add(PSItems.hopCones, 0.6f, 1, 1);
        offers.add(PSItems.hopSeeds, 0.4f, 1, 1);
        offers.add(PSItems.woodenMug, 0.5f, 1, 1);
        offers.add(PSItems.driedTobacco, 0.3f, 1, 1);
        offers.add(PSItems.cigarette, 0.8f, -6, -2);
        offers.add(PSItems.cigar, 0.3f, 2, 8);
        offers.add(PSItems.tobaccoSeeds, 0.3f, 2, 8);
        offers.add(PSItems.coffeeBeans, 0.8f, 1, 1);
        offers.add(PSItems.coffeaCherries, 0.6f, 1, 1);
    }
}
