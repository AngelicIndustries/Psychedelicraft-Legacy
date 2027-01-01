package ivorius.psychedelicraft.fluids;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.ivtoolkit.gui.IntegerRange;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.client.rendering.MCColorHelper;
import ivorius.psychedelicraft.entities.drugs.DrugInfluence;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by lukas on 25.11.14.
 */
public class FluidAlcohol extends FluidDrug implements FluidFermentable, FluidDistillable
{
    public static final int MAX_DISTILLATION = 16;
    public static final int MAX_MATURATION = 16;

    public int fermentationSteps;

    public double fermentationAlcohol;
    public double distillationAlcohol;
    public double maturationAlcohol;

    private int matureColor;
    private int distilledColor;

    public TickInfo tickInfo;

    public final List<NamedAlcohol> names = new ArrayList<>();
    public final List<AlcoholIcon> alcIcons = new ArrayList<>();
    private final Map<String, String> drinkTextures = new HashMap<>();
    private Map<String, IIcon> drinkIcons;

    private DrinkTypes drinkTypes = DrinkTypes.builder(DrinkType.ROOT);

    public FluidAlcohol(String fluidName, int fermentationSteps, double fermentationAlcohol, double distillationAlcohol, double maturationAlcohol, TickInfo tickInfo)
    {
        super(fluidName);
        this.fermentationSteps = fermentationSteps;
        this.fermentationAlcohol = fermentationAlcohol;
        this.distillationAlcohol = distillationAlcohol;
        this.maturationAlcohol = maturationAlcohol;
        this.tickInfo = tickInfo;

        setDrinkable(true);

        matureColor = 0xcc592518;
        distilledColor = 0x33ffffff;

        setStillIconName(Psychedelicraft.modBase + "slurry_still");
        setFlowingIconName(Psychedelicraft.modBase + "slurry_flow");
    }

    public void setDrinkTypes(DrinkTypes drinkTypes)
    {
        this.drinkTypes = drinkTypes;
    }

    public DrinkTypes getDrinkTypes()
    {
        return drinkTypes;
    }

    public DrinkType getDrinkType(FluidStack stack)
    {
        return drinkTypes.find(getFermentation(stack), getDistillation(stack), getMaturation(stack), isVinegar(stack));
    }

    /** A stack in the given state. */
    public FluidStack stateStack(int amount, int fermentation, int distillation, int maturation, boolean vinegar)
    {
        FluidStack fluidStack = new FluidStack(this, amount);
        setFermentation(fluidStack, fermentation);
        setDistillation(fluidStack, distillation);
        setMaturation(fluidStack, maturation);
        setIsVinegar(fluidStack, vinegar);
        return fluidStack;
    }

    /** The earliest state a drink name covers, reached the way the machines would reach it. */
    public FluidStack earliestStack(int amount, StatePredicate state)
    {
        return stateStack(amount, state.earliestFermentation(fermentationSteps), state.minDistillation, state.minMaturation, state.isVinegar());
    }

    public void addName(String iconName, IntegerRange maturationRange, IntegerRange distillationRange)
    {
        names.add(new NamedAlcohol(iconName, maturationRange, distillationRange));
    }

    public void addIcon(IntegerRange fermentationRange, IntegerRange maturationRange, IntegerRange distillationRange, String stillIconName, String flowingIconName)
    {
        alcIcons.add(new AlcoholIcon(fermentationRange, maturationRange, distillationRange, stillIconName, flowingIconName));
    }

    /** Named drinks can also depend on acetification, which the legacy icon ranges do not track. */
    public void addDrinkIcon(DrinkType drink, String texture)
    {
        drinkTextures.put(drink.name, Psychedelicraft.modBase + texture);
    }

    public int getMatureColor()
    {
        return matureColor;
    }

    public void setMatureColor(int matureColor)
    {
        this.matureColor = matureColor;
    }

    public int getDistilledColor()
    {
        return distilledColor;
    }

    public void setDistilledColor(int distilledColor)
    {
        this.distilledColor = distilledColor;
    }

    public <M extends AlcoholMatcher> M getMatchedValue(FluidStack stack, List<M> values)
    {
        int fermentation = getFermentation(stack);
        int distillation = getDistillation(stack);
        int maturation = getMaturation(stack);

        for (M alc : values)
        {
            if (alc.matches(fermentation, fermentationSteps, distillation, maturation))
                return alc;
        }

        return null;
    }

