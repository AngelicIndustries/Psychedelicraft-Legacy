/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.client.rendering.shaders;

import com.google.common.base.Charsets;
import cpw.mods.fml.common.Loader;
import ivorius.ivtoolkit.rendering.*;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.client.rendering.EntityFakeSun;
import ivorius.psychedelicraft.client.rendering.GLStateProxy;
import ivorius.psychedelicraft.client.rendering.PSAccessHelperClient;
import ivorius.psychedelicraft.client.rendering.PsycheShadowHelper;
import ivorius.psychedelicraft.client.rendering.effectWrappers.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PSRenderStates
{
    private static boolean angelica;
    private static IvDepthBuffer sceneDepth;
    public static boolean usedLegacyWorldShader;
    public static ShaderWorld currentShader;
    public static ShaderMain shaderInstance;
    public static ShaderMainDepth shaderInstanceDepth;
    public static ShaderShadows shaderInstanceShadows;

    public static List<EffectWrapper> effectWrappers = new ArrayList<>();

    public static IvOpenGLTexturePingPong realtimePingPong;

    public static IvDepthBuffer depthBuffer;
    public static boolean didDepthPass = false;

    public static boolean disableDepthBuffer = false;
    public static boolean bypassPingPongBuffer = false;
    public static boolean shader3DEnabled = true;
    public static boolean shader2DEnabled = true;
    public static boolean doShadows = false;
    public static boolean doHeatDistortion = false;
    public static boolean doWaterDistortion = false;
    public static boolean doMotionBlur = false;

    public static float sunFlareIntensity;
    public static int shadowPixelsPerChunk = 256;

    public static String currentRenderPass;
    public static float currentRenderPassTicks;

    public static boolean renderFakeSkybox = true;

    public static void preRender(float ticks)
    {
        didDepthPass = false;
        sceneDepth = null;
        usedLegacyWorldShader = false;
    }

    public static void captureView(float partialTicks)
    {
        if (isWorldShaderBound())
            currentShader.captureView();
        if (angelica && shader3DEnabled && "Default".equals(currentRenderPass))
            AngelicaWorld.capture(Minecraft.getMinecraft().renderViewEntity, partialTicks);
    }

    public static void setSky(boolean sky)
    {
        if (isWorldShaderBound())
            currentShader.setSky(sky);
        if (angelica)
            AngelicaWorld.setSky(sky);
    }

    public static void setClouds(boolean clouds)
    {
        if (isWorldShaderBound())
            GL20.glUniform1i(GL20.glGetUniformLocation(currentShader.getShaderID(), "psClouds"), clouds ? 1 : 0);
        if (angelica)
            AngelicaWorld.setClouds(clouds);
    }

    public static void finishGeometry(float partialTicks)
    {
        if (!angelica || !"Default".equals(currentRenderPass))
            return;
        AngelicaWorld.finish();
        if (disableDepthBuffer || !shader2DEnabled)
            return;
        for (EffectWrapper wrapper : effectWrappers)
        {
            if (wrapper.wantsDepthBuffer(partialTicks))
            {
                sceneDepth = SceneDepth.capture();
                break;
            }
        }
    }

    public static void preRender3D(float ticks)
    {

    }

    private static final List<String> DEFAULT_PASSES = Collections.singletonList("Default");

    public static List<String> getRenderPasses(float partialTicks)
    {
        if (angelica || !shader3DEnabled)
            return DEFAULT_PASSES;
        boolean addDepth = false;
        if (shader2DEnabled && !disableDepthBuffer && depthBuffer.isAllocated() && shaderInstanceDepth.getShaderID() > 0)
        {
            for (int i = 0, n = effectWrappers.size(); i < n; i++)
            {
                if (effectWrappers.get(i).wantsDepthBuffer(partialTicks))
                {
                    addDepth = true;
                    break;
                }
            }
        }

        boolean addShadows = doShadows && shaderInstanceShadows.depthBuffer.isAllocated() && shaderInstanceShadows.getShaderID() > 0;

        if (!addDepth && !addShadows)
            return DEFAULT_PASSES;

        List<String> passes = new ArrayList<>(3);
        passes.add("Default");
        if (addDepth)
            passes.add("Depth");
        if (addShadows)
            passes.add("Shadows");

        return passes;
    }

    public static boolean startRenderPass(String pass, float partialTicks, float ticks)
    {
        Minecraft mc = Minecraft.getMinecraft();

        if (currentRenderPass != null)
            endRenderPass();

        currentRenderPass = pass;
        currentRenderPassTicks = ticks;

        switch (pass)
        {
            case "Default":
                shaderInstance.shouldDoShadows = doShadows;
                shaderInstance.shadowDepthTextureIndex = shaderInstanceShadows.depthBuffer.getDepthTextureIndex();

                usedLegacyWorldShader = !angelica && useShader(partialTicks, ticks, shaderInstance);
                return usedLegacyWorldShader;
            case "Depth":
                depthBuffer.setParentFB(getMCFBO());
                depthBuffer.setSize(mc.displayWidth, mc.displayHeight);
                depthBuffer.bind();

                return useShader(partialTicks, ticks, shaderInstanceDepth);
            case "Shadows":
                Minecraft.getMinecraft().renderViewEntity = new EntityFakeSun(mc.renderViewEntity);
                return useShader(partialTicks, ticks, shaderInstanceShadows);
        }

        return true;
    }

    public static void endRenderPass()
    {
        if (currentRenderPass == null)
            return;
        switch (currentRenderPass)
        {
            case "Default":
                if (angelica)
                    AngelicaWorld.finish();
                break;
            case "Depth":
                didDepthPass = shaderInstanceDepth.isShaderActive();
                depthBuffer.unbind();
                break;
            case "Shadows":
                Minecraft mc = Minecraft.getMinecraft();
                if (mc.renderViewEntity instanceof EntityFakeSun)
                    mc.renderViewEntity = ((EntityFakeSun) mc.renderViewEntity).prevViewEntity;
                break;
        }

        if (currentShader != null)
        {
            currentShader.deactivate();
            currentShader = null;
        }

        //IvOpenGLHelper.checkGLError(Psychedelicraft.logger, "Post render pass '" + currentRenderPass + "'");
        currentRenderPass = null;
    }

    public static boolean setupCameraTransform()
    {
        if ("Shadows".equals(currentRenderPass)/* || (Minecraft.getMinecraft().ingameGUI.getUpdateCounter() % 100 > 2)*/)
        {
            PsycheShadowHelper.setupSunGLTransform();

            return true;
        }

        return false;
    }

    public static void setShader3DEnabled(boolean enabled)
    {
        shader3DEnabled = enabled;
    }

    public static void setShader2DEnabled(boolean enabled)
    {
        shader2DEnabled = enabled;
    }

    public static void allocate()
    {
        //IvOpenGLHelper.checkGLError(Psychedelicraft.logger, "Pre-Allocation");

        Minecraft mc = Minecraft.getMinecraft();
        deallocate();

        angelica = Loader.isModLoaded("angelica");
        String utils = null;

        try (InputStream stream = mc.getResourceManager().getResource(new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathShaders + "shaderUtils.frag")).getInputStream())
        {
            utils = IOUtils.toString(stream, Charsets.UTF_8);
        }
        catch (Exception ex)
        {
            Psychedelicraft.logger.error("Could not load shader utils!", ex);
        }

        shaderInstance = new ShaderMain(Psychedelicraft.logger);
        if (!angelica)
            setUpShader(shaderInstance, "shader3D.vert", "shader3D.frag", utils);

        shaderInstanceDepth = new ShaderMainDepth(Psychedelicraft.logger);
        if (!angelica && !disableDepthBuffer)
            setUpShader(shaderInstanceDepth, "shader3D.vert", "shader3DDepth.frag", utils);

        shaderInstanceShadows = new ShaderShadows(Psychedelicraft.logger);
        if (doShadows && !angelica)
            setUpShader(shaderInstanceShadows, "shader3D.vert", "shader3DDepth.frag", utils);

        //IvOpenGLHelper.checkGLError(Psychedelicraft.logger, "Allocation-Shaders");

        // Add order = Application order!
        ShaderZero.allocate();
        effectWrappers.add(new WrapperUnderwaterDistortion(utils));
        effectWrappers.add(new WrapperWaterOverlay(utils));
        effectWrappers.add(new WrapperSimpleEffects(utils));
        effectWrappers.add(new WrapperMotionBlur());
        effectWrappers.add(new WrapperBlur(utils));
        effectWrappers.add(new WrapperDoF(utils));
        effectWrappers.add(new WrapperRadialBlur(utils));
        effectWrappers.add(new WrapperBloom(utils));
        effectWrappers.add(new WrapperColorBloom(utils));
        effectWrappers.add(new WrapperDoubleVision(utils));
        effectWrappers.add(new WrapperBlurNoise(utils));
        effectWrappers.add(new WrapperDigital(utils));

        for (EffectWrapper effectWrapper : effectWrappers)
            effectWrapper.alloc();

        //IvOpenGLHelper.checkGLError(Psychedelicraft.logger, "Allocation-Effects");

        setUpRealtimeCacheTexture();
        depthBuffer = new IvDepthBuffer(mc.displayWidth, mc.displayHeight, Psychedelicraft.logger);
        if (!angelica && !disableDepthBuffer)
            depthBuffer.allocate();

        //IvOpenGLHelper.checkGLError(Psychedelicraft.logger, "Allocation");
    }

    public static void setUpShader(IvShaderInstance shader, String vertexFile, String fragmentFile, String utils)
    {
        if ("shader3D.vert".equals(vertexFile))
        {
            WorldEffects.setup(shader, vertexFile, fragmentFile, utils);
            return;
        }
        IvShaderInstanceMC.trySettingUpShader(shader, new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathShaders + vertexFile), new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathShaders + fragmentFile), utils);
    }

    public static void setUpRealtimeCacheTexture()
    {
        deleteRealtimeCacheTexture();

        realtimePingPong = new IvOpenGLTexturePingPong(Psychedelicraft.logger);
        realtimePingPong.setScreenSize(Minecraft.getMinecraft().displayWidth, Minecraft.getMinecraft().displayHeight);
        realtimePingPong.initialize(!bypassPingPongBuffer);
    }

    public static void update()
    {
        if (Minecraft.getMinecraft().theWorld != null)
        {
            for (EffectWrapper effectWrapper : effectWrappers)
                effectWrapper.update();
        }
    }

    public static boolean useShader(float partialTicks, float ticks, ShaderWorld shader)
    {
        currentShader = null;

        if (shader != null && shader3DEnabled)
        {
            if (shader.isShaderActive())
                return true;

            if (shader.activate(partialTicks, ticks))
            {
                currentShader = shader;
                return true;
            }
        }

        return false;
    }

    public static void preRenderSky(float partialTicks)
    {
        if (renderFakeSkybox && !angelica && isWorldShaderBound())
        {
            setSky(true);
            setForceColorSafeMode(true);
            float boxSize = Minecraft.getMinecraft().gameSettings.renderDistanceChunks * 16 * 0.75f;
            float[] fogColor = PSAccessHelperClient.getFogColor();

            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glColor3f(fogColor[0], fogColor[1], fogColor[2]);
            Tessellator.instance.startDrawingQuads();
            IvRenderHelper.renderCuboid(Tessellator.instance, -boxSize, -boxSize, -boxSize, 1.0f);
            Tessellator.instance.draw();
            GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            setForceColorSafeMode(false);
            setSky(false);
        }
    }

    private static boolean isWorldShaderBound()
    {
        // Another renderer may have selected its own program since our world pass began.
        return currentShader != null && currentShader.getShaderID() > 0
                && GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) == currentShader.getShaderID();
    }

    public static void setEnabled(int cap, boolean enabled)
    {
        if (cap == GL11.GL_TEXTURE_2D)
            setTexture2DEnabled(GLStateProxy.getActiveTextureUnit(), enabled);
        else
        {
            GLStateProxy.setEnabled(cap, enabled);

            if (isWorldShaderBound())
            {
                switch (cap)
                {
                    case GL11.GL_FOG:
                        currentShader.setFogEnabled(enabled);
                        break;
                    case GL11.GL_BLEND:
                        currentShader.setBlendModeEnabled(enabled);
                        break;
                }
            }
        }
    }

    public static void setTexture2DEnabled(int textureUnit, boolean enabled)
    {
        GLStateProxy.setTextureEnabled(textureUnit, enabled);

        if (textureUnit == OpenGlHelper.defaultTexUnit && isWorldShaderBound())
            currentShader.setTexture2DEnabled(enabled);

        if (textureUnit == OpenGlHelper.lightmapTexUnit && isWorldShaderBound())
            currentShader.setLightmapEnabled(enabled);
    }

    public static void setBlendFunc(int sFactor, int dFactor, int sFactorAlpha, int dFactorAlpha)
    {
        GLStateProxy.glBlendFunc(sFactor, dFactor, sFactorAlpha, dFactorAlpha);
        if (isWorldShaderBound())
            currentShader.setBlendFunc(sFactor, dFactor, sFactorAlpha, dFactorAlpha);
    }

    public static void setOverrideColor(float... color)
    {
        if (color != null && color.length != 4)
            throw new IllegalArgumentException("Color must be a length-4 float array");

        if (isWorldShaderBound())
            currentShader.setOverrideColor(color);
    }

    public static void setGLLightEnabled(boolean enabled)
    {
        if (isWorldShaderBound())
            currentShader.setGLLightEnabled(enabled);
    }

    public static void setGLLight(int number, float x, float y, float z, float strength, float specular)
    {
        if (isWorldShaderBound())
            currentShader.setGLLight(number, x, y, z, strength, specular);
    }

    public static void setGLLightAmbient(float strength)
    {
        if (isWorldShaderBound())
            currentShader.setGLLightAmbient(strength);
    }

    public static void setFogMode(int mode)
    {
        if (isWorldShaderBound())
            currentShader.setFogMode(mode);
    }

    public static void setDepthMultiplier(float depthMultiplier)
    {
        if (isWorldShaderBound())
            currentShader.setDepthMultiplier(depthMultiplier);
    }

    public static void setUseScreenTexCoords(boolean enabled)
    {
        if (isWorldShaderBound())
            currentShader.setUseScreenTexCoords(enabled);
    }

    public static void setScreenSizeDefault()
    {
        Minecraft mc = Minecraft.getMinecraft();
        setScreenSize(mc.displayWidth, mc.displayHeight);
    }

    public static void setScreenSize(float screenWidth, float screenHeight)
    {
        setPixelSize(1.0f / screenWidth, 1.0f / screenHeight);
    }

    public static void setPixelSize(float pixelWidth, float pixelHeight)
    {
        if (isWorldShaderBound())
            currentShader.setPixelSize(pixelWidth, pixelHeight);
    }

    public static void setForceColorSafeMode(boolean enable)
    {
        if (isWorldShaderBound())
            currentShader.setForceColorSafeMode(enable);
    }

    public static void setProjectShadows(boolean projectShadows)
    {
        if (isWorldShaderBound())
            currentShader.setProjectShadows(projectShadows);
    }

    public static int getCurrentAllowedGLDataMask()
    {
        if ("Depth".equals(currentRenderPass))
            return GL11.GL_DEPTH_BUFFER_BIT;
        else if ("Shadows".equals(currentRenderPass))
            return GL11.GL_DEPTH_BUFFER_BIT;

        return ~0;
    }

    public static int getMCFBO()
    {
        Minecraft mc = Minecraft.getMinecraft();
        Framebuffer framebuffer = mc.getFramebuffer();

        return (OpenGlHelper.isFramebufferEnabled() && framebuffer != null && framebuffer.framebufferObject >= 0) ? framebuffer.framebufferObject : 0;
    }

    public static void postRender(float ticks, float partialTicks)
    {
        apply2DShaders(ticks, partialTicks);
    }

    public static void apply2DShaders(float ticks, float partialTicks)
    {
        Minecraft mc = Minecraft.getMinecraft();

        int screenWidth = mc.displayWidth;
        int screenHeight = mc.displayHeight;

        IvOpenGLHelper.setUpOpenGLStandard2D(screenWidth, screenHeight);
        GL11.glColor3f(1.0f, 1.0f, 1.0f);

        realtimePingPong.setParentFrameBuffer(getMCFBO());
        realtimePingPong.preTick(screenWidth, screenHeight);

        IvDepthBuffer activeDepth = didDepthPass ? depthBuffer : sceneDepth;
        for (int i = 0, n = effectWrappers.size(); i < n; i++)
            effectWrappers.get(i).apply(partialTicks, realtimePingPong, activeDepth);

        realtimePingPong.postTick();

        //IvOpenGLHelper.checkGLError(Psychedelicraft.logger, "2D Shaders");
    }

    public static int getTextureIndex(ResourceLocation loc)
    {
        TextureManager tm = Minecraft.getMinecraft().renderEngine;
        tm.bindTexture(loc); // Allocate texture. MOJANG!
        ITextureObject texture = tm.getTexture(loc);
        return texture.getGlTextureId();
    }

    public static void delete3DShaders()
    {
        if (shaderInstance != null)
            shaderInstance.deleteShader();
        shaderInstance = null;

        if (shaderInstanceDepth != null)
            shaderInstanceDepth.deleteShader();
        shaderInstanceDepth = null;

        if (shaderInstanceShadows != null)
        {
            shaderInstanceShadows.deleteShader();
            shaderInstanceShadows.depthBuffer.deallocate();
        }
        shaderInstanceShadows = null;
    }

    public static void deleteRealtimeCacheTexture()
    {
        if (realtimePingPong != null)
            realtimePingPong.destroy();
        realtimePingPong = null;
    }

    public static void deallocate()
    {
        if (currentShader != null)
            currentShader.deactivate();
        currentShader = null;
        currentRenderPass = null;
        didDepthPass = false;
        ShaderZero.deallocate();
        SceneDepth.release();
        sceneDepth = null;
        delete3DShaders();
        deleteRealtimeCacheTexture();

        for (EffectWrapper effectWrapper : effectWrappers)
            effectWrapper.dealloc();
        effectWrappers.clear();

        if (depthBuffer != null)
            depthBuffer.deallocate();
        depthBuffer = null;
    }

    public static void outputShaderInfo()
    {
        Psychedelicraft.logger.info("Graphics card info: ");
        IvShaderInstance.outputShaderInfo(Psychedelicraft.logger);
    }
}
