package ivorius.psychedelicraft.client.rendering.shaders;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extend Angelica's own draws. Never replace a material, depth test or shaderpack output layout. */
public final class AngelicaShaders
{
    private static final Pattern MAIN = Pattern.compile("(?m)^(\\h*)void\\s+main\\s*\\(\\s*(?:void\\s*)?\\)\\s*\\{");
    private static final String ENABLE = "uniform bool psWorldEnabled;\n";
    private static final String VERTEX = ENABLE + "uniform mat4 psFromClip;\n";
    private static final String MATERIAL = ENABLE
            + "uniform vec4 psFractalRect;\nuniform float psFractalStrength;\n";

    private AngelicaShaders() {}

    public static String terrain(String path, String source)
    {
        if (source == null || source.contains("psWorldEnabled"))
            return source;
        boolean vertex = "sodium:blocks/block_layer_opaque.vsh".equals(path);
        if (!vertex && !"angelica:blocks/block_layer_opaque.fsh".equals(path))
            return source;

        String anchor = vertex ? "v_TexCoord = _vert_tex_diffuse_coord;" : "diffuseColor.rgb *= m_color.a;";
        int at = source.indexOf(anchor);
        int main = source.indexOf("void main()");
        if (main < 0 || at < main)
            return source;
        at += anchor.length();
        if (!vertex)
        {
            at = source.indexOf("#endif", at);
            if (at < 0) return source;
            at += "#endif".length();
        }
        String declarations = vertex ? ENABLE + "out vec4 psCoords;\n" : MATERIAL + "in vec4 psCoords;\n";
        String body = vertex
                ? "\n    psCoords = vec4(0.0);\n    if (psWorldEnabled) {\n"
                + "        psWarp(gl_Position, position);\n"
                + "        psCoords = vec4(psBands(position, gl_Position.x, _vert_position, length(position)), psFractalUV(position));\n    }\n"
                : "\n    if (psWorldEnabled) {\n"
                + "        diffuseColor.rgb = psFractal(diffuseColor.rgb, psCoords.zw, u_BlockTex, psFractalRect, psFractalStrength);\n"
                + "        diffuseColor.rgb = psRainbow(diffuseColor.rgb, psCoords.xy);\n    }\n";
        return source.substring(0, main) + declarations + WorldEffects.Source.VALUE + "\n"
                + source.substring(main, at) + body + source.substring(at);
    }

    public static String distant(String path, String source)
    {
        if (!"assets/distanthorizons/shaders/terrain/gl/vert.vert".equals(path) || source == null
                || !source.contains("gl_Position = uCombinedMatrix * vec4(vertexWorldPos, 1.0);"))
            return source;
        return wrap(source, ENABLE + WorldEffects.Source.WARP,
                "if (psWorldEnabled) psWarp(gl_Position, vertexWorldPos);");
    }

    public static String fixed(String source)
    {
        if (!source.contains("out vec4 v_Color;") || source.contains("psWorldEnabled"))
            return source;
        return wrap(source, VERTEX + "uniform vec4 psSkyTint;\n" + WorldEffects.Source.WARP,
                "if (psWorldEnabled) {\n"
                + "    vec3 relative = (psFromClip * gl_Position).xyz;\n"
                + "    psWarp(gl_Position, relative);\n"
                + "    v_Color.rgb = psRainbow(v_Color.rgb, psBands(relative, gl_Position.x, relative, 0.0));\n"
                + "    v_Color.rgb *= mix(vec3(1.0), psSkyTint.rgb * 2.0, psSkyTint.a);\n}");
    }

    public static boolean worldProgram(String name)
    {
        if ("dh_terrain".equals(name) || "dh_water".equals(name))
            return true;
        return name.startsWith("gbuffers_") && !name.startsWith("gbuffers_hand")
                && !name.startsWith("gbuffers_sky") && !name.startsWith("gbuffers_weather")
                && !name.startsWith("gbuffers_clouds");
    }

    // Only tint known primary colour attachments. Leave pack-specific material buffers alone.
    private static final Pattern COLOR = Pattern.compile("gl_FragData\\s*\\[\\s*0\\s*\\]\\s*=");
    private static final Pattern ATLAS = Pattern.compile("uniform\\s+sampler2D\\s+(gtexture|tex)\\s*;");

    private static boolean supportsColor(String vertex, String fragment)
    {
        return vertex != null && fragment != null && COLOR.matcher(fragment).find()
                && MAIN.matcher(vertex).find() && MAIN.matcher(fragment).find()
                && !vertex.contains("psWorldEnabled") && !fragment.contains("psWorldEnabled");
    }

    public static String packVertex(String source, String fragment)
    {
        boolean color = supportsColor(source, fragment);
        return wrap(source, VERTEX + (color ? "varying vec4 psCoords;\n" : "") + WorldEffects.Source.WARP,
                (color ? "psCoords = vec4(0.0);\n" : "")
                + "if (psWorldEnabled) {\n"
                + "    vec3 psRelative = (psFromClip * gl_Position).xyz;\n"
                + "    psWarp(gl_Position, psRelative);\n"
                + (color ? "    psCoords = vec4(psBands(psRelative, gl_Position.x, psPlayer, 0.0), psFractalUV(psRelative));\n" : "")
                + "}");
    }

    public static String packFragment(String name, String vertex, String fragment)
    {
        if (!supportsColor(vertex, fragment))
            return fragment;
        Matcher atlas = ATLAS.matcher(fragment);
        boolean fractal = name.startsWith("gbuffers_terrain") && atlas.find();
        // Iris rewrites compatibility functions after parsing. Avoid new preprocessor branches.
        return wrap(fragment, MATERIAL + "varying vec4 psCoords;\n" + WorldEffects.Source.WARP,
                "if (psWorldEnabled) {\n"
                + (fractal ? "    if (psFractalStrength > 0.0) {\n"
                        + "        vec2 psUV = mix(psFractalRect.xy, psFractalRect.zw, fract(psCoords.zw));\n"
                        + "        gl_FragData[0].rgb = psFractalTint(gl_FragData[0].rgb, texture2D(" + atlas.group(1)
                        + ", psUV).rgb, psFractalStrength);\n    }\n" : "")
                + "    gl_FragData[0].rgb = psRainbow(gl_FragData[0].rgb, psCoords.xy);\n}");
    }

    // The pack has already resolved includes. Leave its early returns, macros and #version in place.
    private static String wrap(String source, String declarations, String code)
    {
        Matcher main = MAIN.matcher(source);
        if (!main.find() || source.contains("psWorldEnabled"))
            return source;
        String renamed = main.replaceFirst("void psOriginalMain() {");
        return renamed + "\n" + declarations + "\nvoid main() {\n    psOriginalMain();\n    " + code + "\n}\n";
    }
}
