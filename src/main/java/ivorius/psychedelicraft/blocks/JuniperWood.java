package ivorius.psychedelicraft.blocks;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.FuelBurnTimeEvent;
import net.minecraftforge.oredict.OreDictionary;

import static ivorius.psychedelicraft.Psychedelicraft.creativeTab;
import static ivorius.psychedelicraft.Psychedelicraft.modBase;
import static ivorius.psychedelicraft.blocks.PSBlocks.*;
import static ivorius.psychedelicraft.crafting.OreDictionaryConstants.DC_LOG_WOOD;
import static ivorius.psychedelicraft.crafting.OreDictionaryConstants.DC_PLANK_WOOD;

public final class JuniperWood
{
    private JuniperWood() {}

    public static void register()
    {
        OreDictionary.registerOre(DC_LOG_WOOD, new ItemStack(psycheLog, 1, OreDictionary.WILDCARD_VALUE));
        Blocks.fire.setFireInfo(psycheLog, 5, 5);
        Blocks.fire.setFireInfo(psycheLeaves, 30, 60);

        String texture = modBase + "juniper_planks";
        juniperPlanks = new Block(Material.wood) {}.setBlockTextureName(texture);
        register(juniperPlanks, "juniperPlanks", "juniper_planks", DC_PLANK_WOOD, 2.0f);
        juniperStairs = new BlockStairs(juniperPlanks, 0) {};
        register(juniperStairs, "juniperStairs", "juniper_stairs", "stairWood", 2.0f);

        juniperDoubleSlab = new BlockJuniperSlab(true);
        GameRegistry.registerBlock(juniperDoubleSlab, null, "juniper_double_slab");
        juniperSlab = new BlockJuniperSlab(false);
        GameRegistry.registerBlock(juniperSlab, BlockJuniperSlab.SlabItem.class, "juniper_slab");
        OreDictionary.registerOre("slabWood", juniperSlab);

        juniperFence = new BlockFence(texture, Material.wood)
        {
            @Override
            public boolean canConnectFenceTo(IBlockAccess world, int x, int y, int z)
            {
                return world.getBlock(x, y, z) instanceof BlockFenceGate || super.canConnectFenceTo(world, x, y, z);
            }
        };
        register(juniperFence, "juniperFence", "juniper_fence", "fenceWood", 2.0f);
        juniperFenceGate = new BlockFenceGate()
        {
            @Override
            @SideOnly(Side.CLIENT)
            public IIcon getIcon(int side, int meta)
            {
                return juniperPlanks.getIcon(side, 0);
            }
        };
        register(juniperFenceGate, "juniperFenceGate", "juniper_fence_gate", "fenceGateWood", 2.0f);

        juniperDoor = new BlockJuniperDoor();
        GameRegistry.registerBlock(juniperDoor, BlockJuniperDoor.DoorItem.class, "juniper_door");
        OreDictionary.registerOre("doorWood", juniperDoor);
        juniperTrapdoor = new BlockTrapDoor(Material.wood) {}.setBlockTextureName(modBase + "juniper_trapdoor");
        register(juniperTrapdoor, "juniperTrapdoor", "juniper_trapdoor", "trapdoorWood", 3.0f);
        juniperButton = new BlockButtonWood()
        {
            @Override
            @SideOnly(Side.CLIENT)
            public IIcon getIcon(int side, int meta)
            {
                return juniperPlanks.getIcon(side, 0);
            }
        };
        register(juniperButton, "juniperButton", "juniper_button", "buttonWood", 0.5f);
        juniperPressurePlate = new BlockPressurePlate(texture, Material.wood, BlockPressurePlate.Sensitivity.everything) {};
        register(juniperPressurePlate, "juniperPressurePlate", "juniper_pressure_plate", "pressurePlateWood", 0.5f);

        for (Block block : new Block[]{juniperPlanks, juniperStairs, juniperSlab, juniperDoubleSlab, juniperFence, juniperFenceGate})
        {
            block.setResistance(5.0f);
            Blocks.fire.setFireInfo(block, 5, 20);
        }
        MinecraftForge.EVENT_BUS.register(new JuniperWood());
    }

    private static void register(Block block, String name, String id, String ore, float hardness)
    {
        block.setBlockName(name).setCreativeTab(creativeTab).setStepSound(Block.soundTypeWood).setHardness(hardness);
        GameRegistry.registerBlock(block, id);
        OreDictionary.registerOre(ore, block);
    }

    // Vanilla returns 300 for all wooden blocks except its own slab before consulting IFuelHandler.
    @SubscribeEvent
    public void onFuelBurnTime(FuelBurnTimeEvent event)
    {
        if (event.getResult() != Event.Result.DEFAULT || event.fuel == null || !(event.fuel.getItem() instanceof ItemBlock))
            return;

        Block block = Block.getBlockFromItem(event.fuel.getItem());
        if (block == juniperSlab)
            event.burnTime = 150;
        else if (block == juniperDoor)
            event.burnTime = 200;
        else if (block == juniperButton || block == psycheSapling)
            event.burnTime = 100;
        else
            return;

        event.setResult(Event.Result.ALLOW);
    }
}
