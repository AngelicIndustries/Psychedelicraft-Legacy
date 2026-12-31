package ivorius.psychedelicraft.items;

import ivorius.ivtoolkit.blocks.IvMultiBlockHelper;
import ivorius.psychedelicraft.blocks.BlockBottleRack;
import ivorius.psychedelicraft.blocks.TileEntityBottleRack;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Created by lukas on 16.11.14.
 */
public class ItemBottleRack extends ItemBlock
{
    public ItemBottleRack(Block block)
    {
        super(block);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ)
    {
        if (world.getBlock(x, y, z).isReplaceable(world, x, y, z))
            side = 1;
        else
        {
            ForgeDirection face = ForgeDirection.getOrientation(side);
            x += face.offsetX;
            y += face.offsetY;
            z += face.offsetZ;
        }

        Block block = field_150939_a;
        if (side < 1 || side > 5 || stack.stackSize <= 0 || y >= world.getActualHeight()
                || !player.canPlayerEdit(x, y, z, side, stack)
                || !world.canPlaceEntityOnSide(block, x, y, z, false, side, player, stack))
            return false;
        if (world.isRemote)
            return true;

        int meta = side == 1 ? 0 : BlockBottleRack.WALL;
        if (!placeBlockAt(stack, player, world, x, y, z, side, hitX, hitY, hitZ, meta))
            return false;

        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityBottleRack)
        {
            ((TileEntityBottleRack) tile).direction = side == 1 ? IvMultiBlockHelper.getRotation(player)
                    : Direction.rotateOpposite[Direction.facingToDirection[side]];
            tile.markDirty();
            world.markBlockForUpdate(x, y, z);
        }

        if (!player.capabilities.isCreativeMode)
            stack.stackSize--;
        world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, block.stepSound.func_150496_b(), 1.0f, 0.8f);
        return true;
    }
}
