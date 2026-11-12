package ivorius.psychedelicraft.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.StackInfo;
import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static ivorius.psychedelicraft.nei.FluidProcesses.Process;

public abstract class FluidProcessRecipeHandler extends PsycheRecipeHandler
{
    protected abstract Process process();

    @Override
    protected String category() { return process().name().toLowerCase(Locale.ROOT); }

    public static class Fermentation extends FluidProcessRecipeHandler
    {
        @Override
        protected Process process() { return Process.FERMENTATION; }
    }

    public static class Maturation extends FluidProcessRecipeHandler
    {
        @Override
        protected Process process() { return Process.MATURATION; }
    }

    public static class Distillation extends FluidProcessRecipeHandler
    {
        @Override
        protected Process process() { return Process.DISTILLATION; }
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results)
    {
        if (getOverlayIdentifier().equals(outputId))
            for (FluidProcesses.Step step : FluidProcesses.examples(process())) arecipes.add(new FluidRecipe(step));
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result)
    {
        FluidStack fluid = StackInfo.getFluid(result);
        List<FluidProcesses.Step> steps = new ArrayList<>();
        FluidProcesses.add(steps, FluidProcesses.preceding(process(), fluid));
        for (FluidProcesses.Step step : FluidProcesses.examples(process()))
            if (FluidProcesses.sameState(step.output, fluid) || FluidProcesses.sameState(step.residue, fluid)
                    || step.solid != null && new PositionedStack(step.solid, 0, 0).containsWithNBT(result))
                FluidProcesses.add(steps, step);
        for (FluidProcesses.Step step : steps) arecipes.add(new FluidRecipe(step));
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient)
    {
        FluidStack fluid = StackInfo.getFluid(ingredient);
        if (fluid == null) return;
        List<FluidProcesses.Step> steps = new ArrayList<>();
        FluidStack batch = fluid.copy();
        batch.amount = batch.amount <= 0 ? FluidProcesses.capacity(process()) : Math.min(batch.amount, FluidProcesses.capacity(process()));
        FluidProcesses.add(steps, FluidProcesses.forward(process(), batch));
        for (FluidProcesses.Step step : FluidProcesses.examples(process()))
            if (FluidProcesses.sameState(step.input, fluid)) FluidProcesses.add(steps, step);
        for (FluidProcesses.Step step : steps) arecipes.add(new FluidRecipe(step));
    }

    @Override
    public void drawBackground(int recipe)
    {
        GuiDraw.drawRect(0, 0, 166, HEIGHT, 0xffeeeeee);
        slot(25, 24);
        slot(119, 24);
        if (((FluidRecipe) arecipes.get(recipe)).step.residue != null) slot(119, 52);
        GuiDraw.changeTexture("psychedelicraft:textures/mod/guiDryingTable.png");
        GuiDraw.drawTexturedModalRect(76, 24, 88, 34, 25, 16);
    }

    private void slot(int x, int y)
    {
        GuiDraw.changeTexture("minecraft:textures/gui/container/furnace.png");
        GuiDraw.drawTexturedModalRect(x - 1, y - 1, 55, 16, 18, 18);
    }

    @Override
    public void drawExtras(int recipe)
    {
        FluidProcesses.Step step = ((FluidRecipe) arecipes.get(recipe)).step;
        note(5, "nei.psychedelicraft.process.time", String.format(Locale.ROOT, "%.1f", step.ticks / 20.0));
        amount(33, 43, step.input);
        amount(127, 43, step.output);
        if (step.residue != null)
        {
            note(57, "nei.psychedelicraft.process.residue");
            amount(127, 70, step.residue);
        }
        note(80, "nei.psychedelicraft." + (step.solid != null ? "slurry" : category()) + ".note");
        note(114, "nei.psychedelicraft.process.containers");
    }

    private void amount(int centerX, int y, FluidStack fluid)
    {
        if (fluid == null) return;
        String label = fluid.amount + " mB";
        net.minecraft.client.gui.FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        font.drawString(label, centerX - font.getStringWidth(label) / 2, y, 0x404040);
    }

    private IFluidContainerItem displayContainer()
    {
        if (process() == Process.MATURATION) return PSItems.itemBarrel;
        if (process() == Process.FERMENTATION) return PSItems.itemMashTub;
        return PSItems.itemFlask;
    }

    private class FluidRecipe extends CachedRecipe
    {
        private final FluidProcesses.Step step;
        private final PositionedStack input;
        private final PositionedStack output;
        private final List<PositionedStack> others = new ArrayList<>();

        private FluidRecipe(FluidProcesses.Step step)
        {
            this.step = step;
            // NEI's generic fluid display item drops fluid NBT. Real containers retain every stage.
            input = new PositionedStack(PSFluids.filledStack(displayContainer(), step.input), 25, 24);
            output = new PositionedStack(step.solid != null ? step.solid : PSFluids.filledStack(displayContainer(), step.output), 119, 24);
            if (step.residue != null)
                others.add(new PositionedStack(PSFluids.filledStack(displayContainer(), step.residue), 119, 52));
        }

        @Override
        public PositionedStack getIngredient() { return input; }

        @Override
        public PositionedStack getResult() { return output; }

        @Override
        public List<PositionedStack> getOtherStacks() { return others; }
    }
}
