package ivorius.psychedelicraft.mods;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ivorius.psychedelicraft.config.PSConfig;
import ivorius.psychedelicraft.entities.drugs.DrugInfluence;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import ivorius.psychedelicraft.items.Drinkware;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;

import java.util.HashMap;
import java.util.Map;

/** External servings keep the originating mod's food, effects and container handling. */
public final class DrinkEffects
{
    private static boolean sleep;
    private final Map<Item, double[]> alcohol = new HashMap<>();
    private final Map<Item, Double> caffeine = new HashMap<>();

    public static void install()
    {
        sleep = PSConfig.betterSleeping && Loader.isModLoaded("bettersleeping");
        if (sleep) FMLCommonHandler.instance().bus().register(new BetterSleeping());
        if (Drinkware.shared()) MinecraftForge.EVENT_BUS.register(new DrinkEffects());
    }

    public static void consumed(EntityLivingBase entity, DrugInfluence influence)
    {
        if (sleep && entity instanceof EntityPlayer && "Caffeine".equals(influence.getDrugName()))
            BetterSleeping.caffeine((EntityPlayer) entity, null, influence.getMaxInfluence());
    }

    private DrinkEffects()
    {
        // Growthcraft CE 2.7.3 alcoholToTipsy inputs by metadata. Juice, must, moromi and both worts are zero.
        brew("Growthcraft|Apples:grc.appleCider", 0, .045, .08, .045, .045, .1125, .045);
        brew("Growthcraft|Grapes:grc.grapeWine", 0, .05, .07, .05, .053, .2, .15, .05);
        brew("Growthcraft|Hops:grc.hopAle", 0, .1, .12, .1, 0, .1, .071, .2, .1);
        brew("Growthcraft|Hops:grc.lager", 0, .0419, .0419, .0419, .0419, .091, .0419);
        brew("Growthcraft|Rice:grc.riceSake", 0, .15, .17, .15, .15, .2, .15);
        brew("Growthcraft|Bees:grc.honeyMead", 0, .15, .17, .15, .15, .225, .15);
        brew("Growthcraft|Milk:grcmilk.KumisBottle", .025, .05, .02, .02, .125, .02);
        coffee("coffeeItem", .15);
        coffee("coffeeconlecheItem", .1);
        coffee("espressoItem", .2);
        coffee("teaItem", .06);
        coffee("chaiteaItem", .06);
        coffee("raspberryicedteaItem", .06);
        coffee("energydrinkItem", .15);
    }

    private void brew(String id, double... strengths)
    {
        Item item = (Item) Item.itemRegistry.getObject(id);
        if (item != null) alcohol.put(item, strengths);
    }

    private void coffee(String name, double strength)
    {
        Item item = (Item) Item.itemRegistry.getObject("harvestcraft:" + name);
        if (item != null) caffeine.put(item, strength);
    }

    @SubscribeEvent
    public void finish(PlayerUseItemEvent.Finish event)
    {
        EntityPlayer player = event.entityPlayer;
        if (player.worldObj.isRemote) return;
        ItemStack stack = event.item;
        Double amount = caffeine.get(stack.getItem());
        double[] strengths = alcohol.get(stack.getItem());
        if (amount == null && strengths == null) return;
        DrugProperties drugs = DrugProperties.getDrugProperties(player);
        if (drugs == null) return;
        if (amount != null)
        {
            drugs.addToDrug(new DrugInfluence("Caffeine", 20, .002, .001, amount));
            if (sleep) BetterSleeping.caffeine(player, stack, amount);
            return;
        }
        int meta = stack.getItemDamage();
        if (meta >= 0 && meta < strengths.length && strengths[meta] > 0)
            drugs.addToDrug(new DrugInfluence("Alcohol", 20, .003, .002, strengths[meta] * Drinkware.BOTTLE_VOLUME / 1000));
    }
}
