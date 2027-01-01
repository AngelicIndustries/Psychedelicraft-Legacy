package ivorius.psychedelicraft.nei;

import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.GuiUsageRecipe;
import codechicken.nei.recipe.IRecipeHandler;
import codechicken.nei.recipe.ShapelessRecipeHandler;
import codechicken.nei.recipe.StackInfo;
import ivorius.psychedelicraft.blocks.BarrelWood;
import ivorius.psychedelicraft.crafting.RecipeConvertFluidContainer;
import ivorius.psychedelicraft.crafting.RecipeFillDrink;
import ivorius.psychedelicraft.crafting.RecipeMashTub;
import ivorius.psychedelicraft.fluids.FluidAlcohol;
import ivorius.psychedelicraft.items.Drinkware;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.List;

public class DrinkRecipeHandler extends ShapelessRecipeHandler
{
    /** NEI only lists every recipe for its own class, so those come from a stock handler. */
    private ShapelessRecipeHandler stock;

    /** Extend the existing shapeless category after all NEI plugins have registered their handlers. */
    public static void install()
    {
        replace(GuiCraftingRecipe.craftinghandlers, new DrinkRecipeHandler());
        replace(GuiCraftingRecipe.serialCraftingHandlers, new DrinkRecipeHandler());
        replace(GuiUsageRecipe.usagehandlers, new DrinkRecipeHandler());
        replace(GuiUsageRecipe.serialUsageHandlers, new DrinkRecipeHandler());
    }

    private static <T extends IRecipeHandler> void replace(List<T> handlers, T replacement)
    {
        for (int i = 0; i < handlers.size(); i++)
            if (handlers.get(i).getClass() == ShapelessRecipeHandler.class)
                handlers.set(i, replacement);
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();
        // The stock handler's recipes cycle their ingredients on its ticks.
        if (stock != null) stock.onUpdate();
    }

    @Override
    public String getHandlerId()
    {
        // Keep the stock tab, layout, catalysts, bookmarks and crafting overlays.
        return ShapelessRecipeHandler.class.getName();
    }

    private List<ItemStack> containers(ItemStack query)
    {
        List<ItemStack> containers = new ArrayList<>();
        // Also accept containers supplied by other mods when searched directly.
        if (query != null && query.getItem() instanceof IFluidContainerItem && !StackInfo.isFluidDisplayItem(query))
        {
            ItemStack empty = query.copy();
            empty.stackSize = 1;
            ((IFluidContainerItem) empty.getItem()).drain(empty, Integer.MAX_VALUE, true);
            containers.add(empty);
        }
        for (Item item : new Item[]{PSItems.woodenMug, PSItems.stoneCup, PSItems.glassChalice, PSItems.shotGlass,
                PSItems.itemMashTub, PSItems.itemFlask, PSItems.itemDistillery,
                PSItems.bottle, PSItems.molotovCocktail, PSItems.syringe})
        {
            if (Drinkware.shared() && (item == PSItems.stoneCup || item == PSItems.glassChalice || item == PSItems.shotGlass)) continue;
            if (Drinkware.shared() && (item == PSItems.bottle || item == PSItems.molotovCocktail))
            {
                addContainer(containers, new ItemStack(item, 1, 15));
                continue;
            }
            int variants = item == PSItems.bottle || item == PSItems.molotovCocktail ? 16 : 1;
            for (int meta = 0; meta < variants; meta++)
                addContainer(containers, new ItemStack(item, 1, meta));
        }
        if (!Drinkware.sharedBarrel())
            for (BarrelWood wood : BarrelWood.available())
                addContainer(containers, new ItemStack(PSItems.itemBarrel, 1, wood.metadata));
        return containers;
    }

    private static void addContainer(List<ItemStack> containers, ItemStack empty)
    {
        for (ItemStack existing : containers)
            if (ItemStack.areItemStacksEqual(existing, empty)) return;
        containers.add(empty);
    }

