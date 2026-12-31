package ivorius.psychedelicraft.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.StackInfo;
import ivorius.psychedelicraft.crafting.MashingRecipe;
import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.awt.Rectangle;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

/** Mashing in a placed wooden vat. The crafting grid recipes still take an empty vat. */
public class MashingRecipeHandler extends PsycheRecipeHandler
{
    private boolean fillingBarrel;
    private static final String FURNACE = "minecraft:textures/gui/container/furnace.png";

    @Override
    protected String category() { return "mashing"; }

    @Override
    public void loadTransferRects()
    {
        transferRects.add(new RecipeTransferRect(new Rectangle(108, 16, 24, 16), getOverlayIdentifier()));
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results)
    {
        if (getOverlayIdentifier().equals(outputId))
        {
            arecipes.add(new Mash(true));
            addRecipes(null, null);
            arecipes.add(new Mash(false));
        }
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result)
    {
        fillingBarrel = result.getItem() == PSItems.itemBarrel;
        FluidStack fluid = StackInfo.getFluid(result);
        if (fluid == null) return;
        if (result.getItem() == PSItems.itemMashTub && fluid.getFluid() == FluidRegistry.WATER)
            arecipes.add(new Mash(true));
        else if (fluid.getFluid() == PSFluids.slurry)
            arecipes.add(new Mash(false));
        else addRecipes(fluid, null);
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient)
    {
        FluidStack fluid = StackInfo.getFluid(ingredient);
        if (ingredient.getItem() == Items.water_bucket)
            arecipes.add(new Mash(true));
        else if (fluid == null)
            addRecipes(null, ingredient);
        else if (fluid.getFluid() == FluidRegistry.WATER
                && (ingredient.getItem() == PSItems.itemMashTub || StackInfo.isFluidDisplayItem(ingredient)))
            addRecipes(null, null);
    }

    private void addRecipes(FluidStack result, ItemStack ingredient)
    {
        for (MashingRecipe recipe : MashingRecipe.all())
        {
            FluidStack output = new FluidStack(recipe.output, MashingRecipe.MIN_WATER);
            if (result != null && !DrinkRecipeHandler.sameState(output, result)) continue;

            List<List<ItemStack>> slots = recipe.ingredients();
            if (slots.stream().anyMatch(List::isEmpty)) continue;
            if (ingredient != null && !recipe.uses(ingredient)) continue;
            arecipes.add(new Mash(slots, output));
        }
    }

    @Override
    public void drawBackground(int recipe)
    {
        GuiDraw.drawRect(0, 0, 166, HEIGHT, 0xffeeeeee);
        GuiDraw.changeTexture(FURNACE);
        for (PositionedStack slot : ((Mash) arecipes.get(recipe)).inputs)
            GuiDraw.drawTexturedModalRect(slot.relx - 1, slot.rely - 1, 55, 16, 18, 18);
        GuiDraw.drawTexturedModalRect(139, 15, 55, 16, 18, 18);
        GuiDraw.drawTexturedModalRect(108, 16, 79, 34, 24, 16);
    }

    @Override
    public void drawExtras(int recipe)
    {
        GuiDraw.changeTexture(FURNACE);
        drawProgressBar(108, 16, 176, 14, 24, 16, 40, 0);
        Mash mash = (Mash) arecipes.get(recipe);
        String key = fillingBarrel && mash.timed ? "barrel" : mash.note;
        note(50, "nei.psychedelicraft.mashing." + key, String.format("%,d", MashingRecipe.MIN_WATER));
    }

    @Override
    public List<String> handleTooltip(GuiRecipe<?> gui, List<String> tooltip, int recipe)
    {
        if (((Mash) arecipes.get(recipe)).timed && mouseOver(gui, recipe, 108, 16, 24, 16))
        {
            DecimalFormat seconds = new DecimalFormat("0.#");
            tooltip.add(text("nei.psychedelicraft.mashing.time",
                    seconds.format(MashingRecipe.MIN_TICKS / 20.0), seconds.format(MashingRecipe.MAX_TICKS / 20.0)));
        }
        return super.handleTooltip(gui, tooltip, recipe);
    }

    private class Mash extends CachedRecipe
    {
        private final List<PositionedStack> inputs = new ArrayList<>();
        private final PositionedStack output;

        private final String note;
        private final boolean timed;

        /** How to get the water used in mashing, or the slurry used in hardening. */
        private Mash(boolean water)
        {
            note = water ? "water" : "slurry";
            timed = false;
            for (int i = 0; i < (water ? 4 : 8); i++)
                inputs.add(new PositionedStack(new ItemStack(water ? Items.water_bucket : Items.stick),
                        5 + i % 4 * 18, water ? 16 : 7 + i / 4 * 18));
            FluidStack base = new FluidStack(FluidRegistry.WATER, MashingRecipe.MIN_WATER);
            inputs.add(new PositionedStack(water ? new ItemStack(PSItems.itemMashTub)
                    : PSFluids.filledStack(PSItems.itemMashTub, base), 85, 16));
            output = new PositionedStack(PSFluids.filledStack(PSItems.itemMashTub,
                    water ? base : new FluidStack(PSFluids.slurry, MashingRecipe.MIN_WATER)), 140, 16);
        }

        private Mash(List<List<ItemStack>> slots, FluidStack result)
        {
            note = "note";
            timed = true;
            for (int i = 0; i < slots.size(); i++)
            {
                List<ItemStack> choices = new ArrayList<>();
                for (ItemStack option : slots.get(i))
                {
                    ItemStack single = option.copy();
                    single.stackSize = 1;
                    choices.add(single);
                }
                inputs.add(new PositionedStack(choices, 5 + i % 4 * 18, 7 + i / 4 * 18));
            }
            FluidStack water = new FluidStack(FluidRegistry.WATER, MashingRecipe.MIN_WATER);
            inputs.add(new PositionedStack(PSFluids.filledStack(PSItems.itemMashTub, water), 85, 16));
            output = new PositionedStack(PSFluids.filledStack(PSItems.itemMashTub, result), 140, 16);
        }

        @Override
        public List<PositionedStack> getIngredients() { return getCycledIngredients(cycleticks / 20, inputs); }

        @Override
        public PositionedStack getResult() { return output; }
    }
}
