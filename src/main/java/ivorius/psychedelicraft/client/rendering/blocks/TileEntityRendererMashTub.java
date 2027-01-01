/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.client.rendering.blocks;

import ivorius.ivtoolkit.blocks.IvMultiBlockRenderHelper;
import ivorius.ivtoolkit.math.IvMathHelper;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.blocks.TileEntityMashTub;
import ivorius.psychedelicraft.client.rendering.FluidBoxRenderer;
import ivorius.psychedelicraft.client.rendering.ItemRendererModelCustom;
import ivorius.psychedelicraft.items.Drinkware;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.AdvancedModelLoader;
import net.minecraftforge.client.model.IModelCustom;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;
import org.lwjgl.opengl.GL11;

public class TileEntityRendererMashTub extends TileEntitySpecialRenderer
{
    public static IModelCustom modelWoodenVat = AdvancedModelLoader.loadModel(new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathModels + "woodenVat.obj"));
    public static ResourceLocation textureMashTub = new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathTextures + "woodenVat.png");

    public static final float MODEL_SIZE = 15.0f / 16.0f;
    public static final float MODEL_BORDER_WIDTH = 1.0f / 16.0f;
    public static final float MODEL_HEIGHT = 12.0f / 16.0f;
    private static final float LIQUID_HEIGHT = MODEL_HEIGHT - MODEL_BORDER_WIDTH - 1.0f / 16.0f;

    private IModelCustom model;
    private ResourceLocation texture;

    public TileEntityRendererMashTub()
    {
        model = modelWoodenVat;
        texture = textureMashTub;
    }

    @Override
    public void renderTileEntityAt(TileEntity tileentity, double d, double d1, double d2, float f)
    {
        renderTileEntityMashTub((TileEntityMashTub) tileentity, d, d1, d2, f);
    }

    /** The vat's liquid, filled to the given share, on a floor at {@code floorY}. */
    private static void renderLiquid(FluidStack fluidStack, float fill, float floorY, float radius, float depth)
    {
        float fluidHeight = depth * IvMathHelper.clamp(0.0f, fill, 1.0f);

        FluidBoxRenderer fluidBoxRenderer = new FluidBoxRenderer(1.0f);
        fluidBoxRenderer.prepare(fluidStack);

        fluidBoxRenderer.renderFluid(-radius, floorY, -radius, radius * 2, fluidHeight, radius * 2, ForgeDirection.UP);

        fluidBoxRenderer.cleanUp();
    }

    /** The vat as an item: the model, and the liquid in it as the placed vat shows it. */
    public static class ItemModel implements ItemRendererModelCustom.ItemModelRenderer
    {
        @Override
        public void render(ItemStack stack)
        {
            boolean small = Drinkware.sharedBarrel();
            if (small) Cooperage.vat();
            else modelWoodenVat.renderAll();

            if (stack.getItem() instanceof IFluidContainerItem)
            {
                IFluidContainerItem container = (IFluidContainerItem) stack.getItem();
                FluidStack fluidStack = container.getFluid(stack);
                // The item draws the model without the placed vat's half-block drop, so its floor is one border up.
                if (fluidStack != null && fluidStack.amount > 0)
                    renderLiquid(fluidStack, (float) fluidStack.amount / (float) container.getCapacity(stack), MODEL_BORDER_WIDTH,
                            small ? Cooperage.RADIUS : MODEL_SIZE, small ? Cooperage.DEPTH : LIQUID_HEIGHT);
            }
        }
    }

    public void renderTileEntityMashTub(TileEntityMashTub tileEntity, double x, double y, double z, float partialTicks)
    {
        if (tileEntity.isParent())
        {
            GL11.glPushMatrix();
            IvMultiBlockRenderHelper.transformFor(tileEntity, x, y, z);
            GL11.glTranslated(0.0f, 0.002f, 0.0f);

            GL11.glPushMatrix();
            GL11.glRotatef(180.0f, 0.0f, 1.0f, 0.0f);
            GL11.glTranslatef(0f, -.5f, 0f);
            GL11.glColor3f(1.0f, 1.0f, 1.0f);
            this.bindTexture(texture);
            boolean small = tileEntity.singleBlock();
            float radius = small ? Cooperage.RADIUS : MODEL_SIZE;
            float depth = small ? Cooperage.DEPTH : LIQUID_HEIGHT;
            if (small) Cooperage.vat();
            else model.renderAll();
            GL11.glPopMatrix();

            FluidStack fluidStack = tileEntity.tank.getFluid();
            if (fluidStack != null)
            {
                float fill = (float) fluidStack.amount / tileEntity.tank.getCapacity();
                float floor = -.5f + MODEL_BORDER_WIDTH;
                renderLiquid(fluidStack, fill, floor, radius, depth);
                if (tileEntity.hasSolids())
                    renderSolids(tileEntity, floor + depth * fill + 0.01f, partialTicks);
            }
            else if (tileEntity.solidContents != null && tileEntity.solidContents.getItem() instanceof ItemBlock)
            {
                FluidBoxRenderer fluidBoxRenderer = new FluidBoxRenderer(1.0f);
                fluidBoxRenderer.prepare(tileEntity.solidContents);

                fluidBoxRenderer.renderFluid(-radius, -.5f + MODEL_BORDER_WIDTH, -radius, radius * 2, depth, radius * 2, ForgeDirection.UP);

                fluidBoxRenderer.cleanUp();
            }

            GL11.glPopMatrix();
        }
    }

    private void renderSolids(TileEntityMashTub vat, float surface, float partialTicks)
    {
        GL11.glPushMatrix();
        GL11.glTranslatef(0, surface, 0);
        if (vat.singleBlock()) GL11.glScalef(.48f, 1, .48f);
        if (vat.isMashing())
            GL11.glRotatef((vat.getMashTime() + partialTicks) * 3, 0, 1, 0);

        if (vat.solidContents != null)
            drawFloatingItem(vat.solidContents, 0, 0, 0.55f);

        int slot = 0;
        for (ItemStack stack : vat.getIngredients())
        {
            for (int i = 0; i < stack.stackSize && slot < 8; i++, slot++)
            {
                // Alternate the two rings so the eight ingredients remain distinct.
                GL11.glRotatef(135, 0, 1, 0);
                drawFloatingItem(stack, 0, slot % 2 == 0 ? 0.43f : 0.62f, 0.36f);
            }
        }
        GL11.glPopMatrix();
    }

    private void drawFloatingItem(ItemStack stack, float x, float z, float size)
    {
        IIcon icon = stack.getIconIndex();
        if (icon == null)
            return;
        bindTexture(stack.getItemSpriteNumber() == 0 ? TextureMap.locationBlocksTexture : TextureMap.locationItemsTexture);
        GL11.glColor3f(1, 1, 1);
        Tessellator.instance.startDrawingQuads();
        FluidBoxRenderer.renderFluid(x - size / 2, 0, z - size / 2, size, 0, size,
                icon.getMinU(), icon.getMaxU(), icon.getMinV(), icon.getMaxV(), ForgeDirection.UP);
        Tessellator.instance.draw();
    }
}
