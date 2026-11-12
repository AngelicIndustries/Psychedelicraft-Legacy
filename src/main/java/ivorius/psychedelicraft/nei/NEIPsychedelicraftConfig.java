package ivorius.psychedelicraft.nei;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import codechicken.nei.event.NEIConfigsLoadedEvent;
import codechicken.nei.event.NEIRegisterHandlerInfosEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.blocks.PSBlocks;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

/** Discovered by NEI on the client. No common mod class references this optional integration. */
public class NEIPsychedelicraftConfig implements IConfigureNEI
{
    @Override
    public void loadConfig()
    {
        register(new DryingRecipeHandler(), new ItemStack(PSBlocks.dryingTable), new ItemStack(PSBlocks.dryingTableIron));
        register(new FluidProcessRecipeHandler.Fermentation(), new ItemStack(PSItems.itemMashTub));
        register(new FluidProcessRecipeHandler.Maturation(), new ItemStack(PSItems.itemBarrel, 1, 0),
                new ItemStack(PSItems.itemBarrel, 1, 1), new ItemStack(PSItems.itemBarrel, 1, 2),
                new ItemStack(PSItems.itemBarrel, 1, 3), new ItemStack(PSItems.itemBarrel, 1, 4),
                new ItemStack(PSItems.itemBarrel, 1, 5));
        register(new FluidProcessRecipeHandler.Distillation(), new ItemStack(PSItems.itemDistillery));
        register(new PouringRecipeHandler(), new ItemStack(Blocks.crafting_table));
        register(new BottlingRecipeHandler(), new ItemStack(PSItems.itemBarrel), new ItemStack(PSItems.itemMashTub),
                new ItemStack(PSItems.itemFlask), new ItemStack(PSItems.itemDistillery));
        MinecraftForge.EVENT_BUS.register(this);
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
        // The initial handler-info event runs before NEI discovers plugins.
        handlerInfo(new NEIRegisterHandlerInfosEvent());
    }

    @SubscribeEvent
    public void handlerInfo(NEIRegisterHandlerInfosEvent event)
    {
        info(event, DryingRecipeHandler.class, new ItemStack(PSBlocks.dryingTable));
        info(event, FluidProcessRecipeHandler.Fermentation.class, new ItemStack(PSItems.itemMashTub));
        info(event, FluidProcessRecipeHandler.Maturation.class, new ItemStack(PSItems.itemBarrel));
        info(event, FluidProcessRecipeHandler.Distillation.class, new ItemStack(PSItems.itemDistillery));
        info(event, PouringRecipeHandler.class, new ItemStack(PSItems.woodenMug));
        info(event, BottlingRecipeHandler.class, new ItemStack(PSItems.bottle));
    }

    private void info(NEIRegisterHandlerInfosEvent event, Class<? extends PsycheRecipeHandler> handler, ItemStack icon)
    {
        event.registerHandlerInfo(handler, "Psychedelicraft", "psychedelicraft", builder -> builder
                .setDisplayStack(icon).setHeight(PsycheRecipeHandler.HEIGHT).setMultipleWidgetsAllowed(true)
                .setShowOverlayButton(false));
    }

    @Override
    public String getName() { return "Psychedelicraft"; }

    @Override
    public String getVersion() { return Psychedelicraft.VERSION; }
}
