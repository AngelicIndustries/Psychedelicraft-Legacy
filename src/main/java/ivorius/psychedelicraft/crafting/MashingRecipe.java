package ivorius.psychedelicraft.crafting;

import ivorius.psychedelicraft.blocks.TileEntityMashTub;
import ivorius.psychedelicraft.items.PSItems;
import ivorius.psychedelicraft.fluids.FluidHelper;
import ivorius.psychedelicraft.mods.GrowthcraftGrapes;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static ivorius.psychedelicraft.crafting.OreDictionaryConstants.*;
import static ivorius.psychedelicraft.fluids.PSFluids.*;

/** In-world mashing uses water already in the vat and eight loose ingredients. */
public final class MashingRecipe
{
    public static final int MIN_WATER = TileEntityMashTub.MASH_TUB_CAPACITY / 4;
    public static final int STEP_TICKS = 30;
    public static final int MIN_TICKS = 2 * STEP_TICKS;
    public static final int MAX_TICKS = 5 * STEP_TICKS;

    public final Fluid output;
    private final List<List<ItemStack>> slots;

    MashingRecipe(Fluid output, List<List<ItemStack>> slots)
    {
        this.output = output;
        this.slots = Collections.unmodifiableList(slots);
    }

    private static MashingRecipe single(Fluid output, List<ItemStack> choices)
    {
        return new MashingRecipe(output, Collections.nCopies(8, choices));
    }

    private static List<ItemStack> item(Item item)
    {
        return Collections.singletonList(new ItemStack(item));
    }

    private static List<ItemStack> ore(String name)
    {
        return OreDictionary.getOres(name, false);
    }

    // Resolve optional crops only after all mods have registered their ores.
    private static class Recipes
    {
        private static final List<ItemStack> WHEAT = ore(DC_CROP_WHEAT);
        private static final List<ItemStack> GRAPE = ore(DC_GRAPE);
        private static final List<ItemStack> JUNIPER = ore(DC_JUNIPER_BERRIES);
        private static final List<ItemStack> HOPS = ore(DC_CONES_HOPS);

        private static final List<MashingRecipe> ALL = Collections.unmodifiableList(Arrays.asList(
                single(alcAgave, item(PSItems.agaveLeaf)),
                single(alcApple, item(Items.apple)),
                single(alcBanana, ore(DC_BANANA)),
                single(alcCorn, ore(DC_CORN)),
                single(alcHoney, ore(DC_HONEY_DROP)),
                single(alcPineapple, ore(DC_PINEAPPLE)),
                single(alcPotato, ore(DC_POTATO)),
                single(alcRedGrapes, GRAPE),
                single(alcRice, ore(DC_RICE)),
                single(alcTomato, ore(DC_TOMATO)),
                single(alcSugarCane, item(Items.reeds)),
                new MashingRecipe(alcJuniper, Arrays.asList(JUNIPER, JUNIPER, JUNIPER, JUNIPER, GRAPE, GRAPE, item(Items.sugar), WHEAT)),
                new MashingRecipe(alcWheatHop, Arrays.asList(WHEAT, WHEAT, WHEAT, WHEAT, WHEAT, WHEAT, HOPS, HOPS)),
                single(alcWheat, WHEAT)));
    }

    public static List<MashingRecipe> all()
    {
        return Recipes.ALL;
    }

    public List<List<ItemStack>> ingredients()
    {
        return slots;
    }

    public static boolean hasBase(FluidStack fluid)
    {
        return fluid != null && fluid.getFluid() == FluidRegistry.WATER && fluid.amount >= MIN_WATER;
    }

    public static boolean accepts(ItemStack stack)
    {
        for (MashingRecipe recipe : all())
            if (recipe.uses(stack))
                return true;
        return false;
    }

    public boolean uses(ItemStack stack)
    {
        // Forge 1.7 ore lists delegate iteration, but their inherited ArrayList
        // spliterator reads an empty backing array. Use the same loop as the vat.
        for (List<ItemStack> slot : slots)
            if (matches(slot, stack))
                return true;
        return false;
    }

    private static boolean matches(List<ItemStack> slot, ItemStack input)
    {
        for (ItemStack choice : slot)
            if (choice.getItem() == input.getItem() && (choice.getItemDamage() == OreDictionary.WILDCARD_VALUE
                    || choice.getItemDamage() == input.getItemDamage()))
                return true;

        return false;
    }

    public static MashingRecipe find(List<ItemStack> inputs)
    {
        for (MashingRecipe recipe : all())
            if (recipe.consume(inputs, false))
                return recipe;

        return null;
    }

    /** Leave unmatched items in the supplied stacks. Failed matches never consume anything. */
    public boolean consume(List<ItemStack> inputs, boolean apply)
    {
        return match(inputs, apply, null);
    }

    /** Only the eight grapes actually used for this batch determine its variety. */
    public FluidStack mash(List<ItemStack> inputs, int amount, boolean consume)
    {
        FluidStack result = new FluidStack(output, amount);
        return match(inputs, consume, result) ? result : null;
    }

    private boolean match(List<ItemStack> inputs, boolean apply, FluidStack result)
    {
        int varieties = 0;
        int[] used = new int[inputs.size()];
        for (List<ItemStack> slot : slots)
        {
            int i = 0;
            while (i < inputs.size() && (used[i] >= inputs.get(i).stackSize || !matches(slot, inputs.get(i))))
                i++;

            if (i == inputs.size())
                return false;
            used[i]++;
            if (result != null && output == alcRedGrapes)
                varieties |= 1 << GrowthcraftGrapes.variety(inputs.get(i));
        }

        if (varieties > 1)
        {
            FluidHelper.ensureTag(result);
            result.tag.setString("grapeVariety", varieties == 2 ? "white" : varieties == 4 ? "red" : "blend");
        }

        if (apply)
            for (int i = 0; i < inputs.size(); i++)
                inputs.get(i).stackSize -= used[i];

        return true;
    }
}
