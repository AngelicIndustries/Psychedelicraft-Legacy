/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.blocks;

import ivorius.ivtoolkit.blocks.IvBlockMultiblock;
import ivorius.ivtoolkit.blocks.IvTileEntityMultiBlock;
import ivorius.psychedelicraft.PSMultiBlockHelper;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.gui.PSGuiHandler;
import ivorius.psychedelicraft.items.Drinkware;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.fluids.IFluidHandler;

import java.util.List;

/**
 * Created by lukas on 27.10.14.
 */
public class BlockMashTub extends IvBlockMultiblock
{
    public BlockMashTub()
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
    public void parentBlockHarvestItem(World world, IvTileEntityMultiBlock tileEntity, int x, int y, int z, Block block, int metadata)
    {
        if (tileEntity instanceof TileEntityMashTub)
        {
            TileEntityMashTub tileEntityMashTub = (TileEntityMashTub) tileEntity;
            FluidStack fluidStack = tileEntityMashTub.drainOnBreak();
            ItemStack stack = new ItemStack(this);

            if (fluidStack != null && fluidStack.amount > 0)
                ((IFluidContainerItem) stack.getItem()).fill(stack, fluidStack, true);

            dropBlockAsItem(world, x, y, z, stack);
        }
    }

    @Override
    public void parentBlockDropItemContents(World world, IvTileEntityMultiBlock tileEntity, int x, int y, int z, Block block, int metadata)
    {
        if (tileEntity instanceof TileEntityMashTub)
        {
            for (ItemStack stack : ((TileEntityMashTub) tileEntity).removeSolidsOnBreak())
                dropBlockAsItem(world, x, y, z, stack);
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float par7, float par8, float par9)
    {
        TileEntity tileEntity = getValidatedTotalParent(this, world, x, y, z);
        if (!(tileEntity instanceof TileEntityMashTub))
            return false;

        // Consume the click on both sides so a bucket or drink doesn't also get used in air.
        if (world.isRemote)
            return true;

        TileEntityMashTub vat = (TileEntityMashTub) tileEntity;
        ItemStack held = player.getHeldItem();
        if (player.isSneaking())
        {
            player.openGui(Psychedelicraft.instance, PSGuiHandler.woodenVatContainerID, world, vat.xCoord, vat.yCoord, vat.zCoord);
            return true;
        }
        if (vat.isMashing())
            return true;

        if (held == null)
        {
            for (ItemStack stack : vat.takeSolids())
                giveOrDrop(player, vat, stack);
        }
        else if (!vat.bottledIngredient(held)
                && (Drinkware.glass(held) || held.getItem() instanceof IFluidContainerItem || FluidContainerRegistry.isContainer(held)))
        {
            ItemStack single = Drinkware.holder(held.copy());
            single.stackSize = 1;
            IFluidContainerItem container = single.getItem() instanceof IFluidContainerItem ? (IFluidContainerItem) single.getItem() : null;
            FluidStack contents = container == null ? FluidContainerRegistry.getFluidForFilledItem(single) : container.getFluid(single);
            boolean pouring = contents != null && contents.amount > 0;
            ItemStack result = pouring ? pourInto(vat, single, container, contents) : fillContainer(vat, single, container, TileEntityMashTub.MASH_TUB_CAPACITY);
            if (result == null)
                return true;

            if (player.capabilities.isCreativeMode)
            {
                // Keep the source in creative, but let players collect a sample.
                if (!pouring)
                    giveOrDrop(player, vat, result);
            }
            else if (held.stackSize == 1)
                player.inventory.setInventorySlotContents(player.inventory.currentItem, result);
            else
            {
                held.stackSize--;
                giveOrDrop(player, vat, result);
            }
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "game.neutral.swim.splash", 0.5f, 1.0f);
        }
        else if (vat.addIngredient(held) && !player.capabilities.isCreativeMode)
            player.inventory.decrStackSize(player.inventory.currentItem, 1);

        // Vanilla suppresses updates for other slots while handling the placement packet.
        player.openContainer.detectAndSendChanges();
        return true;
    }

