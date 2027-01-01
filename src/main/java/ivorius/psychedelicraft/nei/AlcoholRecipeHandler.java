package ivorius.psychedelicraft.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.IUsageHandler;
import codechicken.nei.recipe.StackInfo;
import ivorius.psychedelicraft.fluids.FluidAlcohol;
import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.items.Drinkware;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * How to brew each named drink: the liquid's states in a row, with the vessel and the number of steps between two of
 * them. R on a drink shows how to make it, U what it can still become.
 */
public class AlcoholRecipeHandler extends PsycheRecipeHandler
{
    public static final int ROUTE_HEIGHT = 62;
    private static final int STAGE_WIDTH = 48;
    private static final int TEXT_Y = 11;
    private static final int SLOT_Y = 21;
    private static final int VESSEL_Y = 41;
    private static final String FURNACE = "minecraft:textures/gui/container/furnace.png";

    @Override
    protected String category() { return "alcohol"; }

    /** Arrows sit in different places per route, so the clickable category link is the title row. */
    @Override
    public void loadTransferRects()
    {
        transferRects.add(new RecipeTransferRect(new Rectangle(0, 0, 166, 10), getOverlayIdentifier()));
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results)
    {
        if (!getOverlayIdentifier().equals(outputId))
        {
            super.loadCraftingRecipes(outputId, results);
            return;
        }

        // The same steps toward the same kind of drink share a page, cycling through the liquids.
        Map<String, List<DrinkRoutes.Route>> groups = new LinkedHashMap<>();
        for (FluidAlcohol alcohol : DrinkRoutes.alcohols())
            for (DrinkRoutes.Route route : DrinkRoutes.named(alcohol))
                groups.computeIfAbsent(route.shape(), shape -> new ArrayList<>()).add(route);
        for (List<DrinkRoutes.Route> group : groups.values())
            arecipes.add(new RouteRecipe(group, null));
    }

    @Override
    public void loadCraftingRecipes(ItemStack result)
    {
        FluidStack fluid = StackInfo.getFluid(result);
        if (fluid == null || !(fluid.getFluid() instanceof FluidAlcohol))
            return;
        // NEI's own fluid items carry no drink state, so they get every drink of their liquid.
        if (StackInfo.isFluidDisplayItem(result))
            addAll(DrinkRoutes.named((FluidAlcohol) fluid.getFluid()));
        else
        {
            DrinkRoutes.Route route = DrinkRoutes.to(fluid);
            // NEI prioritizes an exact NBT match. End on the queried drink so
            // R opens the brewing instructions even for a partly filled cup.
            if (route != null)
                arecipes.add(new RouteRecipe(Collections.singletonList(route), result));
        }
    }

    @Override
    public IUsageHandler getUsageAndCatalystHandler(String inputId, Object... ingredients)
    {
        IUsageHandler handler = super.getUsageAndCatalystHandler(inputId, ingredients);
        if (handler instanceof AlcoholRecipeHandler && "item".equals(inputId)
                && ingredients.length > 0 && ingredients[0] instanceof ItemStack)
        {
            AlcoholRecipeHandler recipes = (AlcoholRecipeHandler) handler;
            ItemStack machine = (ItemStack) ingredients[0];
            if (FilledContainerShapedHandler.contents(machine) == null
                    && (machine.getItem() == Drinkware.barrel() || machine.getItem() == PSItems.itemDistillery))
            {
                DrinkRoutes.Action action = machine.getItem() == Drinkware.barrel()
                        ? DrinkRoutes.Action.MATURE : DrinkRoutes.Action.DISTILL;
                recipes.arecipes.removeIf(recipe ->
                        ((RouteRecipe) recipe).current().stages.stream().noneMatch(stage -> stage.action == action));
            }
            if (machine.getItem() == Drinkware.barrel())
                for (CachedRecipe recipe : recipes.arecipes)
                    ((RouteRecipe) recipe).showBarrel(machine.getItemDamage());
        }
        return handler;
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient)
    {
        FluidStack fluid = StackInfo.getFluid(ingredient);
        if (fluid == null || !(fluid.getFluid() instanceof FluidAlcohol))
            return;
        if (StackInfo.isFluidDisplayItem(ingredient))
            addAll(DrinkRoutes.named((FluidAlcohol) fluid.getFluid()));
        else
            addAll(DrinkRoutes.from(fluid));
    }

    private void addAll(List<DrinkRoutes.Route> routes)
    {
        for (DrinkRoutes.Route route : routes)
            arecipes.add(new RouteRecipe(Collections.singletonList(route), null));
    }

    @Override
    public void drawBackground(int recipe)
    {
        RouteRecipe route = (RouteRecipe) arecipes.get(recipe);
        GuiDraw.drawRect(0, 0, 166, ROUTE_HEIGHT, 0xffeeeeee);
        GuiDraw.changeTexture(FURNACE);
        for (int i = 0; i <= route.stageCount; i++)
            GuiDraw.drawTexturedModalRect(route.slotX(i) - 1, SLOT_Y - 1, 55, 16, 18, 18);
        for (int i = 0; i < route.stageCount; i++)
            GuiDraw.drawTexturedModalRect(route.arrowX(i), SLOT_Y, 103 - route.arrowWidth(), 34, route.arrowWidth(), 16);
    }

