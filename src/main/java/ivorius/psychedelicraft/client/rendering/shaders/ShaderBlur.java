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
public class ShaderBlur extends IvShaderInstance2D
{
    public float vBlur;
    public float hBlur;

    public ShaderBlur(Logger logger)
    {
        super(logger);
    }

    @Override
    public boolean shouldApply(float ticks)
    {
        return (vBlur > 0.0f || hBlur > 0.0f) && super.shouldApply(ticks);
    }

    @Override
    public void apply(int screenWidth, int screenHeight, float ticks, IvOpenGLTexturePingPong pingPong)
    {
        useShader();

        // Scale the spacing of the existing nine taps instead of redrawing the entire
        // screen for each pixel of blur. A combined dose still takes at most two passes.
        setUniformInts("tex0", 0);
        setUniformFloats("pixelSize", Math.max(1, hBlur) / screenWidth, Math.max(1, vBlur) / screenHeight);
        for (int i = 0; i < 2; i++)
        {
            float blur = i == 0 ? hBlur : vBlur;
            if (blur > 0)
            {
                setUniformInts("vertical", i);
                setUniformFloats("totalAlpha", Math.min(1, blur));
                drawFullScreen(screenWidth, screenHeight, pingPong);
            }
        }

        stopUsingShader();
    }
}
