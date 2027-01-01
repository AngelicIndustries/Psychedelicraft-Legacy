package ivorius.psychedelicraft.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import ivorius.psychedelicraft.blocks.BlockAgave;
import ivorius.psychedelicraft.blocks.PSBlocks;
import ivorius.psychedelicraft.blocks.HerbPlants;
import ivorius.psychedelicraft.items.PSItems;
import ivorius.psychedelicraft.mods.GrowthcraftGrapes;
import ivorius.psychedelicraft.mods.JuniperCompat;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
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
        if (GrowthcraftGrapes.fruit() == PSItems.wineGrapes)
            harvests.add(new Harvest(new ItemStack(PSBlocks.wineGrapeLattice), new ItemStack(Items.shears),
                    new ItemStack(PSItems.wineGrapes), "1-3", "nei.psychedelicraft.harvesting.grapes"));
        harvests.add(new Harvest(new ItemStack(PSBlocks.psycheLeaves, 1, 1), null,
                new ItemStack(PSItems.juniperBerries), "1", "nei.psychedelicraft.harvesting.juniper"));
        harvests.add(new Harvest(new ItemStack(PSBlocks.agavePlant, 1, BlockAgave.MAX_AGE), new ItemStack(Items.shears),
                new ItemStack(PSItems.agaveLeaf), "1-2", "nei.psychedelicraft.harvesting.agave"));
        addNightshade(harvests, HerbPlants.belladonna, HerbPlants.belladonnaSeeds,
                HerbPlants.belladonnaLeaf, HerbPlants.belladonnaBerries);
        addNightshade(harvests, HerbPlants.jimsonweed, HerbPlants.jimsonweedSeeds,
                HerbPlants.jimsonweedLeaf, HerbPlants.jimsonweedPod);
        harvests.add(new Harvest(new ItemStack(HerbPlants.morningGloryLattice, 1, 3), new ItemStack(Items.shears),
                new ItemStack(HerbPlants.morningGloryFlower), "3-4", "nei.psychedelicraft.harvesting.morningGlory",
                HerbPlants.morningGlorySeeds, Item.getItemFromBlock(HerbPlants.morningGlory),
                Item.getItemFromBlock(PSBlocks.wineGrapeLattice)));
        return harvests;
    }

    private void addNightshade(List<Harvest> harvests, Block plant, Item seeds, Item leaf, Item fruit)
    {
        harvests.add(new Harvest(new ItemStack(plant, 1, 5), new ItemStack(Items.shears),
                new ItemStack(leaf), "1-2", "nei.psychedelicraft.harvesting.nightshadeLeaf", seeds));
        ItemStack[] tools = {new ItemStack(Items.shears), new ItemStack(Items.dye, 1, 15)};
        harvests.add(new Harvest(new ItemStack(plant, 1, 7), tools,
                new ItemStack(fruit), "1-2", "nei.psychedelicraft.harvesting.nightshadeFruit", seeds));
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
            if (harvest.usesPlant(ingredient) || harvest.usesTool(ingredient))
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
        private final Item[] sources;

        private Harvest(ItemStack plant, Object tool, ItemStack crop, String count, String note, Item... sources)
        {
            this.plant = new PositionedStack(plant, 25, 6, false);
            this.tool = tool == null ? null : new PositionedStack(tool, 47, 6, false);
            this.crop = new PositionedStack(crop, 119, 6, false);
            this.count = count;
            this.note = note;
            this.sources = sources;
        }

        boolean usesPlant(ItemStack stack)
        {
            for (Item source : sources)
                if (source == stack.getItem()) return true;
            return plant.contains(stack);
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
            return getCycledIngredients(cycleticks / 20, ingredients);
        }

        @Override
        public PositionedStack getResult() { return crop; }
    }
}
