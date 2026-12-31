package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The ordinal is saved in item damage and barrelWoodType. Append new woods at the end. */
public enum BarrelWood
{
    OAK("oak"),
    SPRUCE("spruce"),
    BIRCH("birch"),
    JUNGLE("jungle"),
    ACACIA("acacia"),
    DARK_OAK("darkOak"),
    JUNIPER("juniper"),
    CHERRY("cherry", 3),
    MANGROVE("mangrove", 2),
    BAMBOO("bamboo", 4),
    CRIMSON("crimson", 0),
    WARPED("warped", 1);

    private static final BarrelWood[] WOODS = values();

    public final int metadata = ordinal();
    public final String key;
    private final int etFuturumMeta;

    BarrelWood(String key)
    {
        this(key, -1);
    }

    BarrelWood(String key, int etFuturumMeta)
    {
        this.key = key;
        this.etFuturumMeta = etFuturumMeta;
    }

    public static BarrelWood byMetadata(int metadata)
    {
        return metadata >= 0 && metadata < WOODS.length ? WOODS[metadata] : OAK;
    }

    public ItemStack planks()
    {
        if (this == JUNIPER)
            return new ItemStack(PSBlocks.juniperPlanks);
        if (etFuturumMeta >= 0)
            return new ItemStack(GameRegistry.findBlock("etfuturum", "wood_planks"), 1, etFuturumMeta);
        return new ItemStack(Blocks.planks, 1, metadata);
    }

    public static List<BarrelWood> available()
    {
        return Enabled.WOODS;
    }

    // Resolve after preInit. EFR shares one plank block across woods but registers
    // each stair under the same per-wood switch as its plank metadata.
    private static class Enabled
    {
        static final List<BarrelWood> WOODS;

        static
        {
            List<BarrelWood> enabled = new ArrayList<>();
            boolean hasPlanks = GameRegistry.findBlock("etfuturum", "wood_planks") != null;
            for (BarrelWood wood : BarrelWood.WOODS)
                if (wood.etFuturumMeta < 0 || hasPlanks && GameRegistry.findBlock("etfuturum", wood.key + "_stairs") != null)
                    enabled.add(wood);
            WOODS = Collections.unmodifiableList(enabled);
        }
    }
}
