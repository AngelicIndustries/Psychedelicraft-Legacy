/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.items;

import ivorius.psychedelicraft.blocks.BarrelWood;
import ivorius.psychedelicraft.blocks.TileEntityBarrel;
import ivorius.psychedelicraft.fluids.FluidFermentable;
import ivorius.psychedelicraft.fluids.FluidHelper;
import ivorius.psychedelicraft.fluids.FluidWithIconSymbol;
import ivorius.psychedelicraft.fluids.FluidWithIconSymbolRegistering;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

public class ItemBarrel extends ItemBlockFluidContainer
{
    private final IIcon[] icons = new IIcon[BarrelWood.values().length];

    public ItemBarrel(Block block)
    {
        super(block, TileEntityBarrel.BARREL_CAPACITY);
        setMaxStackSize(16);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    private static boolean sealed(ItemStack stack)
    {
        return stack.hasTagCompound() && stack.getTagCompound().getCompoundTag("Tap").hasKey("Result");
    }

    @Override
    public int fill(ItemStack stack, FluidStack fluid, boolean commit)
    {
        return sealed(stack) ? 0 : super.fill(stack, fluid, commit);
    }

    @Override
    public FluidStack drain(ItemStack stack, int amount, boolean commit)
    {
        return sealed(stack) ? null : super.drain(stack, amount, commit);
    }

    @Override
    public int getItemStackLimit(ItemStack stack)
    {
        return getFluid(stack) == null ? maxStackSize : 1;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack)
    {
        return super.getUnlocalizedName(stack) + "." + BarrelWood.byMetadata(stack.getItemDamage()).key;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack)
    {
        String barrel = super.getItemStackDisplayName(stack);
        FluidStack fluid = getFluid(stack);
        return fluid == null ? barrel : StatCollector.translateToLocalFormatted("tile.psBarrel.wood.full.name", barrel, fluid.getLocalizedName());
    }

    @Override
    public void registerIcons(IIconRegister iconRegister)
    {
        super.registerIcons(iconRegister);
        for (BarrelWood wood : BarrelWood.values())
            if (wood != BarrelWood.OAK)
                icons[wood.metadata] = iconRegister.registerIcon(this.field_150939_a.getItemIconName() + "_" + wood.key);
    }

    @Override
    public IIcon getIconFromDamage(int damage)
    {
        IIcon icon = icons[BarrelWood.byMetadata(damage).metadata];
        return icon == null ? super.getIconFromDamage(0) : icon;
    }

    @Override
    public boolean requiresMultipleRenderPasses()
    {
        return true;
    }

    @Override
    public int getRenderPasses(int metadata)
    {
        return 2;
    }

    @Override
    public IIcon getIcon(ItemStack stack, int pass)
    {
        if (pass == 1)
        {
            FluidStack fluidStack = getFluid(stack);
            if (fluidStack != null && fluidStack.getFluid() instanceof FluidWithIconSymbol)
            {
                IIcon iconSymbol = ((FluidWithIconSymbol) fluidStack.getFluid()).getIconSymbol(fluidStack, FluidWithIconSymbolRegistering.TEXTURE_TYPE_ITEM);
                if (iconSymbol != null)
                    return iconSymbol;
            }
        }

        return getIconFromDamage(stack.getItemDamage());
    }

    @Override
    public void getSubItems(Item item, CreativeTabs tab, List list)
    {
        if (Drinkware.sharedBarrel()) return;
        for (BarrelWood wood : BarrelWood.available())
            getSubItems(item, tab, list, wood.metadata);
    }

    public void getSubItems(Item item, CreativeTabs tab, List list, int woodType)
    {
        list.add(new ItemStack(item, 1, woodType));

        for (FluidStack fluidStack : FluidHelper.allFluids(FluidFermentable.SUBTYPE_CLOSED, capacity))
        {
            ItemStack stack = new ItemStack(item, 1, woodType);
            fill(stack, fluidStack, true);
            list.add(stack);
        }
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack)
    {
        FluidStack fluidStack = getFluid(stack);
        return fluidStack != null && fluidStack.amount < capacity;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack)
    {
        FluidStack fluidStack = getFluid(stack);
        return fluidStack != null ? 1.0 - ((double) fluidStack.amount / (double) capacity) : 0.0;
    }
}