    private List<DrinkRecipe> recipes(ItemStack query)
    {
        List<DrinkRecipe> recipes = new ArrayList<>();
        List<ItemStack> containers = containers(query);
        for (Object registered : CraftingManager.getInstance().getRecipeList())
        {
            if (!(registered instanceof RecipeFillDrink)) continue;
            RecipeFillDrink recipe = (RecipeFillDrink) registered;
            if (recipe.getRecipeSize() > 9) continue;
            for (ItemStack empty : containers)
            {
                ItemStack input = recipe.getDisplayInput(empty);
                if (input == null) continue;
                FluidStack fluid = recipe.getFluidOutput(empty);
                ItemStack filled = empty.copy();
                IFluidContainerItem container = (IFluidContainerItem) filled.getItem();
                if (container.fill(filled, fluid.copy(), false) != fluid.amount) continue;
                container.fill(filled, fluid.copy(), true);
                recipes.add(new DrinkRecipe(recipe, input, filled, fluid.amount));
            }
        }
        return recipes;
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results)
    {
        if ("crafting".equals(outputId) || "crafting2x2".equals(outputId))
        {
            // Delegate to an actual stock instance: NEI guards these paths with getClass() checks.
            stock = new ShapelessRecipeHandler();
            stock.loadCraftingRecipes(outputId, results);
            arecipes.addAll(stock.arecipes);
            for (DrinkRecipe recipe : recipes(null))
                if (!"crafting2x2".equals(outputId) || recipe.ingredients.size() <= 4) arecipes.add(recipe);
            for (RecipeConvertFluidContainer recipe : conversions())
                if (!"crafting2x2".equals(outputId) || recipe.getRecipeSize() <= 4) arecipes.add(new ConvertRecipe(recipe, null));
        }
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result)
    {
        super.loadCraftingRecipes(result);
        FilledContainerShapedHandler.keepSameContents(result, arecipes);
        // Removing the wick recovers an existing drink. Show that on U for the
        // cocktail, so R on a filled bottle leads to its ingredients or process.
        if (!StackInfo.isFluidDisplayItem(result)
                && (result.getItem() != PSItems.bottle || containedFluid(result) == null))
            for (RecipeConvertFluidContainer recipe : conversions())
                if (recipe.getRecipeOutput().getItem() == result.getItem()
                        && recipe.getRecipeOutput().getItemDamage() == result.getItemDamage())
                    arecipes.add(new ConvertRecipe(recipe, containedFluid(result)));
        FluidStack fluid = StackInfo.getFluid(result);
        if (fluid == null) return;
        for (DrinkRecipe recipe : recipes(result))
            if ((StackInfo.isFluidDisplayItem(result) || recipe.result.item.isItemEqual(result))
                    && sameState(StackInfo.getFluid(recipe.result.item), fluid))
                arecipes.add(recipe);
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient)
    {
        super.loadUsageRecipes(ingredient);
        // Vat recipes take an empty vat, but NEI matches ingredients without their NBT.
        if (ingredient.getItem() == PSItems.itemMashTub && FilledContainerShapedHandler.contents(ingredient) != null)
            arecipes.removeIf(recipe -> needsEmptyVat(recipe.getResult().item));
        for (DrinkRecipe recipe : recipes(ingredient))
        {
            // Mixing requires a full container of water. Other recipes show an empty container.
            boolean matches = recipe.ingredients.get(0).containsWithNBT(ingredient);
            for (int i = 1; i < recipe.ingredients.size(); i++)
                matches |= recipe.ingredients.get(i).contains(ingredient);
            if (matches) arecipes.add(recipe);
        }
        if (!StackInfo.isFluidDisplayItem(ingredient))
            for (RecipeConvertFluidContainer recipe : conversions())
                for (Object item : recipe.recipeItems)
                    if (matches(item, ingredient))
                    {
                        // The liquid in a container used here carries over.
                        boolean container = ingredient.getItem() instanceof IFluidContainerItem;
                        arecipes.add(new ConvertRecipe(recipe, container ? containedFluid(ingredient) : null));
                        break;
                    }
    }

    @Override
    public List<String> handleItemTooltip(GuiRecipe<?> gui, ItemStack stack, List<String> tooltip, int recipeIndex)
    {
        super.handleItemTooltip(gui, stack, tooltip, recipeIndex);
        // NEI also asks with nothing under the mouse.
        if (stack == null) return tooltip;
        CachedRecipe cached = arecipes.get(recipeIndex);
        if (cached instanceof DrinkRecipe)
        {
            DrinkRecipe recipe = (DrinkRecipe) cached;
            if (recipe.result.item.isItemEqual(stack)
                    && sameState(StackInfo.getFluid(stack), StackInfo.getFluid(recipe.result.item)))
                tooltip.add(StatCollector.translateToLocalFormatted("nei.psychedelicraft.drinkPreparation.amount", recipe.amount));
        }
        else if (cached instanceof ConvertRecipe && ((ConvertRecipe) cached).result.item.isItemEqual(stack))
            tooltip.add(StatCollector.translateToLocal("nei.psychedelicraft.convert.keeps"));
        return tooltip;
    }

