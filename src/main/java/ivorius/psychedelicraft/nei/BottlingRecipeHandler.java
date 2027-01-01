package ivorius.psychedelicraft.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.StackInfo;
import codechicken.nei.recipe.IUsageHandler;
import ivorius.psychedelicraft.fluids.PSFluids;
import ivorius.psychedelicraft.gui.GuiFluid;
import ivorius.psychedelicraft.items.Drinkware;
import ivorius.psychedelicraft.items.PSItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;
import org.lwjgl.opengl.GL11;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Moving drinks between a barrel, wooden vat, flask or distillery and a bottle or cup, drawn on the machine's own
 * screen. A container in the slot fills while the button shows Fill and empties into the machine while it shows Drain.
 * A barrel also fills a container right-clicked on it.
 */
public class BottlingRecipeHandler extends PsycheRecipeHandler
{
    @Override
    protected String category() { return "bottling"; }

    /** The machine's screen fills the page, so the clickable category link is its icon. */
    @Override
    public void loadTransferRects()
    {
        transferRects.add(new RecipeTransferRect(new Rectangle(2, 2, 50, 30), getOverlayIdentifier()));
    }

    private enum Machine
    {
        BARREL("container_barrel"), VAT("container_woodenVat"), FLASK("container_fluid"), DISTILLERY("container_distillery");

        private final String screen;

        Machine(String screen)
        {
            this.screen = "psychedelicraft:textures/mod/" + screen + ".png";
        }

        private Item item()
        {
            switch (this)
            {
                case BARREL:
                    return PSItems.itemBarrel;
                case VAT:
                    return PSItems.itemMashTub;
                case FLASK:
                    return PSItems.itemFlask;
                default:
                    return PSItems.itemDistillery;
            }
        }

        private static Machine of(Item item)
        {
            for (Machine machine : values())
                if (machine.item() == item)
                    return machine;
            return null;
        }
    }

    private static Item[] containers()
    {
        if (Drinkware.shared()) return new Item[]{PSItems.bottle, PSItems.woodenMug};
        return new Item[]{PSItems.bottle, PSItems.woodenMug, PSItems.stoneCup, PSItems.glassChalice, PSItems.shotGlass};
    }

    /** What empties into a machine: the drink containers, and a wooden vat, where juice and wort are made. */
    private static List<Item> drainSources()
    {
        List<Item> sources = new ArrayList<>(Arrays.asList(containers()));
        sources.add(PSItems.itemMashTub);
        return sources;
    }

    private static boolean isContainer(Item item)
    {
        for (Item container : containers()) if (container == item) return true;
        return false;
    }

    /** What the overview moves: plain coffee. */
    private static FluidStack example()
    {
        return new FluidStack(PSFluids.coffee, 1);
    }

    private static FluidStack contents(ItemStack stack)
    {
        return stack.getItem() instanceof IFluidContainerItem ? ((IFluidContainerItem) stack.getItem()).getFluid(stack) : null;
    }

    private static ItemStack empty(ItemStack stack)
    {
        return new ItemStack(stack.getItem(), 1, stack.getItemDamage());
    }

    private static ItemStack filled(ItemStack empty, FluidStack fluid)
    {
        ItemStack stack = empty(empty);
        if (Drinkware.shared() && stack.getItem() == PSItems.bottle) stack.setItemDamage(15);
        IFluidContainerItem container = (IFluidContainerItem) stack.getItem();
        return container.fill(stack, new FluidStack(fluid, container.getCapacity(stack)), true) > 0 ? stack : null;
    }

    private static List<ItemStack> allContainers()
    {
        List<ItemStack> empties = new ArrayList<>();
        for (Item container : containers())
            empties.add(new ItemStack(container));
        return empties;
    }

