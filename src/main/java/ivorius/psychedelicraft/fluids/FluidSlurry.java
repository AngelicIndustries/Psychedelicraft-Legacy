/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.fluids;

import cpw.mods.fml.common.registry.GameRegistry;
import ivorius.psychedelicraft.config.PSConfig;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;
import java.util.Objects;

import static ivorius.psychedelicraft.fluids.FluidHelper.MILLIBUCKETS_PER_LITER;

/**
 * Created by lukas on 27.10.14.
 */
public class FluidSlurry extends FluidSimple implements FluidFermentable, FluidWithTypes
{
    public static final int FLUID_PER_DIRT = MILLIBUCKETS_PER_LITER * 4;

    public FluidSlurry(String fluidName)
    {
        super(fluidName);
    }

    @Override
    public int fermentationTime(FluidStack stack, boolean openContainer)
    {
        return openContainer && stack.amount >= FLUID_PER_DIRT ? PSConfig.slurryHardeningTime : UNFERMENTABLE;
    }

    @Override
    public ItemStack fermentStep(FluidStack stack, boolean openContainer)
    {
        return openContainer ? solidResult(stack.amount) : null;
    }

    public static ItemStack solidResult(int amount)
    {
        if (amount < FLUID_PER_DIRT)
            return null;

        Block mud = GameRegistry.findBlock("etfuturum", "mud");
        return new ItemStack(mud != null ? mud : Blocks.dirt, amount / FLUID_PER_DIRT);
    }

    public static int waterReturned(int amount)
    {
        // Each complete four-bucket batch binds one bucket in the solid.
        return amount - (amount / FLUID_PER_DIRT) * MILLIBUCKETS_PER_LITER;
    }

    @Override
    public void addCreativeSubtypes(String listType, List<FluidStack> list)
    {
        if (Objects.equals(listType, SUBTYPE_OPEN))
        {
            list.add(new FluidStack(this, 1));
        }
    }
}
