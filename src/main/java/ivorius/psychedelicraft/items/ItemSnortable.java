package ivorius.psychedelicraft.items;

import ivorius.psychedelicraft.entities.drugs.DrugInfluence;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;

public class ItemSnortable extends ItemEdibleDrug
{
    public ItemSnortable(DrugInfluence influence)
    {
        super(influence);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack)
    {
        return EnumAction.bow;
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityPlayer player, int remaining)
    {
        if (!player.worldObj.isRemote && player.worldObj.rand.nextInt(3) == 0)
            player.worldObj.playSoundAtEntity(player, "random.eat", 0.1f, 1.6f);
    }
}
