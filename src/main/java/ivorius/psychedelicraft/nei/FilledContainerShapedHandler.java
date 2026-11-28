package ivorius.psychedelicraft.nei;

import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.ICraftingHandler;
import codechicken.nei.recipe.ShapedRecipeHandler;
import codechicken.nei.recipe.StackInfo;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import java.util.List;

/** NEI's shaped crafting tab, showing only recipes that make what a looked-up container holds. */
public class FilledContainerShapedHandler extends ShapedRecipeHandler
{
    /** NEI only lists every recipe for its own class, so those come from a stock handler, kept ticking here. */
    private ShapedRecipeHandler stock;

    public static void install()
    {
        replace(GuiCraftingRecipe.craftinghandlers);
        replace(GuiCraftingRecipe.serialCraftingHandlers);
    }

    private static void replace(List<ICraftingHandler> handlers)
    {
        for (int i = 0; i < handlers.size(); i++)
            if (handlers.get(i).getClass() == ShapedRecipeHandler.class)
                handlers.set(i, new FilledContainerShapedHandler());
    }

    /** The liquid in a container, or null for anything else, including NEI's own fluid items. */
    static FluidStack contents(ItemStack stack)
    {
        if (stack == null || !(stack.getItem() instanceof IFluidContainerItem) || StackInfo.isFluidDisplayItem(stack))
            return null;
        FluidStack fluid = ((IFluidContainerItem) stack.getItem()).getFluid(stack);
        return fluid != null && fluid.amount > 0 ? fluid : null;
    }

    /**
     * Keeps only the recipes that make what a looked-up container holds, or an empty one for an empty container. NEI
     * matches crafting results without their NBT, so a filled cup otherwise shows the recipe for the empty one, a vat
     * of juice every vat recipe, and an empty vat every drink.
     */
    public static void keepSameContents(ItemStack query, List<? extends CachedRecipe> recipes)
    {
        if (query == null || !(query.getItem() instanceof IFluidContainerItem) || StackInfo.isFluidDisplayItem(query))
            return;
        FluidStack wanted = contents(query);
        recipes.removeIf(recipe ->
        {
            FluidStack made = contents(recipe.getResult().item);
            return wanted == null ? made != null : !DrinkRecipeHandler.sameState(made, wanted);
        });
    }

    @Override
    public String getHandlerId()
    {
        // Keep the stock tab, layout, catalysts, bookmarks and crafting overlays.
        return ShapedRecipeHandler.class.getName();
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results)
    {
        if ("crafting".equals(outputId) || "crafting2x2".equals(outputId))
        {
            stock = new ShapedRecipeHandler();
            stock.loadCraftingRecipes(outputId, results);
            arecipes.addAll(stock.arecipes);
        }
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result)
    {
        super.loadCraftingRecipes(result);
        keepSameContents(result, arecipes);
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();
        // The stock handler's recipes cycle their ingredients on its ticks.
        if (stock != null) stock.onUpdate();
    }
}
