package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.Psychedelicraft;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSlab;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.Random;

public class BlockJuniperSlab extends BlockSlab
{
    public BlockJuniperSlab(boolean full)
    {
        super(full, Material.wood);
        setBlockName("juniperSlab");
        setBlockTextureName(Psychedelicraft.modBase + "juniper_planks");
        setHardness(2.0f);
        setStepSound(soundTypeWood);
        if (!full)
            setCreativeTab(Psychedelicraft.creativeTab);
    }

    @Override
    public String func_150002_b(int meta)
    {
        return getUnlocalizedName();
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune)
    {
        return Item.getItemFromBlock(PSBlocks.juniperSlab);
    }

    @Override
    protected ItemStack createStackedBlock(int meta)
    {
        return new ItemStack(PSBlocks.juniperSlab, field_150004_a ? 2 : 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z)
    {
        return Item.getItemFromBlock(PSBlocks.juniperSlab);
    }

    public static class SlabItem extends ItemSlab
    {
        public SlabItem(Block block)
        {
            super(block, PSBlocks.juniperSlab, PSBlocks.juniperDoubleSlab, false);
        }
    }
}
