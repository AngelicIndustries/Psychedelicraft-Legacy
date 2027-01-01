/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.blocks;

import ivorius.ivtoolkit.blocks.IvTileEntityHelper;
import ivorius.psychedelicraft.client.rendering.blocks.TileEntityMultiblockFluidHandler;
import ivorius.psychedelicraft.crafting.MashingRecipe;
import ivorius.psychedelicraft.fluids.FluidFermentable;
import ivorius.psychedelicraft.fluids.FluidSlurry;
import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.items.Drinkware;
import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.IFluidHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.IFluidContainerItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static ivorius.psychedelicraft.fluids.FluidHelper.MILLIBUCKETS_PER_LITER;

/**
 * Created by lukas on 27.10.14.
 */
public class TileEntityMashTub extends TileEntityMultiblockFluidHandler
{
    public static final int MASH_TUB_CAPACITY = MILLIBUCKETS_PER_LITER * 16;

    public int timeFermented;

    public ItemStack solidContents;

    private final List<ItemStack> ingredients = new ArrayList<>();
    private int mashTime;
    private int mashDuration;

    public TileEntityMashTub()
    {
        tank = new FluidTank(MASH_TUB_CAPACITY);
    }

    public boolean isMashing()
    {
        return mashDuration > 0;
    }

    public int getMashTime()
    {
        return mashTime;
    }

    public int getMashDuration()
    {
        return mashDuration;
    }

    public List<ItemStack> getIngredients()
    {
        return Collections.unmodifiableList(ingredients);
    }

    public boolean hasSolids()
    {
        return solidContents != null || !ingredients.isEmpty();
    }

    public List<ItemStack> takeSolids()
    {
        if (isMashing() || !hasSolids())
            return Collections.emptyList();

        List<ItemStack> result = removeSolidsOnBreak();
        changed();
        return result;
    }

    public List<ItemStack> removeSolidsOnBreak()
    {
        List<ItemStack> result = new ArrayList<>(ingredients);
        ingredients.clear();
        if (solidContents != null)
        {
            result.add(solidContents);
            solidContents = null;
        }
        mashTime = mashDuration = 0;
        return result;
    }

    public FluidStack drainOnBreak()
    {
        return tank.drain(MASH_TUB_CAPACITY, true);
    }

    private void changed()
    {
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    /** The caller takes one from the held stack only if the vat accepted it. */
    public boolean addIngredient(ItemStack stack)
    {
        if (worldObj.isRemote || stack == null || stack.stackSize <= 0 || isMashing() || tank.getFluidAmount() == 0 || solidContents != null)
            return false;

        ItemStack one = stack.copy();
        one.stackSize = 1;
        return insert(one);
    }

    // Filled honey is also a registered Forge fluid container. In a water vat it is a mash ingredient.
    public boolean bottledIngredient(ItemStack stack)
    {
        return MashingRecipe.hasBase(tank.getFluid()) && stack.getItem().getContainerItem() == Items.glass_bottle
                && MashingRecipe.accepts(stack);
    }

    private boolean insert(ItemStack stack)
    {
        if ((stack.getItem() instanceof IFluidContainerItem || FluidContainerRegistry.isContainer(stack)) && !bottledIngredient(stack))
            return false;

        if (!storeIngredient(stack))
            return false;

        checkBatch();
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, "game.neutral.swim.splash", 0.5f, 1.0f);
        changed();
        return true;
    }

    private boolean storeIngredient(ItemStack stack)
    {
        for (ItemStack stored : ingredients)
        {
            if (stored.stackSize + stack.stackSize <= stored.getMaxStackSize()
                    && stored.isItemEqual(stack) && ItemStack.areItemStackTagsEqual(stored, stack))
            {
                stored.stackSize += stack.stackSize;
                return true;
            }
        }

        // Bound both saved data and the description packet for mixed batches.
        if (ingredients.size() >= 16)
            return false;
        ingredients.add(stack);
        return true;
    }

    private void checkBatch()
    {
        int count = 0;
        for (ItemStack stack : ingredients)
            count += stack.stackSize;

        if (count < 8)
            return;

        boolean hasWater = MashingRecipe.hasBase(tank.getFluid());
        if (hasWater && MashingRecipe.find(ingredients) != null)
        {
            mashTime = 0;
            mashDuration = MashingRecipe.MIN_TICKS + worldObj.rand.nextInt(4) * MashingRecipe.STEP_TICKS;
            return;
        }

        int invalid = 0;
        for (ItemStack stack : ingredients)
            if (!hasWater || !MashingRecipe.accepts(stack))
                invalid += stack.stackSize;

        if (invalid >= 8)
        {
            ingredients.clear();
            tank.setFluid(new FluidStack(PSFluids.slurry, tank.getFluidAmount()));
            timeFermented = 0;
        }
    }

