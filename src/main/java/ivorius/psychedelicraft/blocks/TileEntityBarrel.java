/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.blocks;

import ivorius.ivtoolkit.blocks.IvTileEntityHelper;
import ivorius.psychedelicraft.fluids.FluidFermentable;
import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.items.Drinkware;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.TileFluidHandler;

import static ivorius.psychedelicraft.fluids.FluidHelper.MILLIBUCKETS_PER_LITER;

public class TileEntityBarrel extends TileFluidHandler
{
    public static final int BARREL_CAPACITY = MILLIBUCKETS_PER_LITER * 16;

    public int barrelWoodType;

    public int timeFermented;

    public float tapRotation = 0.0f;
    public int timeLeftTapOpen = 0;

    // A fitted barrel remembers the dry barrel's placement and name. Old barrels have no fitting.
    ItemStack dryBarrel;
    private FluidStack finishing;
    private int brewTicks;

    public void fit(ItemStack dry)
    {
        dryBarrel = dry.copy();
        changed();
    }

    boolean sealed() { return finishing != null; }

    void pitch(FluidStack result, int ticks)
    {
        finishing = result;
        brewTicks = ticks;
        timeFermented = 0;
        changed();
    }

    void saveFitting(NBTTagCompound data)
    {
        if (dryBarrel == null) return;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Dry", dryBarrel.writeToNBT(new NBTTagCompound()));
        tag.setInteger("Progress", timeFermented);
        if (sealed())
        {
            tag.setTag("Result", finishing.writeToNBT(new NBTTagCompound()));
            tag.setInteger("Ticks", brewTicks);
        }
        data.setTag("Tap", tag);
    }