    private static void giveOrDrop(EntityPlayer player, TileEntityMashTub vat, ItemStack stack)
    {
        if (!player.capabilities.isCreativeMode || player.inventory.getFirstEmptyStack() >= 0)
            player.inventory.addItemStackToInventory(stack);
        if (stack.stackSize <= 0)
            return;

        // Leave overflow on the rim, outside the vat's ingredient pickup area.
        double[] center = vat.getActiveCenterCoords();
        double dx = player.posX - center[0];
        double dz = player.posZ - center[2];
        double rim = vat.singleBlock() ? 0.65 : 0.97;
        double x = Math.abs(dx) >= Math.abs(dz) ? Math.copySign(rim, dx) : 0;
        double z = Math.abs(dx) < Math.abs(dz) ? Math.copySign(rim, dz) : 0;
        EntityItem drop = new EntityItem(player.worldObj, center[0] + x, center[1] + 0.7, center[2] + z, stack);
        drop.motionX = drop.motionZ = 0;
        player.worldObj.spawnEntityInWorld(drop);
    }

    static ItemStack pourInto(IFluidHandler vat, ItemStack single, IFluidContainerItem container, FluidStack contents)
    {
        int accepted = vat.fill(ForgeDirection.UP, contents, false);
        if (accepted <= 0)
            return null;

        if (container != null)
        {
            contents = container.drain(single, accepted, true);
            if (contents == null || contents.amount <= 0 || contents.amount > accepted)
                return null;
        }
        else
        {
            // Fixed containers must empty completely. Forge 1.7 uses a bucket as
            // the placeholder for items that have no empty form.
            if (accepted != contents.amount)
                return null;
            ItemStack empty = FluidContainerRegistry.drainFluidContainer(single);
            ItemStack refilled = FluidContainerRegistry.fillFluidContainer(contents, empty);
            if (refilled == null || !single.isItemEqual(refilled))
                return null;
            single = empty;
        }
        return vat.fill(ForgeDirection.UP, contents, true) == contents.amount ? Drinkware.afterDrain(single) : null;
    }

    static ItemStack fillContainer(IFluidHandler vat, ItemStack single, IFluidContainerItem container, int maximum)
    {
        FluidStack available = vat.drain(ForgeDirection.UP, maximum, false);
        if (available == null || available.amount <= 0)
            return null;

        int amount;
        if (container != null)
            amount = container.fill(single, available, true);
        else
        {
            single = FluidContainerRegistry.fillFluidContainer(available, single);
            if (single == null) return null;
            FluidStack filled = FluidContainerRegistry.getFluidForFilledItem(single);
            if (!available.isFluidEqual(filled))
                return null;
            amount = filled.amount;
        }
        if (amount <= 0 || amount > available.amount)
            return null;

        FluidStack drained = vat.drain(ForgeDirection.UP, amount, true);
        return drained != null && drained.amount == amount ? single : null;
    }

    @Override
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB entityBB, List list, Entity entity)
    {
        IvTileEntityMultiBlock tileEntity = getValidatedTotalParent(this, world, x, y, z);
        if (tileEntity instanceof TileEntityMashTub)
        {
            float size = ((TileEntityMashTub) tileEntity).singleBlock() ? 7 / 16f : 15 / 16f;
            float borderSize = 1.0f / 16.0f;
            float height = 16.0f / 16.0f;

            addIntersectingCollisionBox(-size - borderSize, -.5f, -size - borderSize, size * 2 + borderSize * 2, height, borderSize, tileEntity, entityBB, list, x, y, z);
            addIntersectingCollisionBox(-size - borderSize, -.5f, size, size * 2 + borderSize * 2, height, borderSize, tileEntity, entityBB, list, x, y, z);

            addIntersectingCollisionBox(-size - borderSize, -.5f, -size - borderSize, borderSize, height, size * 2 + borderSize * 2, tileEntity, entityBB, list, x, y, z);
            addIntersectingCollisionBox(size, -.5f, -size - borderSize, borderSize, height, size * 2 + borderSize * 2, tileEntity, entityBB, list, x, y, z);

            addIntersectingCollisionBox(-size - borderSize, -.5f, -size - borderSize, size * 2 + borderSize * 2, borderSize, size * 2 + borderSize * 2, tileEntity, entityBB, list, x, y, z);
        }
    }

    private void addIntersectingCollisionBox(double bbX, double bbY, double bbZ, double width, double height, double depth, IvTileEntityMultiBlock te, AxisAlignedBB entityBB, List list, int x, int y, int z)
    {
        AxisAlignedBB bb = PSMultiBlockHelper.intersection(te.getRotatedBB(bbX, bbY, bbZ, width, height, depth), x, y, z);
        if (entityBB.intersectsWith(bb))
            list.add(bb);
    }

    @Override
    public void registerBlockIcons(IIconRegister iconRegister)
    {

    }

    @Override
    public TileEntity createNewTileEntity(World var1, int var2)
    {
        return new TileEntityMashTub();
    }
}
