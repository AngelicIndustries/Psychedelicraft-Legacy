/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.items;

import ivorius.psychedelicraft.crafting.ItemPouring;
import ivorius.psychedelicraft.fluids.DrinkableFluid;
import ivorius.psychedelicraft.fluids.FluidHelper;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

/**
 * Created by lukas on 23.10.14.
 */
public class ItemBottleDrinkable extends ItemBottle implements ItemPouring
{
    public ItemBottleDrinkable(int capacity)
    {
        super(capacity);
    }

    @Override
    public int getCapacity(ItemStack stack)
    {
        if (!Drinkware.shared()) return super.getCapacity(stack);
        FluidStack existing = getFluid(stack);
        return existing == null ? Drinkware.BOTTLE_VOLUME : Math.max(existing.amount, Drinkware.BOTTLE_VOLUME);
    }

    @Override
    public int fill(ItemStack stack, FluidStack resource, boolean commit)
    {
        if (!Drinkware.shared()) return super.fill(stack, resource, commit);
        if (resource == null || !Drinkware.accepts(this, resource)) return 0;
        FluidStack present = getFluid(stack);
        int room = Drinkware.BOTTLE_VOLUME - (present == null ? 0 : present.amount);
        if (room <= 0) return 0;
        return super.fill(stack, new FluidStack(resource, Math.min(resource.amount, room)), commit);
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

        return Drinkware.afterDrain(super.onEaten(stack, world, player));
    }

    private static int serving()
    {
        return Drinkware.shared() ? Drinkware.BOTTLE_VOLUME : ItemCup.FLUID_PER_DRINKING;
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
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced)
    {
        super.addInformation(stack, player, lines, advanced);
        LabProducts.addTooltip(getFluid(stack), lines);
    }

    @Override
    public void getSubItems(Item item, CreativeTabs tab, List list)
    {
        for (int dmg = Drinkware.shared() ? 15 : 0; dmg < 16; dmg++)
        {
            if (!Drinkware.shared()) list.add(new ItemStack(item, 1, dmg));

            for (FluidStack fluidStack : FluidHelper.allFluids(DrinkableFluid.SUBTYPE, getCapacity(new ItemStack(item))))
            {
                ItemStack stack = new ItemStack(item, 1, dmg);
                if (fill(stack, fluidStack, true) > 0) list.add(stack);
            }
        }
    }

    @Override
    public boolean canPour(ItemStack stack, ItemStack dst)
    {
        return true;
    }

    @Override
    public boolean canReceivePour(ItemStack stack, ItemStack src)
    {
        return false;
    }
}
