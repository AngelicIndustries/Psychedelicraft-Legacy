package ivorius.psychedelicraft.blocks;

import ivorius.ivtoolkit.blocks.IvTileEntityRotatable;
import ivorius.psychedelicraft.items.ItemBottle;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.Direction;
import net.minecraftforge.common.util.Constants;

/**
 * Created by lukas on 16.11.14.
 */
public class TileEntityBottleRack extends IvTileEntityRotatable implements IInventory
{
    public ItemStack[] storedBottles = new ItemStack[9];

    public double getForwardOffset()
    {
        // The legacy model already has its back at the block edge.
        return getBlockMetadata() == BlockBottleRack.WALL ? 0.0 : 3.0 / 16.0;
    }

    boolean interact(EntityPlayer player, int side, float hitX, float hitY, float hitZ)
    {
        int slot = slotForHit(getDirection(), side, hitX, hitY, hitZ);
        ItemStack held = player.getHeldItem();
        if (slot < 0 || (held != null && !isItemValidForSlot(slot, held)))
            return false;

        // An occupied slot must also consume a bottle click, or it starts drinking in air.
        if (worldObj.isRemote)
            return true;

        if (held == null && getStackInSlot(slot) != null)
        {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, decrStackSize(slot, 1));
            player.openContainer.detectAndSendChanges();
        }
        else if (held != null && held.stackSize > 0 && getStackInSlot(slot) == null)
        {
            ItemStack bottle = held.copy();
            bottle.stackSize = 1;
            setInventorySlotContents(slot, bottle);
            if (!player.capabilities.isCreativeMode)
                player.inventory.decrStackSize(player.inventory.currentItem, 1);
            player.openContainer.detectAndSendChanges();
        }
        return true;
    }

    // Use the block hit supplied with the click. The player's aim can change before the server handles it.
    static int slotForHit(int direction, int side, float hitX, float hitY, float hitZ)
    {
        if (side > 1 && side != Direction.directionToFacing[Direction.rotateOpposite[direction]])
            return -1;

        int column = third((direction & 1) == 0 ? hitX : hitZ);
        int row = 2 - third(hitY);
        return row * 3 + (direction < 2 ? 2 - column : column);
    }

    private static int third(float hit)
    {
        // Block placement packets round down to sixteenths.
        int pixel = Math.max(0, Math.min(15, (int)(hit * 16)));
        return pixel < 5 ? 0 : pixel < 11 ? 1 : 2;
    }

    @Override
    public int getSizeInventory()
    {
        return storedBottles.length;
    }

    @Override
    public ItemStack getStackInSlot(int slot)
    {
        return storedBottles[slot];
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount)
    {
        if (this.storedBottles[slot] != null)
        {
            ItemStack itemstack;

            if (this.storedBottles[slot].stackSize <= amount)
            {
                itemstack = this.storedBottles[slot];
                this.storedBottles[slot] = null;
                this.markDirty();
                worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
                return itemstack;
            }
            else
            {
                itemstack = this.storedBottles[slot].splitStack(amount);

                if (this.storedBottles[slot].stackSize == 0)
                {
                    this.storedBottles[slot] = null;
                }

                this.markDirty();
                worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
                return itemstack;
            }
        }
        else
        {
            return null;
        }
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot)
    {
        if (this.storedBottles[slot] != null)
        {
            ItemStack itemstack = this.storedBottles[slot];
            this.storedBottles[slot] = null;
            return itemstack;
        }
        else
            return null;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack)
    {
        this.storedBottles[slot] = stack;

        if (stack != null && stack.stackSize > this.getInventoryStackLimit())
            stack.stackSize = this.getInventoryStackLimit();

        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public String getInventoryName()
    {
        return "container.bottleRack";
    }

    @Override
    public boolean hasCustomInventoryName()
    {
        return false;
    }

    @Override
    public int getInventoryStackLimit()
    {
        return 1;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player)
    {
        return this.worldObj.getTileEntity(this.xCoord, this.yCoord, this.zCoord) == this && player.getDistanceSq((double) this.xCoord + 0.5D, (double) this.yCoord + 0.5D, (double) this.zCoord + 0.5D) <= 64.0D;
    }

    @Override
    public void openInventory()
    {

    }

    @Override
    public void closeInventory()
    {

    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack)
    {
        return stack.getItem() instanceof ItemBottle;
    }

    @Override
    public void readFromNBT(NBTTagCompound par1nbtTagCompound)
    {
        super.readFromNBT(par1nbtTagCompound);
        direction &= 3;

        readItemDataFromNBT(par1nbtTagCompound);
    }

    @Override
    public void writeToNBT(NBTTagCompound par1nbtTagCompound)
    {
        super.writeToNBT(par1nbtTagCompound);

        writeItemDataToNBT(par1nbtTagCompound);
    }

    public void readItemDataFromNBT(NBTTagCompound compound)
    {
        NBTTagList items = compound.getTagList("Items", Constants.NBT.TAG_COMPOUND);
        this.storedBottles = new ItemStack[storedBottles.length];

        for (int i = 0; i < items.tagCount(); ++i)
        {
            NBTTagCompound tag = items.getCompoundTagAt(i);
            int var5 = tag.getByte("Slot") & 255;

            if (var5 >= 0 && var5 < this.storedBottles.length)
            {
                this.storedBottles[var5] = ItemStack.loadItemStackFromNBT(tag);
            }
        }
    }

    public void writeItemDataToNBT(NBTTagCompound compound)
    {
        NBTTagList items = new NBTTagList();

        for (int i = 0; i < storedBottles.length; i++)
        {
            if (this.storedBottles[i] != null)
            {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setByte("Slot", (byte) i);
                this.storedBottles[i].writeToNBT(tag);
                items.appendTag(tag);
            }
        }

        compound.setTag("Items", items);
    }
}
