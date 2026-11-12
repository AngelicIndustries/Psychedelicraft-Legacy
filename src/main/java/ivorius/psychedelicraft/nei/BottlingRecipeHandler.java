package ivorius.psychedelicraft.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.StackInfo;
import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Filling a bottle or cup from what holds a drink: a right-click on a barrel taps it, and the wooden vat, flask and
 * distillery fill a container put in their slot.
 */
public class BottlingRecipeHandler extends PsycheRecipeHandler
{
    @Override
    protected String category() { return "bottling"; }

    private static Item[] containers()
    {
        return new Item[]{PSItems.bottle, PSItems.woodenMug, PSItems.stoneCup, PSItems.glassChalice};
    }

    private static Item[] sources()
    {
        return new Item[]{PSItems.itemBarrel, PSItems.itemMashTub, PSItems.itemFlask, PSItems.itemDistillery};
    }

    private static boolean isContainer(Item item)
    {
        for (Item container : containers()) if (container == item) return true;
        return false;
    }

    private static boolean isSource(Item item)
    {
        for (Item source : sources()) if (source == item) return true;
        return false;
    }

    /** What the overview fills: plain coffee. */
    private static FluidStack example()
    {
        return new FluidStack(PSFluids.coffee, 1);
    }

    private static ItemStack filled(ItemStack empty, FluidStack fluid)
    {
        ItemStack stack = empty.copy();
        stack.stackSize = 1;
        IFluidContainerItem container = (IFluidContainerItem) stack.getItem();
        return container.fill(stack, new FluidStack(fluid, container.getCapacity(stack)), true) > 0 ? stack : null;
    }

    private void add(FluidStack fluid, ItemStack empty)
    {
        ItemStack result = filled(empty, fluid);
        if (result == null) return;
        List<ItemStack> holders = new ArrayList<>();
        for (Item source : sources())
        {
            ItemStack holder = filled(new ItemStack(source), fluid);
            if (holder != null) holders.add(holder);
        }
        if (!holders.isEmpty()) arecipes.add(new BottlingRecipe(holders, empty, result));
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results)
    {
        if (getOverlayIdentifier().equals(outputId))
            for (Item container : containers()) add(example(), new ItemStack(container));
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result)
    {
        FluidStack fluid = StackInfo.getFluid(result);
        if (fluid == null) return;
        if (StackInfo.isFluidDisplayItem(result))
            for (Item container : containers()) add(fluid, new ItemStack(container));
        else if (isContainer(result.getItem()))
            add(fluid, new ItemStack(result.getItem(), 1, result.getItemDamage()));
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient)
    {
        if (StackInfo.isFluidDisplayItem(ingredient)) return;
        if (!(ingredient.getItem() instanceof IFluidContainerItem)) return;
        FluidStack fluid = ((IFluidContainerItem) ingredient.getItem()).getFluid(ingredient);
        if (isSource(ingredient.getItem()) && fluid != null)
            for (Item container : containers()) add(fluid, new ItemStack(container));
        else if (isContainer(ingredient.getItem()) && fluid == null)
            add(example(), new ItemStack(ingredient.getItem(), 1, ingredient.getItemDamage()));
    }

    @Override
    public void drawBackground(int recipe)
    {
        GuiDraw.drawRect(0, 0, 166, HEIGHT, 0xffeeeeee);
        slot(25, 24);
        slot(47, 24);
        slot(119, 24);
        GuiDraw.changeTexture("psychedelicraft:textures/mod/guiDryingTable.png");
        GuiDraw.drawTexturedModalRect(76, 24, 88, 34, 25, 16);
    }

    private static void slot(int x, int y)
    {
        GuiDraw.changeTexture("minecraft:textures/gui/container/furnace.png");
        GuiDraw.drawTexturedModalRect(x - 1, y - 1, 55, 16, 18, 18);
    }

    @Override
    public void drawExtras(int recipe)
    {
        note(67, "nei.psychedelicraft.bottling.note");
    }

    private class BottlingRecipe extends CachedRecipe
    {
        private final List<PositionedStack> inputs = new ArrayList<>();
        private final PositionedStack output;

        private BottlingRecipe(List<ItemStack> holders, ItemStack empty, ItemStack result)
        {
            inputs.add(new PositionedStack(holders, 25, 24));
            inputs.add(new PositionedStack(empty, 47, 24));
            output = new PositionedStack(result, 119, 24);
        }

        @Override
        public List<PositionedStack> getIngredients() { return getCycledIngredients(cycleticks / 20, inputs); }

        @Override
        public PositionedStack getResult() { return output; }
    }
}