    public NamedAlcohol getSpecialName(FluidStack stack)
    {
        return getMatchedValue(stack, names);
    }

    public AlcoholIcon getSpecialIcon(FluidStack stack)
    {
        return getMatchedValue(stack, alcIcons);
    }

    public FluidStack fermentedFluidStack(int amount, int distillation, int maturation)
    {
        FluidStack fluidStack = new FluidStack(this, amount);
        setFermentation(fluidStack, fermentationSteps);
        setDistillation(fluidStack, distillation);
        setMaturation(fluidStack, maturation);
        return fluidStack;
    }

    public FluidStack fermentingFluidStack(int amount, int fermentation)
    {
        FluidStack fluidStack = new FluidStack(this, amount);
        setFermentation(fluidStack, fermentation);
        return fluidStack;
    }

    @Override
    public void getDrugInfluencesPerLiter(FluidStack fluidStack, List<DrugInfluence> list)
    {
        super.getDrugInfluencesPerLiter(fluidStack, list);

        double alcohol = getAlcoholContent(fluidStack);
        if (alcohol > 0)
            list.add(new DrugInfluence("Alcohol", 20, 0.003, 0.002, alcohol));
    }

    /** Vinegar has none left. */
    public double getAlcoholContent(FluidStack fluidStack)
    {
        if (isVinegar(fluidStack) || getDrinkType(fluidStack).isVinegar())
            return 0;

        int fermentation = getFermentation(fluidStack);
        int distillation = getDistillation(fluidStack);
        int maturation = getMaturation(fluidStack);

        return (double) fermentation / (double) fermentationSteps * fermentationAlcohol
                + distillationAlcohol * (1.0 - 1.0 / (1.0 + (double) distillation))
                + maturationAlcohol * (1.0 - 1.0 / (1.0 + (double) maturation * 0.2));
    }

