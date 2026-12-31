package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.Psychedelicraft;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

public class BlockNightshade extends BlockBush implements IGrowable
{
    private final Item leaf;
    private final Item fruit;
    @SideOnly(Side.CLIENT)
    private IIcon[] stages;

    public BlockNightshade(Item leaf, Item fruit)
    {
        this.leaf = leaf;
        this.fruit = fruit;
        setCreativeTab(null);
        setStepSound(soundTypeGrass);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z)
    {
        int age = world.getBlockMetadata(x, y, z);
        float radius = Math.min(0.44f, 0.12f + age * 0.05f);
        setBlockBounds(0.5f - radius, 0, 0.5f - radius, 0.5f + radius, Math.min(0.94f, (age + 1) / 7.0f), 0.5f + radius);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random)
    {
        super.updateTick(world, x, y, z, random);
        if (!world.isRemote && world.getBlock(x, y, z) == this && world.getBlockMetadata(x, y, z) < 7
                && random.nextInt(5) == 0 && world.getBlockLightValue(x, y + 1, z) >= 9)
            func_149853_b(world, random, x, y, z);
    }

    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isRemote)
    {
        return world.getBlockMetadata(x, y, z) < 7;
    }

    @Override
    public boolean func_149852_a(World world, Random random, int x, int y, int z)
    {
        return true;
    }

    @Override
    public void func_149853_b(World world, Random random, int x, int y, int z)
    {
        world.setBlockMetadataWithNotify(x, y, z, Math.min(7, world.getBlockMetadata(x, y, z) + 1), 2);
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity)
    {
        if (entity instanceof EntityLivingBase && world.getBlockMetadata(x, y, z) >= 3)
        {
            entity.motionX *= 0.8;
            entity.motionY *= 0.75;
            entity.motionZ *= 0.8;
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ)
    {
        ItemStack held = player.getHeldItem();
        int age = world.getBlockMetadata(x, y, z);
        if (held == null || age < 1 || !player.canPlayerEdit(x, y, z, side, held))
            return false;
        boolean boneMeal = age == 7 && held.getItem() == Items.dye && held.getItemDamage() == 15;
        if (!boneMeal && !(held.getItem() instanceof ItemShears))
            return false;
        if (!world.isRemote && world.setBlockMetadataWithNotify(x, y, z, age - 1, 2))
        {
            if (boneMeal)
            {
                if (!player.capabilities.isCreativeMode)
                    held.stackSize--;
                world.playAuxSFX(2005, x, y, z, 0);
            }
            else
            {
                held.damageItem(1, player);
                world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "mob.sheep.shear", 1, 1);
            }
            dropBlockAsItem(world, x, y, z, new ItemStack(age == 7 ? fruit : leaf, 1 + world.rand.nextInt(2)));
        }
        return true;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune)
    {
        return this == HerbPlants.belladonna ? HerbPlants.belladonnaSeeds : HerbPlants.jimsonweedSeeds;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z)
    {
        return getItemDropped(0, world.rand, 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister icons)
    {
        stages = new IIcon[8];
        for (int i = 0; i <= 7; i++)
        {
            String plant = i == 7 && this == HerbPlants.belladonna ? "belladonna" : "jimsonweed";
            stages[i] = icons.registerIcon(Psychedelicraft.modBase + plant + "_stage" + i);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta)
    {
        return stages[MathHelper.clamp_int(meta, 0, 7)];
    }
}
