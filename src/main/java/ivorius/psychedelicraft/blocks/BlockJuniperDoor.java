package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.Psychedelicraft;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.Random;

public class BlockJuniperDoor extends BlockDoor
{
    public BlockJuniperDoor()
    {
        super(Material.wood);
        setBlockName("juniperDoor");
        setBlockTextureName(Psychedelicraft.modBase + "juniper_door");
        setCreativeTab(Psychedelicraft.creativeTab);
        setHardness(3.0f);
        setStepSound(soundTypeWood);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune)
    {
        return (meta & 8) == 0 ? Item.getItemFromBlock(this) : null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z)
    {
        return Item.getItemFromBlock(this);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public String getItemIconName()
    {
        return getTextureName();
    }

    public static class DoorItem extends ItemBlock
    {
        public DoorItem(Block block)
        {
            super(block);
        }

        @Override
        public String getUnlocalizedName(ItemStack stack)
        {
            return "item.juniperDoor";
        }

        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ)
        {
            if (side != 1 || stack.stackSize <= 0)
                return false;
            y++;
            if (!player.canPlayerEdit(x, y, z, side, stack) || !player.canPlayerEdit(x, y + 1, z, side, stack)
                    || !field_150939_a.canPlaceBlockAt(world, x, y, z))
                return false;

            if (!world.isRemote)
            {
                int facing = MathHelper.floor_double((player.rotationYaw + 180.0) / 90.0 - 0.5) & 3;
                ItemDoor.placeDoorBlock(world, x, y, z, facing, field_150939_a);
                if (!player.capabilities.isCreativeMode)
                    stack.stackSize--;
            }
            return true;
        }
    }
}
