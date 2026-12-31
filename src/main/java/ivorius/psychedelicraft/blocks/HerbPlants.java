package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ivorius.psychedelicraft.entities.drugs.DrugInfluence;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBlockWithMetadata;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemSeeds;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.oredict.OreDictionary;

import static ivorius.psychedelicraft.Psychedelicraft.creativeTab;
import static ivorius.psychedelicraft.Psychedelicraft.modBase;

public final class HerbPlants
{
    public static Block belladonna, jimsonweed, morningGlory, morningGloryLattice;
    public static Item belladonnaSeeds, belladonnaLeaf, belladonnaBerries, driedBelladonnaLeaf;
    public static Item jimsonweedSeeds, jimsonweedLeaf, jimsonweedPod, driedJimsonweedLeaf;
    public static Item morningGloryFlower, morningGlorySeeds, driedPoppy;
    public static Block pottedPsychePlant;
    static int renderId = -1;

    private HerbPlants() {}

    public static void register()
    {
        belladonnaLeaf = item(new Item(), "belladonnaLeaf", "belladonna_leaf");
        belladonnaBerries = item(new ItemFood(1, 1.5f, false)
        {
            @Override
            public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player)
            {
                if (!world.isRemote)
                    super.onEaten(player.capabilities.isCreativeMode ? stack.copy() : stack, world, player);
                return stack;
            }

            @Override
            protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player)
            {
                if (!world.isRemote)
                {
                    DrugProperties properties = DrugProperties.getDrugProperties(player);
                    if (properties != null)
                        properties.addToDrug(new DrugInfluence("Atropine", 15, 0.005, 0.003, 0.5));
                }
            }
        }.setAlwaysEdible(), "belladonnaBerries", "belladonna_berries");
        driedBelladonnaLeaf = item(new Item(), "driedBelladonnaLeaf", "dried_belladonna_leaf");
        jimsonweedLeaf = item(new Item(), "jimsonweedLeaf", "jimsonweed_leaf");
        jimsonweedPod = item(new Item(), "jimsonweedPod", "jimsonweed_seed_pod");
        driedJimsonweedLeaf = item(new Item(), "driedJimsonweedLeaf", "dried_jimsonweed_leaf");
        driedPoppy = item(new Item(), "driedPoppy", "dried_poppy");
        morningGloryFlower = item(new Item()
        {
            @Override
            public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ)
            {
                return BlockPottedPsychePlant.pot(stack, player, world, x, y, z, side);
            }
        }, "morningGloryFlower", "morning_glory");

        belladonna = new BlockNightshade(belladonnaLeaf, belladonnaBerries).setBlockName("belladonna");
        jimsonweed = new BlockNightshade(jimsonweedLeaf, jimsonweedPod).setBlockName("jimsonweed");
        morningGlory = new BlockMorningGlory().setBlockName("morningGlory");
        GameRegistry.registerBlock(belladonna, CropItem.class, "belladonna");
        GameRegistry.registerBlock(jimsonweed, CropItem.class, "jimsonweed");
        GameRegistry.registerBlock(morningGlory, CropItem.class, "morning_glory_plant");

        belladonnaSeeds = item(new HerbSeeds(belladonna), "belladonnaSeeds", "belladonna_seeds");
        jimsonweedSeeds = item(new HerbSeeds(jimsonweed), "jimsonweedSeeds", "jimsonweed_seeds");
        morningGlorySeeds = item(new HerbSeeds(morningGlory), "morningGlorySeeds", "morning_glory_seeds");
        OreDictionary.registerOre("seedBelladonna", belladonnaSeeds);
        OreDictionary.registerOre("seedJimsonweed", jimsonweedSeeds);
        OreDictionary.registerOre("seedMorningGlory", morningGlorySeeds);

        morningGloryLattice = new BlockMorningGloryLattice().setBlockName("morningGloryLattice").setCreativeTab(creativeTab);
        GameRegistry.registerBlock(morningGloryLattice, BlockMorningGloryLattice.LatticeItem.class, "morning_glory_lattice");
        Blocks.fire.setFireInfo(morningGloryLattice, 5, 20);
        pottedPsychePlant = new BlockPottedPsychePlant().setBlockName("pottedPsychePlant");
        GameRegistry.registerBlock(pottedPsychePlant, null, "potted_psyche_plant");
    }

    @SideOnly(Side.CLIENT)
    public static void registerClient()
    {
        renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new RenderPsychePlants());
    }

    private static Item item(Item item, String name, String id)
    {
        item.setUnlocalizedName(name).setTextureName(modBase + id).setCreativeTab(creativeTab);
        GameRegistry.registerItem(item, id);
        return item;
    }

    // Bit 0 is the original lattice axis, bits 1-2 the age and bit 3 marks a placed decoration.
    public static int latticeAge(int metadata)
    {
        return (metadata >> 1) & 3;
    }

    public static boolean isDecorative(int metadata)
    {
        return (metadata & 8) != 0;
    }

    static int decorativeLattice(int age, int axis)
    {
        return 8 | ((age & 3) << 1) | (axis & 1);
    }

    public static class CropItem extends ItemBlockWithMetadata
    {
        public CropItem(Block block)
        {
            super(block, block);
        }
    }

    public static class PottableSeeds extends ItemSeeds
    {
        public PottableSeeds(Block plant, Block soil)
        {
            super(plant, soil);
        }

        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ)
        {
            return BlockPottedPsychePlant.pot(stack, player, world, x, y, z, side)
                    || super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        }
    }

    private static class HerbSeeds extends ItemSeeds
    {
        HerbSeeds(Block plant)
        {
            super(plant, Blocks.dirt);
        }

        @Override
        public EnumPlantType getPlantType(IBlockAccess world, int x, int y, int z)
        {
            return EnumPlantType.Plains;
        }

        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ)
        {
            if (BlockPottedPsychePlant.pot(stack, player, world, x, y, z, side))
                return true;
            if (side != 1 || !player.canPlayerEdit(x, y + 1, z, side, stack) || !world.isAirBlock(x, y + 1, z))
                return false;

            Block plant = getPlant(world, x, y + 1, z);
            if (!plant.canPlaceBlockAt(world, x, y + 1, z))
                return false;
            if (world.isRemote)
                return true;
            if (!world.setBlock(x, y + 1, z, plant))
                return false;
            if (!player.capabilities.isCreativeMode)
                stack.stackSize--;
            return true;
        }
    }

    public static class SaplingItem extends ItemBlock
    {
        public SaplingItem(Block block)
        {
            super(block);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean func_150936_a(World world, int x, int y, int z, int side, EntityPlayer player, ItemStack stack)
        {
            return BlockPottedPsychePlant.emptyPot(world, x, y, z) || super.func_150936_a(world, x, y, z, side, player, stack);
        }

        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ)
        {
            return BlockPottedPsychePlant.pot(stack, player, world, x, y, z, side)
                    || super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        }
    }
}
