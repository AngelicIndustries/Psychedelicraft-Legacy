package ivorius.psychedelicraft.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.GuiRecipe;
import ivorius.psychedelicraft.crafting.DryingRegistry;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.List;

public class DryingRecipeHandler extends PsycheRecipeHandler
{
    @Override
    protected String category() { return "drying"; }

    @Override
    public String getGuiTexture() { return "psychedelicraft:textures/mod/guiDryingTable.png"; }

    @Override
    public void drawBackground(int recipe)
    {
        super.drawBackground(recipe);
        // The recipe crop starts below the sun. Redraw it with its full outline and a top margin.
        GuiDraw.drawTexturedModalRect(140, 0, 145, 3, 27, 26);
    }

    private List<DryingRecipe> recipes()
    {
        List<DryingRecipe> recipes = new ArrayList<>();
        for (Object source : DryingRegistry.allDryingSources())
        {
            Object ingredient = source;
            if (source instanceof String) ingredient = OreDictionary.getOres((String) source);
            else if (source instanceof Item) ingredient = new ItemStack((Item) source, 1, OreDictionary.WILDCARD_VALUE);
            else if (source instanceof Block) ingredient = new ItemStack((Block) source, 1, OreDictionary.WILDCARD_VALUE);
            if (ingredient instanceof List && ((List<?>) ingredient).isEmpty()) continue;
            recipes.add(new DryingRecipe(source, ingredient));
        }
        return recipes;
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results)
    {
        if (getOverlayIdentifier().equals(outputId)) arecipes.addAll(recipes());
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result)
    {
        for (DryingRecipe recipe : recipes())
            if (recipe.output.containsWithNBT(result)) arecipes.add(recipe);
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient)
    {
        for (DryingRecipe recipe : recipes())
            if (recipe.inputs.get(0).containsWithNBT(ingredient)) arecipes.add(recipe);
    }

    @Override
    public void drawExtras(int recipe)
    {
        GuiDraw.changeTexture(getGuiTexture());
        drawProgressBar(83, 23, 176, 42, 25, 16, 40, 0);
        note(67, "nei.psychedelicraft.drying.conditions");
    }

    @Override
    public List<String> handleTooltip(GuiRecipe<?> gui, List<String> tooltip, int recipe)
    {
        if (mouseOver(gui, recipe, 83, 23, 25, 16))
        {
            Object source = ((DryingRecipe) arecipes.get(recipe)).source;
            tooltip.add(text("nei.psychedelicraft.drying.wooden", duration(DryingRegistry.duration(source, false))));
            tooltip.add(text("nei.psychedelicraft.drying.iron", duration(DryingRegistry.duration(source, true))));
            tooltip.add(text("nei.psychedelicraft.drying.warmth"));
        }
        return super.handleTooltip(gui, tooltip, recipe);
    }

    private class DryingRecipe extends CachedRecipe
    {
        private final Object source;
        private final List<PositionedStack> inputs = new ArrayList<>();
        private final PositionedStack output;

        private DryingRecipe(Object source, Object ingredient)
        {
            this.source = source;
            for (int i = 0; i < 9; i++)
            {
                PositionedStack slot = new PositionedStack(ingredient, 25 + i % 3 * 18, 6 + i / 3 * 18);
                for (ItemStack stack : slot.items) stack.stackSize = 1;
                inputs.add(slot);
            }
            output = new PositionedStack(DryingRegistry.dryingResult(source), 119, 24);
        }

        @Override
        public List<PositionedStack> getIngredients() { return getCycledIngredients(cycleticks / 20, inputs); }

        @Override
        public PositionedStack getResult() { return output; }
    }
}
