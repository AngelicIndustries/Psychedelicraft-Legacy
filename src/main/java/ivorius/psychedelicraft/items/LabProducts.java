package ivorius.psychedelicraft.items;

import cpw.mods.fml.common.registry.GameRegistry;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.entities.drugs.DrugInfluence;
import ivorius.psychedelicraft.fluids.FluidDrug;
import ivorius.psychedelicraft.fluids.FluidHelper;
import net.minecraft.item.Item;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

/**
 * Finished products independent of the laboratory. After preInit, recipe providers can use
 * new ItemStack(LabProducts.lsdPill) or new FluidStack(LabProducts.morphine, amount).
 * Use Extract.stack(amount, stage) to preserve the distillation grade in fluid NBT, and
 * Extract.purified for the final solution. These handles never register production recipes.
 */
public final class LabProducts
{
    public static Item crackCocaine, lsdSquare, lsdPill, crystalMeth, blueCrystalMeth, ecstasy, heroinPowder, morphineTablet;
    public static FluidDrug morphine, acid, atropine, ethanol, kava;
    public static Extract morningGloryExtract, belladonnaExtract, jimsonweedExtract;

    private LabProducts() {}

    public static void register()
    {
        crackCocaine = item("crack_cocaine", new ItemSnortable(new DrugInfluence("Cocaine", 0, 0.002, 0.03, 0.65)));
        lsdSquare = item("lsd_square", new ItemEdibleDrug(new DrugInfluence("Lsd", 30, 0.05, 0.003, 0.1)));
        lsdPill = item("lsd_pill", new ItemEdibleDrug(new DrugInfluence("Lsd", 15, 0.05, 0.003, 0.6)));
        crystalMeth = item("methamphetamine_powder", new ItemSnortable(new DrugInfluence("Methamphetamine", 0, 0.002, 0.003, 0.15)));
        blueCrystalMeth = item("blue_methamphetamine_powder", new ItemSnortable(new DrugInfluence("Methamphetamine", 0, 0.002, 0.003, 0.25)));
        ecstasy = item("ecstasy", new ItemEdibleDrug(new DrugInfluence("Methamphetamine", 15, 0.005, 0.003, 0.15)));
        heroinPowder = item("heroin_powder", new ItemSnortable(new DrugInfluence("Morphine", 0, 0.002, 0.003, 0.15)));
        morphineTablet = item("morphine_tablet", new ItemEdibleDrug(new DrugInfluence("Morphine", 15, 0.005, 0.003, 0.5)));

        morphine = solution("psc_morphine", "Morphine", 0.005, 0x2233f4f8);
        acid = solution("psc_acid", "Lsd", 0.05, 0x44e8f4f8);
        atropine = solution("psc_atropine", "Atropine", 0.05, 0x44e8f4f8);
        ethanol = solution("psc_ethanol", "Alcohol", 0.05, 0x44e8f4f8);
        morningGloryExtract = new Extract("psc_morning_glory_extract", "Lsd", acid);
        belladonnaExtract = new Extract("psc_belladonna_extract", "Atropine", atropine);
        jimsonweedExtract = new Extract("psc_jimsonweed_extract", "Atropine", atropine);
        registerFluid(morningGloryExtract, 0x66eee2d3);
        registerFluid(belladonnaExtract, 0x66eee2d3);
        registerFluid(jimsonweedExtract, 0x66eee2d3);

        kava = new FluidDrug("psc_kava", new DrugInfluence("Kava", 20, 0.005, 0.003, 2));
        kava.setDrinkable(true);
        registerFluid(kava, 0x779bab62);
    }

    static void addTooltip(FluidStack contents, List lines)
    {
        if (contents == null || !(contents.getFluid() instanceof FluidDrug))
            return;
        String key = contents.getFluid().getUnlocalizedName() + ".tooltip";
        if (StatCollector.canTranslate(key))
            lines.add(StatCollector.translateToLocal(key));
    }

    private static Item item(String name, Item item)
    {
        item.setUnlocalizedName(name).setTextureName(Psychedelicraft.modBase + name).setCreativeTab(Psychedelicraft.creativeTab);
        GameRegistry.registerItem(item, name, Psychedelicraft.MODID);
        return item;
    }

    private static FluidDrug solution(String name, String drug, double speed, int color)
    {
        FluidDrug fluid = new FluidDrug(name, new DrugInfluence(drug, 0, speed, 0.01, 50));
        fluid.setInjectable(true);
        registerFluid(fluid, color);
        return fluid;
    }

    private static void registerFluid(FluidDrug fluid, int color)
    {
        fluid.setColor(color);
        fluid.setStillIconName(Psychedelicraft.modBase + "clear_still");
        fluid.setFlowingIconName(Psychedelicraft.modBase + "clear_flow");
        FluidRegistry.registerFluid(fluid);
    }

    public static final class Extract extends FluidDrug
    {
        private static final String STAGE = "distillation";
        private final String drug;
        public final FluidDrug purified;

        private Extract(String name, String drug, FluidDrug purified)
        {
            super(name);
            this.drug = drug;
            this.purified = purified;
            setDrinkable(true);
            setInjectable(true);
        }

        public FluidStack stack(int amount, int stage)
        {
            if (amount < 1 || stage < 0 || stage > 2)
                throw new IllegalArgumentException("Expected a positive volume and a distillation grade from 0 to 2");
            FluidStack stack = new FluidStack(this, amount);
            if (stage != 0)
            {
                FluidHelper.ensureTag(stack);
                stack.tag.setInteger(STAGE, stage);
            }
            return stack;
        }

        public int stage(FluidStack stack)
        {
            return stack.tag == null ? 0 : MathHelper.clamp_int(stack.tag.getInteger(STAGE), 0, 2);
        }

        @Override
        public void getDrugInfluencesPerLiter(FluidStack fluid, List<DrugInfluence> list)
        {
            // A zero constant never empties a fractional dose in the legacy influence queue.
            list.add(new DrugInfluence(drug, 0, 0.03, 0.000001, Math.pow(96, stage(fluid))));
        }

        @Override
        public void addCreativeSubtypes(String type, List<FluidStack> stacks)
        {
            int before = stacks.size();
            super.addCreativeSubtypes(type, stacks);
            if (stacks.size() > before)
            {
                stacks.add(stack(1, 1));
                stacks.add(stack(1, 2));
            }
        }

        @Override
        public String getLocalizedName(FluidStack stack)
        {
            String name = super.getLocalizedName(stack);
            int stage = stage(stack);
            return stage == 0 ? name : StatCollector.translateToLocalFormatted("fluid.psc_extract.grade." + stage, name);
        }
    }
}