    /** The machine fills each of the containers. */
    private void addFill(Machine machine, FluidStack fluid, ItemStack target, List<ItemStack> empties)
    {
        ItemStack source = filled(target, fluid);
        if (source == null) return;
        List<ItemStack> usable = new ArrayList<>(), results = new ArrayList<>();
        for (ItemStack empty : empties)
        {
            ItemStack result = filled(empty, fluid);
            if (result == null) continue;
            usable.add(Drinkware.afterDrain(empty));
            results.add(result);
        }
        if (!usable.isEmpty()) arecipes.add(new BottlingRecipe(machine, false, source, usable, results));
    }

    /** Full containers empty into the machine, here {@code target} with its wood type. */
    private void addDrain(Machine machine, FluidStack fluid, ItemStack target, List<Item> sources)
    {
        List<ItemStack> full = new ArrayList<>(), results = new ArrayList<>();
        for (Item source : sources)
        {
            ItemStack stack = source == machine.item() ? null : filled(new ItemStack(source), fluid);
            if (stack == null) continue;
            // A shot transfers 40 mB, not a whole tank. Keep the output in
            // step with the container currently shown in the input slot.
            ItemStack result = empty(target);
            if (((IFluidContainerItem) result.getItem()).fill(result, contents(stack), true) <= 0) continue;
            full.add(stack);
            results.add(result);
        }
        if (!full.isEmpty()) arecipes.add(new BottlingRecipe(machine, true, empty(target), full, results));
    }

    private void addFills(FluidStack fluid, List<ItemStack> empties)
    {
        for (Machine machine : Machine.values()) addFill(machine, fluid, new ItemStack(machine.item()), empties);
    }

    private void addDrains(FluidStack fluid, List<Item> sources)
    {
        for (Machine machine : Machine.values()) addDrain(machine, fluid, new ItemStack(machine.item()), sources);
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results)
    {
        if (getOverlayIdentifier().equals(outputId))
        {
            addFills(example(), allContainers());
            addDrains(example(), drainSources());
        }
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result)
    {
        FluidStack fluid = StackInfo.getFluid(result);
        if (fluid == null) return;
        Machine machine = Machine.of(result.getItem());
        if (StackInfo.isFluidDisplayItem(result))
            addFills(fluid, allContainers());
        else if (isContainer(result.getItem()))
            addFills(fluid, Collections.singletonList(empty(result)));
        else if (machine != null)
            addDrain(machine, fluid, result, drainSources());
    }

    @Override
    public IUsageHandler getUsageAndCatalystHandler(String inputId, Object... ingredients)
    {
        if ("item".equals(inputId) && ingredients.length > 0 && ingredients[0] instanceof ItemStack)
        {
            ItemStack stack = (ItemStack) ingredients[0];
            if (Drinkware.sharedBarrel() && stack.getItem() == Drinkware.barrel())
                stack = new ItemStack(PSItems.itemBarrel);
            Machine machine = Machine.of(stack.getItem());
            if (machine != null && contents(stack) == null)
            {
                BottlingRecipeHandler handler = new BottlingRecipeHandler();
                handler.addFill(machine, example(), stack, allContainers());
                handler.addDrain(machine, example(), stack, drainSources());
                return handler;
            }
        }
        return super.getUsageAndCatalystHandler(inputId, ingredients);
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient)
    {
        if (Drinkware.glass(ingredient))
        {
            addFills(new FluidStack(PSFluids.alcRedGrapes, 1), Collections.singletonList(new ItemStack(PSItems.bottle, 1, 15)));
            return;
        }
        if (StackInfo.isFluidDisplayItem(ingredient)) return;
        if (!(ingredient.getItem() instanceof IFluidContainerItem)) return;
        FluidStack fluid = contents(ingredient);
        Machine machine = Machine.of(ingredient.getItem());
        if (fluid == null)
        {
            if (isContainer(ingredient.getItem()))
                addFills(example(), Collections.singletonList(empty(ingredient)));
            return;
        }
        if (machine != null)
            addFill(machine, fluid, ingredient, allContainers());
        // A full container, or a vat of juice, empties into the machines.
        if (isContainer(ingredient.getItem()) || machine == Machine.VAT)
            addDrains(fluid, Collections.singletonList(ingredient.getItem()));
    }

