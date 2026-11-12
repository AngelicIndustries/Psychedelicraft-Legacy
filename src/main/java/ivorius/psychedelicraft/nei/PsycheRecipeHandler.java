package ivorius.psychedelicraft.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.recipe.TemplateRecipeHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.util.StatCollector;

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

    protected static void note(int y, String key, Object... args)
    {
        Minecraft.getMinecraft().fontRenderer.drawSplitString(text(key, args), 4, y, 158, 0x404040);
    }
}
