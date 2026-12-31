package ivorius.psychedelicraft.mods;

import cpw.mods.fml.common.Loader;
import ivorius.ivtoolkit.blocks.IvTileEntityMultiBlock;
import ivorius.psychedelicraft.blocks.*;
import ivorius.psychedelicraft.client.TimeText;
import ivorius.psychedelicraft.fluids.FluidAlcohol;
import ivorius.psychedelicraft.fluids.FluidDistillable;
import ivorius.psychedelicraft.fluids.FluidFermentable;
import ivorius.psychedelicraft.fluids.FluidSlurry;
import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.items.PSItems;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import java.util.List;

/**
 * Crop growth is visible from block metadata. Machine timers come from the server via WAILA's NBT provider.
 * Registered by an IMC message, so the mod runs without WAILA.
 */
public class WailaPsychedelicraft implements IWailaDataProvider
{
    private static final String TAG = "Psychedelicraft";

    public static void register(IWailaRegistrar registrar)
    {
        WailaPsychedelicraft provider = new WailaPsychedelicraft();
        for (Class<?> block : new Class<?>[]{BlockMashTub.class, BlockBarrel.class, BlockDistillery.class, BlockFlask.class, BlockDryingTable.class})
        {
            registrar.registerBodyProvider(provider, block);
            registrar.registerNBTProvider(provider, block);
        }
        registrar.registerBodyProvider(provider, BlockAgave.class);
        registrar.registerBodyProvider(provider, BlockNightshade.class);
        registrar.registerBodyProvider(provider, BlockMorningGlory.class);
        registrar.registerBodyProvider(provider, BlockMorningGloryLattice.class);
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity tileEntity, NBTTagCompound tag, World world, int x, int y, int z)
    {
        // Any part of a wooden vat stands for the whole vat.
        if (tileEntity instanceof IvTileEntityMultiBlock)
            tileEntity = ((IvTileEntityMultiBlock) tileEntity).getTotalParent();
        NBTTagCompound info = new NBTTagCompound();
        if (tileEntity instanceof TileEntityDryingTable)
            dryingTable((TileEntityDryingTable) tileEntity, info);
        else if (tileEntity instanceof IFluidHandler)
            fluidMachine(tileEntity, info);
        tag.setTag(TAG, info);
        return tag;
    }

    private static void dryingTable(TileEntityDryingTable table, NBTTagCompound info)
    {
        if (table.plannedResult == null)
            return;
        info.setTag("Result", table.plannedResult.writeToNBT(new NBTTagCompound()));
        info.setFloat("Progress", table.dryingProgress);
        info.setFloat("Heat", table.heatRatio);
        info.setInteger("Duration", table.getDryingDuration());
        info.setBoolean("Rain", table.isPausedByRain());
    }

    private static void woodenVat(TileEntityMashTub vat, FluidStack fluid, NBTTagCompound info)
    {
        NBTTagList solids = new NBTTagList();
        if (vat.solidContents != null)
            solids.appendTag(vat.solidContents.writeToNBT(new NBTTagCompound()));
        for (ItemStack stack : vat.getIngredients())
            solids.appendTag(stack.writeToNBT(new NBTTagCompound()));
        if (solids.tagCount() > 0)
            info.setTag("Solids", solids);

        if (vat.isMashing())
            process(info, "mash", vat.getMashTime(), vat.getMashDuration());
        else if (fluid != null && fluid.getFluid() instanceof FluidFermentable)
        {
            String action = "ferment";
            if (fluid.getFluid() instanceof FluidSlurry)
                action = "harden";
            else if (fluid.getFluid() instanceof FluidAlcohol && isFermented(fluid))
                action = fluid.getFluid() == PSFluids.alcTomato ? "ketchup" : "acetify";
            process(info, action, vat.timeFermented, vat.getNeededFermentationTime());
        }
    }

