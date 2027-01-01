/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.crafting;

import ivorius.psychedelicraft.items.Drinkware;
import ivorius.psychedelicraft.items.ItemBottle;
import ivorius.psychedelicraft.items.ItemCup;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.block.Block;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Created by lukas on 21.10.14.
 */
public class RecipeFillDrink implements IRecipe
{
    public static ItemStack getFirstFillableDrinkHolder(InventoryCrafting inventoryCrafting, FluidStack fluidStack)
    {
        for (int i = 0; i < 3; ++i)
        {
            for (int j = 0; j < 3; ++j)
            {
                ItemStack itemstack = inventoryCrafting.getStackInRowAndColumn(j, i);
                if (Drinkware.glass(itemstack) && PSItems.bottle.fill(Drinkware.holder(itemstack), fluidStack, false) == fluidStack.amount)
                    return itemstack;

                if (itemstack != null && (itemstack.getItem() instanceof IFluidContainerItem && ((IFluidContainerItem) itemstack.getItem()).fill(itemstack, fluidStack, false) >= fluidStack.amount))
                    return itemstack;
            }
        }

        return null;
    }

    public static List<Object> getItemStacks(Object[] items)
    {
        List<Object> recipeItems = new ArrayList<>();
        for (Object in : items)
        {
            if (in instanceof ItemStack)
                recipeItems.add(((ItemStack) in).copy());
            else if (in instanceof Item)
                recipeItems.add(new ItemStack((Item) in));
            else if (in instanceof Block)
                recipeItems.add(new ItemStack((Block) in));
            else if (in instanceof String)
                recipeItems.add(OreDictionary.getOres((String) in));
            else
            {
                String ret = "Invalid shapeless ore recipe: ";
                for (Object tmp : items)
                    ret += tmp + ", ";
                throw new RuntimeException(ret);
            }
        }
        return recipeItems;
    }

    private final FluidStack recipeOutput;
    private final boolean mixInWater;
    public final List<Object> recipeItems;

    public RecipeFillDrink(FluidStack recipeOutput, List<Object> items)
    {
        this(recipeOutput, items, false);
    }

    private RecipeFillDrink(FluidStack recipeOutput, List<Object> items, boolean mixInWater)
    {
        this.recipeOutput = recipeOutput;
        this.recipeItems = items;
        this.mixInWater = mixInWater;
    }

    public RecipeFillDrink(FluidStack recipeOutput, Object... items)
    {
        this(recipeOutput, getItemStacks(items));
    }

    /** Mixing replaces all the water in a full cup or bottle, so the batch size depends on the container. */
    public static RecipeFillDrink mixInWater(Fluid output, Object... items)
    {
        return new RecipeFillDrink(new FluidStack(output, 1), getItemStacks(items), true);
    }

    private static boolean isDrinkContainer(ItemStack stack)
    {
        return stack.getItem() instanceof ItemCup || stack.getItem() instanceof ItemBottle;
    }

    private ItemStack findHolder(InventoryCrafting inventory)
    {
        if (!mixInWater)
            return getFirstFillableDrinkHolder(inventory, recipeOutput);

        for (int i = 0; i < inventory.getSizeInventory(); i++)
        {
            ItemStack stack = inventory.getStackInSlot(i);
            if (waterBottle(stack)) return stack;
            if (stack == null || !isDrinkContainer(stack) || !Drinkware.accepts(stack.getItem(), recipeOutput))
                continue;
            IFluidContainerItem container = (IFluidContainerItem) stack.getItem();
            FluidStack fluid = container.getFluid(stack);
            if (fluid != null && fluid.getFluid() == FluidRegistry.WATER && fluid.amount == container.getCapacity(stack))
                return stack;
        }
        return null;
    }

    private static boolean waterBottle(ItemStack stack)
    {
        return Drinkware.shared() && stack != null && stack.getItem() == net.minecraft.init.Items.potionitem
                && stack.getItemDamage() == 0 && !stack.hasTagCompound();
    }

    public ItemStack getDisplayInput(ItemStack empty)
    {
        if (!mixInWater)
            return Drinkware.afterDrain(empty);
        if (Drinkware.shared() && empty.getItem() == PSItems.bottle)
            return new ItemStack(net.minecraft.init.Items.potionitem);
        if (!isDrinkContainer(empty))
            return null;
        ItemStack input = empty.copy();
        IFluidContainerItem container = (IFluidContainerItem) input.getItem();
        container.fill(input, new FluidStack(FluidRegistry.WATER, container.getCapacity(input)), true);
        return input;
    }

    @Override
    public ItemStack getRecipeOutput()
    {
        return new ItemStack(PSItems.woodenMug);
    }

    public FluidStack getFluidOutput()
    {
        return getFluidOutput(getRecipeOutput());
    }

    public FluidStack getFluidOutput(ItemStack holder)
    {
        if (mixInWater && waterBottle(holder)) return new FluidStack(recipeOutput, Drinkware.BOTTLE_VOLUME);
        if (mixInWater)
            return new FluidStack(recipeOutput, ((IFluidContainerItem) holder.getItem()).getCapacity(holder));
        return recipeOutput.copy();
    }

    @Override
    public boolean matches(InventoryCrafting inventoryCrafting, World world)
    {
        ArrayList<Object> required = new ArrayList<>(this.recipeItems);

        ItemStack drinkHolder = findHolder(inventoryCrafting);
        if (drinkHolder == null)
            return false;
        required.add(drinkHolder);

        for (int x = 0; x < inventoryCrafting.getSizeInventory(); x++)
        {
            ItemStack slot = inventoryCrafting.getStackInSlot(x);

            if (slot != null)
            {
                boolean inRecipe = false;
                Iterator<Object> req = required.iterator();

                while (req.hasNext())
                {
                    boolean match = false;

                    Object next = req.next();

                    if (next instanceof ItemStack)
                    {
                        match = OreDictionary.itemMatches((ItemStack)next, slot, false);
                    }
                    else if (next instanceof ArrayList)
                    {
                        Iterator<ItemStack> itr = ((ArrayList<ItemStack>)next).iterator();
                        while (itr.hasNext() && !match)
                        {
                            match = OreDictionary.itemMatches(itr.next(), slot, false);
                        }
                    }

                    if (match)
                    {
                        inRecipe = true;
                        required.remove(next);
                        break;
                    }
                }

                if (!inRecipe)
                {
                    return false;
                }
            }
        }

        return required.isEmpty();
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inventoryCrafting)
    {
        ItemStack drinkHolder = findHolder(inventoryCrafting);
        if (drinkHolder == null)
            return null;
        ItemStack result = waterBottle(drinkHolder) ? new ItemStack(PSItems.bottle, 1, 15) : Drinkware.holder(drinkHolder.copy());
        result.stackSize = 1;

        IFluidContainerItem container = (IFluidContainerItem) result.getItem();
        if (mixInWater)
            container.drain(result, Integer.MAX_VALUE, true);
        container.fill(result, getFluidOutput(result), true);
        return result;
    }

    @Override
    public int getRecipeSize()
    {
        return this.recipeItems.size() + 1;
    }
}
