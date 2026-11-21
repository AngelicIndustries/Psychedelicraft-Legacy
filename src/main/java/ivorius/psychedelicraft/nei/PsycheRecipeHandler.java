package ivorius.psychedelicraft.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.IUsageHandler;
import codechicken.nei.recipe.TemplateRecipeHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import java.awt.Point;
import java.awt.Rectangle;

public abstract class PsycheRecipeHandler extends TemplateRecipeHandler
{
    public static final int HEIGHT = 134;

    protected abstract String category();

    @Override
    public String getRecipeName()
    {
        return text("nei.psychedelicraft." + category());
    }

    @Override
    public String getOverlayIdentifier()
    {
        return "psychedelicraft." + category();
    }

    @Override
    public String getGuiTexture()
    {
        return "minecraft:textures/gui/container/crafting_table.png";
    }

    @Override
    public void loadTransferRects()
    {
        transferRects.add(new RecipeTransferRect(new Rectangle(83, 23, 25, 16), getOverlayIdentifier()));
    }

    @Override
    public void drawBackground(int recipe)
    {
        GuiDraw.drawRect(0, 0, 166, HEIGHT, 0xffeeeeee);
        GuiDraw.changeTexture(getGuiTexture());
        GuiDraw.drawTexturedModalRect(0, 0, 5, 11, 166, 65);
    }

    protected static String text(String key, Object... args)
    {
        return StatCollector.translateToLocalFormatted(key, args);
    }

    /** A machine with liquid in it is looked up for that liquid, not as the tab's catalyst, which shows every recipe. */
    @Override
    public IUsageHandler getUsageAndCatalystHandler(String inputId, Object... ingredients)
    {
        if ("item".equals(inputId) && ingredients.length > 0 && ingredients[0] instanceof ItemStack
                && FilledContainerShapedHandler.contents((ItemStack) ingredients[0]) != null)
            return getUsageHandler(inputId, ingredients);
        return super.getUsageAndCatalystHandler(inputId, ingredients);
    }

    /** Whether the mouse is over the given part of the recipe. */
    protected static boolean mouseOver(GuiRecipe<?> gui, int recipe, int x, int y, int width, int height)
    {
        Point mouse = gui.getRecipeMousePosition(recipe);
        return mouse.x >= x && mouse.x < x + width && mouse.y >= y && mouse.y < y + height;
    }

    /** Ticks as seconds, minutes or hours. */
    protected static String duration(int ticks)
    {
        int seconds = ticks / 20;
        if (seconds < 60)
            return text("nei.psychedelicraft.duration.seconds", seconds);
        int minutes = seconds / 60;
        if (minutes < 60)
            return text("nei.psychedelicraft.duration.minutes", minutes);
        return minutes % 60 == 0
                ? text("nei.psychedelicraft.duration.hours", minutes / 60)
                : text("nei.psychedelicraft.duration.hoursMinutes", minutes / 60, minutes % 60);
    }

    protected static void note(int y, String key, Object... args)
    {
        Minecraft.getMinecraft().fontRenderer.drawSplitString(text(key, args), 4, y, 158, 0x404040);
    }
}
