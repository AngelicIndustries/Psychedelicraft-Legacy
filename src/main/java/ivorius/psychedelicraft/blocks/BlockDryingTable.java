/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.blocks;

import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.gui.PSGuiHandler;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockDryingTable extends Block {
    public IIcon bottomIcon;
    public IIcon topIcon;

    public BlockDryingTable() {
        this(Material.wood);
    }

    public BlockDryingTable(Material mat) {
        super(mat);

        setBlockBounds(0.0f, 0.0f, 0.0f, 1.0f, 0.75f, 1.0f);
        this.setLightOpacity(0);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public void registerBlockIcons(IIconRegister par1IconRegister) {
        super.registerBlockIcons(par1IconRegister);

        bottomIcon = par1IconRegister.registerIcon(Psychedelicraft.modBase + "dryingTableBottom");
        topIcon = par1IconRegister.registerIcon(Psychedelicraft.modBase + "dryingTableTop");
    }

    @Override
    public IIcon getIcon(int par1, int par2) {
        if (par1 == 0) {
            return bottomIcon;
        }
        if (par1 == 1) {
            return topIcon;
        }

        return super.getIcon(par1, par2);
    }

    @Override
    public boolean onBlockActivated(World par1World, int par2, int par3, int par4, EntityPlayer par5EntityPlayer, int par6, float par7, float par8, float par9) {
        if (!par1World.isRemote) {
            par5EntityPlayer.openGui(Psychedelicraft.instance, PSGuiHandler.dryingTableContainerID, par1World, par2, par3, par4);
        }

        return true;
    }

    @Override
    public boolean canProvidePower() {
        return true;
    }

    @Override
    public int isProvidingWeakPower(IBlockAccess world, int x, int y, int z, int side) {
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileEntityDryingTable ? TileEntityDryingTable.signal(((TileEntityDryingTable) tile).dryingProgress) : 0;
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World world, int x, int y, int z, int side) {
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileEntityDryingTable ? TileEntityDryingTable.signal(((TileEntityDryingTable) tile).heatRatio) : 0;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block oldBlock, int metadata) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!world.isRemote && tile instanceof TileEntityDryingTable) {
            for (ItemStack stack : ((TileEntityDryingTable) tile).dryingTableItems) {
                if (stack != null)
                    dropBlockAsItem(world, x, y, z, stack);
            }
        }
        super.breakBlock(world, x, y, z, oldBlock, metadata);
    }

    @Override
    public boolean hasTileEntity(int metadata) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World var1, int var2) {
        return new TileEntityDryingTable();
    }
}
