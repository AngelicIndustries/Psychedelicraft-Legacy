package ivorius.psychedelicraft.client.rendering.shaders;

import ivorius.ivtoolkit.rendering.IvDepthBuffer;
import ivorius.psychedelicraft.Psychedelicraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GLContext;

import java.nio.FloatBuffer;

/** A texture-only depth snapshot for the existing IvToolkit screen effects. */
public final class SceneDepth extends IvDepthBuffer
{
    private static final FloatBuffer PROJECTION = BufferUtils.createFloatBuffer(16);
    private static SceneDepth snapshot;

    private int texture;
    private float near;
    private float far;

    private SceneDepth(int width, int height)
    {
        super(width, height, Psychedelicraft.logger);
    }

    /** Called during RenderWorldLast, before vanilla clears depth for the hand. */
    public static IvDepthBuffer capture()
    {
        Minecraft mc = Minecraft.getMinecraft();
        int width = mc.displayWidth;
        int height = mc.displayHeight;
        if (width <= 0 || height <= 0)
            return null;

        // Iris has returned to the main framebuffer here. Leave foreign targets alone.
        if (GLContext.getCapabilities().OpenGL30 || GLContext.getCapabilities().GL_ARB_framebuffer_object)
        {
            int main = PSRenderStates.getMCFBO();
            if (GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) != main
                    || GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING) != main)
                return null;
        }
        if (GL11.glGetInteger(GL11.GL_DEPTH_BITS) == 0 || GL11.glGetInteger(GL13.GL_SAMPLE_BUFFERS) != 0)
            return null;

        if (snapshot == null || snapshot.getTextureWidth() != width || snapshot.getTextureHeight() != height)
        {
            release();
            snapshot = new SceneDepth(width, height);
        }

        // Cloud renderers can extend the projection beyond vanilla's two render distances.
        PROJECTION.clear();
        GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, PROJECTION);
        float near = PROJECTION.get(14) / (PROJECTION.get(10) - 1.0f);
        float far = PROJECTION.get(14) / (PROJECTION.get(10) + 1.0f);
        if (!(near > 0.0f && far > near && Float.isFinite(far)))
            return null;
        snapshot.near = near;
        snapshot.far = far;

        int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try
        {
            if (!snapshot.isAllocated())
            {
                snapshot.texture = GL11.glGenTextures();
                if (snapshot.texture == 0)
                    return null;
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, snapshot.texture);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
                GL11.glCopyTexImage2D(GL11.GL_TEXTURE_2D, 0, GL14.GL_DEPTH_COMPONENT24, 0, 0, width, height, 0);
            }
            else
            {
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, snapshot.texture);
                GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
            }
            return snapshot;
        }
        finally
        {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previous);
        }
    }

    public static float nearPlane(IvDepthBuffer buffer)
    {
        return buffer instanceof SceneDepth ? ((SceneDepth) buffer).near : 0.05f;
    }

    public static float farPlane(IvDepthBuffer buffer)
    {
        return buffer instanceof SceneDepth ? ((SceneDepth) buffer).far
                : Minecraft.getMinecraft().gameSettings.renderDistanceChunks * 32.0f;
    }

    /** Units 2 and 3 hold the depth and optional noise or text textures during one pass. */
    static final class Samplers implements AutoCloseable
    {
        private final int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        private final int previousDepth;
        private final int previousAux;

        Samplers(int depth, int auxiliary)
        {
            previousDepth = depth > 0 ? bind(GL13.GL_TEXTURE2, depth) : -1;
            // IvToolkit's legacy depth pass enables shadow comparisons. Its source binder
            // also writes the current unit and uses GL_DEPTH_TEXTURE_MODE, removed in core.
            if (depth > 0 && (snapshot == null || depth != snapshot.texture))
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_MODE, GL11.GL_NONE);
            previousAux = auxiliary > 0 ? bind(GL13.GL_TEXTURE3, auxiliary) : -1;
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        }

        private static int bind(int unit, int texture)
        {
            OpenGlHelper.setActiveTexture(unit);
            int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            return previous;
        }

        @Override
        public void close()
        {
            if (previousAux >= 0)
            {
                OpenGlHelper.setActiveTexture(GL13.GL_TEXTURE3);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousAux);
            }
            if (previousDepth >= 0)
            {
                OpenGlHelper.setActiveTexture(GL13.GL_TEXTURE2);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousDepth);
            }
            OpenGlHelper.setActiveTexture(active);
        }
    }

    public static void release()
    {
        if (snapshot != null)
        {
            snapshot.deallocate();
            snapshot = null;
        }
    }

    @Override
    public boolean isAllocated()
    {
        return texture != 0;
    }

    @Override
    public int getDepthTextureIndex()
    {
        return texture;
    }

    @Override
    public void deallocate()
    {
        if (texture != 0)
            GL11.glDeleteTextures(texture);
        texture = 0;
    }
}
