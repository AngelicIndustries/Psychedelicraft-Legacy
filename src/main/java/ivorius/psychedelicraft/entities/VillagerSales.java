package ivorius.psychedelicraft.entities;

import com.kuba6000.mobsinfo.api.IVillagerInfoProvider;
import com.kuba6000.mobsinfo.api.VillagerTrade;
import cpw.mods.fml.common.Optional;
import cpw.mods.fml.common.registry.VillagerRegistry;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

import java.util.ArrayList;
import java.util.Random;

/** Resolve items when the offers are requested, after optional crop replacements have loaded. */
@Optional.Interface(modid = "mobsinfo", iface = "com.kuba6000.mobsinfo.api.IVillagerInfoProvider")
public abstract class VillagerSales implements VillagerRegistry.IVillageTradeHandler, IVillagerInfoProvider
{
    @FunctionalInterface
    protected interface Offers
    {
        void add(Item item, float chance, int min, int max);
    }

    protected abstract void sales(Offers offers);

    @Override
    public final void manipulateTradesForVillager(EntityVillager villager, MerchantRecipeList recipes, Random random)
    {
        sales((item, chance, min, max) ->
                VillagerRegistry.addEmeraldSellRecipe(villager, recipes, random, item, chance, min, max));
    }

    @Override
    @Optional.Method(modid = "mobsinfo")
    public final void provideTrades(EntityVillager villager, int profession, ArrayList<VillagerTrade> trades)
    {
        sales((item, chance, min, max) -> {
            // Forge ignores negative ranges (the old cigarette offer), leaving the one-emerald default.
            int price = Math.max(1, min);
            // Use the same constructor as vanilla so pack trade substitutions also appear in NEI.
            MerchantRecipe offer = new MerchantRecipe(new ItemStack(Items.emerald, price), new ItemStack(item));
            VillagerTrade.TradeItem payment = VillagerTrade.createItem(offer.getItemToBuy());
            // Vanilla excludes the upper bound. Mobs Info includes it.
            if (max - 1 > price) payment.withPossibleSizes(price, max - 1);
            trades.add(VillagerTrade.create(payment, VillagerTrade.createItem(offer.getItemToSell())).withChance(chance));
        });
    }
}
