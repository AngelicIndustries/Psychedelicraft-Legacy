package ivorius.psychedelicraft.fluids;

import ivorius.psychedelicraft.config.PSConfig;
import ivorius.psychedelicraft.entities.drugs.DrugInfluence;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

final class FluidTomato extends FluidAlcohol
{
    FluidTomato()
    {
        super("psc_tomato", 2, 0.15, 0.9, 0.05, PSConfig.alcInfoTomato);
    }

    @Override
    public void getDrugInfluencesPerLiter(FluidStack stack, List<DrugInfluence> list)
    {
        super.getDrugInfluencesPerLiter(stack, list);
        if (getDrinkType(stack) == DrinkType.KETCHUP)
            list.add(new DrugInfluence("Sugar", 20, 0.003, 0.002, 0.3));
    }

    @Override
    public int getLiquidColor(FluidStack stack)
    {
        return getDrinkType(stack) == DrinkType.KETCHUP ? 0xffb9210f : super.getLiquidColor(stack);
    }
}
