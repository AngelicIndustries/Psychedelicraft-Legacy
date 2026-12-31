/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.client.rendering;

import ivorius.ivtoolkit.math.IvMathHelper;
import ivorius.ivtoolkit.rendering.IvOpenGLHelper;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.client.ClientProxy;
import ivorius.psychedelicraft.client.rendering.shaders.PSRenderStates;
import ivorius.psychedelicraft.entities.drugs.Drug;
import ivorius.psychedelicraft.entities.drugs.DrugHallucination;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import ivorius.psychedelicraft.entities.drugs.effects.DrugAlcohol;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;

/**
 * Created by lukas on 17.02.14.
 */
public class DrugRenderer implements IDrugRenderer
{
    private final HeartbeatVignette heartbeat = new HeartbeatVignette();
    private DriftingCamera camera;

    public static void renderOverlay(float alpha, int width, int height, ResourceLocation texture, float x0, float y0, float x1, float y1, int offset)
    {
        renderOverlay(alpha, width, height, texture, x0, y0, x1, y1, offset, 1);
    }

    private static void renderOverlay(float alpha, int width, int height, ResourceLocation texture, float x0, float y0, float x1, float y1, int offset, float brightness)
    {
        GL11.glColor4f(brightness, brightness, brightness, alpha);
        bindTexture(texture);
        Tessellator var8 = Tessellator.instance;
        var8.startDrawingQuads();
        var8.addVertexWithUV(-offset, height + offset, -90.0D, x0, y1);
        var8.addVertexWithUV(width + offset, height + offset, -90.0D, x1, y1);
        var8.addVertexWithUV(width + offset, -offset, -90.0D, x1, y0);
        var8.addVertexWithUV(-offset, -offset, -90.0D, x0, y0);
        var8.draw();
        GL11.glColor3f(1.0F, 1.0F, 1.0F);
    }

    public static void drawPortal(float alpha, int width, int height)
    {
        IIcon icon = Blocks.portal.getIcon(0, 0);
        renderOverlay(alpha, width, height, TextureMap.locationBlocksTexture,
                icon.getMinU(), icon.getMinV(), icon.getMaxU(), icon.getMaxV(), 0);
    }

