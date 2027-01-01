/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.items;

import ivorius.psychedelicraft.crafting.ItemPouring;
import ivorius.psychedelicraft.fluids.DrinkableFluid;
import ivorius.psychedelicraft.fluids.FluidHelper;
import ivorius.psychedelicraft.fluids.PSFluids;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.ItemFluidContainer;

import java.util.List;

/**
 * Created by lukas on 20.10.14.
 */
public class ItemCup extends ItemFluidContainer implements ItemPouring
{
    public static final int FLUID_PER_DRINKING = FluidHelper.MILLIBUCKETS_PER_LITER / 4;

    public ItemCup(int capacity)
    {
        super(0, capacity);
    }

    private boolean sharedMug()
    {
        return Drinkware.shared() && this == PSItems.woodenMug;
    }

    @Override
    public int getCapacity(ItemStack stack)
    {
        if (!sharedMug()) return super.getCapacity(stack);
        FluidStack current = getFluid(stack);
        return current == null ? Drinkware.BOTTLE_VOLUME : Math.max(current.amount, Drinkware.BOTTLE_VOLUME);
    }

    @Override
    public int fill(ItemStack stack, FluidStack fluid, boolean commit)
    {
        if (!sharedMug()) return super.fill(stack, fluid, commit);
        if (fluid == null || !Drinkware.accepts(this, fluid)) return 0;
        FluidStack current = getFluid(stack);
        int room = Drinkware.BOTTLE_VOLUME - (current == null ? 0 : current.amount);
        if (room <= 0) return 0;
        return super.fill(stack, new FluidStack(fluid, Math.min(room, fluid.amount)), commit);
    }

    private int serving()
    {
        return sharedMug() ? Drinkware.BOTTLE_VOLUME : FLUID_PER_DRINKING;
    }

    @Override
    public int getItemStackLimit(ItemStack stack)
    {
        return getFluid(stack) == null ? maxStackSize : 1;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack par1ItemStack)
    {
        return EnumAction.drink;
    }

    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player)
    {
        if (!world.isRemote)
            FluidHelper.drink(player.capabilities.isCreativeMode ? stack.copy() : stack, player, serving(), true);

        return super.onEaten(stack, world, player);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player)
    {
        if (FluidHelper.drink(stack, player, serving(), false) != null)
            player.setItemInUse(stack, getMaxItemUseDuration(stack));

        return stack;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack par1ItemStack)
    {
        return 32;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack)
    {
        FluidStack fluidStack = getFluid(stack);

        if (fluidStack != null)
        {
            String fluidName = fluidStack.getLocalizedName();
            return StatCollector.translateToLocalFormatted(this.getUnlocalizedNameInefficiently(stack) + ".full.name", fluidName);
        }

        return super.getItemStackDisplayName(stack);
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced)
    {
        super.addInformation(stack, player, lines, advanced);
        LabProducts.addTooltip(getFluid(stack), lines);
    }

    @Override
    public void getSubItems(Item item, CreativeTabs tab, List list)
    {
        if (Drinkware.shared() && this != PSItems.woodenMug) return;
        super.getSubItems(item, tab, list);

        for (FluidStack fluidStack : FluidHelper.allFluids(DrinkableFluid.SUBTYPE, getCapacity(new ItemStack(item))))
            if (Drinkware.accepts(this, fluidStack)) list.add(PSFluids.filledStack(this, fluidStack));
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack)
    {
        FluidStack fluidStack = getFluid(stack);
        return fluidStack != null && fluidStack.amount < capacity;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack)
    {
        FluidStack fluidStack = getFluid(stack);
        return fluidStack != null ? 1.0 - ((double) fluidStack.amount / (double) capacity) : 0.0;
    }

    @Override
    public boolean canPour(ItemStack stack, ItemStack dst)
    {
        return false;
    }

    @Override
    public boolean canReceivePour(ItemStack stack, ItemStack src)
    {
        return true;
    }
}
