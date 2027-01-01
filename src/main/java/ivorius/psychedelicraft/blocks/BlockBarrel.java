/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.fluids.FluidHelper;
import ivorius.psychedelicraft.gui.PSGuiHandler;
import ivorius.psychedelicraft.items.Drinkware;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Direction;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import java.util.List;

public class BlockBarrel extends Block
{
    static final int UPRIGHT = 4;
    public static final int MAX_TAP_AMOUNT = FluidHelper.MILLIBUCKETS_PER_LITER;

    public BlockBarrel()
    {
        super(Material.wood);

        setStepSound(soundTypeWood);
    }

    @Override
    public boolean isOpaqueCube()
    {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock()
    {
        return false;
    }

    @Override
    public int getRenderType()
    {
        return -1;
    }

    @Override
    public IIcon getIcon(int par1, int par2)
    {
        return Blocks.planks.getIcon(0, 0);
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z)
    {
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileEntityBarrel ? ((TileEntityBarrel) tile).barrelWoodType : 0;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z)
    {
        if (Drinkware.sharedBarrel())
        {
            setBlockBounds(0, 0, 0, 1, 1, 1);
            return;
        }
        int meta = world.getBlockMetadata(x, y, z);
        if ((meta & UPRIGHT) != 0)
            setBlockBounds(2/16f, 0, 2/16f, 14/16f, 1, 14/16f);
        else if ((meta & 1) == 0)
            setBlockBounds(2/16f, 3/16f, 0, 14/16f, 15/16f, 1);
        else
            setBlockBounds(0, 3/16f, 2/16f, 1, 15/16f, 14/16f);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z)
    {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getSelectedBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z)
    {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List<AxisAlignedBB> boxes, Entity entity)
    {
        if (Drinkware.sharedBarrel())
        {
            super.addCollisionBoxesToList(world, x, y, z, mask, boxes, entity);
            return;
        }
        // Two overlapping boxes leave the corners of the barrel clear.
        AxisAlignedBB bounds = getCollisionBoundingBoxFromPool(world, x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        boolean upright = (meta & UPRIGHT) != 0;
        boolean alongX = (meta & 1) != 0;
        AxisAlignedBB first = upright || !alongX ? bounds.contract(0.125, 0, 0) : bounds.contract(0, 0, 0.125);
        AxisAlignedBB second = upright ? bounds.contract(0, 0, 0.125) : bounds.contract(0, 0.125, 0);
        if (first.intersectsWith(mask))
            boxes.add(first);
        if (second.intersectsWith(mask))
            boxes.add(second);
    }

    private static int horizontalRotation(EntityLivingBase placer)
    {
        return MathHelper.floor_double(placer.rotationYaw / 90F + 0.5D) & 3;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase entityLivingBase, ItemStack stack)
    {
        int direction = horizontalRotation(entityLivingBase);
        Vec3 look = entityLivingBase.getLookVec();
        if (!(stack.hasTagCompound() && stack.getTagCompound().hasKey("Tap")) && Math.abs(look.yCoord) > Math.max(Math.abs(look.xCoord), Math.abs(look.zCoord)))
            direction |= UPRIGHT;
        world.setBlockMetadataWithNotify(x, y, z, direction, 3);

        TileEntity tileEntity = world.getTileEntity(x, y, z);
        if (tileEntity instanceof TileEntityBarrel)
        {
            TileEntityBarrel tileEntityBarrel = (TileEntityBarrel) tileEntity;

            FluidStack fluidStack = stack.getItem() instanceof IFluidContainerItem ? ((IFluidContainerItem) stack.getItem()).getFluid(stack) : null;
            if (fluidStack != null)
                tileEntityBarrel.fill(ForgeDirection.UP, fluidStack, true);

            if (stack.hasTagCompound()) tileEntityBarrel.readFitting(stack.getTagCompound());
            tileEntityBarrel.barrelWoodType = stack.getItemDamage();
            tileEntityBarrel.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest)
    {
        if (willHarvest && !world.isRemote)
        {
            TileEntity tileEntity = world.getTileEntity(x, y, z);
            if (tileEntity instanceof TileEntityBarrel)
            {
                TileEntityBarrel tileEntityBarrel = (TileEntityBarrel) tileEntity;
                FluidStack fluidStack = tileEntityBarrel.containedFluid();
                ItemStack stack = new ItemStack(this, 1, tileEntityBarrel.barrelWoodType);

                if (fluidStack != null && fluidStack.amount > 0)
                    ((IFluidContainerItem) stack.getItem()).fill(stack, fluidStack, true);

                if (tileEntityBarrel.dryBarrel != null)
                {
                    if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
                    tileEntityBarrel.saveFitting(stack.getTagCompound());
                }
                else if (fluidStack == null && Drinkware.sharedBarrel())
                    stack = new ItemStack(Drinkware.barrel());
                dropBlockAsItem(world, x, y, z, stack);
            }
        }

        return super.removedByPlayer(world, player, x, y, z, willHarvest);
    }

    @Override
    public void dropBlockAsItemWithChance(World p_149690_1_, int p_149690_2_, int p_149690_3_, int p_149690_4_, int p_149690_5_, float p_149690_6_, int p_149690_7_)
    {

    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float par7, float par8, float par9)
    {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityBarrel))
            return false;

        if (world.isRemote)
            return true;

        TileEntityBarrel barrel = (TileEntityBarrel) tile;
        ItemStack held = player.getHeldItem();
        if (barrel.dryBarrel != null && Drinkware.tap() != null)
        {
            if (held != null && !player.canPlayerEdit(x, y, z, side, held)) return true;
            if (held == null && player.isSneaking())
            {
                if (barrel.containedFluid() == null && !barrel.sealed() && player.canPlayerEdit(x, y, z, side, new ItemStack(Drinkware.tap())))
                    removeTap(barrel, player);
                else player.addChatMessage(new ChatComponentTranslation("psychedelicraft.tap.drain"));
                return true;
            }
            if (held != null && !barrel.sealed() && useFitting(barrel, player, held)) return true;
            player.openGui(Psychedelicraft.instance, PSGuiHandler.barrelContainerID, world, x, y, z);
            return true;
        }
        if (held != null && held.getItem() == Items.stick)
        {
            int meta = barrel.isUpright() ? horizontalRotation(player) : (barrel.getBlockRotation() | UPRIGHT);
            barrel.closeTap();
            world.setBlockMetadataWithNotify(x, y, z, meta, 3);
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.chestclosed", 0.5f, 1.0f);
        }
        else if (!barrel.isUpright() && held != null && (held.getItem() instanceof IFluidContainerItem || Drinkware.glass(held)))
            tap(barrel, player, held);
        else
            player.openGui(Psychedelicraft.instance, PSGuiHandler.barrelContainerID, world, x, y, z);

        return true;
    }

    private static void removeTap(TileEntityBarrel barrel, EntityPlayer player)
    {
        ItemStack original = barrel.dryBarrel;
        World world = barrel.getWorldObj();
        int x = barrel.xCoord, y = barrel.yCoord, z = barrel.zCoord;
        Block dry = Block.getBlockFromItem(original.getItem());
        if (dry == Blocks.air || !world.setBlock(x, y, z, dry, original.getItemDamage(), 3)) return;
        dry.onBlockPlacedBy(world, x, y, z, player, original);
        world.setBlockMetadataWithNotify(x, y, z, original.getItemDamage(), 3);
        if (!player.capabilities.isCreativeMode)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, new ItemStack(Drinkware.tap()));
        player.openContainer.detectAndSendChanges();
        world.playSoundEffect(x + .5, y + .5, z + .5, "step.wood", 1, 1.2F);
    }

