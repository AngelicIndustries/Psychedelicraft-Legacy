#version 120

uniform sampler2D zeroTexture;
uniform vec2 offset;
uniform int fogMode;

varying vec3 projected;
varying float opacity;
varying float distanceToEye;

void main()
{
    // Five repeats across the viewport, with the same scrolling frame on every face.
    vec2 uv = projected.xy * (5.0 / projected.z) + offset;
    vec3 color = texture2D(zeroTexture, uv).rgb;
    float visibility = 1.0;
    if (fogMode == 9729) // GL_LINEAR
        visibility = (gl_Fog.end - distanceToEye) * gl_Fog.scale;
    else if (fogMode == 2048) // GL_EXP
        visibility = exp(-distanceToEye * gl_Fog.density);
    else if (fogMode == 2049) // GL_EXP2
    {
        float fog = distanceToEye * gl_Fog.density;
        visibility = exp(-fog * fog);
    }
    gl_FragColor = vec4(mix(gl_Fog.color.rgb, color, clamp(visibility, 0.0, 1.0)), opacity);
}
