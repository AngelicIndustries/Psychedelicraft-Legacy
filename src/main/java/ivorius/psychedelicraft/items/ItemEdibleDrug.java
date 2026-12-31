/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.items;

import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import ivorius.psychedelicraft.entities.drugs.DrugInfluence;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import java.util.List;

public class ItemEdibleDrug extends Item
{
    public DrugInfluence influence;

    public ItemEdibleDrug(DrugInfluence influence)
    {
        super();
        this.influence = influence;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack par1ItemStack)
    {
        return EnumAction.eat;
    }

    @Override
    public ItemStack onEaten(ItemStack itemStack, World world, EntityPlayer player)
    {
        if (!world.isRemote)
        {
            DrugProperties properties = DrugProperties.getDrugProperties(player);
            if (properties != null)
                properties.addToDrug(influence.clone());
            if (!player.capabilities.isCreativeMode)
                itemStack.stackSize--;
        }
        return itemStack;
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced)
    {
        super.addInformation(stack, player, lines, advanced);
        String key = getUnlocalizedName(stack) + ".tooltip";
        if (StatCollector.canTranslate(key))
            lines.add(StatCollector.translateToLocal(key));
    }

    @Override
    public ItemStack onItemRightClick(ItemStack par1ItemStack, World par2World, EntityPlayer par3EntityPlayer)
    {
        par3EntityPlayer.setItemInUse(par1ItemStack, getMaxItemUseDuration(par1ItemStack));

        return par1ItemStack;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack par1ItemStack)
    {
        return 32;
    }
}