    private static boolean useFitting(TileEntityBarrel barrel, EntityPlayer player, ItemStack held)
    {
        NBTTagCompound recipe = Drinkware.recipe(barrel.containedFluid(), held);
        if (recipe != null)
        {
            int cost = recipe.getInteger("Cost");
            if (held.stackSize < cost && !player.capabilities.isCreativeMode)
            {
                player.addChatMessage(new ChatComponentTranslation("psychedelicraft.tap.cost", cost, held.getDisplayName()));
                return true;
            }
            FluidStack result = FluidStack.loadFluidStackFromNBT(recipe.getCompoundTag("Result"));
            if (result == null || result.amount != barrel.containedFluid().amount || cost <= 0) return true;
            barrel.pitch(result, recipe.getInteger("Ticks"));
            if (!player.capabilities.isCreativeMode)
                player.inventory.decrStackSize(player.inventory.currentItem, cost);
            player.openContainer.detectAndSendChanges();
            return true;
        }

        ItemStack single = held.copy();
        single.stackSize = 1;
        IFluidContainerItem vessel = single.getItem() instanceof IFluidContainerItem ? (IFluidContainerItem) single.getItem() : null;
        if (vessel == null && !FluidContainerRegistry.isContainer(single) && !Drinkware.glass(single)) return false;
        FluidStack contents = vessel == null ? FluidContainerRegistry.getFluidForFilledItem(single) : vessel.getFluid(single);
        ItemStack result;
        if (contents != null)
        {
            result = BlockMashTub.pourInto(barrel, single, vessel, contents);
            if (player.capabilities.isCreativeMode) return true;
        }
        else
        {
            result = BlockMashTub.fillContainer(barrel, single, vessel, MAX_TAP_AMOUNT);
            if (result == null && Drinkware.glass(single))
            {
                // Use a native bottle for tagged drinks and partial servings.
                tap(barrel, player, held);
                return true;
            }
            if (result != null) barrel.openTap();
        }
        if (result == null) return true;
        if (held.stackSize == 1)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, result);
        else
        {
            held.stackSize--;
            if (!player.inventory.addItemStackToInventory(result)) player.dropPlayerItemWithRandomChoice(result, false);
        }
        player.openContainer.detectAndSendChanges();
        return true;
    }

    private static void tap(TileEntityBarrel barrel, EntityPlayer player, ItemStack held)
    {
        FluidStack available = barrel.drain(ForgeDirection.DOWN, MAX_TAP_AMOUNT, false);
        if (available == null || available.amount <= 0)
            return;

        ItemStack filled = Drinkware.holder(held.copy());
        filled.stackSize = 1;
        int amount = ((IFluidContainerItem) filled.getItem()).fill(filled, available, true);
        if (amount <= 0 || amount > available.amount)
            return;

        barrel.drain(ForgeDirection.DOWN, amount, true);
        barrel.openTap();
        if (held.stackSize == 1)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, filled);
        else
        {
            held.stackSize--;
            if (!player.capabilities.isCreativeMode || player.inventory.getFirstEmptyStack() >= 0)
                player.inventory.addItemStackToInventory(filled);
            if (filled.stackSize > 0)
                player.dropPlayerItemWithRandomChoice(filled, false);
        }
        player.openContainer.detectAndSendChanges();
    }

    @Override
    public boolean canProvidePower()
    {
        return true;
    }

    @Override
    public boolean canConnectRedstone(IBlockAccess world, int x, int y, int z, int side)
    {
        int meta = world.getBlockMetadata(x, y, z);
        return (meta & UPRIGHT) == 0 && side == Direction.rotateOpposite[meta & 3];
    }

    // Vanilla passes the direction from the receiver to this block.
    static boolean powersSide(int meta, int side)
    {
        return (meta & UPRIGHT) == 0 && side == Direction.directionToFacing[Direction.rotateOpposite[meta & 3]];
    }

    @Override
    public int isProvidingWeakPower(IBlockAccess world, int x, int y, int z, int side)
    {
        if (!powersSide(world.getBlockMetadata(x, y, z), side))
            return 0;
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileEntityBarrel ? ((TileEntityBarrel) tile).progressSignal() : 0;
    }

    @Override
    public int isProvidingStrongPower(IBlockAccess world, int x, int y, int z, int side)
    {
        if (!powersSide(world.getBlockMetadata(x, y, z), side))
            return 0;
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileEntityBarrel && ((TileEntityBarrel) tile).timeLeftTapOpen > 0 ? 15 : 0;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta)
    {
        super.breakBlock(world, x, y, z, block, meta);
        if (!world.isRemote && (meta & UPRIGHT) == 0)
            world.notifyBlocksOfNeighborChange(x + Direction.offsetX[meta & 3], y, z + Direction.offsetZ[meta & 3], this);
    }

    @Override
    public void registerBlockIcons(IIconRegister iconRegister)
    {

    }

    @Override
    public String getItemIconName()
    {
        return getTextureName();
    }

    @Override
    public boolean hasTileEntity(int metadata)
    {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World var1, int var2)
    {
        return new TileEntityBarrel();
    }
}
