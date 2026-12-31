/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.gui;

import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.blocks.TileEntityDryingTable;
import ivorius.psychedelicraft.client.TimeText;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

public class GuiDryingTable extends GuiContainer
{
    public static ResourceLocation dryingTableBG = new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathTextures + "guiDryingTable.png");

    private final TileEntityDryingTable table;

    public GuiDryingTable(InventoryPlayer par1InventoryPlayer, World par2World, TileEntityDryingTable tileEntityDryingTable)
    {
        super(new ContainerDryingTable(par1InventoryPlayer, par2World, tileEntityDryingTable));
        table = tileEntityDryingTable;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks)
    {
        super.drawScreen(mouseX, mouseY, partialTicks);
        int x = mouseX - guiLeft;
        int y = mouseY - guiTop;
        List<String> lines = new ArrayList<>();
        if (x >= 148 && x < 168 && y >= 6 && y < 26)
            lines.add(StatCollector.translateToLocalFormatted("gui.psychedelicraft.drying.heat", Math.round(table.heatRatio * 100)));
        else if (x >= 88 && x < 113 && y >= 34 && y < 50)
        {
            lines.add(StatCollector.translateToLocalFormatted("gui.psychedelicraft.drying.progress", (int) (table.dryingProgress * 100)));
            if (table.isPausedByRain())
                lines.add(StatCollector.translateToLocal("gui.psychedelicraft.drying.rain"));
            else if (table.heatRatio > 0 && table.plannedResult != null)
                lines.add(TimeText.duration((int) Math.ceil((1 - table.dryingProgress) * table.getDryingDuration() / table.heatRatio)));
        }
        if (!lines.isEmpty())
            drawHoveringText(lines, mouseX, mouseY, fontRendererObj);
    }

    /**
     * Draw the foreground layer for the GuiContainer (everything in front of the items)
     */
    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
    {
        this.fontRendererObj.drawString(table.getBlockType().getLocalizedName(), 28, 6, 4210752);
        this.fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, this.ySize - 96 + 2, 4210752);
    }

    /**
     * Draw the background layer for the GuiContainer (everything behind the items)
     */
    @Override
    protected void drawGuiContainerBackgroundLayer(float par1, int par2, int par3)
    {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.renderEngine.bindTexture(dryingTableBG);

        int var5 = (this.width - this.xSize) / 2;
        int var6 = (this.height - this.ySize) / 2;
        this.drawTexturedModalRect(var5, var6, 0, 0, this.xSize, this.ySize);

        if (table.dryingProgress > 0.0f)
        {
            this.drawTexturedModalRect(var5 + 88, var6 + 34, 176, 59, 25, 16);
        }

        int var7 = (int) (table.dryingProgress * 24f); //Max 24, progress
        this.drawTexturedModalRect(var5 + 88, var6 + 34, 176, 42, var7 + 1, 16);

        int var8 = (int) (Math.min(1.0f, table.heatRatio) * 20f); //Max 20, sun
        this.drawTexturedModalRect(var5 + 148, var6 + 6 + (20 - var8), 176, 21 + (20 - var8), 20, var8);
    }

    @Override
    public boolean doesGuiPauseGame()
    {
        return false;
    }

}