    @Override
    public void drawBackground(int recipe)
    {
        BottlingRecipe bottling = (BottlingRecipe) arecipes.get(recipe);
        GuiDraw.drawRect(0, 0, 166, HEIGHT, 0xffeeeeee);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        // The top of the machine's screen, above the player's inventory: its icon, slot and tank.
        GuiDraw.changeTexture(bottling.machine.screen);
        GuiDraw.drawTexturedModalRect(0, 0, 5, 5, 166, 76);
        ItemStack tank = bottling.drain ? bottling.getResult().item : bottling.tank;
        FluidStack fluid = contents(tank);
        int capacity = ((IFluidContainerItem) tank.getItem()).getCapacity(tank);
        GuiFluid.drawFluid(fluid, Math.max(1.0f / 57, (float) fluid.amount / capacity), 55, 66, 108, 57, 4.0f, 2.1111f, 0.0f);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);

        // The screen's button.
        GuiDraw.changeTexture("minecraft:textures/gui/widgets.png");
        GuiDraw.drawTexturedModalRect(2, 55, 0, 66, 25, 20);
        GuiDraw.drawTexturedModalRect(27, 55, 175, 66, 25, 20);
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        String amount = String.format("%,d mB", fluid.amount);
        font.drawStringWithShadow(amount, 109 - font.getStringWidth(amount) / 2, 34, 0xffffff);
        String button = bottling.drain ? "Drain" : "Fill";
        font.drawStringWithShadow(button, 27 - font.getStringWidth(button) / 2, 61, 0xe0e0e0);

        GuiDraw.changeTexture("minecraft:textures/gui/container/furnace.png");
        GuiDraw.drawTexturedModalRect(19, 81, 55, 16, 18, 18);
    }

    @Override
    public void drawExtras(int recipe)
    {
        BottlingRecipe bottling = (BottlingRecipe) arecipes.get(recipe);
        String note = bottling.machine == Machine.VAT ? (bottling.drain ? "nei.psychedelicraft.bottling.vatDrain" : "nei.psychedelicraft.bottling.vatFill")
                : bottling.drain ? "nei.psychedelicraft.bottling.drain"
                : bottling.machine == Machine.BARREL ? "nei.psychedelicraft.bottling.barrel" : "nei.psychedelicraft.bottling.note";
        Minecraft.getMinecraft().fontRenderer.drawSplitString(text(note), 42, 82, 122, 0x404040);
    }

    private class BottlingRecipe extends CachedRecipe
    {
        private final Machine machine;
        private final boolean drain;
        private final ItemStack tank;
        private final PositionedStack icon;
        private final PositionedStack slot;
        private final PositionedStack result;

        /**
         * @param icon    the machine, shown where its screen shows its progress
         * @param slot    what goes in the slot, one per choice
         * @param results what comes out, one per choice
         */
        private BottlingRecipe(Machine machine, boolean drain, ItemStack icon, List<ItemStack> slot, List<ItemStack> results)
        {
            this.machine = machine;
            this.drain = drain;
            this.tank = icon;
            if (Drinkware.sharedBarrel() && machine == Machine.BARREL) icon = new ItemStack(Drinkware.barrel());
            this.icon = new PositionedStack(icon, 20, 9, false);
            this.slot = new PositionedStack(slot, 20, 35, false);
            this.result = new PositionedStack(results, 20, 82, false);
        }

        /** What goes in the slot and what comes out change together. */
        private void cycle()
        {
            int index = cycleticks / 20;
            slot.setPermutationToRender(index % slot.items.length);
            result.setPermutationToRender(index % result.items.length);
        }

        @Override
        public PositionedStack getIngredient()
        {
            cycle();
            return slot;
        }

        @Override
        public List<PositionedStack> getIngredients()
        {
            return Collections.singletonList(getIngredient());
        }

        @Override
        public PositionedStack getResult()
        {
            cycle();
            return result;
        }

        @Override
        public List<PositionedStack> getOtherStacks()
        {
            return Collections.singletonList(icon);
        }
    }
}
