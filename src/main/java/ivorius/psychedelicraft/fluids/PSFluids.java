/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.fluids;

import ivorius.psychedelicraft.config.PSConfig;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import static ivorius.psychedelicraft.Psychedelicraft.modBase;

/**
 * Created by lukas on 22.10.14.
 */
public class PSFluids
{
    public static FluidAlcohol alcWheatHop;
    public static FluidAlcohol alcWheat;
    public static FluidAlcohol alcPotato;
    public static FluidAlcohol alcRedGrapes;
    public static FluidAlcohol alcRice;
    public static FluidAlcohol alcJuniper;
    public static FluidAlcohol alcHoney;
    public static FluidAlcohol alcSugarCane;
    public static FluidAlcohol alcCorn;
    public static FluidAlcohol alcApple;
    public static FluidAlcohol alcPineapple;
    public static FluidAlcohol alcBanana;
    public static FluidAlcohol alcMilk;
    public static FluidAlcohol alcAgave;
    public static FluidAlcohol alcTomato;

    public static FluidDrug coffee;
    public static FluidDrug cocaTea;
    public static FluidDrug cannabisTea;
    public static FluidDrug peyoteJuice;

    public static FluidDrug cocaineFluid;
    public static FluidDrug caffeineFluid;

    public static FluidSimple slurry;

    public static void registerAgaveAndTomato()
    {
        alcAgave = new FluidAlcohol("psc_agave", 2, 0.15, 1.5, 0.05, PSConfig.alcInfoAgave);
        alcAgave.setDrinkTypes(agaveDrinks());
        alcAgave.setSymbolIconName(modBase + "drinkAgave");
        alcAgave.setColor(0x779bab62);
        alcAgave.setDistilledColor(0x779beb62);
        alcAgave.setMatureColor(0x779beb62);
        alcAgave.setStillIconName(modBase + "agave_juice_still");
        alcAgave.setFlowingIconName(modBase + "agave_juice_flow");
        alcAgave.addDrinkIcon(DrinkType.HALF_WASH, "rum_semi_mature");
        alcAgave.addDrinkIcon(DrinkType.WASH, "rum_mature");
        alcAgave.addDrinkIcon(DrinkType.MEZCAL, "rum_semi_mature");
        alcAgave.addDrinkIcon(DrinkType.TEQUILA, "clear");
        FluidRegistry.registerFluid(alcAgave);

        alcTomato = new FluidTomato();
        alcTomato.setDrinkTypes(tomatoDrinks());
        alcTomato.setSymbolIconName(modBase + "drinkTomato");
        alcTomato.setColor(0xaaffaa08);
        alcTomato.setDistilledColor(0xaaff0000);
        alcTomato.setMatureColor(0xaaff3300);
        alcTomato.setStillIconName(modBase + "tomato_juice_still");
        alcTomato.setFlowingIconName(modBase + "tomato_juice_flow");
        alcTomato.addDrinkIcon(DrinkType.HALF_WASH, "rum_semi_mature");
        alcTomato.addDrinkIcon(DrinkType.BEER, "beer");
        alcTomato.addDrinkIcon(DrinkType.KETCHUP, "ketchup");
        alcTomato.addDrinkIcon(DrinkType.VODKA, "clear");
        alcTomato.addDrinkIcon(DrinkType.MEAD, "mead");
        alcTomato.addDrinkIcon(DrinkType.WHISKEY, "rum_semi_mature");
        FluidRegistry.registerFluid(alcTomato);
    }

    static DrinkTypes agaveDrinks()
    {
        return DrinkTypes.builder(DrinkType.JUICE)
                .vinegar(DrinkType.VINEGAR)
                .firstFerment(DrinkType.HALF_WASH)
                .secondFerment(DrinkType.WASH)
                .add(DrinkType.MEZCAL, StatePredicate.builder().minFerments(1).maturation(0).distills(1))
                .add(DrinkType.TEQUILA.withVariant(DrinkType.BLANCO), StatePredicate.builder().minFerments(1).maturation(0).minDistills(2))
                .add(DrinkType.TEQUILA.withVariant(DrinkType.REPOSADO), StatePredicate.builder().minFerments(1).minMaturity(1).minDistills(2));
    }

    static DrinkTypes tomatoDrinks()
    {
        return DrinkTypes.builder(DrinkType.JUICE)
                .vinegar(DrinkType.KETCHUP)
                .firstFerment(DrinkType.HALF_WASH)
                .secondFerment(DrinkType.BEER)
                .add(DrinkType.WHISKEY, StatePredicate.builder().minFerments(1).minMaturity(6).minDistills(2))
                .add(DrinkType.MEAD, StatePredicate.builder().minFerments(1).minMaturity(5).distills(1))
                .matured(DrinkType.BEER.withVariant(DrinkType.AGED))
                .distilled(DrinkType.VODKA);
    }

    public static ItemStack filledStack(IFluidContainerItem container, FluidStack fluidStack)
    {
        ItemStack stack = new ItemStack((Item) container);
        container.fill(stack, fluidStack, true);
        return stack;
    }

    public static boolean containsFluid(ItemStack stack, Fluid fluid)
    {
        FluidStack contained = getFluid(stack);
        return contained != null && contained.getFluid() == fluid;
    }

    public static FluidStack getFluid(ItemStack stack)
    {
        return stack.getItem() instanceof IFluidContainerItem
                ? ((IFluidContainerItem) stack.getItem()).drain(stack, ((IFluidContainerItem) stack.getItem()).getCapacity(stack), false)
                : null;
    }
}