    // The Forge PORTAL event disappears with the HUD. Draw once after post-processing
    // on the existing 2D projection, before any HUD or menu can be drawn.
    public static void renderAlcoholOverlay(DrugProperties properties, float partialTicks, int width, int height)
    {
        if (ClientProxy.legacyAlcoholVisuals || properties == null || !properties.hasActiveDrugs())
            return;
        float alcohol = properties.getDrugValue("Alcohol");
        if (alcohol <= 0)
            return;

        int unit = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        boolean textured = GLStateProxy.isTextureEnabled(OpenGlHelper.defaultTexUnit);
        boolean blend = GLStateProxy.isEnabled(GL11.GL_BLEND);
        int src = GLStateProxy.getBlendSFactor();
        int dst = GLStateProxy.getBlendDFactor();
        int srcAlpha = GLStateProxy.getBlendSFactorA();
        int dstAlpha = GLStateProxy.getBlendDFactorA();
        GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_ENABLE_BIT
                | GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT);
        try
        {
            if (unit != OpenGlHelper.defaultTexUnit)
                OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            drawPortal(DrugAlcohol.overlayAlpha(alcohol, partialTicks), width, height);
        }
        finally
        {
            if (unit != OpenGlHelper.defaultTexUnit)
                OpenGlHelper.setActiveTexture(unit);
            GL11.glPopAttrib();
            // glPopAttrib restores the driver but does not notify the coremod.
            GLStateProxy.setTextureEnabled(OpenGlHelper.defaultTexUnit, textured);
            GLStateProxy.setEnabled(GL11.GL_BLEND, blend);
            GLStateProxy.glBlendFunc(src, dst, srcAlpha, dstAlpha);
        }
    }

    public static void bindTexture(ResourceLocation resourceLocation)
    {
        Minecraft.getMinecraft().getTextureManager().bindTexture(resourceLocation);
    }
    
    public ResourceLocation hurtOverlay;

    public float experiencedHealth = 5F;

    public int timeScreenWet;
    public boolean wasInWater;
    public boolean wasInRain;

    public float currentHeat;

    public EffectLensFlare effectLensFlare;

    public DrugRenderer()
    {
        hurtOverlay = new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathTextures + "hurtOverlay.png");

        effectLensFlare = new EffectLensFlare();
        effectLensFlare.sunFlareSizes = new float[]{0.15f, 0.24f, 0.12f, 0.036f, 0.06f, 0.048f, 0.006f, 0.012f, 0.5f, 0.09f, 0.036f, 0.09f, 0.06f, 0.05f, 0.6f};
        effectLensFlare.sunFlareInfluences = new float[]{-1.3f, -2.0f, 0.2f, 0.4f, 0.25f, -0.25f, -0.7f, -1.0f, 1.0f, 1.4f, -1.31f, -1.2f, -1.5f, -1.55f, -3.0f};
        effectLensFlare.sunBlindnessTexture = new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathTextures + "sunBlindness.png");
        effectLensFlare.sunFlareTextures = new ResourceLocation[effectLensFlare.sunFlareSizes.length];
        for (int i = 0; i < effectLensFlare.sunFlareTextures.length; i++)
        {
            effectLensFlare.sunFlareTextures[i] = new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathTextures + "flare" + i + ".png");
        }
    }

    @Override
    public void update(DrugProperties drugProperties, EntityLivingBase entity)
    {
        float intensity = 0;
        if (entity == Minecraft.getMinecraft().renderViewEntity && drugProperties.hasActiveDrugs())
        {
            for (Drug drug : drugProperties.getAllDrugs())
                intensity += drug.weightlessness();
        }
        if (intensity > 0)
        {
            if (camera == null)
                camera = new DriftingCamera();
            camera.tick(Math.min(intensity, 1), drugProperties.ticksExisted, entity.ticksExisted, entity.motionX, entity.motionZ);
        }
        else
            camera = null;

        if (DrugProperties.hurtOverlayEnabled)
        {
            float pain = 1;
            if (drugProperties.heartbeatThisTick)
            {
                for (Drug drug : drugProperties.getAllDrugs())
                    pain *= drug.painMultiplier();
            }
            heartbeat.tick(drugProperties.heartbeatThisTick, pain);
            experiencedHealth = IvMathHelper.nearValue(experiencedHealth, entity.getHealth(), 0.01f, 0.01f);
        }

        if (PSRenderStates.sunFlareIntensity > 0.0f)
        {
            effectLensFlare.updateLensFlares();
        }

        if (DrugProperties.waterOverlayEnabled || PSRenderStates.doWaterDistortion || PSRenderStates.doHeatDistortion)
        {
            Block bID = ActiveRenderInfo.getBlockAtEntityViewpoint(entity.worldObj, entity, 1.0F);
            wasInWater = bID.getMaterial() == Material.water;
            //wasInRain = player.worldObj.getRainStrength(1.0f) > 0.0f && player.worldObj.getPrecipitationHeight(MathHelper.floor_double(player.posX), MathHelper.floor_double(player.posY)) <= player.posY; //Client can't handle rain

            if (DrugProperties.waterOverlayEnabled)
            {
                timeScreenWet--;

                if (wasInWater)
                {
                    timeScreenWet += 20;
                }
                if (wasInRain)
                {
                    timeScreenWet += 4;
                }

                timeScreenWet = MathHelper.clamp_int(timeScreenWet, 0, 100);
            }
        }
        else
        {
            wasInWater = false;
        }

        if (PSRenderStates.doHeatDistortion)
        {
            int playerX = MathHelper.floor_double(entity.posX);
            int playerY = MathHelper.floor_double(entity.posY);
            int playerZ = MathHelper.floor_double(entity.posZ);
            float newHeat = entity.worldObj.getBiomeGenForCoordsBody(playerX, playerZ).getFloatTemperature(playerX, playerY, playerZ);

            this.currentHeat = IvMathHelper.nearValue(currentHeat, newHeat, 0.01f, 0.01f);
        }
    }

    public static boolean isDetached()
    {
        DrugProperties properties = DrugProperties.getDrugProperties(Minecraft.getMinecraft().renderViewEntity);
        if (properties == null || !properties.hasActiveDrugs() || !(properties.renderer instanceof DrugRenderer))
            return false;
        DriftingCamera camera = ((DrugRenderer) properties.renderer).camera;
        return camera != null && camera.isDetached();
    }

    @ParametersAreNonnullByDefault
    @Override
    public void distortScreen(float partialTicks, EntityLivingBase entity, int rendererUpdateCount, DrugProperties drugProperties)
    {
        if (!drugProperties.hasActiveDrugs())
            return;

        if (camera != null)
            camera.apply(entity, partialTicks);

        float wobblyness = 0.0f;
        for (Drug drug : drugProperties.getAllDrugs())
            wobblyness += drug.viewWobblyness();

        if (wobblyness > 0.0F)
        {
            if (wobblyness > 1.0F)
                wobblyness = 1.0F;

            float f4 = 5F / (wobblyness * wobblyness + 5F) - wobblyness * 0.04F;
            f4 *= f4;

            float sin1 = MathHelper.sin(((rendererUpdateCount + partialTicks) / 150 * (float) Math.PI));
            float sin2 = MathHelper.sin(((rendererUpdateCount + partialTicks) / 170 * (float) Math.PI));
            float sin3 = MathHelper.sin(((rendererUpdateCount + partialTicks) / 190 * (float) Math.PI));

            float angle = (rendererUpdateCount + partialTicks) * 3F;
            boolean separateAxes = !ClientProxy.legacyAlcoholVisuals && drugProperties.getDrugValue("Alcohol") > 0;
            if (separateAxes)
            {
                // Match upstream's rotateXYZ(0, angle, angle) and its inverse.
                GL11.glRotatef(angle, 0, 1, 0);
                GL11.glRotatef(angle, 0, 0, 1);
            }
            else
                GL11.glRotatef(angle, 0, 1, 1);
            GL11.glScalef(1.0F / (f4 + (wobblyness * sin1) / 2), 1.0F / (f4 + (wobblyness * sin2) / 2), 1.0F / (f4 + (wobblyness * sin3) / 2));
            if (separateAxes)
            {
                GL11.glRotatef(-angle, 0, 0, 1);
                GL11.glRotatef(-angle, 0, 1, 0);
            }
            else
                GL11.glRotatef(-angle, 0, 1, 1);
        }

        float shiftX = DrugEffectInterpreter.getCameraShiftX(drugProperties, (float) rendererUpdateCount + partialTicks);
        float shiftY = DrugEffectInterpreter.getCameraShiftY(drugProperties, (float) rendererUpdateCount + partialTicks);
        if (shiftX != 0.0f || shiftY != 0.0f)
            GL11.glTranslatef(shiftX, shiftY, 0.0f);
    }

    public void renderOverlaysBeforeShaders(float partialTicks, EntityLivingBase entity, int updateCounter, int width, int height, DrugProperties drugProperties)
    {
        effectLensFlare.sunFlareIntensity = PSRenderStates.sunFlareIntensity;

        if (effectLensFlare.shouldApply(updateCounter + partialTicks))
        {
            IvOpenGLHelper.setUpOpenGLStandard2D(width, height);
            effectLensFlare.renderLensFlares(width, height, partialTicks);
        }
    }

    @Override
    public void renderOverlaysAfterShaders(float partialTicks, EntityLivingBase entity, int updateCounter, int width, int height, DrugProperties drugProperties)
    {
        float cardiacArrest = drugProperties.getCardiacArrestProgress();
        float opacity = DrugProperties.hurtOverlayEnabled
                ? heartbeat.alpha(partialTicks, entity.hurtTime, entity.maxHurtTime, experiencedHealth, cardiacArrest) : 0;
        boolean drawHurt = opacity > 0;
        if (!drawHurt && !drugProperties.hasActiveDrugs() && !drugProperties.hasChanges)
            return;

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);

        for (Drug drug : drugProperties.getAllDrugs())
            drug.drawOverlays(partialTicks, entity, updateCounter, width, height, drugProperties);

        if (drawHurt)
        {
            renderOverlay(opacity, width, height, hurtOverlay, 0, 0, 1, 1, (int) ((1 - opacity) * 40), 1 - cardiacArrest);
        }

        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
    }

    @Override
    public void renderAllHallucinations(float par1, DrugProperties drugProperties)
    {
        List<DrugHallucination> entities = drugProperties.hallucinationManager.entities;
        if (entities.isEmpty())
            return;

        float alpha = MathHelper.clamp_float(drugProperties.hallucinationManager.getHallucinationStrength(drugProperties, par1) * 15.0f, 0.0f, 1.0f);
        for (int i = 0, n = entities.size(); i < n; i++)
        {
            DrugHallucination effect = entities.get(i);
            effect.render(par1, effect.forced ? 1 : alpha);
        }
    }

    @Override
    public float getCurrentHeatDistortion()
    {
        if (wasInWater)
            return 0.0f;

        return IvMathHelper.clamp(0.0f, ((currentHeat - 1.0f) * 0.0015f), 0.01f);
    }

    @Override
    public float getCurrentWaterDistortion()
    {
        return wasInWater ? 0.025f : 0.0f;
    }

    @Override
    public float getCurrentWaterScreenDistortion()
    {
        if (timeScreenWet > 0 && !wasInWater)
        {
            float p = timeScreenWet / 80f;
            if (p > 1.0F)
            {
                p = 1.0F;
            }

            return p;
        }

        return 0.0f;
    }
}
