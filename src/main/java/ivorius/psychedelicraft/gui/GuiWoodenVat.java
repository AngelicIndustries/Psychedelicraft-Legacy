package ivorius.psychedelicraft.gui;

import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.blocks.TileEntityMashTub;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.Arrays;
import java.util.List;

/**
 * Created by lukas on 13.11.14.
 */
public class GuiWoodenVat extends GuiFluidHandler
{
    public static final ResourceLocation woodenVatTexture = new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathTextures + "container_woodenVat.png");

    private TileEntityMashTub tileEntityMashTub;

    public GuiWoodenVat(InventoryPlayer inventoryPlayer, TileEntityMashTub tileEntity)
    {
        super(inventoryPlayer, tileEntity, tileEntity, ForgeDirection.DOWN);
        this.tileEntityMashTub = tileEntity;
    }

    @Override
    protected ResourceLocation getBackgroundTexture()
    {
        return woodenVatTexture;
    }

    @Override
    protected void drawAdditionalInfo(int baseX, int baseY)
    {
        int progress = tileEntityMashTub.isMashing()
                ? tileEntityMashTub.getMashTime() * 24 / tileEntityMashTub.getMashDuration()
                : 24 - tileEntityMashTub.getRemainingFermentationTimeScaled(24);
        if (progress > 0)
            drawTexturedModalRect(baseX + 23, baseY + 14, 176, 0, progress, 17);
    }


    @Override
    protected List<String> getAdditionalTankText()
    {
        if (tileEntityMashTub.isMashing())
            return Arrays.asList(EnumChatFormatting.GREEN + StatCollector.translateToLocal("fluid.status.mashing"));
        return tileEntityMashTub.isFermenting() ? Arrays.asList(EnumChatFormatting.GREEN + StatCollector.translateToLocal("fluid.status.fermenting")) : null;
    }
}
