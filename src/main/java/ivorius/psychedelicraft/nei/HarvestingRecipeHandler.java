package ivorius.psychedelicraft.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import ivorius.psychedelicraft.blocks.BlockAgave;
import ivorius.psychedelicraft.blocks.PSBlocks;
import ivorius.psychedelicraft.items.PSItems;
import ivorius.psychedelicraft.mods.JuniperCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/** Harvesting and stripping blocks in the world. */
public class HarvestingRecipeHandler extends PsycheRecipeHandler
{
    public static final int HARVEST_HEIGHT = 64;

    @Override
    protected String category() { return "harvesting"; }

    @Override
    public void loadTransferRects()
    {
        transferRects.add(new RecipeTransferRect(new Rectangle(76, 6, 24, 16), getOverlayIdentifier()));
    }

    protected List<Harvest> harvests()
    {
        List<Harvest> harvests = new ArrayList<>();
        harvests.add(new Harvest(new ItemStack(PSBlocks.wineGrapeLattice), new ItemStack(Items.shears),
                new ItemStack(PSItems.wineGrapes), "1-3", "nei.psychedelicraft.harvesting.grapes"));
        harvests.add(new Harvest(new ItemStack(PSBlocks.psycheLeaves, 1, 1), null,
                new ItemStack(PSItems.juniperBerries), "1", "nei.psychedelicraft.harvesting.juniper"));
        harvests.add(new Harvest(new ItemStack(PSBlocks.agavePlant, 1, BlockAgave.MAX_AGE), new ItemStack(Items.shears),
                new ItemStack(PSItems.agaveLeaf), "1-2", "nei.psychedelicraft.harvesting.agave"));
        return harvests;
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results)
    {
        if (getOverlayIdentifier().equals(outputId)) arecipes.addAll(harvests());
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result)
    {
        for (Harvest harvest : harvests())
            if (harvest.crop.contains(result)) arecipes.add(harvest);
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient)
    {
        for (Harvest harvest : harvests())
            if (harvest.plant.contains(ingredient) || harvest.usesTool(ingredient))
                arecipes.add(harvest);
    }

    @Override
    public void drawBackground(int recipe)
    {
        Harvest harvest = (Harvest) arecipes.get(recipe);
        GuiDraw.drawRect(0, 0, 166, HARVEST_HEIGHT, 0xffeeeeee);
        GuiDraw.changeTexture("minecraft:textures/gui/container/furnace.png");
        GuiDraw.drawTexturedModalRect(24, 5, 55, 16, 18, 18);
        if (harvest.tool != null) GuiDraw.drawTexturedModalRect(46, 5, 55, 16, 18, 18);
        GuiDraw.drawTexturedModalRect(118, 5, 55, 16, 18, 18);
        GuiDraw.drawTexturedModalRect(76, 6, 79, 34, 24, 16);
    }

    @Override
    public void drawExtras(int recipe)
    {
        Harvest harvest = (Harvest) arecipes.get(recipe);
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        font.drawString(harvest.count, 139, 10, 0x404040);
        font.drawSplitString(text(harvest.note), 4, 28, 158, 0x404040);
    }

    public static class Stripping extends HarvestingRecipeHandler
    {
        @Override
        protected String category() { return "stripping"; }

        @Override
        protected List<Harvest> harvests()
        {
            List<Harvest> harvests = new ArrayList<>();
            for (int type = 0; type < 2; type++)
                if (JuniperCompat.canStrip(type == 1))
                    harvests.add(new Harvest(new ItemStack(PSBlocks.psycheLog, 1, type), new ItemStack(Items.iron_axe),
                            new ItemStack(PSBlocks.psycheLog, 1, type | 2), "1", "nei.psychedelicraft.harvesting.strip"));
            return harvests;
        }
    }

    protected class Harvest extends CachedRecipe
    {
        private final PositionedStack plant;
        private final PositionedStack tool;
        private final PositionedStack crop;
        private final String count;
        private final String note;

        private Harvest(ItemStack plant, ItemStack tool, ItemStack crop, String count, String note)
        {
            this.plant = new PositionedStack(plant, 25, 6, false);
            this.tool = tool == null ? null : new PositionedStack(tool, 47, 6, false);
            this.crop = new PositionedStack(crop, 119, 6, false);
            this.count = count;
            this.note = note;
        }

        boolean usesTool(ItemStack stack)
        {
            if (tool == null)
                return false;
            if (tool.item.getItem() == Items.iron_axe)
                return stack.getItem().getToolClasses(stack).contains("axe");
            return tool.contains(stack);
        }

        @Override
        public List<PositionedStack> getIngredients()
        {
            List<PositionedStack> ingredients = new ArrayList<>();
            ingredients.add(plant);
            if (tool != null) ingredients.add(tool);
            return ingredients;
        }

        @Override
        public PositionedStack getResult() { return crop; }
    }
}