    /** Read the placed footprint so existing vats survive a change in pack settings. */
    public static void emptyDairyVat(TileEntity vat)
    {
        if (vat.getWorldObj().getTileEntity(vat.xCoord, vat.yCoord, vat.zCoord) != vat) return;
        if (vat.getWorldObj().setBlock(vat.xCoord, vat.yCoord, vat.zCoord, PSBlocks.mashTub, 0, 3))
        {
            TileEntity next = vat.getWorldObj().getTileEntity(vat.xCoord, vat.yCoord, vat.zCoord);
            if (next instanceof TileEntityMashTub)
            {
                TileEntityMashTub tub = (TileEntityMashTub) next;
                tub.becomeParent(Collections.singletonList(new int[] { vat.xCoord, vat.yCoord, vat.zCoord }));
                tub.changed();
            }
        }
    }

    public boolean singleBlock()
    {
        return centerCoordsSize[0] == 0.5 && centerCoordsSize[2] == 0.5;
    }

    private void collectDrops()
    {
        double reach = singleBlock() ? 0.375 : 0.75;
        for (EntityItem drop : worldObj.getEntitiesWithinAABB(EntityItem.class, getBoxAroundCenter(reach, 0.45, reach)))
        {
            if (drop.isDead || drop.delayBeforeCanPickup > 0)
                continue;

            ItemStack stack = drop.getEntityItem();
            if (MashingRecipe.accepts(stack) && insert(stack.copy()))
            {
                drop.setDead();
                if (isMashing())
                    break;
            }
        }
    }

    private int countBottles()
    {
        int count = 0;
        for (ItemStack stack : ingredients)
            if (stack.getItem().getContainerItem() == Items.glass_bottle) count += stack.stackSize;
        return count;
    }

    private void returnIngredients()
    {
        double[] center = getActiveCenterCoords();
        for (ItemStack stack : ingredients)
        {
            if (stack.stackSize <= 0)
                continue;

            EntityItem drop = new EntityItem(worldObj, center[0], center[1] + 0.6, center[2], stack);
            drop.delayBeforeCanPickup = 10;
            worldObj.spawnEntityInWorld(drop);
        }
        ingredients.clear();
    }

    private void tickMash()
    {
        if (mashTime < mashDuration)
            mashTime++;

        if (worldObj.isRemote)
        {
            if (mashTime % 5 == 0)
            {
                double[] center = getActiveCenterCoords();
                double spread = singleBlock() ? 0.75 : 1;
                worldObj.spawnParticle("splash", center[0] + (worldObj.rand.nextDouble() - 0.5) * spread,
                        center[1] + 0.5, center[2] + (worldObj.rand.nextDouble() - 0.5) * spread, 0, 0.1, 0);
            }
            return;
        }

        if (mashTime % MashingRecipe.STEP_TICKS == 0)
            markDirty();

        if (mashTime < mashDuration)
            return;

        // Recheck the saved ingredients in case an optional mod was removed.
        MashingRecipe recipe = MashingRecipe.hasBase(tank.getFluid()) ? MashingRecipe.find(ingredients) : null;
        int bottles = countBottles();
        FluidStack batch = recipe == null ? null : recipe.mash(ingredients, tank.getFluidAmount(), true);
        if (batch != null)
        {
            int emptied = bottles - countBottles();
            if (emptied > 0) ingredients.add(new ItemStack(Items.glass_bottle, emptied));
            tank.setFluid(batch);
            timeFermented = 0;
        }

        mashTime = mashDuration = 0;
        returnIngredients();
        changed();
    }