    /** Turning a bottle into a molotov cocktail and back, keeping its liquid. */
    private static List<RecipeConvertFluidContainer> conversions()
    {
        List<RecipeConvertFluidContainer> conversions = new ArrayList<>();
        for (Object registered : CraftingManager.getInstance().getRecipeList())
            if (registered instanceof RecipeConvertFluidContainer)
                conversions.add((RecipeConvertFluidContainer) registered);
        return conversions;
    }

    private static boolean matches(Object item, ItemStack stack)
    {
        if (item instanceof ItemStack) return OreDictionary.itemMatches((ItemStack) item, stack, false);
        if (item instanceof List)
            for (Object option : (List<?>) item)
                if (option instanceof ItemStack && OreDictionary.itemMatches((ItemStack) option, stack, false)) return true;
        return false;
    }

    private static FluidStack containedFluid(ItemStack stack)
    {
        return stack.getItem() instanceof IFluidContainerItem ? ((IFluidContainerItem) stack.getItem()).getFluid(stack) : null;
    }

    private static ItemStack filled(ItemStack container, FluidStack fluid)
    {
        ItemStack stack = container.copy();
        stack.stackSize = 1;
        if (fluid != null && stack.getItem() instanceof IFluidContainerItem)
            ((IFluidContainerItem) stack.getItem()).fill(stack, fluid.copy(), true);
        return stack;
    }

    private static List<Object> ingredients(RecipeFillDrink recipe, ItemStack input)
    {
        List<Object> ingredients = new ArrayList<>();
        ingredients.add(input.copy());
        ingredients.addAll(recipe.recipeItems);
        return ingredients;
    }

    private class ConvertRecipe extends CachedShapelessRecipe
    {
        private ConvertRecipe(RecipeConvertFluidContainer recipe, FluidStack fluid)
        {
            super(conversionIngredients(recipe, fluid), filled(recipe.getRecipeOutput(), fluid));
        }
    }

    private static List<Object> conversionIngredients(RecipeConvertFluidContainer recipe, FluidStack fluid)
    {
        List<Object> ingredients = new ArrayList<>();
        for (Object item : recipe.recipeItems)
            ingredients.add(item instanceof ItemStack && ((ItemStack) item).getItem() instanceof IFluidContainerItem
                    ? filled((ItemStack) item, fluid) : item);
        return ingredients;
    }

    private class DrinkRecipe extends CachedShapelessRecipe
    {
        private final int amount;

        private DrinkRecipe(RecipeFillDrink recipe, ItemStack input, ItemStack filled, int amount)
        {
            super(ingredients(recipe, input), filled.copy());
            this.amount = amount;
        }
    }

    private static boolean needsEmptyVat(ItemStack result)
    {
        for (Object recipe : CraftingManager.getInstance().getRecipeList())
            if (recipe instanceof RecipeMashTub && ItemStack.areItemStacksEqual(((RecipeMashTub) recipe).getRecipeOutput(), result))
                return true;
        return false;
    }

    /** Volume is not identity. Missing alcohol tags mean zero, but unrelated NBT still matters. */
    static boolean sameState(FluidStack first, FluidStack second)
    {
        if (first == null || second == null || first.getFluid() != second.getFluid()) return false;
        return normalized(first).isFluidEqual(normalized(second));
    }

    private static FluidStack normalized(FluidStack source)
    {
        FluidStack copy = source.copy();
        if (copy.getFluid() instanceof FluidAlcohol)
        {
            FluidAlcohol alcohol = (FluidAlcohol) copy.getFluid();
            alcohol.setFermentation(copy, alcohol.getFermentation(copy));
            alcohol.setDistillation(copy, alcohol.getDistillation(copy));
            alcohol.setMaturation(copy, alcohol.getMaturation(copy));
            alcohol.setIsVinegar(copy, alcohol.isVinegar(copy));
        }
        return copy;
    }
}