    void readFitting(NBTTagCompound data)
    {
        dryBarrel = null;
        finishing = null;
        if (!data.hasKey("Tap")) return;
        NBTTagCompound tag = data.getCompoundTag("Tap");
        ItemStack dry = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Dry"));
        // Keep the fitting and sealed batch across temporary changes to the pack settings.
        if (dry == null || (Drinkware.sharedBarrel() && dry.getItem() != Drinkware.barrel())) return;
        dryBarrel = dry;
        timeFermented = tag.getInteger("Progress");
        brewTicks = tag.getInteger("Ticks");
        FluidStack result = FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("Result"));
        if (result != null && result.amount == tank.getFluidAmount() && brewTicks > 0)
            finishing = result;
    }

    public TileEntityBarrel()
    {
        tank = new FluidTank(BARREL_CAPACITY);
    }

    @Override
    public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta, World world, int x, int y, int z)
    {
        return oldBlock != newBlock;
    }

    @Override
    public void updateEntity()
    {
        int needed = getNeededFermentationTime();
        if (needed >= 0)
        {
            if (timeFermented < needed)
            {
                timeFermented++;
                if (!worldObj.isRemote && signal(timeFermented - 1, needed) != signal(timeFermented, needed))
                    notifyBack(false);
            }
            else if (!worldObj.isRemote)
            {
                if (sealed())
                {
                    tank.setFluid(finishing);
                    finishing = null;
                }
                else
                {
                    FluidStack fluid = tank.getFluid();
                    ((FluidFermentable) fluid.getFluid()).fermentStep(fluid, false);
                }
                timeFermented = 0;
                notifyBack(false);
                changed();
            }
        }

        if (timeLeftTapOpen > 0 && --timeLeftTapOpen == 0)
        {
            notifyBack(true);
            changed();
        }

        if (timeLeftTapOpen > 0 && tapRotation < 3.141f * 0.5f)
            tapRotation += 3.141f * 0.1f;
        if (timeLeftTapOpen == 0 && tapRotation > 0.0f)
            tapRotation -= 3.141f * 0.1f;
    }

    static int signal(int elapsed, int needed)
    {
        if (elapsed <= 0 || needed <= 0)
            return 0;
        return (int) Math.min(15, Math.max(1, 15L * elapsed / needed));
    }

    int progressSignal()
    {
        return signal(timeFermented, getNeededFermentationTime());
    }

    void openTap()
    {
        boolean wasClosed = timeLeftTapOpen == 0;
        timeLeftTapOpen = 20;
        if (wasClosed)
            notifyBack(true);
        changed();
    }

    void closeTap()
    {
        if (timeLeftTapOpen > 0)
        {
            timeLeftTapOpen = 0;
            notifyBack(true);
        }
        tapRotation = 0;
    }

    private void notifyBack(boolean strong)
    {
        if (worldObj == null || worldObj.isRemote || isUpright())
            return;

        int rotation = getBlockRotation();
        int x = xCoord + Direction.offsetX[rotation];
        int z = zCoord + Direction.offsetZ[rotation];
        worldObj.notifyBlockOfNeighborChange(x, yCoord, z, getBlockType());
        if (strong)
            worldObj.notifyBlocksOfNeighborChange(x, yCoord, z, getBlockType());
    }

    private void changed()
    {
        if (worldObj != null && !worldObj.isRemote)
        {
            markDirty();
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid)
    {
        return !isInvalid() && !sealed() && super.canFill(from, fluid);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid)
    {
        return !isInvalid() && !sealed() && super.canDrain(from, fluid);
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill)
    {
        if (isInvalid() || sealed() || resource == null || resource.amount <= 0)
            return 0;

        int fill = super.fill(from, resource, doFill);
        if (doFill && fill > 0)
        {
            int previous = progressSignal();
            double amountFilled = (double) fill / tank.getFluidAmount();
            timeFermented = MathHelper.floor_double(timeFermented * (1.0 - amountFilled));
            if (previous != progressSignal())
                notifyBack(false);
            changed();
        }
        return fill;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain)
    {
        if (resource == null || !resource.isFluidEqual(tank.getFluid()))
            return null;
        return drain(from, resource.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain)
    {
        if (isInvalid() || sealed() || maxDrain <= 0)
            return null;

        FluidStack drain = super.drain(from, maxDrain, doDrain);
        if (doDrain && drain != null)
        {
            if (tank.getFluidAmount() == 0 && timeFermented > 0)
            {
                timeFermented = 0;
                notifyBack(false);
            }
            changed();
        }
        return drain;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbttagcompound)
    {
        super.writeToNBT(nbttagcompound);

        saveFitting(nbttagcompound);
        nbttagcompound.setInteger("barrelWoodType", barrelWoodType);

        nbttagcompound.setInteger("timeFermented", timeFermented);

        nbttagcompound.setInteger("timeLeftTapOpen", timeLeftTapOpen);
        nbttagcompound.setFloat("tapRotation", tapRotation);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbttagcompound)
    {
        tank.setFluid(null); // Doesn't override if empty >.>
        super.readFromNBT(nbttagcompound);

        if (nbttagcompound.hasKey("barrelType")) // Legacy
        {
            int legacyBarrelType = nbttagcompound.getInteger("barrelType");
//            int legacyTimeFermented = nbttagcompound.getInteger("ticksExisted");
            int legacyContainedItems = nbttagcompound.getInteger("currentContainedItems");
            Fluid containedFluid;

            switch (legacyBarrelType)
            {
                case 1:
                    barrelWoodType = 5;
                    containedFluid = PSFluids.alcRedGrapes;
                    break;
                case 2:
                    barrelWoodType = 1;
                    containedFluid = PSFluids.alcJuniper;
                    break;
                default:
                    barrelWoodType = 0;
                    containedFluid = PSFluids.alcWheatHop;
                    break;
            }

            if (legacyContainedItems > 0)
                fill(ForgeDirection.UP, new FluidStack(containedFluid, legacyContainedItems * 1000), true);
        }
        else
        {
            barrelWoodType = nbttagcompound.getInteger("barrelWoodType");

            timeFermented = nbttagcompound.getInteger("timeFermented");
        }

        readFitting(nbttagcompound);
        timeLeftTapOpen = nbttagcompound.getInteger("timeLeftTapOpen");
        tapRotation = nbttagcompound.getFloat("tapRotation");
    }

    public FluidStack containedFluid()
    {
        return tank.getFluid() != null ? tank.getFluid().copy() : null;
    }

    public int getBlockRotation()
    {
        return getBlockMetadata() & 3;
    }

    public boolean isUpright()
    {
        return (getBlockMetadata() & BlockBarrel.UPRIGHT) != 0;
    }

    public float getTapRotation()
    {
        return tapRotation;
    }

    public int getNeededFermentationTime()
    {
        if (sealed()) return brewTicks;
        FluidStack fluidStack = tank.getFluid();
        if (fluidStack != null && fluidStack.getFluid() instanceof FluidFermentable)
        {
            FluidFermentable fluidFermentable = (FluidFermentable) fluidStack.getFluid();
            return fluidFermentable.fermentationTime(fluidStack, false);
        }

        return FluidFermentable.UNFERMENTABLE;
    }

    public int getRemainingFermentationTimeScaled(int scale)
    {
        int neededFermentationTime = getNeededFermentationTime();
        if (neededFermentationTime > 0)
            return (neededFermentationTime - timeFermented) * scale / neededFermentationTime;

        return scale;
    }

    public boolean isFermenting()
    {
        return getNeededFermentationTime() >= 0;
    }

    @Override
    public Packet getDescriptionPacket()
    {
        return IvTileEntityHelper.getStandardDescriptionPacket(this);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt)
    {
        readFromNBT(pkt.func_148857_g());
    }
}
