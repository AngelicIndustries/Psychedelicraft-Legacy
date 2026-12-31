/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.blocks;

import io.netty.buffer.ByteBuf;
import ivorius.ivtoolkit.blocks.IvTileEntityHelper;
import ivorius.ivtoolkit.network.IvNetworkHelperServer;
import ivorius.ivtoolkit.network.PartialUpdateHandler;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.crafting.DryingRegistry;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.util.Constants;

import java.util.Arrays;

public class TileEntityDryingTable extends TileEntity implements ISidedInventory, PartialUpdateHandler
{
    public float heatRatio;
    public float dryingProgress;
    public ItemStack plannedResult;

    public ItemStack[] dryingTableItems = new ItemStack[10];

    private DryingRegistry.Recipe recipe;
    private int ticksAlive;
    private double progress;

    @Override
    public void updateEntity()
    {
        if (!worldObj.isRemote && ticksAlive++ % 10 == 0)
            calculateHeatRatio();

        if (recipe == null || heatRatio <= 0 || isPausedByRain())
            return;

        int oldSignal = signal(dryingProgress);
        progress += (double) heatRatio / getDryingDuration();
        dryingProgress = (float) Math.min(1.0, progress);
        if (!worldObj.isRemote)
        {
            if (progress >= 1.0)
                endDryingProcess();
            else
            {
                if (oldSignal != signal(dryingProgress))
                    worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
                if (ticksAlive % 30 == 0)
                {
                    worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
                    IvNetworkHelperServer.sendTileEntityUpdatePacket(this, "dryingProgress", Psychedelicraft.network);
                }
            }
        }
    }

    public boolean isPausedByRain()
    {
        return worldObj.getRainStrength(1.0f) > 0 && worldObj.getPrecipitationHeight(xCoord, zCoord) == yCoord + 1;
    }

    static int signal(float ratio)
    {
        return MathHelper.clamp_int((int) (ratio * 15), 0, 15);
    }

    private DryingRegistry.Recipe findRecipe()
    {
        return DryingRegistry.findRecipe(Arrays.asList(dryingTableItems).subList(1, dryingTableItems.length), dryingTableItems[0]);
    }

    public ItemStack getResult()
    {
        DryingRegistry.Recipe match = findRecipe();
        return match == null ? null : match.result();
    }

    public int getDryingDuration()
    {
        return recipe == null ? 0 : recipe.duration(getBlockType() == PSBlocks.dryingTableIron);
    }

    public void endDryingProcess()
    {
        if (recipe != null)
            recipe.craft(dryingTableItems);

        progress = dryingProgress = 0;
        markDirty();
        if (worldObj != null && !worldObj.isRemote)
            worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
    }

