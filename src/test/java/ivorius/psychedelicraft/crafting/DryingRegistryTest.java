package ivorius.psychedelicraft.crafting;

import ivorius.psychedelicraft.blocks.TileEntityDryingTable;
import ivorius.psychedelicraft.config.PSConfig;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.junit.Test;

import static org.junit.Assert.*;

public class DryingRegistryTest
{
    private final Item raw = new Item();
    private final Item dried = new Item();
    private final DryingRegistry.Recipe recipe = new DryingRegistry.Recipe(raw, new ItemStack(dried, 3), 0.4f);

    @Test
    public void consumesNineAcrossStacksAndLeavesUnrelatedItems()
    {
        ItemStack[] slots = new ItemStack[10];
        slots[0] = new ItemStack(dried, 6);
        slots[1] = new ItemStack(raw, 4);
        slots[3] = new ItemStack(new Item(), 8);
        slots[9] = new ItemStack(raw, 7);
        recipe.craft(slots);
        assertEquals(9, slots[0].stackSize);
        assertNull(slots[1]);
        assertEquals(8, slots[3].stackSize);
        assertEquals(2, slots[9].stackSize);
    }

    @Test
    public void incompleteBatchesAndBlockedOutputsKeepInputsIntact()
    {
        ItemStack[] slots = new ItemStack[10];
        slots[1] = new ItemStack(raw, 8);
        slots[2] = new ItemStack(new Item());
        recipe.craft(slots);
        assertNull(slots[0]);
        assertEquals(8, slots[1].stackSize);

        slots[1].stackSize = 9;
        slots[0] = new ItemStack(new Item());
        recipe.craft(slots);
        assertEquals(9, slots[1].stackSize);
        slots[0] = new ItemStack(dried, 62);
        recipe.craft(slots);
        assertEquals(62, slots[0].stackSize);
        assertEquals(9, slots[1].stackSize);
    }

    @Test
    public void consecutiveBatchesSurviveUnrelatedInventoryChanges()
    {
        DryingRegistry.addDryingResult(raw, new ItemStack(dried, 3));
        try
        {
            TileEntityDryingTable table = new TileEntityDryingTable();
            table.setInventorySlotContents(1, new ItemStack(raw, 18));
            table.dryingProgress = 0.5f;
            table.setInventorySlotContents(8, new ItemStack(new Item()));
            assertEquals(0.5f, table.dryingProgress, 0);
            table.endDryingProcess();
            assertEquals(9, table.getStackInSlot(1).stackSize);
            assertNotNull(table.plannedResult);
            table.endDryingProcess();
            assertNull(table.getStackInSlot(1));
            assertEquals(6, table.getStackInSlot(0).stackSize);
            assertNull(table.plannedResult);
        }
        finally
        {
            DryingRegistry.allDryingSources().remove(raw);
        }
    }

    @Test
    public void ingredientFactorScalesConfiguredDurationForBothTables()
    {
        int wood = PSConfig.dryingTableTickDuration;
        int iron = PSConfig.ironDryingTableTickDuration;
        try
        {
            PSConfig.dryingTableTickDuration = 19200;
            PSConfig.ironDryingTableTickDuration = 14400;
            assertEquals(7680, recipe.duration(false));
            assertEquals(5760, recipe.duration(true));
            PSConfig.ironDryingTableTickDuration = 1;
            assertEquals(1, recipe.duration(true));
        }
        finally
        {
            PSConfig.dryingTableTickDuration = wood;
            PSConfig.ironDryingTableTickDuration = iron;
        }
    }
}
