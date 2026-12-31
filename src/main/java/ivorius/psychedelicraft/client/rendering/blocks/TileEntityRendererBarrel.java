/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.client.rendering.blocks;

import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.blocks.BarrelWood;
import ivorius.psychedelicraft.blocks.TileEntityBarrel;
import ivorius.psychedelicraft.fluids.FluidWithIconSymbol;
import ivorius.psychedelicraft.fluids.FluidWithIconSymbolRegistering;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;

public class TileEntityRendererBarrel extends TileEntitySpecialRenderer
{
    private ModelBarrel barrelModel;

    private final ResourceLocation[] textures = new ResourceLocation[BarrelWood.values().length];

    public TileEntityRendererBarrel()
    {
        this.barrelModel = new ModelBarrel();
        for (BarrelWood wood : BarrelWood.values())
        {
            String suffix = wood == BarrelWood.OAK ? "" : Character.toUpperCase(wood.key.charAt(0)) + wood.key.substring(1);
            textures[wood.metadata] = new ResourceLocation(Psychedelicraft.MODID,
                    Psychedelicraft.filePathTextures + "barrelTexture" + suffix + ".png");
        }
    }

    @Override
    public void renderTileEntityAt(TileEntity tileentity, double d, double d1, double d2, float f)
    {
        renderTileEntityStatueAt((TileEntityBarrel) tileentity, d, d1, d2, f);
    }

    public void renderTileEntityStatueAt(TileEntityBarrel tileEntity, double d, double d1, double d2, float f)
    {
        GL11.glPushMatrix();
        GL11.glTranslatef((float) d + 0.5F, (float) d1 + 0.5f, (float) d2 + 0.5F);
        GL11.glRotatef(-90.0f * tileEntity.getBlockRotation() + 180.0f, 0.0f, 1.0f, 0.0f);

        boolean upright = tileEntity.isUpright();
        if (upright)
            GL11.glRotatef(90.0f, 1.0f, 0.0f, 0.0f);

        GL11.glPushMatrix();
        // The barrel axis is 15 pixels below the model origin. The rack lifts it by one.
        GL11.glTranslatef(0.0f, upright ? 15/16f : 1.0f, 0.0f);
        GL11.glRotatef(180.0f, 1.0f, 0.0f, 0.0f);
        this.bindTexture(getBarrelTexture(tileEntity));
        barrelModel.renderBarrel(upright, tileEntity.getTapRotation(), 0.0625F);

        GL11.glPopMatrix();

        FluidStack containedFluid = tileEntity.containedFluid();
        if (containedFluid != null && containedFluid.getFluid() instanceof FluidWithIconSymbol)
        {
            IIcon drinkIcon = ((FluidWithIconSymbol) containedFluid.getFluid()).getIconSymbol(containedFluid, FluidWithIconSymbolRegistering.TEXTURE_TYPE_ITEM);
            if (drinkIcon != null)
            {
                this.bindTexture(TextureMap.locationItemsTexture);
                Tessellator tessellator = Tessellator.instance;

                double barrelZ = -0.45;
                double iconSize = 1.0;
                double centerX = 0.0;
                double centerY = 0.0;

                GL11.glColor3f(1.0f, 1.0f, 1.0f);
                tessellator.startDrawingQuads();
                tessellator.setNormal(0.0f, 0.0f, -1.0f);
                tessellator.addVertexWithUV(centerX - iconSize * 0.5, centerY - iconSize * 0.5, barrelZ, drinkIcon.getMaxU(), drinkIcon.getMaxV());
                tessellator.addVertexWithUV(centerX - iconSize * 0.5, centerY + iconSize * 0.5, barrelZ, drinkIcon.getMaxU(), drinkIcon.getMinV());
                tessellator.addVertexWithUV(centerX + iconSize * 0.5, centerY + iconSize * 0.5, barrelZ, drinkIcon.getMinU(), drinkIcon.getMinV());
                tessellator.addVertexWithUV(centerX + iconSize * 0.5, centerY - iconSize * 0.5, barrelZ, drinkIcon.getMinU(), drinkIcon.getMaxV());
                tessellator.draw();
            }
        }

        GL11.glPopMatrix();
    }

    public ResourceLocation getBarrelTexture(TileEntityBarrel barrel)
    {
        return textures[BarrelWood.byMetadata(barrel.barrelWoodType).metadata];
    }
}