    @Override
    public void drawExtras(int recipe)
    {
        RouteRecipe route = (RouteRecipe) arecipes.get(recipe);
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;

        GuiDraw.changeTexture(FURNACE);
        for (int i = 0; i < route.stageCount; i++)
            drawProgressBar(route.arrowX(i), SLOT_Y, 200 - route.arrowWidth(), 14, route.arrowWidth(), 16, 40, 0);

        FluidStack result = route.current().result();
        font.drawString(font.trimStringToWidth(result.getLocalizedName(), 162), 2, 1, 0x404040);
        for (int i = 0; i < route.stageCount; i++)
        {
            String count = "x" + route.current().stages.get(i).count;
            font.drawString(count, route.arrowX(i) + route.arrowWidth() / 2 - font.getStringWidth(count) / 2, TEXT_Y, 0x404040);
        }
    }

    @Override
    public List<String> handleTooltip(GuiRecipe<?> gui, List<String> tooltip, int recipe)
    {
        RouteRecipe route = (RouteRecipe) arecipes.get(recipe);
        for (int i = 0; i < route.stageCount; i++)
            if (mouseOver(gui, recipe, route.arrowX(i), TEXT_Y, route.arrowWidth(), SLOT_Y + 16 - TEXT_Y))
                stageTooltip(route.current().stages.get(i), tooltip);
        return super.handleTooltip(gui, tooltip, recipe);
    }

    private static void stageTooltip(DrinkRoutes.Stage stage, List<String> tooltip)
    {
        String action = stage.action.name().toLowerCase(Locale.ROOT);
        if (stage.action == DrinkRoutes.Action.ACETIFY && stage.result.getFluid() == PSFluids.alcTomato)
            action = "ketchup";
        tooltip.add(text("nei.psychedelicraft.route." + action));
        if (stage.action == DrinkRoutes.Action.DISTILL)
        {
            tooltip.add(text("nei.psychedelicraft.route.distill.slurry"));
            tooltip.add(text("nei.psychedelicraft.route.distill.aging"));
            tooltip.add(text("nei.psychedelicraft.route.distill.heat"));
        }
        tooltip.add(text("nei.psychedelicraft.route.steps", stage.count, duration(stage.ticksPerStep)));
        if (stage.count > 1)
            tooltip.add(text("nei.psychedelicraft.route.total", duration(stage.count * stage.ticksPerStep)));
    }

    /** White glass, since the default black glass hides the liquid. */
    private static ItemStack bottle(FluidStack fluid)
    {
        ItemStack bottle = new ItemStack(PSItems.bottle, 1, 15);
        FluidStack full = fluid.copy();
        full.amount = PSItems.bottle.getCapacity(bottle);
        PSItems.bottle.fill(bottle, full, true);
        return bottle;
    }

    private static ItemStack vessel(DrinkRoutes.Action action)
    {
        switch (action)
        {
            case DISTILL:
                return new ItemStack(PSItems.itemDistillery);
            case MATURE:
                return new ItemStack(Drinkware.barrel());
            default:
                return new ItemStack(PSItems.itemMashTub);
        }
    }

    private class RouteRecipe extends CachedRecipe
    {
        private final List<DrinkRoutes.Route> routes;
        private final int stageCount;
        /** The liquid before the first step and after each one, one bottle per route. */
        private final List<PositionedStack> drinks = new ArrayList<>();
        private final List<PositionedStack> others = new ArrayList<>();

        private RouteRecipe(List<DrinkRoutes.Route> routes, ItemStack target)
        {
            this.routes = routes;
            stageCount = routes.get(0).stages.size();
            for (int i = 0; i <= stageCount; i++)
            {
                if (i == stageCount && target != null)
                {
                    drinks.add(new PositionedStack(target.copy(), slotX(i), SLOT_Y, false));
                    continue;
                }
                List<ItemStack> bottles = new ArrayList<>();
                for (DrinkRoutes.Route route : routes)
                    bottles.add(bottle(i == 0 ? route.start : route.stages.get(i - 1).result));
                drinks.add(new PositionedStack(bottles, slotX(i), SLOT_Y, false));
            }
            others.addAll(drinks.subList(1, stageCount));
            for (int i = 0; i < stageCount; i++)
                others.add(new PositionedStack(vessel(routes.get(0).stages.get(i).action), arrowX(i) + (arrowWidth() - 16) / 2, VESSEL_Y, false));
            if (target != null && target.getItem() == PSItems.itemBarrel)
                showBarrel(target.getItemDamage());
        }

        private void showBarrel(int wood)
        {
            for (PositionedStack slot : others)
                if (slot.item.getItem() == PSItems.itemBarrel)
                {
                    slot.items[0].setItemDamage(wood);
                    slot.setPermutationToRender(0);
                }
        }

        private DrinkRoutes.Route current()
        {
            return routes.get(cycleticks / 20 % routes.size());
        }

        private int slotX(int index)
        {
            int width = stageCount == 4 ? 37 : STAGE_WIDTH;
            return (166 - 16 - width * stageCount) / 2 + index * width;
        }

        private int arrowWidth()
        {
            return stageCount == 4 ? 17 : 24;
        }

        private int arrowX(int index)
        {
            return slotX(index) + (stageCount == 4 ? 18 : 20);
        }

        /** Every bottle shows the same route, so they change together. */
        private void cycle()
        {
            int index = cycleticks / 20;
            for (PositionedStack drink : drinks)
                drink.setPermutationToRender(index % drink.items.length);
        }

        @Override
        public PositionedStack getIngredient()
        {
            cycle();
            return drinks.get(0);
        }

        @Override
        public List<PositionedStack> getIngredients()
        {
            List<PositionedStack> ingredients = new ArrayList<>();
            ingredients.add(getIngredient());
            return ingredients;
        }

        @Override
        public PositionedStack getResult()
        {
            cycle();
            return drinks.get(stageCount);
        }

        @Override
        public List<PositionedStack> getOtherStacks()
        {
            cycle();
            return others;
        }
    }
}
