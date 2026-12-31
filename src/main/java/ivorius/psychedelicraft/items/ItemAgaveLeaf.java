package ivorius.psychedelicraft.items;

import ivorius.psychedelicraft.blocks.PSBlocks;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public class ItemAgaveLeaf extends Item
{
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ)
    {
        if (!world.getBlock(x, y, z).isReplaceable(world, x, y, z))
        {
            ForgeDirection face = ForgeDirection.getOrientation(side);
            x += face.offsetX;
            y += face.offsetY;
            z += face.offsetZ;
        }

        Block plant = PSBlocks.agavePlant;
        if (stack.stackSize <= 0 || y >= world.getActualHeight() || !player.canPlayerEdit(x, y, z, side, stack)
                || !world.canPlaceEntityOnSide(plant, x, y, z, false, side, player, stack))
            return false;

        if (world.isRemote)
            return true;
        if (!world.setBlock(x, y, z, plant))
            return false;

        if (!player.capabilities.isCreativeMode)
            stack.stackSize--;
        world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, plant.stepSound.func_150496_b(), 1.0f, 0.8f);
        return true;
    }
}
