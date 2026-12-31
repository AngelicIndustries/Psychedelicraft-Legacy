package ivorius.psychedelicraft.items;

import ivorius.psychedelicraft.entities.drugs.DrugInfluence;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

public class ItemJollyRancher extends ItemEdibleDrug
{
    public ItemJollyRancher()
    {
        super(new DrugInfluence("Sugar", 15, 0.005, 0.003, 0.05f));
    }

    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player)
    {
        if (!world.isRemote)
        {
            boolean cured = SmokingEffects.cure(player);
            DrugProperties properties = DrugProperties.getDrugProperties(player);
            if (properties != null)
            {
                cured |= properties.hasActiveDrugs() || !properties.influences.isEmpty() || properties.getCardiacArrestProgress() > 0;
                properties.cureAll(player);
                properties.addToDrug(influence.clone());
            }
            if (cured)
                player.addChatMessage(new ChatComponentTranslation("item.jollyRancher.use"));
            if (!player.capabilities.isCreativeMode)
                stack.stackSize--;
        }
        return stack;
    }
}
