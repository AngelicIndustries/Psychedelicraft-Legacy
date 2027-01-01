package ivorius.psychedelicraft.items;

import ivorius.psychedelicraft.blocks.TileEntityBarrel;
import ivorius.psychedelicraft.fluids.PSFluids;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;

/** Optional pack integration. Call once from preInit, before recipes and loot are registered. */
public final class Drinkware
{
    public static final int BOTTLE_VOLUME = 333;
    private static boolean shared;
    private static Item barrel;
    private static Item tap;
    private static BiFunction<FluidStack, ItemStack, NBTTagCompound> fermentation;

    /** The caller supplies the fitting and optional recipe lookup. Result, Ticks and Cost describe one sealed batch. */
    public static BiConsumer<TileEntity, ItemStack> configureTap(Item fitting, BiFunction<FluidStack, ItemStack, NBTTagCompound> recipes)
    {
        tap = fitting;
        fermentation = recipes;
        return (tile, original) -> ((TileEntityBarrel) tile).fit(original);
    }

    public static Item tap() { return tap; }

    public static NBTTagCompound recipe(FluidStack input, ItemStack held)
    {
        return fermentation == null || input == null || held == null ? null : fermentation.apply(input, held.copy());
    }

    private static net.minecraft.block.Block dairy;

    public static void configureDairy(net.minecraft.block.Block block)
    {
        dairy = block;
    }

    public static net.minecraft.block.Block dairy() { return dairy; }

    private Drinkware() {}

    public static void configure(boolean vanillaBottles, Item brewingBarrel)
    {
        shared = vanillaBottles;
        barrel = brewingBarrel;
    }

    public static boolean shared() { return shared; }
    public static boolean sharedBarrel() { return barrel != null; }
    public static Item barrel() { return barrel == null ? PSItems.itemBarrel : barrel; }

    public static boolean hot(Fluid fluid)
    {
        return fluid != null && (fluid == PSFluids.coffee || fluid == PSFluids.cocaTea || fluid == PSFluids.cannabisTea);
    }

    public static boolean glass(ItemStack stack)
    {
        return shared && stack != null && stack.getItem() == Items.glass_bottle && stack.getItemDamage() == 0
                && (!stack.hasTagCompound() || !stack.getTagCompound().hasKey("Fluid"));
    }

    private static ItemStack change(ItemStack from, Item item)
    {
        ItemStack result = new ItemStack(item, 1, item == PSItems.bottle ? 15 : 0);
        if (from.hasTagCompound())
            result.setTagCompound((NBTTagCompound) from.getTagCompound().copy());
        return result;
    }

    /** Only replace the single bottle being filled. Never write drink NBT to vanilla items. */
    public static ItemStack holder(ItemStack stack)
    {
        return glass(stack) ? change(stack, PSItems.bottle) : stack;
    }

    public static ItemStack afterDrain(ItemStack stack)
    {
        if (shared && stack.getItem() == PSItems.bottle && stack.stackSize == 1 && PSItems.bottle.getFluid(stack) == null)
            return change(stack, Items.glass_bottle);
        return stack;
    }

    public static boolean accepts(Item item, FluidStack fluid)
    {
        if (!shared || fluid == null) return true;
        if (item == PSItems.woodenMug) return hot(fluid.getFluid());
        if (item == PSItems.bottle) return !hot(fluid.getFluid());
        return true;
    }

    public static ItemStack sample(FluidStack fluid)
    {
        Item item = shared ? PSItems.bottle : PSItems.woodenMug;
        ItemStack stack = new ItemStack(item, 1, shared ? 15 : 0);
        ((net.minecraftforge.fluids.IFluidContainerItem) item).fill(stack, fluid, true);
        return stack;
    }
}
