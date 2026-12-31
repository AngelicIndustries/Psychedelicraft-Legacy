package ivorius.psychedelicraft.crafting;

import ivorius.psychedelicraft.config.PSConfig;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Created by lukas on 07.11.14.
 */
public class DryingRegistry
{
    private static final Map<Object, Recipe> dryingRecipes = new LinkedHashMap<>();

    public static void addDryingResult(Object src, ItemStack result)
    {
        addDryingResult(src, result, 1.0f);
    }

    public static void addDryingResult(Object src, ItemStack result, float durationFactor)
    {
        dryingRecipes.put(src, new Recipe(src, result, durationFactor));
    }

    public static int duration(Object source, boolean iron)
    {
        return dryingRecipes.get(source).duration(iron);
    }

    public static boolean canDry(ItemStack input)
    {
        for (Object source : allDryingSources())
            if (matches(input, source))
                return true;
        return false;
    }

    public static Recipe findRecipe(Collection<ItemStack> inputs, ItemStack output)
    {
        for (Recipe recipe : dryingRecipes.values())
            if (recipe.canCraft(inputs, output))
                return recipe;
        return null;
    }

    public static ItemStack dryingResult(Collection<ItemStack> sources)
    {
        Recipe recipe = findRecipe(sources, null);
        return recipe == null ? null : recipe.result();
    }

    public static ItemStack dryingResult(Object source)
    {
        return dryingRecipes.get(source).result();
    }

    public static Set<Object> allDryingSources()
    {
        return dryingRecipes.keySet();
    }

    private static boolean matches(ItemStack stack, Object target)
    {
        if (stack == null || stack.stackSize <= 0)
            return false;

        if (target instanceof ItemStack)
            return OreDictionary.itemMatches((ItemStack) target, stack, false) && ItemStack.areItemStackTagsEqual(stack, (ItemStack) target);
        else if (target instanceof Item)
            return stack.getItem() == target;
        else if (target instanceof Block)
            return stack.getItem() == Item.getItemFromBlock((Block) target);
        else if (target instanceof String)
        {
            for (ItemStack targetStack : OreDictionary.getOres((String) target, false))
                if (matches(stack, targetStack))
                    return true;
        }

        return false;
    }

    public static final class Recipe
    {
        private static final int BATCH_SIZE = 9;

        private final Object source;
        private final ItemStack result;
        private final float durationFactor;

        Recipe(Object source, ItemStack result, float durationFactor)
        {
            this.source = source;
            this.result = result;
            this.durationFactor = durationFactor;
        }

        public ItemStack result()
        {
            return result.copy();
        }

        public int duration(boolean iron)
        {
            int base = iron ? PSConfig.ironDryingTableTickDuration : PSConfig.dryingTableTickDuration;
            return Math.max(1, (int) (base * durationFactor));
        }

        public boolean canCraft(Collection<ItemStack> inputs, ItemStack output)
        {
            if (output != null && (!output.isItemEqual(result) || !ItemStack.areItemStackTagsEqual(output, result)
                    || output.stackSize + result.stackSize > Math.min(64, output.getMaxStackSize())))
                return false;

            int count = 0;
            for (ItemStack stack : inputs)
            {
                if (matches(stack, source))
                    count += stack.stackSize;
                if (count >= BATCH_SIZE)
                    return true;
            }
            return false;
        }

        /** Slot zero is the output. Keep excess and unrelated items in place. */
        public void craft(ItemStack[] inventory)
        {
            List<ItemStack> inputs = Arrays.asList(inventory).subList(1, inventory.length);
            if (!canCraft(inputs, inventory[0]))
                return;

            int remaining = BATCH_SIZE;
            for (int i = 0; i < inputs.size() && remaining > 0; i++)
            {
                ItemStack stack = inputs.get(i);
                if (matches(stack, source))
                {
                    int used = Math.min(stack.stackSize, remaining);
                    remaining -= used;
                    stack.stackSize -= used;
                    if (stack.stackSize == 0)
                        inputs.set(i, null);
                }
            }

            if (inventory[0] == null)
                inventory[0] = result();
            else
                inventory[0].stackSize += result.stackSize;
        }
    }
}
