package ivorius.psychedelicraft.nei;

import ivorius.psychedelicraft.fluids.DrinkType;
import ivorius.psychedelicraft.fluids.DrinkTypes;
import ivorius.psychedelicraft.fluids.FluidAlcohol;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * How to brew each named drink. Routes run the machines' own steps on copies, so they follow the same rules as the
 * vat, distillery and barrel.
 */
public final class DrinkRoutes
{
    /** Starting volume. Distilling loses some of it, which the routes don't show. */
    public static final int VOLUME = 1000;

    public enum Action
    {
        FERMENT, DISTILL, MATURE, ACETIFY
    }

    public static final class Stage
    {
        public final Action action;
        public final int count;
        public final int ticksPerStep;
        public final FluidStack result;

        private Stage(Action action, int count, int ticksPerStep, FluidStack result)
        {
            this.action = action;
            this.count = count;
            this.ticksPerStep = ticksPerStep;
            this.result = result;
        }
    }

    public static final class Route
    {
        public final FluidStack start;
        public final List<Stage> stages;

        private Route(FluidStack start, List<Stage> stages)
        {
            this.start = start;
            this.stages = stages;
        }

        public FluidStack result()
        {
            return stages.get(stages.size() - 1).result;
        }

        public FluidAlcohol alcohol()
        {
            return (FluidAlcohol) start.getFluid();
        }

        /** Routes with the same steps and the same kind of drink at the end share a page in the overview. */
        public String shape()
        {
            StringBuilder shape = new StringBuilder(alcohol().getDrinkType(result()).key());
            for (Stage stage : stages)
                shape.append(' ').append(stage.action).append(stage.count);
            return shape.toString();
        }
    }

    private DrinkRoutes() {}

    public static List<FluidAlcohol> alcohols()
    {
        List<FluidAlcohol> alcohols = new ArrayList<>();
        for (Fluid fluid : FluidRegistry.getRegisteredFluids().values())
            if (fluid instanceof FluidAlcohol)
                alcohols.add((FluidAlcohol) fluid);
        alcohols.sort(Comparator.comparing(Fluid::getName));
        return alcohols;
    }

    // Predicates are ordered for naming. In NEI show the shortest processes
    // first and keep vinegar after drinks that can still be aged or distilled.
    private static final Comparator<Route> PROCESS_ORDER = Comparator
            .comparing((Route route) -> route.alcohol().getDrinkType(route.result()).isVinegar())
            .thenComparingInt(route -> route.stages.size())
            .thenComparingInt(route -> route.stages.stream().mapToInt(stage -> stage.count).sum());

    /** One route to each of the liquid's named drinks. */
    public static List<Route> named(FluidAlcohol alcohol)
    {
        List<Route> routes = new ArrayList<>();
        FluidStack base = new FluidStack(alcohol, VOLUME);
        for (DrinkTypes.Variant variant : alcohol.getDrinkTypes().variants())
        {
            Route route = between(base, alcohol.earliestStack(VOLUME, variant.predicate));
            if (route != null && alcohol.getDrinkType(route.result()) == variant.type)
                routes.add(route);
        }
        routes.sort(PROCESS_ORDER);
        return routes;
    }

    /** The route to exactly this state, from the untouched liquid. */
    public static Route to(FluidStack target)
    {
        if (target == null || !(target.getFluid() instanceof FluidAlcohol))
            return null;
        return between(new FluidStack(target.getFluid(), VOLUME), target);
    }

    /** Every drink this state can still become, one route each. */
    public static List<Route> from(FluidStack start)
    {
        List<Route> routes = new ArrayList<>();
        if (start == null || !(start.getFluid() instanceof FluidAlcohol))
            return routes;
        FluidAlcohol alcohol = (FluidAlcohol) start.getFluid();
        FluidStack batch = start.copy();
        batch.amount = VOLUME;
        DrinkType current = alcohol.getDrinkType(batch);
        for (DrinkTypes.Variant variant : alcohol.getDrinkTypes().variants())
        {
            if (variant.type == current)
                continue;
            // Keep what was already done and add what the drink needs. Distilling takes the aging away.
            FluidStack earliest = alcohol.earliestStack(VOLUME, variant.predicate);
            int distillation = Math.max(alcohol.getDistillation(batch), alcohol.getDistillation(earliest));
            int maturation = distillation > alcohol.getDistillation(batch) ? alcohol.getMaturation(earliest)
                    : Math.max(alcohol.getMaturation(batch), alcohol.getMaturation(earliest));
            FluidStack target = alcohol.stateStack(VOLUME,
                    Math.max(alcohol.getFermentation(batch), alcohol.getFermentation(earliest)),
                    distillation, maturation,
                    alcohol.isVinegar(batch) || alcohol.isVinegar(earliest));
            Route route = between(batch, target);
            if (route != null && alcohol.getDrinkType(route.result()) == variant.type)
                routes.add(route);
        }
        routes.sort(PROCESS_ORDER);
        return routes;
    }

    /** From one state to another, or null when the machines can't get there or there's nothing to do. */
    public static Route between(FluidStack start, FluidStack target)
    {
        FluidAlcohol alcohol = (FluidAlcohol) start.getFluid();
        FluidStack current = start.copy();
        List<Stage> stages = new ArrayList<>();

        // Upstream's order: ferment, distill, age, then sour.
        boolean reached = run(stages, current, Action.FERMENT, alcohol.getFermentation(target) - alcohol.getFermentation(current))
                && run(stages, current, Action.DISTILL, alcohol.getDistillation(target) - alcohol.getDistillation(current))
                && run(stages, current, Action.MATURE, alcohol.getMaturation(target) - alcohol.getMaturation(current))
                && run(stages, current, Action.ACETIFY, alcohol.isVinegar(target) && !alcohol.isVinegar(current) ? 1 : 0);

        if (!reached || stages.isEmpty() || !sameState(alcohol, current, target))
            return null;
        return new Route(start.copy(), stages);
    }

    private static boolean run(List<Stage> stages, FluidStack current, Action action, int count)
    {
        if (count < 0)
            return false;
        if (count == 0)
            return true;

        int ticks = ticks(action, current);
        for (int i = 0; i < count; i++)
        {
            if (ticks(action, current) < 0)
                return false;
            apply(action, current);
        }
        stages.add(new Stage(action, count, ticks, current.copy()));
        return true;
    }

    private static int ticks(Action action, FluidStack stack)
    {
        FluidAlcohol alcohol = (FluidAlcohol) stack.getFluid();
        boolean fermented = alcohol.getFermentation(stack) >= alcohol.fermentationSteps;
        switch (action)
        {
            case FERMENT:
                return fermented ? -1 : alcohol.fermentationTime(stack, true);
            case ACETIFY:
                return fermented ? alcohol.fermentationTime(stack, true) : -1;
            case DISTILL:
                return alcohol.distillationTime(stack);
            default:
                return alcohol.fermentationTime(stack, false);
        }
    }

    private static void apply(Action action, FluidStack stack)
    {
        FluidAlcohol alcohol = (FluidAlcohol) stack.getFluid();
        if (action == Action.DISTILL)
            alcohol.distillStep(stack);
        else
            alcohol.fermentStep(stack, action != Action.MATURE);
    }

    private static boolean sameState(FluidAlcohol alcohol, FluidStack first, FluidStack second)
    {
        return alcohol.getFermentation(first) == alcohol.getFermentation(second)
                && alcohol.getDistillation(first) == alcohol.getDistillation(second)
                && alcohol.getMaturation(first) == alcohol.getMaturation(second)
                && alcohol.isVinegar(first) == alcohol.isVinegar(second);
    }
}
