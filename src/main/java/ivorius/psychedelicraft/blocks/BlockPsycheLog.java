/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.mods.JuniperCompat;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemMultiTexture;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import java.util.List;

public class BlockPsycheLog extends BlockLog
{
    // The upper two metadata bits remain the vanilla log axis.
    public static final String[] woodType = {"juniper", "wood", "stripped_log", "stripped_wood"};

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ)
    {
        return JuniperCompat.stripLog(world, x, y, z, player, side);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> stacks)
    {
        for (int meta = 0; meta < woodType.length; meta++)
            stacks.add(new ItemStack(item, 1, meta));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister icons)
    {
        String bark = getTextureName() + "_juniper";
        String stripped = Psychedelicraft.modBase + "stripped_juniper_log";
        IIcon side = icons.registerIcon(bark);
        IIcon strippedSide = icons.registerIcon(stripped);
        field_150167_a = new IIcon[]{side, side, strippedSide, strippedSide};
        field_150166_b = new IIcon[]{icons.registerIcon(bark + "_top"), side, icons.registerIcon(stripped + "_top"), strippedSide};
    }

    public static class LogItem extends ItemMultiTexture
    {
        public LogItem(Block block)
        {
            super(block, block, woodType);
        }

        @Override
        public String getUnlocalizedName(ItemStack stack)
        {
            int type = stack.getItemDamage() & 3;
            return type == 0 ? getUnlocalizedName() : getUnlocalizedName() + "." + woodType[type];
        }
    }
}
