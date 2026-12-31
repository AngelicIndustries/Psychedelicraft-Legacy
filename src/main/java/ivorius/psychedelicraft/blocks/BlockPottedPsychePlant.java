package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import java.util.ArrayList;

import static ivorius.psychedelicraft.blocks.HerbPlants.*;

public class BlockPottedPsychePlant extends Block
{
    // The index is saved as metadata. Retain the exact item that was planted.
    private final Item[] contents = {morningGlorySeeds, Item.getItemFromBlock(PSBlocks.psycheSapling),
            PSItems.cannabisSeeds, PSItems.hopSeeds, PSItems.tobaccoSeeds, PSItems.cocaSeeds,
            PSItems.coffeaCherries, morningGloryFlower};
    private final Block[] plants = {morningGlory, PSBlocks.psycheSapling, PSBlocks.cannabisPlant,
            PSBlocks.hopPlant, PSBlocks.tobaccoPlant, PSBlocks.cocaPlant, PSBlocks.coffea, morningGlory};
    private final int[] stages = {4, 0, 8, 8, 8, 8, 6, 4};

    public BlockPottedPsychePlant()
    {
        super(Material.circuits);
        setStepSound(soundTypeStone);
        setBlockTextureName("flower_pot");
        setBlockBounds(0.3125f, 0, 0.3125f, 0.6875f, 0.375f, 0.6875f);
    }

    static boolean emptyPot(World world, int x, int y, int z)
    {
        if (world.getBlock(x, y, z) != Blocks.flower_pot)
            return false;
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileEntityFlowerPot && ((TileEntityFlowerPot)tile).getFlowerPotItem() == null;
    }

    static boolean pot(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side)
    {
        if (!emptyPot(world, x, y, z) || !player.canPlayerEdit(x, y, z, side, stack))
            return false;

        BlockPottedPsychePlant pot = (BlockPottedPsychePlant)pottedPsychePlant;
        for (int meta = 0; meta < pot.contents.length; meta++)
        {
            if (stack.getItem() != pot.contents[meta])
                continue;
            if (world.isRemote)
                return true;
            if (!world.setBlock(x, y, z, pot, meta, 3))
                return false;
            if (!player.capabilities.isCreativeMode)
                stack.stackSize--;
            return true;
        }
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ)
    {
        if (player.getHeldItem() != null || !player.canPlayerEdit(x, y, z, side, null))
            return false;

        if (!world.isRemote)
        {
            ItemStack item = new ItemStack(contents[world.getBlockMetadata(x, y, z) & 7]);
            if (world.setBlock(x, y, z, Blocks.flower_pot, 0, 3) && !player.inventory.addItemStackToInventory(item))
                dropBlockAsItem(world, x, y, z, item);
        }
        return true;
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune)
    {
        ArrayList<ItemStack> drops = new ArrayList<>();
        drops.add(new ItemStack(Items.flower_pot));
        drops.add(new ItemStack(contents[meta & 7]));
        return drops;
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor)
    {
        if (!world.isRemote && !World.doesBlockHaveSolidTopSurface(world, x, y - 1, z))
        {
            dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0);
            world.setBlockToAir(x, y, z);
        }
    }

    @Override
    public boolean isOpaqueCube() { return false; }

    @Override
    public boolean renderAsNormalBlock() { return false; }

    @Override
    public int getRenderType() { return renderId; }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z)
    {
        return contents[world.getBlockMetadata(x, y, z) & 7];
    }

    @SideOnly(Side.CLIENT)
    IIcon plantIcon(int meta)
    {
        return plants[meta & 7].getIcon(0, stages[meta & 7]);
    }
}
