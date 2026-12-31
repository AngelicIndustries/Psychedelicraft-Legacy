package ivorius.psychedelicraft.nei;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.StackInfo;
import ivorius.psychedelicraft.crafting.ItemPouring;
import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pouring a drink from a bottle into a cup in the crafting grid (RecipePourDrink): the bottle in the row above the
 * cup, which takes what fits.
 */
public class PouringRecipeHandler extends PsycheRecipeHandler
{
    @Override
    protected String category() { return "pouring"; }

    private static Item[] cups()
    {
        return new Item[]{PSItems.woodenMug, PSItems.stoneCup, PSItems.glassChalice, PSItems.shotGlass};
    }

    /** A bottle of each colour, full of the fluid. */
    private static List<ItemStack> bottles(FluidStack fluid)
    {
        List<ItemStack> bottles = new ArrayList<>();
        for (int meta = 0; meta < 16; meta++)
        {
            ItemStack bottle = new ItemStack(PSItems.bottle, 1, meta);
            PSItems.bottle.fill(bottle, new FluidStack(fluid, PSItems.bottle.getCapacity(bottle)), true);
            bottles.add(bottle);
        }
        return bottles;
    }

    /** What the overview pours: plain coffee. */
    private static FluidStack example()
    {
        return new FluidStack(PSFluids.coffee, 1);
    }

    private void add(List<ItemStack> sources, Item cupItem)
    {
        ItemStack source = sources.get(0);
        ItemStack cup = new ItemStack(cupItem);
        ItemPouring from = (ItemPouring) source.getItem(), to = (ItemPouring) cupItem;
        if (!from.canPour(source, cup) || !to.canReceivePour(cup, source)) return;
        FluidStack poured = from.drain(source.copy(), to.getCapacity(cup), false);
        ItemStack result = cup.copy();
        if (poured == null || to.fill(result, poured, true) <= 0) return;
        arecipes.add(new PourRecipe(sources, cup, result));
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results)
    {
        if (getOverlayIdentifier().equals(outputId))
            for (Item cup : cups()) add(bottles(example()), cup);
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result)
    {
        FluidStack fluid = StackInfo.getFluid(result);
        if (fluid == null) return;
        // A looked-up fluid fills any cup.
        boolean anyCup = StackInfo.isFluidDisplayItem(result);
        for (Item cup : cups())
            if (anyCup || result.getItem() == cup) add(bottles(fluid), cup);
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient)
    {
        if (StackInfo.isFluidDisplayItem(ingredient)) return;
        if (ingredient.getItem() == PSItems.bottle)
        {
            if (((IFluidContainerItem) PSItems.bottle).getFluid(ingredient) == null) return;
            ItemStack bottle = ingredient.copy();
            bottle.stackSize = 1;
            for (Item cup : cups()) add(Collections.singletonList(bottle), cup);
        }
        else if (FilledContainerShapedHandler.contents(ingredient) == null)
        {
            for (Item cup : cups())
                if (ingredient.getItem() == cup) add(bottles(example()), cup);
        }
    }

    @Override
    public void drawExtras(int recipe)
    {
        note(67, "nei.psychedelicraft.pouring.note");
    }

    private class PourRecipe extends CachedRecipe
    {
        private final List<PositionedStack> inputs = new ArrayList<>();
        private final PositionedStack output;

        private PourRecipe(List<ItemStack> sources, ItemStack cup, ItemStack result)
        {
            // The bottle above the cup, as the grid wants them.
            inputs.add(new PositionedStack(sources, 43, 6));
            inputs.add(new PositionedStack(cup, 43, 24));
            output = new PositionedStack(result, 119, 24);
        }

        @Override
        public List<PositionedStack> getIngredients() { return getCycledIngredients(cycleticks / 20, inputs); }

        @Override
        public PositionedStack getResult() { return output; }
    }
}
