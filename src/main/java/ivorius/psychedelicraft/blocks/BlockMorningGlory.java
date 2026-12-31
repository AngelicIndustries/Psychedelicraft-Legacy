package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.Psychedelicraft;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.Random;

public class BlockMorningGlory extends BlockBush implements IGrowable
{
    @SideOnly(Side.CLIENT)
    private IIcon[] stages;

    public BlockMorningGlory()
    {
        setCreativeTab(null);
        setStepSound(soundTypeGrass);
        setBlockBounds(0.25f, 0, 0.25f, 0.75f, 0.8f, 0.75f);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random)
    {
        super.updateTick(world, x, y, z, random);
        if (!world.isRemote && world.getBlock(x, y, z) == this)
            func_149853_b(world, random, x, y, z);
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isRemote)
    {
        return world.getBlockMetadata(x, y, z) < 4;
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z)
    {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z)
    {
        int age = world.getBlockMetadata(x, y, z);
        if (age < 4)
            world.setBlockMetadataWithNotify(x, y, z, age + 1, 2);
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (BlockMorningGloryLattice.cover(world, x + dx, y, z + dz, true))
                    return;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune)
    {
        return meta == 4 && random.nextInt(10) < 2 + Math.min(4, fortune)
                ? HerbPlants.morningGloryFlower : HerbPlants.morningGlorySeeds;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z)
    {
        return HerbPlants.morningGlorySeeds;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister icons)
    {
        stages = new IIcon[5];
        for (int i = 0; i < stages.length; i++)
            stages[i] = icons.registerIcon(Psychedelicraft.modBase + "morning_glory_stage" + i);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta)
    {
        return stages[MathHelper.clamp_int(meta, 0, 4)];
    }
}