    private static void fluidMachine(TileEntity machine, NBTTagCompound info)
    {
        FluidTankInfo[] tanks = ((IFluidHandler) machine).getTankInfo(ForgeDirection.UNKNOWN);
        if (tanks == null || tanks.length == 0)
            return;
        FluidStack fluid = tanks[0].fluid;
        info.setInteger("Capacity", tanks[0].capacity);
        if (machine instanceof TileEntityMashTub)
            woodenVat((TileEntityMashTub) machine, fluid, info);
        if (machine instanceof TileEntityBarrel && ((TileEntityBarrel) machine).isUpright())
            info.setBoolean("Upright", true);
        if (fluid == null || fluid.amount <= 0)
            return;
        info.setTag("Fluid", fluid.writeToNBT(new NBTTagCompound()));

        if (machine instanceof TileEntityBarrel && fluid.getFluid() instanceof FluidFermentable)
        {
            int time = ((FluidFermentable) fluid.getFluid()).fermentationTime(fluid, false);
            if (time < 0 && fluid.getFluid() instanceof FluidAlcohol && ((FluidAlcohol) fluid.getFluid()).getFermentation(fluid) == 0)
                info.setString("Blocked", "unfermented");
            else
                process(info, "mature", ((TileEntityBarrel) machine).timeFermented, time);
        }
        else if (machine instanceof TileEntityDistillery && fluid.getFluid() instanceof FluidDistillable)
        {
            TileEntityDistillery distillery = (TileEntityDistillery) machine;
            int time = ((FluidDistillable) fluid.getFluid()).distillationTime(fluid);
            IFluidHandler destination = distillery.getDestinationFluidHandler();
            if (time < 0)
                info.setString("Blocked", whyNotDistillable(fluid));
            else if (destination == null)
                info.setString("Blocked", "noTank");
            else
            {
                process(info, "distill", distillery.timeDistilled, time);
                info.setInteger("Speed", distillery.heat());
            }
        }
    }

    /** Names the rule the liquid fails: distilling takes fermented liquid, up to 16 times. */
    private static String whyNotDistillable(FluidStack fluid)
    {
        if (!(fluid.getFluid() instanceof FluidAlcohol))
            return "cantDistill";
        FluidAlcohol alcohol = (FluidAlcohol) fluid.getFluid();
        if (alcohol.getFermentation(fluid) == 0)
            return "distillUnfermented";
        if (alcohol.getDistillation(fluid) >= FluidAlcohol.MAX_DISTILLATION)
            return "distillMaxed";
        return "cantDistill";
    }

    private static boolean isFermented(FluidStack fluid)
    {
        FluidAlcohol alcohol = (FluidAlcohol) fluid.getFluid();
        return alcohol.getFermentation(fluid) >= alcohol.fermentationSteps;
    }

