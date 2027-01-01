package ivorius.psychedelicraft.mods;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import ganymedes01.etfuturum.api.StrippedLogRegistry;
import ganymedes01.etfuturum.configuration.configs.ConfigBlocksItems;
import ganymedes01.etfuturum.items.ItemNewBoat;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.blocks.PSBlocks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public final class JuniperCompat
{
    private JuniperCompat() {}

    public static void preInit()
    {
        if (Loader.isModLoaded("etfuturum"))
            EtFuturum.register();
    }

    public static boolean canStrip(boolean bark)
    {
        return !Loader.isModLoaded("etfuturum") || EtFuturum.canStrip(bark);
    }

    /** Without Et Futurum, strip the log here and keep its axis and bark bits. */
    public static boolean stripLog(World world, int x, int y, int z, EntityPlayer player, int side)
    {
        if (Loader.isModLoaded("etfuturum"))
            return false;

        ItemStack axe = player.getHeldItem();
        if (axe == null || !axe.getItem().getToolClasses(axe).contains("axe") || !player.canPlayerEdit(x, y, z, side, axe))
            return false;

        int meta = world.getBlockMetadata(x, y, z);
        if ((meta & 2) != 0)
            return false;

        if (!world.isRemote && world.setBlockMetadataWithNotify(x, y, z, meta | 2, 3))
        {
            axe.damageItem(1, player);
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "dig.wood", 1.0f, 0.8f);
        }
        return true;
    }

    private static final class EtFuturum
    {
        static boolean canStrip(boolean bark)
        {
            return ConfigBlocksItems.enableStrippedLogs && (!bark || ConfigBlocksItems.enableBarkLogs);
        }

        static void register()
        {
            if (canStrip(false))
            {
                StrippedLogRegistry.addLog(PSBlocks.psycheLog, 0, PSBlocks.psycheLog, 2);
                if (canStrip(true))
                    StrippedLogRegistry.addLog(PSBlocks.psycheLog, 1, PSBlocks.psycheLog, 3);
            }

            if (ConfigBlocksItems.enableNewBoats)
            {
                registerBoat("juniper_boat", false);
                registerBoat("juniper_chest_boat", true);
            }
        }

        // Et Futurum builds the ore dictionary entries and both recipes from ItemNewBoat.BOAT_INFO.
        private static void registerBoat(String id, boolean chest)
        {
            Item boat = new ItemNewBoat(Psychedelicraft.MODID, "juniper",
                    () -> Item.getItemFromBlock(PSBlocks.juniperPlanks), 0, chest, false);
            boat.setUnlocalizedName(Psychedelicraft.MODID + "." + id);
            // Some Et Futurum versions only use the supplied domain for the entity.
            boat.setTextureName(Psychedelicraft.MODID + ":" + id);
            boat.setCreativeTab(Psychedelicraft.creativeTab);
            GameRegistry.registerItem(boat, id, Psychedelicraft.MODID);
        }
    }
}
