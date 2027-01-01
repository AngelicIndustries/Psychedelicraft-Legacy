package ivorius.psychedelicraft.mods;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cz.ondraster.bettersleeping.BSSavedData;
import cz.ondraster.bettersleeping.Config;
import cz.ondraster.bettersleeping.api.PlayerData;
import cz.ondraster.bettersleeping.logic.CaffeineLogic;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import ivorius.psychedelicraft.items.Drinkware;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Loaded only with Better Sleeping. Use the world's existing data, never construct a second provider. */
public final class BetterSleeping
{
    public static void caffeine(EntityPlayer player, ItemStack source, double amount)
    {
        if (!Config.enableCaffeine || !Config.enableSleepCounter || player.worldObj.isRemote || amount <= 0
                || BSSavedData.instance() == null) return;
        // Better Sleeping handles ore-tagged HarvestCraft food itself at Finish.
        if (source != null && CaffeineLogic.isCoffee(source)) return;
        PlayerData data = BSSavedData.instance().getData(player);
        double servings = amount / 0.15; // one hot 500 mB cup
        data.increaseCaffeineLevel(Config.caffeinePerItem * servings);
        data.increaseSleepLevel(Math.round(Config.tirednessPerCaffeine * servings));
    }

    @SubscribeEvent
    public void fatigue(TickEvent.PlayerTickEvent event)
    {
        if (event.phase != TickEvent.Phase.END || event.side.isClient() || !Config.enableSleepCounter) return;
        EntityPlayer player = event.player;
        if (player.capabilities.isCreativeMode || !player.isEntityAlive() || player.isPlayerSleeping()) return;
        DrugProperties drugs = DrugProperties.getDrugProperties(player);
        if (drugs == null || !drugs.hasActiveDrugs() || BSSavedData.instance() == null) return;

        // Better Sleeping resets this clock when it charges one point of passive fatigue at START.
        // Never touch sleep recovery, time skipping, jumping costs or the caffeine overdose counter here.
        PlayerData data = BSSavedData.instance().getData(player);
        if (data.ticksSinceUpdate != 0 || data.getSleepLevel() <= 0) return;
        float stimulant = Config.enableCaffeine ? drugs.getDrugValue("Caffeine") : 0;
        stimulant += 3 * drugs.getDrugValue("Cocaine");
        float drowsiness = Drinkware.shared() ? 0.5f * drugs.getDrugValue("Alcohol") : 0;
        float offset = Math.min(0.9f, stimulant) - Math.min(0.5f, drowsiness);
        if (offset == 0 || player.getRNG().nextFloat() >= Math.abs(offset)) return;
        if (offset > 0) data.increaseSleeplevel();
        else data.decreaseSleepLevel();
    }
}
