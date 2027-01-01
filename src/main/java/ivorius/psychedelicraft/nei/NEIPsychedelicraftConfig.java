package ivorius.psychedelicraft.nei;

import codechicken.nei.NEIClientConfig;
import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import codechicken.nei.event.NEIConfigsLoadedEvent;
import codechicken.nei.event.NEIRegisterHandlerInfosEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ivorius.psychedelicraft.mods.GrowthcraftGrapes;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.blocks.BarrelWood;
import ivorius.psychedelicraft.blocks.PSBlocks;
import ivorius.psychedelicraft.items.Drinkware;
import ivorius.psychedelicraft.items.PSItems;
import ivorius.psychedelicraft.mods.JuniperCompat;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

/** Discovered by NEI on the client. No common mod class references this optional integration. */
public class NEIPsychedelicraftConfig implements IConfigureNEI
{
    @Override
    public void loadConfig()
    {
        if (GrowthcraftGrapes.fruit() != PSItems.wineGrapes) API.hideItem(new ItemStack(PSItems.wineGrapes));
        register(new DryingRecipeHandler(), new ItemStack(PSBlocks.dryingTable), new ItemStack(PSBlocks.dryingTableIron));
        register(new MashingRecipeHandler(), new ItemStack(PSItems.itemMashTub));
        registerWithBarrels(new AlcoholRecipeHandler(), new ItemStack(PSItems.itemMashTub), new ItemStack(PSItems.itemDistillery));
        register(new SlurryRecipeHandler(), new ItemStack(PSItems.itemMashTub));
        register(new HarvestingRecipeHandler(), new ItemStack(Items.shears));
        if (JuniperCompat.canStrip(false))
            register(new HarvestingRecipeHandler.Stripping(), new ItemStack(Items.iron_axe));
        if (!Drinkware.shared()) register(new PouringRecipeHandler(), new ItemStack(Blocks.crafting_table));
        registerWithBarrels(new BottlingRecipeHandler(), new ItemStack(PSItems.itemMashTub),
                new ItemStack(PSItems.itemFlask), new ItemStack(PSItems.itemDistillery));
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void registerWithBarrels(PsycheRecipeHandler handler, ItemStack... catalysts)
    {
        register(handler, catalysts);
        if (Drinkware.sharedBarrel())
        {
            API.addRecipeCatalyst(new ItemStack(Drinkware.barrel()), handler);
            return;
        }
        for (BarrelWood wood : BarrelWood.available())
            API.addRecipeCatalyst(new ItemStack(PSItems.itemBarrel, 1, wood.metadata), handler);
    }

    private void register(PsycheRecipeHandler handler, ItemStack... catalysts)
    {
        API.registerRecipeHandler(handler);
        API.registerUsageHandler(handler);
        for (ItemStack catalyst : catalysts) API.addRecipeCatalyst(catalyst, handler);
    }

    @SubscribeEvent
    public void configsLoaded(NEIConfigsLoadedEvent event)
    {
        DrinkRecipeHandler.install();
        FilledContainerShapedHandler.install();
        // Show processing recipes before incidental uses like furnace fuel.
        // Respect any explicit ordering by handler name or overlay ID.
        prefer(new MashingRecipeHandler(), -3);
        prefer(new AlcoholRecipeHandler(), -2);
        prefer(new SlurryRecipeHandler(), -1);
        prefer(new DryingRecipeHandler(), -1);
        // The initial handler-info event runs before NEI discovers plugins.
        handlerInfo(new NEIRegisterHandlerInfosEvent());
    }

    private static void prefer(PsycheRecipeHandler handler, int order)
    {
        if (!NEIClientConfig.handlerOrdering.containsKey(handler.getHandlerId()))
            NEIClientConfig.handlerOrdering.putIfAbsent(handler.getOverlayIdentifier(), order);
    }

    @SubscribeEvent
    public void handlerInfo(NEIRegisterHandlerInfosEvent event)
    {
        info(event, DryingRecipeHandler.class, new ItemStack(PSBlocks.dryingTable));
        info(event, MashingRecipeHandler.class, new ItemStack(PSItems.itemMashTub));
        info(event, AlcoholRecipeHandler.class, new ItemStack(Drinkware.barrel()), AlcoholRecipeHandler.ROUTE_HEIGHT);
        info(event, SlurryRecipeHandler.class, new ItemStack(PSItems.itemMashTub));
        info(event, HarvestingRecipeHandler.class, new ItemStack(GrowthcraftGrapes.fruit()), HarvestingRecipeHandler.HARVEST_HEIGHT);
        if (JuniperCompat.canStrip(false))
            info(event, HarvestingRecipeHandler.Stripping.class, new ItemStack(Items.iron_axe), HarvestingRecipeHandler.HARVEST_HEIGHT);
        if (!Drinkware.shared()) info(event, PouringRecipeHandler.class, new ItemStack(PSItems.woodenMug));
        info(event, BottlingRecipeHandler.class, new ItemStack(Drinkware.shared() ? Items.glass_bottle : PSItems.bottle));
    }

    private void info(NEIRegisterHandlerInfosEvent event, Class<? extends PsycheRecipeHandler> handler, ItemStack icon)
    {
        info(event, handler, icon, PsycheRecipeHandler.HEIGHT);
    }

    private void info(NEIRegisterHandlerInfosEvent event, Class<? extends PsycheRecipeHandler> handler, ItemStack icon, int height)
    {
        event.registerHandlerInfo(handler, "Psychedelicraft", "psychedelicraft", builder -> builder
                .setDisplayStack(icon).setHeight(height).setMultipleWidgetsAllowed(true)
                .setShowOverlayButton(false));
    }

    @Override
    public String getName() { return "Psychedelicraft"; }

    @Override
    public String getVersion() { return Psychedelicraft.VERSION; }
}
