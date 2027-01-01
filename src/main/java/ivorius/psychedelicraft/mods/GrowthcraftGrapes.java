package ivorius.psychedelicraft.mods;

import cpw.mods.fml.common.registry.GameRegistry;
import ivorius.psychedelicraft.config.PSConfig;
import ivorius.psychedelicraft.crafting.OreDictionaryConstants;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** Keep the old item registered for saves. New harvests, trade offers and loot use one source. */
public final class GrowthcraftGrapes
{
    private static boolean preferred;
    private static Item grapes;

    private GrowthcraftGrapes() {}

    /** Pack integration may request this before init, without changing the user's configuration. */
    public static void prefer()
    {
        preferred = true;
    }

    public static void init()
    {
        if (!preferred && !PSConfig.growthcraftGrapes) return;
        grapes = GameRegistry.findItem("Growthcraft|Grapes", "grc.grapes");
        if (grapes == null) return;
        PSItems.wineGrapes.setCreativeTab(null);
        // The common ore name in the cellar includes purple, white and red fruit.
        for (int meta = 0; meta <= 2; meta++)
            OreDictionary.registerOre(OreDictionaryConstants.DC_GRAPE, new ItemStack(grapes, 1, meta));
    }

    public static int variety(ItemStack stack)
    {
        int meta = stack.getItemDamage();
        return grapes != null && stack.getItem() == grapes && (meta == 1 || meta == 2) ? meta : 0;
    }

    public static Item fruit()
    {
        return grapes == null ? PSItems.wineGrapes : grapes;
    }
}
