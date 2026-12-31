package ivorius.psychedelicraft.client.rendering.shaders;

import ivorius.ivtoolkit.rendering.IvShaderInstance;
import ivorius.ivtoolkit.rendering.IvShaderInstanceMC;
import ivorius.psychedelicraft.Psychedelicraft;
import ivorius.psychedelicraft.client.ClientProxy;
import ivorius.psychedelicraft.entities.drugs.Drug;
import ivorius.psychedelicraft.entities.drugs.DrugHallucinationManager;
import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import ivorius.psychedelicraft.entities.drugs.effects.DrugLsd;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.vector.Matrix4f;

import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;

/** Shared world-space effects for the legacy renderer and injected terrain programs. */
public final class WorldEffects
{
    public final float[] waves = new float[4];
    public final float[] effects = new float[4];
    public final float[] playerPos = new float[3];
    public final float fractalStrength;
    public final boolean legacyLsd = ClientProxy.legacyLsdVisuals;

    private WorldEffects(EntityLivingBase player, float partialTicks, DrugProperties properties)
    {
        if (player == null || properties == null || !properties.hasActiveDrugs())
        {
            fractalStrength = 0;
            return;
        }

        // Reduce before casting to float. 2304 is a multiple of every spatial period.
        playerPos[0] = origin(player.lastTickPosX, player.posX, partialTicks);
        playerPos[1] = origin(player.lastTickPosY, player.posY, partialTicks);
        playerPos[2] = origin(player.lastTickPosZ, player.posZ, partialTicks);
        effects[0] = player.ticksExisted % 230400 + partialTicks;

        DrugHallucinationManager manager = properties.hallucinationManager;
        waves[0] = manager.getSmallWaveStrength(properties, partialTicks);
        waves[1] = manager.getBigWaveStrength(properties, partialTicks);
        waves[2] = manager.getWiggleWaveStrength(properties, partialTicks);
        effects[1] = manager.getDistantWorldDeformationStrength(properties, partialTicks);
        for (Drug drug : properties.getAllDrugs())
        {
            waves[3] += !legacyLsd && drug instanceof DrugLsd
                    ? ((DrugLsd) drug).bubblingWaves(effects[0]) : drug.bubblingWaves();
            effects[2] += drug.shatteringWaves();
            effects[3] += drug.rainbowWaves();
        }
        fractalStrength = MathHelper.clamp_float(manager.getSurfaceFractalStrength(properties, partialTicks), 0, 1);
    }

    private static float origin(double last, double current, float partialTicks)
    {
        return (float) ((last + (current - last) * partialTicks) % 2304.0);
    }

    public static WorldEffects sample(EntityLivingBase player, float partialTicks)
    {
        return new WorldEffects(player, partialTicks, player == null ? null : DrugProperties.getDrugProperties(player));
    }

    static WorldEffects apply(IvShaderInstance shader, EntityLivingBase player, float partialTicks, DrugProperties properties)
    {
        WorldEffects state = new WorldEffects(player, partialTicks, properties);
        shader.setUniformFloats("psWaves", state.waves);
        shader.setUniformFloats("psEffects", state.effects);
        shader.setUniformFloats("psPlayer", state.playerPos);
        shader.setUniformInts("psSky", 0);
        shader.setUniformInts("psClouds", 0);
        shader.setUniformInts("psLegacyLsd", state.legacyLsd ? 1 : 0);
        return state;
    }

    public IIcon fractalIcon()
    {
        // Use one selection across every pass in the frame.
        switch (((int) effects[0] / 20) % 4)
        {
            case 1: return Blocks.brick_block.getIcon(2, 0);
            case 2: return Blocks.sandstone.getIcon(2, 1);
            case 3: return Blocks.quartz_block.getIcon(2, 1);
            default: return Blocks.portal.getIcon(2, 0);
        }
    }

    private static final FloatBuffer VIEW = BufferUtils.createFloatBuffer(16);

    static void captureView(IvShaderInstance shader)
    {
        VIEW.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, VIEW);
        Matrix4f view = new Matrix4f();
        view.load(VIEW);
        if (view.invert() == null)
            view.setIdentity();
        shader.setUniformMatrix("psInverseView", view);
    }

    // Loading shader text must also work before LWJGL and the camera state are initialised.
    static final class Source
    {
        static final String VALUE = load();
        static final String WARP = VALUE.substring(0, VALUE.indexOf("// PS_FRACTAL_SAMPLER"));

        private static String load()
        {
            try (InputStream stream = Source.class.getResourceAsStream("/assets/psychedelicraft/shaders/worldEffects.glsl"))
            {
                if (stream == null)
                    throw new IOException("Missing worldEffects.glsl");
                return IOUtils.toString(stream, StandardCharsets.UTF_8);
            }
            catch (IOException e)
            {
                throw new IllegalStateException("Could not read world effects shader", e);
            }
        }
    }

    public static void setup(IvShaderInstance shader, String vertexFile, String fragmentFile, String utils)
    {
        IvShaderInstanceMC.trySettingUpShader(shader,
                new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathShaders + vertexFile),
                new ResourceLocation(Psychedelicraft.MODID, Psychedelicraft.filePathShaders + fragmentFile),
                (utils == null ? "" : utils) + "\n" + Source.VALUE);
    }
}
