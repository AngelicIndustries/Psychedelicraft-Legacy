package ivorius.psychedelicraft.crafting;

import ivorius.psychedelicraft.fluids.FluidSlurry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class MashingRecipeTest
{
    @Test
    public void usageSearchMatchesEveryChoiceAndRespectsCropMetadata()
    {
        Item crop = new Item();
        Item alternate = new Item();
        List<ItemStack> choices = Arrays.asList(new ItemStack(crop, 1, 2),
                new ItemStack(alternate, 1, OreDictionary.WILDCARD_VALUE));
        MashingRecipe recipe = new MashingRecipe(null, Collections.nCopies(8, choices));

        assertTrue(recipe.uses(new ItemStack(crop, 1, 2)));
        assertTrue(recipe.uses(new ItemStack(alternate, 1, 5)));
        assertFalse(recipe.uses(new ItemStack(crop, 1, 3)));
        assertFalse(recipe.uses(new ItemStack(new Item())));
    }

    @Test
    public void mixedInputsUseOnlyTheRequiredAmounts()
    {
        Item wheat = new Item();
        Item hops = new Item();
        Item extra = new Item();
        List<ItemStack> grain = Collections.singletonList(new ItemStack(wheat));
        List<ItemStack> cones = Collections.singletonList(new ItemStack(hops));
        MashingRecipe recipe = new MashingRecipe(null, Arrays.asList(grain, grain, grain, grain, grain, grain, cones, cones));
        List<ItemStack> inputs = Arrays.asList(new ItemStack(hops, 3), new ItemStack(wheat, 3),
                new ItemStack(extra, 2), new ItemStack(wheat, 4));

        assertTrue(recipe.consume(inputs, false));
        assertEquals(3, inputs.get(0).stackSize);
        assertEquals(3, inputs.get(1).stackSize);
        assertTrue(recipe.consume(inputs, true));
        assertEquals(1, inputs.get(0).stackSize);
        assertEquals(0, inputs.get(1).stackSize);
        assertEquals(2, inputs.get(2).stackSize);
        assertEquals(1, inputs.get(3).stackSize);
    }

    @Test
    public void alternateCropsCanBeMixedButShortBatchesStayIntact()
    {
        Item first = new Item();
        Item second = new Item();
        List<ItemStack> tomatoes = Arrays.asList(new ItemStack(first, 1, 2), new ItemStack(second, 1, OreDictionary.WILDCARD_VALUE));
        MashingRecipe recipe = new MashingRecipe(null, Collections.nCopies(8, tomatoes));
        List<ItemStack> inputs = Arrays.asList(new ItemStack(first, 4, 2), new ItemStack(first, 1, 1), new ItemStack(second, 3, 7));

        assertFalse(recipe.consume(inputs, true));
        assertEquals(4, inputs.get(0).stackSize);
        assertEquals(3, inputs.get(2).stackSize);
        inputs.get(2).stackSize++;
        assertTrue(recipe.consume(inputs, true));
        assertEquals(1, inputs.get(1).stackSize);
        assertEquals(0, inputs.get(2).stackSize);
    }

    @Test
    public void onlyFullSlurryBatchesBindWater()
    {
        assertEquals(4000, MashingRecipe.MIN_WATER);
        assertEquals(3000, FluidSlurry.waterReturned(4000));
        assertEquals(6750, FluidSlurry.waterReturned(8750));
        assertEquals(12000, FluidSlurry.waterReturned(16000));
    }
}