    /** Leaves the process out when the liquid has nothing more to do here. */
    private static void process(NBTTagCompound info, String process, int done, int total)
    {
        if (total < 0)
            return;
        info.setString("Process", process);
        info.setInteger("Done", Math.min(done, total));
        info.setInteger("Total", total);
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tooltip, IWailaDataAccessor accessor, IWailaConfigHandler config)
    {
        Block block = accessor.getBlock();
        if (block instanceof BlockAgave || block instanceof BlockNightshade
                || block instanceof BlockMorningGlory || block instanceof BlockMorningGloryLattice)
        {
            plantInfo(block, accessor.getMetadata(), tooltip);
            return tooltip;
        }

        NBTTagCompound info = accessor.getNBTData() == null ? null : accessor.getNBTData().getCompoundTag(TAG);
        if (info == null)
            return tooltip;

        if (info.hasKey("Result"))
        {
            ItemStack result = ItemStack.loadItemStackFromNBT(info.getCompoundTag("Result"));
            float progress = info.getFloat("Progress"), heat = info.getFloat("Heat");
            if (result != null)
                tooltip.add(text("waila.psychedelicraft.makes", result.getDisplayName()));
            if (info.getBoolean("Rain"))
                tooltip.add(text("waila.psychedelicraft.dryingRain", percent(progress)));
            else if (heat > 0)
            {
                int remaining = (int) Math.ceil((1.0f - progress) * info.getInteger("Duration") / heat);
                tooltip.add(text("waila.psychedelicraft.drying", percent(progress), TimeText.duration(remaining)));
            }
            else
                tooltip.add(text("waila.psychedelicraft.dryingCold", percent(progress)));
            tooltip.add(text("waila.psychedelicraft.heat", Math.round(heat * 100) + "%"));
            return tooltip;
        }

        if (info.getBoolean("Upright"))
            tooltip.add(text("waila.psychedelicraft.upright"));
        if (info.hasKey("Solids"))
        {
            NBTTagList solids = info.getTagList("Solids", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < solids.tagCount(); i++)
            {
                ItemStack solid = ItemStack.loadItemStackFromNBT(solids.getCompoundTagAt(i));
                if (solid != null)
                    tooltip.add(text("waila.psychedelicraft.holds", solid.stackSize + "x " + solid.getDisplayName()));
            }
        }

        FluidStack fluid = info.hasKey("Fluid") ? FluidStack.loadFluidStackFromNBT(info.getCompoundTag("Fluid")) : null;
        if (fluid == null)
        {
            if (info.hasKey("Capacity") && !info.hasKey("Solids"))
                tooltip.add(text("waila.psychedelicraft.empty"));
            return tooltip;
        }
        // WAILA Plugins already shows a bar with the drink and amount for anything with a tank.
        if (!Loader.isModLoaded("wailaplugins"))
            tooltip.add(fluid.getLocalizedName() + EnumChatFormatting.GRAY + " " + text("waila.psychedelicraft.amount",
                    String.format("%,d", fluid.amount), String.format("%,d", info.getInteger("Capacity"))));
        if (fluid.getFluid() instanceof FluidAlcohol)
            ((FluidAlcohol) fluid.getFluid()).addTooltip(fluid, tooltip);

        if (info.hasKey("Process"))
        {
            int done = info.getInteger("Done"), total = Math.max(1, info.getInteger("Total"));
            int speed = Math.max(1, info.getInteger("Speed"));
            tooltip.add(text("waila.psychedelicraft.process", text("waila.psychedelicraft." + info.getString("Process")),
                    percent((float) done / total), TimeText.duration((total - done) / speed)));
            if (speed > 1)
                tooltip.add(text("waila.psychedelicraft.heated", speed));
        }
        if (info.hasKey("Blocked"))
            tooltip.add(EnumChatFormatting.RED + text("waila.psychedelicraft." + info.getString("Blocked")));
        return tooltip;
    }

    private static void plantInfo(Block block, int age, List<String> tooltip)
    {
        Item harvest = null;
        int maxAge;
        if (block instanceof BlockMorningGloryLattice)
        {
            if (HerbPlants.isDecorative(age))
            {
                tooltip.add(text("waila.psychedelicraft.decorative"));
                return;
            }
            age = HerbPlants.latticeAge(age);
            maxAge = 3;
            if (age == maxAge) harvest = HerbPlants.morningGloryFlower;
        }
        else if (block instanceof BlockMorningGlory)
            maxAge = 4;
        else if (block instanceof BlockAgave)
        {
            maxAge = BlockAgave.MAX_AGE;
            if (age > 0) harvest = PSItems.agaveLeaf;
        }
        else
        {
            maxAge = 7;
            boolean belladonna = block == HerbPlants.belladonna;
            if (age == maxAge)
                harvest = belladonna ? HerbPlants.belladonnaBerries : HerbPlants.jimsonweedPod;
            else if (age > 0)
                harvest = belladonna ? HerbPlants.belladonnaLeaf : HerbPlants.jimsonweedLeaf;
        }
        tooltip.add(text("waila.psychedelicraft.growth", percent((float) age / maxAge)));
        if (harvest != null)
            tooltip.add(text("waila.psychedelicraft.shear", new ItemStack(harvest).getDisplayName()));
        if (block instanceof BlockMorningGlory)
            tooltip.add(text("waila.psychedelicraft.lattice"));
    }

    private static String percent(float share)
    {
        return Math.round(Math.max(0.0f, Math.min(1.0f, share)) * 100) + "%";
    }

    private static String text(String key, Object... args)
    {
        return StatCollector.translateToLocalFormatted(key, args);
    }

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config)
    {
        return null;
    }

    @Override
    public List<String> getWailaHead(ItemStack stack, List<String> tooltip, IWailaDataAccessor accessor, IWailaConfigHandler config)
    {
        return tooltip;
    }

    @Override
    public List<String> getWailaTail(ItemStack stack, List<String> tooltip, IWailaDataAccessor accessor, IWailaConfigHandler config)
    {
        return tooltip;
    }
}
