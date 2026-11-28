package ivorius.psychedelicraft.crafting;

import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.oredict.ShapelessOreRecipe;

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
