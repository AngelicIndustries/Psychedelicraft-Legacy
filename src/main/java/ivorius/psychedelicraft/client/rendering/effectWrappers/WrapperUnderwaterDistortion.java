/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.client.rendering.effectWrappers;

import ivorius.ivtoolkit.rendering.IvDepthBuffer;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.client.rendering.shaders.PSRenderStates;
import ivorius.psychedelicraft.client.rendering.shaders.ShaderHeatDistortions;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;

/**
 * Created by lukas on 26.04.14.
 */
public class WrapperUnderwaterDistortion extends ShaderWrapper<ShaderHeatDistortions>
{
    public ResourceLocation heatDistortionNoiseTexture;

    public WrapperUnderwaterDistortion(String utils)
    {
        super(new ShaderHeatDistortions(Psychedelicraft.logger), getRL("shaderBasic.vert"), getRL("shaderHeatDistortion.frag"), utils);

        heatDistortionNoiseTexture = new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathTextures + "heatDistortionNoise.png");
    }

    private static float waterStrength(DrugProperties properties)
    {
        float water = PSRenderStates.doWaterDistortion && properties.renderer != null
                ? properties.renderer.getCurrentWaterDistortion() : 0;
        float peyote = properties.hasActiveDrugs() ? properties.getDrugValue("Peyote") : 0;
        return Math.max(water, peyote * 0.173f);
    }

    private static float heatStrength(DrugProperties properties)
    {
        return PSRenderStates.doHeatDistortion && properties.renderer != null
                ? properties.renderer.getCurrentHeatDistortion() : 0;
    }

    @Override
    public void setShaderValues(float partialTicks, int ticks, IvDepthBuffer depthBuffer)
    {
        DrugProperties properties = DrugProperties.getDrugProperties(Minecraft.getMinecraft().renderViewEntity);
        shaderInstance.strength = 0;
        shaderInstance.depthTextureIndex = 0;
        if (properties == null)
            return;

        float water = waterStrength(properties);
        shaderInstance.strength = Math.max(water, heatStrength(properties));
        if (shaderInstance.strength > 0)
        {
            if (depthBuffer != null)
                shaderInstance.depthTextureIndex = depthBuffer.getDepthTextureIndex();
            shaderInstance.noiseTextureIndex = PSRenderStates.getTextureIndex(heatDistortionNoiseTexture);
            shaderInstance.wobbleSpeed = water > 0 ? 0.03f : 0.15f;
        }
    }

    @Override
    public void update()
    {
    }

    @Override
    public boolean wantsDepthBuffer(float partialTicks)
    {
        DrugProperties properties = DrugProperties.getDrugProperties(Minecraft.getMinecraft().renderViewEntity);
        return properties != null && (waterStrength(properties) > 0 || heatStrength(properties) > 0);
    }
}
