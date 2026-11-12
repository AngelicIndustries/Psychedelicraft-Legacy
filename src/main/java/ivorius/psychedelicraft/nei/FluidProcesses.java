package ivorius.psychedelicraft.nei;

import ivorius.psychedelicraft.blocks.TileEntityDistillery;
import ivorius.psychedelicraft.blocks.TileEntityMashTub;
import ivorius.psychedelicraft.fluids.*;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Recipe descriptions derived from the same operations the machines execute, on copies only. */
public final class FluidProcesses
{
    public enum Process { FERMENTATION, MATURATION, DISTILLATION }

    private FluidProcesses() {}

    public static final class Step
    {
        public final FluidStack input;
        public final FluidStack output;
        public final FluidStack residue;
        public final ItemStack solid;
        public final int ticks;

        private Step(FluidStack input, FluidStack output, FluidStack residue, ItemStack solid, int ticks)
        {
            this.input = input;
            this.output = solid == null ? output : null;
            this.residue = residue;
            this.solid = solid;
            this.ticks = ticks;
        }
    }

    public static int capacity(Process process)
    {
        return process == Process.DISTILLATION ? TileEntityDistillery.DISTILLERY_CAPACITY : TileEntityMashTub.MASH_TUB_CAPACITY;
    }

    public static Step forward(Process process, FluidStack source)
    {
        if (source == null || source.amount <= 0 || source.amount > capacity(process))
            return null;
        FluidStack output = source.copy();
        int ticks;
        FluidStack residue = null;
        ItemStack solid = null;
        if (source.getFluid() instanceof FluidAlcohol)
        {
            FluidAlcohol alcohol = (FluidAlcohol) source.getFluid();
            if (process == Process.DISTILLATION)
            {
                if (alcohol.getDistillation(source) == Integer.MAX_VALUE)
                    return null;
                ticks = alcohol.distillationTime(source);
                if (ticks < 0) return null;
                residue = alcohol.distillStep(output);
            }
            else
            {
                if (process == Process.MATURATION && alcohol.getMaturation(source) == Integer.MAX_VALUE)
                    return null;
                boolean open = process == Process.FERMENTATION;
                ticks = alcohol.fermentationTime(source, open);
                if (ticks < 0) return null;
                alcohol.fermentStep(output, open);
            }
        }
        else if (source.getFluid() instanceof FluidSlurry && process == Process.FERMENTATION)
        {
            FluidSlurry slurry = (FluidSlurry) source.getFluid();
            ticks = slurry.fermentationTime(source, true);
            if (ticks < 0) return null;
            solid = slurry.fermentStep(output, true);
        }
        else return null;

        // An already acetified vat keeps ticking without producing anything new.
        if (solid == null && (output.amount <= 0 || sameState(source, output)))
            return null;
        return new Step(source.copy(), output, residue, solid, ticks);
    }

    /** Finds the preceding stage, including ages/distillation counts absent from the creative inventory. */
    public static Step preceding(Process process, FluidStack target)
    {
        if (target == null || !(target.getFluid() instanceof FluidAlcohol)) return null;
        FluidAlcohol alcohol = (FluidAlcohol) target.getFluid();
        FluidStack input = target.copy();
        input.amount = capacity(process);
        if (process == Process.DISTILLATION)
        {
            int distillation = alcohol.getDistillation(target);
            if (distillation == 0) return null;
            alcohol.setDistillation(input, distillation - 1);
        }
        else if (process == Process.MATURATION)
        {
            int maturation = alcohol.getMaturation(target);
            if (maturation == 0) return null;
            alcohol.setMaturation(input, maturation - 1);
        }
        else if (alcohol.isVinegar(target))
            alcohol.setIsVinegar(input, false);
        else
        {
            // Liquid already distilled or aged went through fermentation before that, not after.
            if (alcohol.getDistillation(target) > 0 || alcohol.getMaturation(target) > 0) return null;
            int fermentation = alcohol.getFermentation(target);
            if (fermentation == 0) return null;
            alcohol.setFermentation(input, fermentation - 1);
        }
        Step step = forward(process, input);
        return step != null && sameState(step.output, target) ? step : null;
    }

    public static List<Step> examples(Process process)
    {
        List<Step> steps = new ArrayList<>();
        List<Fluid> fluids = new ArrayList<>(FluidRegistry.getRegisteredFluids().values());
        fluids.sort(Comparator.comparing(Fluid::getName));
        for (Fluid fluid : fluids)
        {
            if (fluid instanceof FluidAlcohol)
            {
                List<FluidStack> states = new ArrayList<>();
                FluidAlcohol alcohol = (FluidAlcohol) fluid;
                alcohol.addCreativeSubtypes(FluidFermentable.SUBTYPE_OPEN, states);
                alcohol.addCreativeSubtypes(FluidFermentable.SUBTYPE_CLOSED, states);
                for (FluidStack state : states)
                {
                    state.amount = capacity(process);
                    add(steps, forward(process, state));
                    add(steps, preceding(process, state));
                }
            }
            else if (fluid instanceof FluidSlurry)
                add(steps, forward(process, new FluidStack(fluid, FluidSlurry.FLUID_PER_DIRT)));
        }
        return steps;
    }

    public static void add(List<Step> steps, Step candidate)
    {
        if (candidate == null) return;
        for (Step step : steps)
            if (sameState(step.input, candidate.input)) return;
        steps.add(candidate);
    }

    /** Volume is not identity. Missing alcohol tags mean zero, but unrelated NBT still matters. */
    public static boolean sameState(FluidStack first, FluidStack second)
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