    public void addTooltip(FluidStack fluidStack, List<String> tooltip)
    {
        int distillation = getDistillation(fluidStack);
        int fermentation = getFermentation(fluidStack);
        int maturation = getMaturation(fluidStack);

        if (distillation > 0)
            tooltip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted("psychedelicraft.alcohol.distillations", distillation));
        if (fermentation > 0)
            tooltip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted("psychedelicraft.alcohol.fermentations", fermentation));
        if (maturation > 0)
            tooltip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted("psychedelicraft.alcohol.maturations", maturation,
                    StatCollector.translateToLocal("psychedelicraft.alcohol.maturity." + maturity(maturation))));
        tooltip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted("psychedelicraft.alcohol.potency",
                new DecimalFormat("0.##").format(getAlcoholContent(fluidStack))));
    }

    private static String maturity(int maturation)
    {
        return maturation < 4 ? "young" : maturation < 8 ? "aged" : maturation < 12 ? "mature" : "very_mature";
    }

    @Override
    public void addCreativeSubtypes(String listType, List<FluidStack> list)
    {
        if (listType.equals(FluidFermentable.SUBTYPE_OPEN))
        {
            for (int fermentation = 0; fermentation <= fermentationSteps; fermentation++)
                list.add(fermentingFluidStack(1, fermentation));
        }

        if (listType.equals(DrinkableFluid.SUBTYPE) || listType.equals(FluidFermentable.SUBTYPE_CLOSED))
        {
            // One of each named drink.
            for (DrinkTypes.Variant variant : drinkTypes.variants())
                list.add(earliestStack(1, variant.predicate));
        }

        if (listType.equals(ExplodingFluid.SUBTYPE))
        {
            FluidStack fluidStack = fermentedFluidStack(1, 2, 3);
            list.add(fluidStack);
        }
    }

    @Override
    public int fermentationTime(FluidStack stack, boolean openContainer)
    {
        int fermentation = getFermentation(stack);

        if (openContainer)
        {
            if (fermentation < fermentationSteps)
                return tickInfo.ticksPerFermentation;
            // Left in the open once fully fermented, it turns to vinegar.
            return isVinegar(stack) ? UNFERMENTABLE : tickInfo.ticksUntilAcetification;
        }

        // Closed containers age anything that fermented at least once.
        return fermentation > 0 && getMaturation(stack) < MAX_MATURATION ? tickInfo.ticksPerMaturation : UNFERMENTABLE;
    }

    @Override
    public ItemStack fermentStep(FluidStack stack, boolean openContainer)
    {
        int fermentation = getFermentation(stack);

        if (openContainer)
        {
            if (fermentation < fermentationSteps)
                setFermentation(stack, fermentation + 1);
            else
                setIsVinegar(stack, true);
        }
        else
            setMaturation(stack, Math.min(getMaturation(stack) + 1, MAX_MATURATION));

        return null;
    }

    @Override
    public int distillationTime(FluidStack stack)
    {
        // Anything fermented at least once. Upstream also refuses aged liquid, but real distilling doesn't care.
        if (getFermentation(stack) > 0 && getDistillation(stack) < MAX_DISTILLATION)
            return tickInfo.ticksPerDistillation;

        return UNDISTILLABLE;
    }

    @Override
    public FluidStack distillStep(FluidStack stack)
    {
        if (distillationTime(stack) == UNDISTILLABLE)
            return null;
        else
        {
            int distillation = getDistillation(stack);

            setDistillation(stack, distillation + 1);
            // The distillate comes out clear, without what the barrel gave it.
            setMaturation(stack, 0);
            int distilledAmount = MathHelper.floor_float(stack.amount * (1.0f - 0.5f / ((float) distillation + 1.0f)));

            FluidStack slurry = new FluidStack(PSFluids.slurry, stack.amount - distilledAmount);
            stack.amount = distilledAmount;
            return slurry.amount > 0 ? slurry : null;
        }
    }

    public int getFermentation(FluidStack stack)
    {
        return stack.tag != null ? MathHelper.clamp_int(stack.tag.getInteger("fermentation"), 0, fermentationSteps) : 0;
    }

    public void setFermentation(FluidStack stack, int fermentation)
    {
        FluidHelper.ensureTag(stack);
        stack.tag.setInteger("fermentation", fermentation);
    }

    public int getDistillation(FluidStack stack)
    {
        return stack.tag != null ? MathHelper.clamp_int(stack.tag.getInteger("distillation"), 0, MAX_DISTILLATION) : 0;
    }

    public void setDistillation(FluidStack stack, int distillation)
    {
        FluidHelper.ensureTag(stack);
        stack.tag.setInteger("distillation", distillation);
    }

    public int getMaturation(FluidStack stack)
    {
        return stack.tag != null ? MathHelper.clamp_int(stack.tag.getInteger("maturation"), 0, MAX_MATURATION) : 0;
    }

    public void setMaturation(FluidStack stack, int maturation)
    {
        FluidHelper.ensureTag(stack);
        stack.tag.setInteger("maturation", maturation);
    }

    public boolean isVinegar(FluidStack stack)
    {
        return stack.tag != null && stack.tag.getBoolean("isVinegar");
    }

    public void setIsVinegar(FluidStack stack, boolean isVinegar)
    {
        FluidHelper.ensureTag(stack);
        stack.tag.setBoolean("isVinegar", isVinegar);
    }

    @Override
    public String getLocalizedName(FluidStack stack)
    {
        String key = getUnlocalizedName() + ".ingredient";
        String variety = grapeVariety(stack);
        if (!variety.isEmpty() && StatCollector.canTranslate(key + "." + variety)) key += "." + variety;
        return getDrinkType(stack).getLocalizedName(StatCollector.translateToLocal(key));
    }

    private String grapeVariety(FluidStack stack)
    {
        return this == PSFluids.alcRedGrapes && stack != null && stack.tag != null
                ? stack.tag.getString("grapeVariety") : "";
    }

    @Override
    public void registerIcons(IIconRegister iconRegister, int textureType)
    {
        super.registerIcons(iconRegister, textureType);

        if (textureType == TEXTURE_TYPE_ITEM)
        {
            for (NamedAlcohol specialName : names)
                specialName.registerIcons(iconRegister);
        }
        else if (textureType == TEXTURE_TYPE_BLOCK)
        {
            if (!drinkTextures.isEmpty())
            {
                drinkIcons = new HashMap<>();
                for (Map.Entry<String, String> texture : drinkTextures.entrySet())
                {
                    drinkIcons.put(texture.getKey(), iconRegister.registerIcon(texture.getValue() + "_still"));
                    iconRegister.registerIcon(texture.getValue() + "_flow");
                }
            }
            for (AlcoholIcon icon : alcIcons)
            {
                icon.stillIcon = icon.stillIconName != null ? iconRegister.registerIcon(icon.stillIconName) : null;
                icon.flowingIcon = icon.flowingIconName != null ? iconRegister.registerIcon(icon.flowingIconName) : null;
            }
        }
    }

    @Override
    public IIcon getIconSymbol(FluidStack fluidStack, int textureType)
    {
        if (textureType == TEXTURE_TYPE_ITEM)
        {
            NamedAlcohol specialName = getSpecialName(fluidStack);
            if (specialName != null)
                return specialName.icon;
        }

        return super.getIconSymbol(fluidStack, textureType);
    }

    @Override
    public IIcon getIcon(FluidStack stack)
    {
        if (drinkIcons != null)
        {
            IIcon icon = drinkIcons.get(getDrinkType(stack).name);
            if (icon != null)
                return icon;
        }

        AlcoholIcon specialIcon = getSpecialIcon(stack);
        if (specialIcon != null)
            return specialIcon.stillIcon;

        return super.getIcon(stack);
    }

    @Override
    public int getLiquidColor(FluidStack stack)
    {
        int slurryColor = super.getLiquidColor(stack);
        int matureColor = getMatureColor(stack);
        int clearColor = getDistilledColor(stack);
        String variety = grapeVariety(stack);
        if ("white".equals(variety))
        {
            slurryColor = 0xeef1dc88;
            matureColor = 0xeecd9b43;
            clearColor = 0x99ebcc81;
        }
        else if ("blend".equals(variety))
        {
            slurryColor = 0xeeb85763;
            matureColor = 0xee8f3944;
            clearColor = 0x99b85763;
        }

        int distillation = getDistillation(stack);
        int maturation = getMaturation(stack);

        int baseFluidColor = MCColorHelper.mixColors(slurryColor, clearColor, (1.0f - 1.0f / (1.0f + (float) distillation)));
        return MCColorHelper.mixColors(baseFluidColor, matureColor, (1.0f - 1.0f / (1.0f + (float) maturation * 0.2f)));
    }

    protected int getDistilledColor(FluidStack stack)
    {
        return distilledColor;
    }

    protected int getMatureColor(FluidStack stack)
    {
        return matureColor;
    }

    public static class TickInfo
    {
        public int ticksPerFermentation;
        public int ticksPerDistillation;
        public int ticksPerMaturation;
        public int ticksUntilAcetification;
    }

    public static class AlcoholMatcher
    {
        public IntegerRange fermentationRange;
        public IntegerRange maturationRange;
        public IntegerRange distillationRange;

        public AlcoholMatcher(IntegerRange fermentationRange, IntegerRange maturationRange, IntegerRange distillationRange)
        {
            this.fermentationRange = fermentationRange;
            this.maturationRange = maturationRange;
            this.distillationRange = distillationRange;
        }

        public boolean matches(int fermentation, int maxFermentation, int distillation, int maturation)
        {
            return (fermentationRange.getMin() < 0 ? isFinished(fermentation, maxFermentation, distillation, maturation) : rangeContains(fermentationRange, fermentation))
                    && rangeContains(distillationRange, distillation)
                    && rangeContains(maturationRange, maturation);
        }

        /** Fully fermented, or aged or distilled after any fermentation. */
        private static boolean isFinished(int fermentation, int maxFermentation, int distillation, int maturation)
        {
            return fermentation >= maxFermentation || (fermentation > 0 && (distillation > 0 || maturation > 0));
        }

        private static boolean rangeContains(IntegerRange range, int value)
        {
            return value >= range.getMin() && (range.getMax() < 0 || value <= range.getMax());
        }
    }

    public static class NamedAlcohol extends AlcoholMatcher
    {
        public String iconName;

        @SideOnly(Side.CLIENT)
        public IIcon icon;

        public NamedAlcohol(String iconName, IntegerRange maturationRange, IntegerRange distillationRange)
        {
            super(new IntegerRange(-1, -1), maturationRange, distillationRange);
            this.iconName = iconName;
        }

        public void registerIcons(IIconRegister register)
        {
            icon = iconName != null ? register.registerIcon(iconName) : null;
        }
    }

    public static class AlcoholIcon extends AlcoholMatcher
    {
        public String stillIconName;
        @SideOnly(Side.CLIENT)
        public IIcon stillIcon;

        public String flowingIconName;
        @SideOnly(Side.CLIENT)
        public IIcon flowingIcon;

        public AlcoholIcon(IntegerRange fermentationRange, IntegerRange maturationRange, IntegerRange distillationRange, String stillIconName, String flowingIconName)
        {
            super(fermentationRange, maturationRange, distillationRange);
            this.stillIconName = stillIconName;
            this.flowingIconName = flowingIconName;
        }
    }
}
