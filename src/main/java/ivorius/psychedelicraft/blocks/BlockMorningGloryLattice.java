package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.Psychedelicraft;
import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static ivorius.psychedelicraft.blocks.HerbPlants.*;

public class BlockMorningGloryLattice extends Block implements IGrowable
{
    private static final ForgeDirection[] SIDES = {ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST};
    @SideOnly(Side.CLIENT)
    IIcon[] stages;

    public BlockMorningGloryLattice()
    {
        super(Material.wood);
        setStepSound(soundTypeWood);
        setHardness(0.3f);
        setTickRandomly(true);
        setBlockTextureName(Psychedelicraft.modBase + "wineGrapeLattice");
    }

    static boolean cover(World world, int x, int y, int z, boolean place)
    {
        if (!world.blockExists(x, y, z) || world.getBlock(x, y, z) != PSBlocks.wineGrapeLattice)
            return false;
        int meta = world.getBlockMetadata(x, y, z);
        return meta < 2 && (!place || world.setBlock(x, y, z, morningGloryLattice, meta, 3));
    }

    private boolean spread(World world, int x, int y, int z, boolean place)
    {
        for (ForgeDirection side : SIDES)
            for (int dy = 1; dy >= -1; dy--)
                if (cover(world, x + side.offsetX, y + dy, z + side.offsetZ, place))
                    return true;
        return false;
    }

    // Follow live vines breadth-first so a loop cannot conceal a shorter path to the stem.
    private boolean connected(World world, int x, int y, int z)
    {
        ArrayDeque<ChunkPosition> queue = new ArrayDeque<>();
        Set<ChunkPosition> visited = new HashSet<>();
        queue.add(new ChunkPosition(x, y, z));
        visited.add(queue.peek());
        for (int depth = 0; depth < 20 && !queue.isEmpty(); depth++)
        {
            for (int n = queue.size(); n > 0; n--)
            {
                ChunkPosition pos = queue.remove();
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++)
                    {
                        int px = pos.chunkPosX + dx, pz = pos.chunkPosZ + dz;
                        if (world.blockExists(px, pos.chunkPosY, pz) && world.getBlock(px, pos.chunkPosY, pz) == morningGlory)
                            return true;
                    }

                for (ForgeDirection side : SIDES)
                    for (int dy = -1; dy <= 1; dy++)
                    {
                        int px = pos.chunkPosX + side.offsetX, py = pos.chunkPosY + dy, pz = pos.chunkPosZ + side.offsetZ;
                        if (!world.blockExists(px, py, pz) || world.getBlock(px, py, pz) != this
                                || isDecorative(world.getBlockMetadata(px, py, pz)))
                            continue;
                        ChunkPosition next = new ChunkPosition(px, py, pz);
                        if (visited.add(next))
                            queue.add(next);
                    }
            }
        }
        return false;
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random)
    {
        int meta = world.getBlockMetadata(x, y, z);
        if (world.isRemote || isDecorative(meta))
            return;

        int age = latticeAge(meta);
        boolean grow = random.nextInt(35) == 0 && world.getBlockLightValue(x, y, z) >= 9;
        if (!grow && age == 0)
            return;
        if (!connected(world, x, y, z))
        {
            if (age > 0)
                world.setBlockMetadataWithNotify(x, y, z, meta - 2, 3);
        }
        else if (grow)
        {
            if (age < 3)
                world.setBlockMetadataWithNotify(x, y, z, meta + 2, 3);
            if (age > 0)
                spread(world, x, y, z, true);
        }
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isRemote)
    {
        int meta = world.getBlockMetadata(x, y, z);
        return !isDecorative(meta) && (latticeAge(meta) < 3 || spread(world, x, y, z, false)) && connected(world, x, y, z);
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z)
    {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z)
    {
        int meta = world.getBlockMetadata(x, y, z);
        if (latticeAge(meta) < 3)
            world.setBlockMetadataWithNotify(x, y, z, meta | 6, 3);
        else
            spread(world, x, y, z, true);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ)
    {
        int meta = world.getBlockMetadata(x, y, z);
        ItemStack held = player.getHeldItem();
        if (held == null || held.getItem() != Items.shears || isDecorative(meta) || latticeAge(meta) != 3
                || !player.canPlayerEdit(x, y, z, side, held))
            return false;
        if (!world.isRemote && world.setBlockMetadataWithNotify(x, y, z, meta - 2, 3))
        {
            held.damageItem(1, player);
            dropBlockAsItem(world, x, y, z, new ItemStack(morningGloryFlower, 3 + world.rand.nextInt(2)));
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "mob.sheep.shear", 1, 1);
        }
        return true;
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune)
    {
        ArrayList<ItemStack> drops = new ArrayList<>();
        drops.add(new ItemStack(PSBlocks.wineGrapeLattice));
        drops.add(new ItemStack(morningGlorySeeds));
        return drops;
    }

    @Override
    protected boolean canSilkHarvest() { return true; }

    @Override
    protected ItemStack createStackedBlock(int meta) { return new ItemStack(this, 1, latticeAge(meta)); }

    @Override
    public int damageDropped(int meta) { return latticeAge(meta); }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack held)
    {
        int axis = placer == null ? 0 : MathHelper.floor_double(placer.rotationYaw / 90.0 + 0.5) & 1;
        world.setBlockMetadataWithNotify(x, y, z, decorativeLattice(held.getItemDamage(), axis), 3);
    }

    @Override
    public boolean isOpaqueCube() { return false; }

    @Override
    public boolean renderAsNormalBlock() { return false; }

    @Override
    public int getRenderType() { return renderId; }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z)
    {
        if ((world.getBlockMetadata(x, y, z) & 1) == 0)
            setBlockBounds(0, 0, 0.4f, 1, 1, 0.6f);
        else
            setBlockBounds(0.4f, 0, 0, 0.6f, 1, 1);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z)
    {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister icons)
    {
        super.registerBlockIcons(icons);
        stages = new IIcon[4];
        for (int age = 0; age < stages.length; age++)
            stages[age] = icons.registerIcon(Psychedelicraft.modBase + "morning_glory_lattice_stage" + age);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> stacks)
    {
        for (int age = 0; age < 4; age++)
            stacks.add(new ItemStack(item, 1, age));
    }

    public static class LatticeItem extends ItemBlock
    {
        public LatticeItem(Block block)
        {
            super(block);
            setHasSubtypes(true);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamage(int damage)
        {
            return ((BlockMorningGloryLattice)field_150939_a).stages[damage & 3];
        }
    }
}
