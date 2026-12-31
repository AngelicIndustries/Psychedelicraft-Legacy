package ivorius.psychedelicraft.client.rendering.shaders;

import ivorius.ivtoolkit.rendering.IvShaderInstance;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.client.rendering.GLStateProxy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

import java.util.Random;

/** Screen-projected zero matter shared by reality rifts and the contents of rift jars. */
public final class ShaderZero
{
    private static final ResourceLocation[] FRAMES = new ResourceLocation[8];

    static
    {
        for (int i = 0; i < FRAMES.length; i++)
            FRAMES[i] = new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathTextures + "zeroScreen" + i + ".png");
    }

    private static IvShaderInstance shader;
    private static int offsetLocation;
    private static int fogLocation;

    private ShaderZero() {}

    public static void allocate()
    {
        deallocate();
        if (!GLContext.getCapabilities().OpenGL21)
            return;

        shader = new IvShaderInstance(Psychedelicraft.logger);
        PSRenderStates.setUpShader(shader, "shaderZero.vert", "shaderZero.frag", null);
        int id = shader.getShaderID();
        if (id <= 0 || GL20.glGetProgrami(id, GL20.GL_LINK_STATUS) == GL11.GL_FALSE)
        {
            deallocate();
            return;
        }
        offsetLocation = GL20.glGetUniformLocation(id, "offset");
        fogLocation = GL20.glGetUniformLocation(id, "fogMode");
    }

    public static void deallocate()
    {
        if (shader != null)
            shader.deleteShader();
        shader = null;
    }

    public static void render(float ticks, float alpha, Runnable draw)
    {
        int frame = MathHelper.floor_double(ticks * 0.5f);
        Random random = new Random(frame);
        float u = random.nextInt(10) * 0.1f;
        float v = random.nextInt(8) * 0.125f;

        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        boolean blend = GLStateProxy.isEnabled(GL11.GL_BLEND);
        int src = GLStateProxy.getBlendSFactor();
        int dst = GLStateProxy.getBlendDFactor();
        int srcAlpha = GLStateProxy.getBlendSFactorA();
        int dstAlpha = GLStateProxy.getBlendDFactorA();
        GL11.glPushAttrib(GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_ENABLE_BIT
                | GL11.GL_LIGHTING_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try
        {
            if (activeTexture != OpenGlHelper.defaultTexUnit)
                OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            Minecraft.getMinecraft().getTextureManager().bindTexture(FRAMES[Math.floorMod(frame, FRAMES.length)]);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            GL11.glColor4f(1, 1, 1, alpha);
            renderProjected(u, v, draw);
        }
        finally
        {
            if (activeTexture != OpenGlHelper.defaultTexUnit)
                OpenGlHelper.setActiveTexture(activeTexture);
            GL11.glPopAttrib();
            // The coremod sees explicit GL switches, but not the changes made by glPopAttrib.
            PSRenderStates.setBlendFunc(src, dst, srcAlpha, dstAlpha);
            PSRenderStates.setEnabled(GL11.GL_BLEND, blend);
        }
    }

    private static void renderProjected(float u, float v, Runnable draw)
    {
        int bound = GLContext.getCapabilities().OpenGL20 ? GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) : 0;
        if (bound != 0 && PSRenderStates.currentShader != null && bound == PSRenderStates.currentShader.getShaderID())
        {
            // Keep world deformation and the depth and shadow passes on their own programs.
            try
            {
                PSRenderStates.setUseScreenTexCoords(true);
                PSRenderStates.setPixelSize(1f / 70f, -1f / 112f);
                GL11.glTexCoord2f(u * 70f, v * 112f);
                draw.run();
            }
            finally
            {
                PSRenderStates.setScreenSizeDefault();
                PSRenderStates.setUseScreenTexCoords(false);
            }
            return;
        }

        if (bound != 0 || shader == null || "Depth".equals(PSRenderStates.currentRenderPass)
                || "Shadows".equals(PSRenderStates.currentRenderPass))
        {
            // An external renderer (e.g. Iris) owns its program and uniforms.
            GL11.glTexCoord2f(u, v);
            draw.run();
            return;
        }

        int id = shader.getShaderID();
        GL20.glUseProgram(id);
        try
        {
            if (GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) == id)
            {
                GL20.glUniform2f(offsetLocation, u, v);
                GL20.glUniform1i(fogLocation, GL11.glIsEnabled(GL11.GL_FOG) ? GL11.glGetInteger(GL11.GL_FOG_MODE) : 0);
            }
            draw.run();
        }
        finally
        {
            if (GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) == id)
                GL20.glUseProgram(0);
        }
    }
}