    @Override
    public void updateEntityParent()
    {
        if (isMashing())
        {
            tickMash();
            return;
        }

        FluidStack fluidStack = tank.getFluid();
        if (fluidStack == null || solidContents != null)
            return;

        if (!worldObj.isRemote && MashingRecipe.hasBase(fluidStack) && worldObj.getTotalWorldTime() % 5 == 0)
            collectDrops();

        int neededTime = getNeededFermentationTime();
        if (neededTime < 0)
            return;

        if (timeFermented < neededTime)
            timeFermented++;
        else if (!worldObj.isRemote)
        {
            ItemStack solid = ((FluidFermentable) fluidStack.getFluid()).fermentStep(fluidStack, true);
            timeFermented = 0;
            if (solid != null)
            {
                solidContents = solid;
                tank.setFluid(fluidStack.getFluid() instanceof FluidSlurry
                        ? new FluidStack(FluidRegistry.WATER, FluidSlurry.waterReturned(fluidStack.amount))
                        : null);
            }
            changed();
        }
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid)
    {
        return !isMashing() && solidContents == null && super.canFill(from, fluid);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid)
    {
        return !isMashing() && super.canDrain(from, fluid);
    }

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill)
    {
        if (solidContents != null || isMashing() || resource == null || resource.amount <= 0)
            return 0;

        if (isInvalid()) return 0;
        Block dairy = Drinkware.dairy();
        if (dairy != null && resource.getFluid() != FluidRegistry.WATER && isParent() && singleBlock()
                && worldObj != null && tank.getFluidAmount() == 0 && !hasSolids())
        {
            // Ask the installed dairy recipes which fluids can start an empty batch.
            TileEntity probe = dairy.createTileEntity(worldObj, 0);
            if (probe instanceof IFluidHandler)
            {
                probe.setWorldObj(worldObj);
                int accepted = ((IFluidHandler) probe).fill(from, resource, false);
                if (accepted > 0)
                {
                    if (!doFill || worldObj.isRemote) return accepted;
                    if (worldObj.getTileEntity(xCoord, yCoord, zCoord) != this) return 0;
                    multiblockInvalid = true;
                    if (!worldObj.setBlock(xCoord, yCoord, zCoord, dairy, 8, 3))
                    {
                        multiblockInvalid = false;
                        return 0;
                    }
                    TileEntity target = worldObj.getTileEntity(xCoord, yCoord, zCoord);
                    if (!(target instanceof IFluidHandler)) return 0;
                    return ((IFluidHandler) target).fill(from, resource, true);
                }
            }
        }

        int fill = super.fill(from, resource, doFill);
        if (isParent() && doFill && fill > 0)
        {
            double amountFilled = (double) fill / (double) tank.getFluidAmount();
            timeFermented = MathHelper.floor_double(timeFermented * (1.0 - amountFilled));
            if (!worldObj.isRemote && !ingredients.isEmpty())
                checkBatch();
            changed();
        }
        return fill;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain)
    {
        if (!isParent())
            return super.drain(from, resource, doDrain);

        if (resource == null || !resource.isFluidEqual(tank.getFluid()))
            return null;

        return drain(from, resource.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain)
    {
        if (isMashing() || maxDrain <= 0)
            return null;

        FluidStack drain = super.drain(from, maxDrain, doDrain);
        if (isParent() && doDrain && drain != null)
        {
            if (tank.getFluidAmount() == 0)
            {
                timeFermented = 0;
                if (!worldObj.isRemote && !ingredients.isEmpty())
                    returnIngredients();
            }
            changed();
        }
        return drain;
    }

    public int getNeededFermentationTime()
    {
        FluidStack fluidStack = tank.getFluid();
        if (fluidStack != null && fluidStack.getFluid() instanceof FluidFermentable)
        {
            FluidFermentable fluidFermentable = (FluidFermentable) fluidStack.getFluid();
            return fluidFermentable.fermentationTime(fluidStack, true);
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
    public void writeToNBT(NBTTagCompound nbttagcompound)
    {
        super.writeToNBT(nbttagcompound);

        nbttagcompound.setInteger("timeFermented", timeFermented);
        nbttagcompound.setInteger("mashTime", mashTime);
        nbttagcompound.setInteger("mashDuration", mashDuration);
        NBTTagList inputs = new NBTTagList();
        for (ItemStack stack : ingredients)
            inputs.appendTag(stack.writeToNBT(new NBTTagCompound()));
        nbttagcompound.setTag("mashIngredients", inputs);

        if (solidContents != null)
        {
            NBTTagCompound itemTag = new NBTTagCompound();
            solidContents.writeToNBT(itemTag);
            nbttagcompound.setTag("solidContents", itemTag);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbttagcompound)
    {
        super.readFromNBT(nbttagcompound);

        timeFermented = nbttagcompound.getInteger("timeFermented");
        mashTime = nbttagcompound.getInteger("mashTime");
        mashDuration = nbttagcompound.getInteger("mashDuration");
        ingredients.clear();
        NBTTagList inputs = nbttagcompound.getTagList("mashIngredients", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < inputs.tagCount(); i++)
        {
            ItemStack stack = ItemStack.loadItemStackFromNBT(inputs.getCompoundTagAt(i));
            if (stack != null && stack.stackSize > 0)
                ingredients.add(stack);
        }

        solidContents = nbttagcompound.hasKey("solidContents", Constants.NBT.TAG_COMPOUND)
                ? ItemStack.loadItemStackFromNBT(nbttagcompound.getCompoundTag("solidContents"))
                : null;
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
