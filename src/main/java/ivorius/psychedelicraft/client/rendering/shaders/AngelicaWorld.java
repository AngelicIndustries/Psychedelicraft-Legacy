package ivorius.psychedelicraft.client.rendering.shaders;

import ivorius.psychedelicraft.entities.drugs.DrugProperties;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.IIcon;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.util.vector.Matrix4f;

import java.nio.FloatBuffer;
import java.util.BitSet;

/** One camera snapshot per eye. Uniforms belong to the program actually drawing the geometry. */
public final class AngelicaWorld
{
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static final Matrix4f MODELVIEW = new Matrix4f();
    private static final float[] PULSE = new float[4];
    private static final BitSet enabled = new BitSet();
    private static final BitSet uploaded = new BitSet();
    private static WorldEffects effects;
    private static boolean sky;
    private static boolean clouds;

    private AngelicaWorld() {}

    private static Matrix4f read(int matrix, Matrix4f value)
    {
        MATRIX.clear();
        GL11.glGetFloat(matrix, MATRIX);
        value.load(MATRIX);
        return value;
    }

    public static void capture(EntityLivingBase player, float partialTicks)
    {
        finish();
        DrugProperties drugs = DrugProperties.getDrugProperties(player);
        if (drugs == null || !drugs.hasActiveDrugs())
            return;
        // Undo projection and the original camera only. Subsequent model transforms survive.
        Matrix4f inverse = Matrix4f.mul(read(GL11.GL_PROJECTION_MATRIX, PROJECTION), read(GL11.GL_MODELVIEW_MATRIX, MODELVIEW), PROJECTION);
        if (inverse.invert() == null)
            return;
        MATRIX.clear();
        inverse.store(MATRIX);
        MATRIX.flip();
        effects = WorldEffects.sample(player, partialTicks);
        drugs.hallucinationManager.applyPulseColor(drugs, PULSE, partialTicks);
    }

    public static void setSky(boolean value)
    {
        if (sky == value)
            return;
        sky = value;
        uploaded.clear();
    }

    public static void setClouds(boolean value)
    {
        if (clouds == value)
            return;
        clouds = value;
        uploaded.clear();
    }

    public static void finish()
    {
        effects = null;
        clouds = false;
        sky = false;
        uploaded.clear();
    }

    public static void uploadCurrent()
    {
        if (effects != null || !enabled.isEmpty())
            upload(GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM));
    }

    // Called from the owner's bind / uniform hook, including when a world program is reused for GUI.
    public static void upload(int program)
    {
        if (program <= 0 || (effects == null && enabled.isEmpty()))
            return;
        if (effects == null)
        {
            if (enabled.get(program))
            {
                enabled.clear(program);
                GL20.glUniform1i(GL20.glGetUniformLocation(program, "psWorldEnabled"), 0);
            }
            return;
        }
        if (uploaded.get(program))
            return;
        uploaded.set(program);
        int active = GL20.glGetUniformLocation(program, "psWorldEnabled");
        if (active < 0)
            return;

        enabled.set(program);
        GL20.glUniform1i(active, 1);
        float[] pos = effects.playerPos;
        GL20.glUniform3f(GL20.glGetUniformLocation(program, "psPlayer"), pos[0], pos[1], pos[2]);
        vec4(program, "psWaves", effects.waves);
        vec4(program, "psEffects", effects.effects);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "psLegacyLsd"), effects.legacyLsd ? 1 : 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "psClouds"), clouds ? 1 : 0);
        int matrix = GL20.glGetUniformLocation(program, "psFromClip");
        if (matrix >= 0)
            GL20.glUniformMatrix4(matrix, false, MATRIX);
        int tint = GL20.glGetUniformLocation(program, "psSkyTint");
        if (tint >= 0)
            GL20.glUniform4f(tint, PULSE[0], PULSE[1], PULSE[2], sky ? PULSE[3] : 0);

        int strength = GL20.glGetUniformLocation(program, "psFractalStrength");
        if (strength >= 0)
        {
            GL20.glUniform1f(strength, effects.fractalStrength);
            if (effects.fractalStrength > 0)
            {
                IIcon icon = effects.fractalIcon();
                GL20.glUniform4f(GL20.glGetUniformLocation(program, "psFractalRect"),
                        icon.getMinU(), icon.getMinV(), icon.getMaxU(), icon.getMaxV());
            }
        }
    }

    private static void vec4(int program, String name, float[] value)
    {
        GL20.glUniform4f(GL20.glGetUniformLocation(program, name), value[0], value[1], value[2], value[3]);
    }
}
