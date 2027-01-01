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
import ivorius.psychedelicraft.items.Drinkware;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;

public class TileEntityRendererBarrel extends TileEntitySpecialRenderer implements IItemRenderer
{
    private final ModelBarrel barrelModel = new ModelBarrel();

    private final ResourceLocation[] textures = new ResourceLocation[BarrelWood.values().length];

    public TileEntityRendererBarrel()
    {
        for (BarrelWood wood : BarrelWood.values())
        {
            String suffix = wood == BarrelWood.OAK ? "" : Character.toUpperCase(wood.key.charAt(0)) + wood.key.substring(1);
            textures[wood.metadata] = new ResourceLocation(Psychedelicraft.MODID,
                    Psychedelicraft.filePathTextures + "barrelTexture" + suffix + ".png");
        }
    }

    // The dark oak barrel has a lighter wooden spout that stands out against the staves.
    private ResourceLocation tapTexture()
    {
        return textures[BarrelWood.DARK_OAK.metadata];
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type)
    {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper)
    {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data)
    {
        GL11.glPushMatrix();
        Minecraft.getMinecraft().getTextureManager().bindTexture(tapTexture());
        if (type == ItemRenderType.EQUIPPED_FIRST_PERSON)
            GL11.glTranslatef(.32F, .98F, .32F);
        else if (type == ItemRenderType.EQUIPPED)
            GL11.glTranslatef(.5F, .5F, .5F);
        else if (type == ItemRenderType.ENTITY)
            GL11.glTranslatef(0, .3F, 0);

        // Center the three original tap parts without the surrounding barrel.
        float scale = type == ItemRenderType.INVENTORY ? 6.25F : 3;
        GL11.glScalef(scale, -scale, -scale);
        GL11.glTranslatef(0, -17.8F / 16, 8F / 16);
        barrelModel.renderTap(0, 1F / 16);
        GL11.glPopMatrix();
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

        if (Drinkware.sharedBarrel()) Cooperage.barrel();

        boolean upright = tileEntity.isUpright();
        if (upright)
            GL11.glRotatef(90.0f, 1.0f, 0.0f, 0.0f);

        GL11.glPushMatrix();
        // The barrel axis is 15 pixels below the model origin. The rack lifts it by one.
        GL11.glTranslatef(0.0f, upright ? 15/16f : 1.0f, 0.0f);
        GL11.glRotatef(180.0f, 1.0f, 0.0f, 0.0f);
        this.bindTexture(Drinkware.sharedBarrel() ? tapTexture() : getBarrelTexture(tileEntity));
        if (!Drinkware.sharedBarrel())
            barrelModel.renderBarrel(upright, tileEntity.getTapRotation(), 0.0625F);
        else if (!upright)
        {
            // Anchor the original spout to the flat face and enlarge it around its socket.
            GL11.glTranslatef(0, 1, -0.5F);
            GL11.glScalef(2, 2, 2);
            GL11.glTranslatef(0, -17.5F / 16, 6.75F / 16);
            barrelModel.renderTap(tileEntity.getTapRotation(), 1F / 16);
        }

        GL11.glPopMatrix();

        FluidStack containedFluid = tileEntity.containedFluid();
        if (containedFluid != null && containedFluid.getFluid() instanceof FluidWithIconSymbol)
        {
            IIcon drinkIcon = ((FluidWithIconSymbol) containedFluid.getFluid()).getIconSymbol(containedFluid, FluidWithIconSymbolRegistering.TEXTURE_TYPE_ITEM);
            if (drinkIcon != null)
            {
                this.bindTexture(TextureMap.locationItemsTexture);
                Tessellator tessellator = Tessellator.instance;

                double barrelZ = Drinkware.sharedBarrel() ? -.502 : -.45;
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
