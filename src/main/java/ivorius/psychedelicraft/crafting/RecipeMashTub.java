package ivorius.psychedelicraft.crafting;

import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import java.util.ArrayList;
import java.util.List;

/**
 * A wooden vat and the ingredients of a wort or juice. The vat must be empty: ore recipes match items without their
 * NBT, so a vat of wine used to be accepted and its wine thrown away.
 */
public class RecipeMashTub extends ShapelessOreRecipe
{
    public RecipeMashTub(ItemStack result, Object... ingredients)
    {
        super(result, ingredients);
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inventory)
    {
        ItemStack result = super.getCraftingResult(inventory);
        FluidStack fluid = PSFluids.getFluid(result);
        if (fluid == null || fluid.getFluid() != PSFluids.alcRedGrapes) return result;

        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < inventory.getSizeInventory(); i++)
        {
            ItemStack item = inventory.getStackInSlot(i);
            if (item == null || item.getItem() == PSItems.itemMashTub) continue;
            ItemStack one = item.copy();
            one.stackSize = 1;
            inputs.add(one);
        }
        MashingRecipe recipe = MashingRecipe.find(inputs);
        if (recipe == null || recipe.output != PSFluids.alcRedGrapes) return result;
        return PSFluids.filledStack(PSItems.itemMashTub, recipe.mash(inputs, fluid.amount, false));
    }

    @Override
    public boolean matches(InventoryCrafting inventory, World world)
    {
        for (int i = 0; i < inventory.getSizeInventory(); i++)
        {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && stack.getItem() == PSItems.itemMashTub && ((IFluidContainerItem) stack.getItem()).getFluid(stack) != null)
                return false;
        }
        return super.matches(inventory, world);
    }
}