    public void calculateHeatRatio()
    {
        float light = worldObj.getBlockLightValue(xCoord, yCoord + 1, zCoord) / 15f;
        float temperature = worldObj.getBiomeGenForCoords(xCoord, zCoord).getFloatTemperature(xCoord, yCoord, zCoord);
        float sun = light * light * (temperature * 0.75f + 0.25f);
        float heat = Math.min(1.0f, sun * sun);

        for (int side = 0; side < 4; side++)
        {
            int dx = Direction.offsetX[side];
            int dz = Direction.offsetZ[side];
            int x = xCoord + dx * 2;
            int z = zCoord + dz * 2;
            if (worldObj.blockExists(x, yCoord, z) && worldObj.getBlock(x, yCoord, z) == Blocks.lit_furnace
                    && worldObj.getBlockMetadata(x, yCoord, z) == Direction.directionToFacing[Direction.rotateOpposite[side]]
                    && worldObj.isAirBlock(xCoord + dx, yCoord, zCoord + dz))
                heat += 0.1f;
        }

        float previous = heatRatio;
        heatRatio = heat;
        if (!worldObj.isRemote && previous != heat)
        {
            if (signal(previous) != signal(heat))
                super.markDirty();
            IvNetworkHelperServer.sendTileEntityUpdatePacket(this, "heatRatio", Psychedelicraft.network);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound par1NBTTagCompound)
    {
        super.writeToNBT(par1NBTTagCompound);

        NBTTagList var2 = new NBTTagList();

        for (int var3 = 0; var3 < this.dryingTableItems.length; ++var3)
        {
            if (this.dryingTableItems[var3] != null)
            {
                NBTTagCompound var4 = new NBTTagCompound();
                var4.setByte("Slot", (byte) var3);
                this.dryingTableItems[var3].writeToNBT(var4);
                var2.appendTag(var4);
            }
        }
        if (plannedResult != null)
        {
            NBTTagCompound var4 = new NBTTagCompound();
            var4.setByte("Slot", (byte) 20);
            plannedResult.writeToNBT(var4);
            var2.appendTag(var4);
        }

        par1NBTTagCompound.setTag("Items", var2);

        par1NBTTagCompound.setFloat("heatRatio", heatRatio);
        par1NBTTagCompound.setFloat("dryingProgress", dryingProgress);
    }

    @Override
    public void readFromNBT(NBTTagCompound par1NBTTagCompound)
    {
        super.readFromNBT(par1NBTTagCompound);

        NBTTagList var2 = par1NBTTagCompound.getTagList("Items", Constants.NBT.TAG_COMPOUND);
        this.dryingTableItems = new ItemStack[this.dryingTableItems.length];

        for (int slot = 0; slot < var2.tagCount(); ++slot)
        {
            NBTTagCompound var4 = var2.getCompoundTagAt(slot);
            byte var5 = var4.getByte("Slot");

            if (var5 >= 0 && var5 < this.dryingTableItems.length)
                this.dryingTableItems[var5] = ItemStack.loadItemStackFromNBT(var4);
        }

        heatRatio = par1NBTTagCompound.getFloat("heatRatio");
        recipe = findRecipe();
        plannedResult = recipe == null ? null : recipe.result();
        progress = dryingProgress = recipe == null ? 0 : par1NBTTagCompound.getFloat("dryingProgress");
    }

    @Override
    public int getSizeInventory()
    {
        return this.dryingTableItems.length;
    }

    @Override
    public ItemStack getStackInSlot(int par1)
    {
        return par1 >= this.getSizeInventory() ? null : this.dryingTableItems[par1];
    }

    @Override
    public String getInventoryName()
    {
        return "container.dryingTable";
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int par1)
    {
        return null;
    }

    @Override
    public ItemStack decrStackSize(int par1, int par2)
    {
        if (this.dryingTableItems[par1] != null)
        {
            ItemStack var3;

            if (this.dryingTableItems[par1].stackSize <= par2)
            {
                var3 = this.dryingTableItems[par1];
                this.dryingTableItems[par1] = null;
                onInventoryChanged();
                return var3;
            }
            else
            {
                var3 = this.dryingTableItems[par1].splitStack(par2);

                if (this.dryingTableItems[par1].stackSize == 0)
                    this.dryingTableItems[par1] = null;

                onInventoryChanged();
                return var3;
            }
        }
        else
        {
            return null;
        }
    }

    @Override
    public void setInventorySlotContents(int par1, ItemStack par2ItemStack)
    {
        this.dryingTableItems[par1] = par2ItemStack;
        onInventoryChanged();
    }

    @Override
    public int getInventoryStackLimit()
    {
        return 64;
    }

    public void onInventoryChanged()
    {
        markDirty();
    }

    @Override
    public void markDirty()
    {
        // Slots and hoppers may change a stack's count without replacing it.
        DryingRegistry.Recipe next = findRecipe();
        boolean resetSignal = false;
        if (next != recipe)
        {
            resetSignal = signal(dryingProgress) != 0;
            progress = dryingProgress = 0;
            recipe = next;
            plannedResult = recipe == null ? null : recipe.result();
        }

        super.markDirty();
        if (worldObj != null && !worldObj.isRemote)
        {
            if (resetSignal)
                worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, getBlockType());
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer par1EntityPlayer)
    {
        return this.worldObj.getTileEntity(this.xCoord, this.yCoord, this.zCoord) == this && par1EntityPlayer.getDistanceSq(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D) <= 64.0D;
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
    public boolean hasCustomInventoryName()
    {
        return false;
    }

    @Override
    public boolean isItemValidForSlot(int var1, ItemStack var2)
    {
        return var1 > 0 && var1 < dryingTableItems.length && DryingRegistry.canDry(var2);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt)
    {
        this.readFromNBT(pkt.func_148857_g());
    }

    @Override
    public Packet getDescriptionPacket()
    {
        return IvTileEntityHelper.getStandardDescriptionPacket(this);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int var1)
    {
        return var1 == 0 ? new int[]{0} : new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9};
    }

    @Override
    public boolean canInsertItem(int par1, ItemStack par2ItemStack, int par3)
    {
        return this.isItemValidForSlot(par1, par2ItemStack);
    }

    @Override
    public boolean canExtractItem(int var1, ItemStack var2, int var3)
    {
        return var1 == 0;
    }

    @Override
    public void writeUpdateData(ByteBuf buffer, String context, Object... params)
    {
        if ("heatRatio".equals(context))
        {
            buffer.writeFloat(heatRatio);
        }
        else if ("dryingProgress".equals(context))
        {
            buffer.writeFloat(dryingProgress);
        }
    }

    @Override
    public void readUpdateData(ByteBuf buffer, String context)
    {
        if ("heatRatio".equals(context))
        {
            heatRatio = buffer.readFloat();
        }
        else if ("dryingProgress".equals(context))
        {
            progress = dryingProgress = buffer.readFloat();
        }
    }
}
