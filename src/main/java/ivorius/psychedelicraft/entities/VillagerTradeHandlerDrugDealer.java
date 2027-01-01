/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.entities;

import ivorius.psychedelicraft.blocks.PSBlocks;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.item.Item;

/**
 * Created by lukas on 23.02.14.
 */
public class VillagerTradeHandlerDrugDealer extends VillagerSales
{
    @Override
    protected void sales(Offers offers)
    {
        offers.add(PSItems.cannabisLeaf, 0.7f, 1, 1);
        offers.add(PSItems.cannabisSeeds, 0.5f, 1, 5);
        offers.add(PSItems.driedCannabisBuds, 0.9f, 1, 2);
        offers.add(PSItems.driedCannabisLeaves, 0.8f, 1, 2);
        offers.add(PSItems.hashMuffin, 0.7f, 1, 2);

        offers.add(PSItems.magicMushroomsBrown, 0.5f, 2, 8);
        offers.add(PSItems.magicMushroomsRed, 0.5f, 2, 8);

        offers.add(PSItems.cocaLeaf, 0.5f, 1, 4);
        offers.add(PSItems.cocaSeeds, 0.5f, 2, 4);
        offers.add(PSItems.driedCocaLeaves, 0.5f, 2, 20);

        offers.add(PSItems.syringe, 0.5f, 2, 4);

        offers.add(PSItems.driedPeyote, 0.5f, 3, 10);
        offers.add(PSItems.peyoteJoint, 0.5f, 1, 3);
        offers.add(Item.getItemFromBlock(PSBlocks.peyote), 0.5f, 1, 5);
    }
}
