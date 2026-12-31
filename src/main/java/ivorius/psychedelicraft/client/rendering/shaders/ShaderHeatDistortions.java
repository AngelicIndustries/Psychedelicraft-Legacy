/*
 *  Copyright (c) 2014, Lukas Tenbrink.
 *  * http://lukas.axxim.net
 */

package ivorius.psychedelicraft.client.rendering.shaders;

import ivorius.ivtoolkit.rendering.IvOpenGLTexturePingPong;
import ivorius.ivtoolkit.rendering.IvShaderInstance2D;
import org.apache.logging.log4j.Logger;

/**
 * Created by lukas on 18.02.14.
 */
public class ShaderHeatDistortions extends IvShaderInstance2D
{
    public float strength;
    public float wobbleSpeed;
    public int depthTextureIndex;
    public int noiseTextureIndex;

    public ShaderHeatDistortions(Logger logger)
    {
        super(logger);
    }

    @Override
    public boolean shouldApply(float ticks)
    {
        return strength > 0.0f && noiseTextureIndex > 0 && super.shouldApply(ticks);
    }

    @Override
    public void apply(int screenWidth, int screenHeight, float ticks, IvOpenGLTexturePingPong pingPong)
    {
        useShader();
        try (SceneDepth.Samplers ignored = new SceneDepth.Samplers(depthTextureIndex, noiseTextureIndex))
        {
            boolean useDepth = depthTextureIndex > 0;
            // Keep every active sampler complete even when no depth pass is available.
            setUniformInts("tex0", 0);
            setUniformInts("tex2", useDepth ? 2 : 0);
            setUniformInts("useDepth", useDepth ? 1 : 0);
            setUniformInts("noiseTex", 3);

            setUniformFloats("totalAlpha", 1.0f);
            setUniformFloats("ticks", ticks * wobbleSpeed);
            setUniformFloats("strength", strength);

            drawFullScreen(screenWidth, screenHeight, pingPong);
        }
        finally
        {
            stopUsingShader();
        }
    }
}
