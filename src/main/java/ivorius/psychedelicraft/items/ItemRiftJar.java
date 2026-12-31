/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.items;

import ivorius.psychedelicraft.blocks.TileEntityRiftJar;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import java.util.List;

public class ItemRiftJar extends ItemBlock
{
    public ItemRiftJar(Block block)
    {
        super(block);

        maxStackSize = 16;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z,
                             int side, float hitX, float hitY, float hitZ)
    {
        if (side != 1 || stack.stackSize == 0)
            return false;
        if (world.getBlock(x, y, z) != Blocks.snow_layer)
            y++;
        if (!player.canPlayerEdit(x, y, z, side, stack)
                || !world.canPlaceEntityOnSide(field_150939_a, x, y, z, false, side, player, stack))
            return false;
        if (world.isRemote)
            return true;

        int facing = MathHelper.floor_double(player.rotationYaw * 4.0 / 360 + 0.5) & 3;
        if (!world.setBlock(x, y, z, field_150939_a, facing, 3))
            return false;
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityRiftJar)
        {
            ((TileEntityRiftJar) tile).currentRiftFraction = getRiftFraction(stack);
            tile.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
        if (!player.capabilities.isCreativeMode)
            stack.stackSize--;
        return true;
    }

    @Override
    public void getSubItems(Item par1, CreativeTabs par2CreativeTabs, List par3List)
    {
        par3List.add(createFilledRiftJar(0.0f, par1));
        par3List.add(createFilledRiftJar(0.25f, par1));
        par3List.add(createFilledRiftJar(0.55f, par1));
        par3List.add(createFilledRiftJar(0.75f, par1));
        par3List.add(createFilledRiftJar(0.9f, par1));
    }

    @Override
    public void addInformation(ItemStack par1ItemStack, EntityPlayer par2EntityPlayer, List par3List, boolean par4)
    {
        super.addInformation(par1ItemStack, par2EntityPlayer, par3List, par4);

        if (getRiftFraction(par1ItemStack) > 0.0f)
        {
            par3List.add(StatCollector.translateToLocal("item.riftJar." + getUnlocalizedFractionName(getRiftFraction(par1ItemStack))));
        }
    }

    public float getRiftFraction(ItemStack itemStack)
    {
        return itemStack.hasTagCompound() ? itemStack.getTagCompound().getFloat("riftFraction") : 0.0f;
    }

    private String getUnlocalizedFractionName(float fraction)
    {
        if (fraction <= 0.0f)
        {
            return "empty";
        }
        else if (fraction < 0.4f)
        {
            return "slightlyFilled";
        }
        else if (fraction < 0.6f)
        {
            return "halfFilled";
        }
        else if (fraction < 0.8f)
        {
            return "full";
        }
        else
        {
            return "overflowing";
        }
    }

    public static ItemStack createFilledRiftJar(float riftFraction, Item item)
    {
        ItemStack stack = new ItemStack(item);

        if (riftFraction > 0.0f)
        {
            stack.setTagInfo("riftFraction", new NBTTagFloat(riftFraction));
        }

        return stack;
    }
}
