#version 120

uniform sampler2D tex0;
uniform float ticks;
uniform float slowColorRotation;
uniform float quickColorRotation;
uniform float colorIntensification;
uniform float desaturation;
uniform float inversion;
uniform vec4 pulses;
uniform vec4 worldColorization;

void main()
{
    vec4 scene = texture2D(tex0, gl_TexCoord[0].st);
    vec3 color = scene.rgb;

    // No world program means no fog coordinate. Use screen radius to carry the pulse.
    float phase = length(gl_TexCoord[0].st - vec2(0.5)) * 45.0 - ticks;
    if (pulses.a > 0.0)
    {
        float amount = max(0.0, sin(phase / 5.0) - 0.4) * pulses.a;
        color = mix(color, (color + 1.0) * pulses.rgb, amount);
    }

    if (worldColorization.a > 0.0)
    {
        vec3 tint = worldColorization.rgb;
        float dist = clamp(dot(abs(color - tint), vec3(1.0)), 0.0, 1.0);
        for (int i = 0; i < 4; i++)
            dist *= dist;

        float strength = dist * 3.0;
        strength += (sin(phase * 0.1434234) - 0.4) * 0.8;
        strength += (sin(phase * -0.12313) - 0.2) * 0.8;
        strength += sin(phase * -0.051233) * 0.2 * sin(ticks * 0.1321334);
        strength = clamp(strength, 0.0, 3.0);
        vec3 result = strength < 1.0 ? mix(tint, vec3(0.5), strength)
                                    : mix(vec3(0.5), vec3(1.0) - tint, (strength - 1.0) * 0.5);
        color = mix(color, result, worldColorization.a);
    }

    if (slowColorRotation > 0.0)
        color = mix(color, getRotatedColor(color, mod(ticks, 300.0) / 300.0), min(1.0, slowColorRotation / 2.0));
    if (quickColorRotation > 0.0)
        color = mix(color, getRotatedColor(color, mod(ticks, 50.0) / 50.0), min(1.0, quickColorRotation * 1.5));
    if (colorIntensification > 0.0)
        color = mix(color, getIntensifiedColor(color), min(1.0, colorIntensification));
    if (desaturation > 0.0)
        color = mix(color, getDesaturatedColor(color), min(1.0, desaturation));
    if (inversion > 0.0)
        color = mix(color, vec3(1.0) - color, inversion);

    gl_FragColor = vec4(clamp(color, 0.0, 1.0), scene.a);
}
