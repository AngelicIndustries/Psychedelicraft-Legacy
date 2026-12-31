package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlockWithMetadata;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.Random;

public class BlockAgave extends BlockBush implements IGrowable
{
    public static final int MAX_AGE = 5;
    private static final int[] INSET = {6, 6, 5, 5, 4, 2};
    private static final int[] HEIGHT = {4, 8, 10, 10, 12, 14};

    @SideOnly(Side.CLIENT)
    private IIcon[] stages;

    /** Keep the growth stage on the plant shown in harvesting recipes. */
    public static class AgaveItem extends ItemBlockWithMetadata
    {
        public AgaveItem(Block block)
        {
            super(block, block);
        }
    }

    public BlockAgave()
    {
        setCreativeTab(null);
        setStepSound(soundTypeGrass);
        setHardness(0.5f);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z)
    {
        int age = Math.min(MAX_AGE, world.getBlockMetadata(x, y, z));
        float inset = INSET[age] / 16.0f;
        setBlockBounds(inset, 0, inset, 1 - inset, HEIGHT[age] / 16.0f, 1 - inset);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z)
    {
        return y > 0 && world.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public EnumPlantType getPlantType(IBlockAccess world, int x, int y, int z)
    {
        return EnumPlantType.Desert;
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random)
    {
        if (world.isRemote)
            return;

        super.updateTick(world, x, y, z, random);
        if (random.nextInt(320) == 0 && world.getBlock(x, y, z) == this)
            func_149853_b(world, random, x, y, z);
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isRemote)
    {
        return world.getBlockMetadata(x, y, z) < MAX_AGE;
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z)
    {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z)
    {
        if (world.isRemote)
            return;

        int age = world.getBlockMetadata(x, y, z);
        if (age < MAX_AGE)
        {
            world.setBlockMetadataWithNotify(x, y, z, age + 1, 3);
            return;
        }

        for (int attempt = 0; attempt < 4; attempt++)
        {
            int px = x + random.nextInt(3) - 1;
            int py = y + random.nextInt(2) - random.nextInt(2);
            int pz = z + random.nextInt(3) - 1;
            if (world.blockExists(px, py, pz) && world.isAirBlock(px, py, pz) && canBlockStay(world, px, py, pz))
            {
                world.setBlock(px, py, pz, this);
                return;
            }
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ)
    {
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null)
        {
            if (!world.isRemote)
                player.attackEntityFrom(DamageSource.cactus, 1);
            return true;
        }

        int age = world.getBlockMetadata(x, y, z);
        if (age < 1 || !(held.getItem() instanceof ItemShears) || !player.canPlayerEdit(x, y, z, side, held))
            return false;

        if (!world.isRemote && world.setBlockMetadataWithNotify(x, y, z, age - 1, 2))
        {
            held.damageItem(1, player);
            dropBlockAsItem(world, x, y, z, new ItemStack(PSItems.agaveLeaf, 1 + world.rand.nextInt(2)));
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "mob.sheep.shear", 1, 0.8f + world.rand.nextFloat() * 0.4f);
        }
        return true;
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity)
    {
        if (!(entity instanceof EntityLivingBase))
            return;

        entity.motionX *= 0.8;
        entity.motionY *= 0.75;
        entity.motionZ *= 0.8;
        if (!world.isRemote && !entity.isSneaking() && world.getBlockMetadata(x, y, z) > 0
                && Math.max(Math.abs(entity.posX - entity.prevPosX), Math.abs(entity.posZ - entity.prevPosZ)) >= 0.003)
            entity.attackEntityFrom(DamageSource.cactus, 1);
    }

    @Override
    public void onBlockHarvested(World world, int x, int y, int z, int meta, EntityPlayer player)
    {
        if (world.isRemote)
            return;

        ItemStack held = player.getCurrentEquippedItem();
        Item tool = held == null ? null : held.getItem();
        if (!(tool instanceof ItemTool || tool instanceof ItemHoe || tool instanceof ItemSword || tool instanceof ItemShears))
            player.attackEntityFrom(DamageSource.cactus, 1);
    }

    @Override
    public int quantityDropped(Random random)
    {
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z)
    {
        return PSItems.agaveLeaf;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister icons)
    {
        stages = new IIcon[MAX_AGE + 1];
        for (int i = 0; i < stages.length; i++)
            stages[i] = icons.registerIcon(getTextureName() + "_" + i);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta)
    {
        return stages[MathHelper.clamp_int(meta, 0, MAX_AGE)];
    }
}
