package ivorius.psychedelicraft.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.StackInfo;
import ivorius.psychedelicraft.config.PSConfig;
import ivorius.psychedelicraft.fluids.FluidSlurry;
import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.awt.Rectangle;
import java.util.List;

/** Slurry left in a wooden vat hardens into dirt. */
public class SlurryRecipeHandler extends PsycheRecipeHandler
{
    @Override
    protected String category() { return "slurry"; }

    @Override
    public void loadTransferRects()
    {
        transferRects.add(new RecipeTransferRect(new Rectangle(72, 24, 24, 16), getOverlayIdentifier()));
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results)
    {
        if (getOverlayIdentifier().equals(outputId))
            arecipes.add(new SlurryRecipe());
        else
            super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result)
    {
        if (result.getItem() == Item.getItemFromBlock(Blocks.dirt) && result.getItemDamage() == 0)
            arecipes.add(new SlurryRecipe());
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient)
    {
        FluidStack fluid = StackInfo.getFluid(ingredient);
        if (fluid != null && fluid.getFluid() == PSFluids.slurry)
            arecipes.add(new SlurryRecipe());
    }

    @Override
    public void drawBackground(int recipe)
    {
        GuiDraw.drawRect(0, 0, 166, HEIGHT, 0xffeeeeee);
        GuiDraw.changeTexture("minecraft:textures/gui/container/furnace.png");
        GuiDraw.drawTexturedModalRect(24, 23, 55, 16, 18, 18);
        GuiDraw.drawTexturedModalRect(118, 23, 55, 16, 18, 18);
        GuiDraw.drawTexturedModalRect(72, 24, 79, 34, 24, 16);
    }

    @Override
    public void drawExtras(int recipe)
    {
        GuiDraw.changeTexture("minecraft:textures/gui/container/furnace.png");
        drawProgressBar(72, 24, 176, 14, 24, 16, 40, 0);
        note(48, "nei.psychedelicraft.slurry.note");
    }

    @Override
    public List<String> handleTooltip(GuiRecipe<?> gui, List<String> tooltip, int recipe)
    {
        if (mouseOver(gui, recipe, 72, 24, 24, 16))
            tooltip.add(text("nei.psychedelicraft.slurry.time", duration(PSConfig.slurryHardeningTime)));
        return super.handleTooltip(gui, tooltip, recipe);
    }

    private static FluidStack slurry()
    {
        return new FluidStack(PSFluids.slurry, FluidSlurry.FLUID_PER_DIRT);
    }

    private class SlurryRecipe extends CachedRecipe
    {
        private final PositionedStack input = new PositionedStack(PSFluids.filledStack(PSItems.itemMashTub, slurry()), 25, 24);
        private final PositionedStack output = new PositionedStack(new ItemStack(Blocks.dirt), 119, 24);

        @Override
        public PositionedStack getIngredient() { return input; }

        @Override
        public PositionedStack getResult() { return output; }
    }
}
