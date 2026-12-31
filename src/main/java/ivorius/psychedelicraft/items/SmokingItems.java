package ivorius.psychedelicraft.items;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.registry.GameRegistry;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.crafting.RecipeFillDrink;
import ivorius.psychedelicraft.entities.drugs.DrugInfluence;
import ivorius.psychedelicraft.fluids.FluidDrug;
import ivorius.psychedelicraft.fluids.PSFluids;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;

import static ivorius.psychedelicraft.crafting.OreDictionaryConstants.DC_DRIED_CANNABIS_LEAVES;
import static ivorius.psychedelicraft.crafting.OreDictionaryConstants.DC_DRIED_TOBACCO;

public final class SmokingItems
{
    public static Item blunt;
    public static Item lavaBottle;
    public static Item obsidianBottle;
    public static Item obsidianDust;
    public static Item jollyRancher;
    public static FluidDrug bathSalts;

    private SmokingItems() {}

    private static Item register(Item item, String name)
    {
        item.setUnlocalizedName(name).setTextureName(Psychedelicraft.modBase + name).setCreativeTab(Psychedelicraft.creativeTab);
        GameRegistry.registerItem(item, name, Psychedelicraft.MODID);
        return item;
    }

    public static void register()
    {
        ItemSmokeable smoke = new ItemSmokeable(new DrugInfluence[] {
                new DrugInfluence("Tobacco", 0, 0.1, 0.02, 0.7f),
                new DrugInfluence("Cannabis", 0, 0.1, 0.02, 0.7f)
        }, new String[]{"0", "1", "2", "3"}, new String[]{"0_lit", "1_lit", "2_lit", "3_lit"});
        smoke.smokeColor = new float[]{0.6f, 0.6f, 0.5f};
        blunt = register(smoke, "blunt");
        lavaBottle = register(new Item().setMaxStackSize(16), "lavaBottle");
        obsidianBottle = register(new Item().setMaxStackSize(16), "obsidianBottle");
        obsidianDust = register(new ItemSnortable(new DrugInfluence("BathSalts", 0, 0.002, 0.003, 0.35f)), "obsidianDust");
        jollyRancher = register(new ItemJollyRancher(), "jollyRancher");

        FluidContainerRegistry.registerFluidContainer(new FluidStack(FluidRegistry.LAVA, FluidContainerRegistry.BUCKET_VOLUME / 3),
                new ItemStack(lavaBottle), new ItemStack(Items.glass_bottle));
        bathSalts = new FluidDrug("psc_bath_salts", new DrugInfluence("BathSalts", 0, 0.005, 0.01, 50.0f));
        bathSalts.setInjectable(true);
        bathSalts.setColor(0x2233f4f8);
        bathSalts.setStillIconName(Psychedelicraft.modBase + "clear_still");
        bathSalts.setFlowingIconName(Psychedelicraft.modBase + "clear_flow");
        FluidRegistry.registerFluid(bathSalts);

        SmokingEffects effects = new SmokingEffects();
        MinecraftForge.EVENT_BUS.register(effects);
        FMLCommonHandler.instance().bus().register(effects);
    }

    public static void recipes()
    {
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(blunt), "TTT", "TTT", "CCC",
                'T', DC_DRIED_TOBACCO, 'C', DC_DRIED_CANNABIS_LEAVES));
        GameRegistry.addShapelessRecipe(new ItemStack(lavaBottle, 3), Items.lava_bucket,
                Items.glass_bottle, Items.glass_bottle, Items.glass_bottle);
        GameRegistry.addShapelessRecipe(new ItemStack(obsidianBottle), Items.water_bucket, lavaBottle);
        GameRegistry.addShapelessRecipe(new ItemStack(obsidianDust), obsidianBottle);
        GameRegistry.addShapedRecipe(new ItemStack(Blocks.obsidian), "BBB", "BBB", "BBB", 'B', obsidianBottle);
        RecipeSorter.register(Psychedelicraft.modBase + "bath_salts", BathSaltsRecipe.class, RecipeSorter.Category.SHAPELESS, "");
        GameRegistry.addRecipe(new BathSaltsRecipe());
    }

    /** The water in the syringe is part of the recipe. OreDictionary matching alone ignores fluid NBT. */
    private static final class BathSaltsRecipe extends RecipeFillDrink
    {
        BathSaltsRecipe()
        {
            super(new FluidStack(bathSalts, ItemInjectable.FLUID_PER_INJECTION), obsidianDust, lavaBottle);
        }

        @Override
        public ItemStack getDisplayInput(ItemStack empty)
        {
            if (empty.getItem() != PSItems.syringe)
                return null;
            ItemStack input = empty.copy();
            PSItems.syringe.fill(input, new FluidStack(FluidRegistry.WATER, ItemInjectable.FLUID_PER_INJECTION), true);
            return input;
        }

        @Override
        public ItemStack getRecipeOutput()
        {
            return PSFluids.filledStack(PSItems.syringe, new FluidStack(bathSalts, ItemInjectable.FLUID_PER_INJECTION));
        }

        @Override
        public boolean matches(InventoryCrafting inventory, World world)
        {
            return findSyringe(inventory) != null;
        }

        private ItemStack findSyringe(InventoryCrafting inventory)
        {
            boolean dust = false;
            boolean lava = false;
            ItemStack syringe = null;
            for (int slot = 0; slot < inventory.getSizeInventory(); slot++)
            {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (stack == null)
                    continue;
                if (!dust && stack.getItem() == obsidianDust)
                    dust = true;
                else if (!lava && stack.getItem() == lavaBottle)
                    lava = true;
                else if (syringe == null && stack.getItem() == PSItems.syringe)
                {
                    FluidStack water = PSItems.syringe.getFluid(stack);
                    if (water == null || water.getFluid() != FluidRegistry.WATER || water.amount != ItemInjectable.FLUID_PER_INJECTION)
                        return null;
                    syringe = stack;
                }
                else
                    return null;
            }
            return dust && lava ? syringe : null;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inventory)
        {
            ItemStack syringe = findSyringe(inventory);
            if (syringe == null)
                return null;
            ItemStack result = syringe.copy();
            result.stackSize = 1;
            PSItems.syringe.drain(result, Integer.MAX_VALUE, true);
            PSItems.syringe.fill(result, getFluidOutput(result), true);
            return result;
        }
    }
}
