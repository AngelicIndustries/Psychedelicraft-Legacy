package ivorius.psychedelicraft.client.rendering.shaders;

import org.junit.Test;

import static org.junit.Assert.*;

public class AngelicaShadersTest
{
    private static final String VERTEX = "#version 120\nvoid main(void) { gl_Position = ftransform(); }";
    private static final String FRAGMENT = "#version 120\nuniform sampler2D gtexture;\nvoid main() {\n"
            + "    gl_FragData[0] = vec4(1.0);\n    gl_FragData[1] = vec4(0.0);\n}\n";

    @Test
    public void terrainRequiresKnownAnchorsAndOnlyPatchesOnce()
    {
        String path = "sodium:blocks/block_layer_opaque.vsh";
        String vertex = "#version 330\nvoid main() { gl_Position = vec4(position, 1.0);\n"
                + "    v_TexCoord = _vert_tex_diffuse_coord;\n}";
        assertSame(vertex, AngelicaShaders.terrain("unknown", vertex));
        assertSame(VERTEX, AngelicaShaders.terrain(path, VERTEX));
        String patched = AngelicaShaders.terrain(path, vertex);
        assertTrue(patched.startsWith("#version 330"));
        assertTrue(patched.indexOf("psWarp(gl_Position, position)") > patched.indexOf("gl_Position ="));
        assertTrue(patched.contains("uniform bool psLegacyLsd;"));
        assertTrue(patched.indexOf("psBands(position, gl_Position.x") > patched.indexOf("psWarp(gl_Position, position)"));
        assertSame(patched, AngelicaShaders.terrain(path, patched));

        path = "angelica:blocks/block_layer_opaque.fsh";
        String body = "void main() {\n#ifdef USE_FOG\ndiffuseColor.rgb *= m_color.a;\n";
        assertSame(body, AngelicaShaders.terrain(path, body));
        String fragment = AngelicaShaders.terrain(path, body + "#endif\n}");
        assertTrue(fragment.indexOf("diffuseColor.rgb = psFractal") > fragment.lastIndexOf("#endif"));
        assertTrue(fragment.contains("in vec4 psCoords;"));
        assertTrue(patched.contains("out vec4 psCoords;"));
    }

    @Test
    public void fixedFunctionRetainsTheOriginalProgram()
    {
        assertSame(VERTEX, AngelicaShaders.fixed(VERTEX));
        String source = "#version 330\nout vec4 v_Color;\nvoid main() { v_Color = vec4(1.0); }";
        String patched = AngelicaShaders.fixed(source);
        assertTrue(patched.indexOf("v_Color.rgb = psRainbow") > patched.indexOf("psOriginalMain();"));
        assertSame(patched, AngelicaShaders.fixed(patched));
    }

    @Test
    public void onlyWorldGeometryIsEligible()
    {
        for (String name : new String[]{"gbuffers_hand", "gbuffers_hand_water", "gbuffers_skybasic",
                "gbuffers_clouds", "gbuffers_weather", "shadow", "composite", "final", "dh_shadow"})
            assertFalse(name, AngelicaShaders.worldProgram(name));
        for (String name : new String[]{"gbuffers_terrain", "gbuffers_entities", "dh_terrain", "dh_water"})
            assertTrue(name, AngelicaShaders.worldProgram(name));
    }

    @Test
    public void packStagesAgreeOnVaryingsAndPreserveMaterialOutputs()
    {
        String vertex = AngelicaShaders.packVertex(VERTEX, FRAGMENT);
        String fragment = AngelicaShaders.packFragment("gbuffers_terrain", VERTEX, FRAGMENT);
        assertTrue(vertex.startsWith("#version 120"));
        assertTrue(vertex.contains("varying vec4 psCoords;"));
        assertTrue(vertex.contains("psBands(psRelative, gl_Position.x, psPlayer, 0.0)"));
        assertTrue(fragment.contains("uniform bool psLegacyLsd;"));
        assertTrue(fragment.contains("varying vec4 psCoords;"));
        assertTrue(fragment.contains("texture2D(gtexture, psUV)"));
        assertFalse(fragment.contains("#if __VERSION__"));
        assertEquals(fragment.indexOf("gl_FragData[1]"), fragment.lastIndexOf("gl_FragData[1]"));
        assertTrue(fragment.contains("gl_FragData[1] = vec4(0.0);"));
        assertSame(vertex, AngelicaShaders.packVertex(vertex, FRAGMENT));
        assertSame(fragment, AngelicaShaders.packFragment("gbuffers_terrain", VERTEX, fragment));
        assertFalse(AngelicaShaders.packFragment("gbuffers_entities", VERTEX, FRAGMENT).contains("texture2D(gtexture"));
    }

    @Test
    public void unknownOutputsRetainGeometryOnly()
    {
        String custom = "out vec4 custom;\nvoid main() { custom = vec4(1.0); }";
        assertSame(custom, AngelicaShaders.packFragment("gbuffers_terrain", VERTEX, custom));
        String vertex = AngelicaShaders.packVertex(VERTEX, custom);
        assertFalse(vertex.contains("psCoords"));
        assertTrue(vertex.contains("psWarp(gl_Position, psRelative)"));
        assertSame(FRAGMENT, AngelicaShaders.packFragment("gbuffers_terrain", null, FRAGMENT));
    }

    @Test
    public void lodTerrainUsesTheExistingWorldPosition()
    {
        String path = "assets/distanthorizons/shaders/terrain/gl/vert.vert";
        String source = "#version 330 core\nvoid main() { gl_Position = uCombinedMatrix * vec4(vertexWorldPos, 1.0); }";
        assertSame(VERTEX, AngelicaShaders.distant(path, VERTEX));
        assertSame(source, AngelicaShaders.distant("shadow.vert", source));
        String patched = AngelicaShaders.distant(path, source);
        assertTrue(patched.contains("psWarp(gl_Position, vertexWorldPos);"));
        assertSame(patched, AngelicaShaders.distant(path, patched));
    }
}
