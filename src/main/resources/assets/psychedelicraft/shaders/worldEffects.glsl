// Shared by legacy GLSL and injected world shaders. Coordinates are relative
// to the interpolated player, in world axes, before projection.
uniform vec4 psWaves;   // small, big, wiggle, bubbling
uniform vec4 psEffects; // ticks, distant deformation, shattering, rainbow
uniform vec3 psPlayer;
uniform bool psLegacyLsd;
uniform bool psClouds;
const float psTau = 6.28318530718;

float psRipple(vec2 point, vec2 travel, float period)
{
    vec2 wave = sin((point + travel) * (psTau / period));
    return wave.x * wave.y;
}

// Snap shared vertices to the same cell so adjacent faces don't split.
vec2 psJitter(vec3 point, float frame)
{
    vec3 cell = mod(floor(point * 32.0 + 0.5), 512.0);
    vec3 seed = fract(cell * vec3(0.0431, 0.0169, 0.0793) + mod(frame, 256.0) * 0.073);
    vec2 phase = vec2(dot(seed, vec3(7.0, 11.0, 23.0)), dot(seed, vec3(29.0, 13.0, 5.0)));
    return fract(phase * (phase.yx + vec2(0.87, 2.37))) * 2.0 - 1.0;
}

void psWarp(inout vec4 clip, vec3 relative)
{
    float t = psEffects.x;
    vec3 point = relative + psPlayer;
    float dist = length(relative);
    if (psWaves.x > 0.0)
    {
        vec2 first = vec2(t / 5.0);
        vec2 second = vec2(t / 8.0, 0.0);
        clip.y += (psRipple(point.xz, first, 8.0) - psRipple(psPlayer.xz, first, 8.0)) * psWaves.x * 1.5;
        clip.y += (psRipple(point.xz, second, 16.0) - psRipple(psPlayer.xz, second, 16.0)) * psWaves.x * 3.0;
        clip.xy *= 1.0 + dist * psWaves.x / 20.0;
    }
    if (psWaves.w > 0.0 && (psLegacyLsd || !psClouds))
    {
        vec2 travel = vec2(t / 2.0, 0.0);
        vec2 ripplePoint = psLegacyLsd ? point.xz : clip.xz;
        clip.y += (psRipple(ripplePoint, travel, 9.0) - psRipple(psPlayer.xz, travel, 9.0)) * psWaves.w * 3.0;
    }
    if (psEffects.z > 0.0)
    {
        float frame = mod(t, 512.0) * 0.5;
        clip.xy += psEffects.z * mix(psJitter(point, floor(frame)), psJitter(point, floor(frame) + 1.0), fract(frame));
    }
    if (psWaves.z > 0.0)
        clip.x += psRipple(point.yz, vec2(t / 8.0, t / 5.0), 8.0) * psWaves.z;
    if (psEffects.y > 0.0 && dist > 5.0)
        clip.y += (sin(dist * psTau / 8.0) + 1.0) * psEffects.y * (dist - 5.0) / 8.0;

    if (psWaves.y > 0.0 && clip.z > 0.1)
    {
        float scale = (min(clip.z, 20.0) - 0.1 + max(clip.z - 20.0, 0.0) * 0.3) * psWaves.y * 1.3;
        vec3 phase = t * vec3(0.0086465563, 0.0091033941, 0.0064566190);
        vec3 a = sin(phase) * scale;
        vec3 b = cos(phase) * scale;
        clip.x += sin(clip.z * 0.1 * sin(t * 0.001849328) + t * 0.014123412) * 0.5 * a.x;
        clip.y += cos(clip.z * 0.1 * sin(t * 0.001234728) + t * 0.017481893) * 0.4 * a.x;
        clip.x += sin(clip.y * 0.1 * sin(t * 0.001523784) + t * 0.021823911) * 0.2 * b.x;
        clip.y += sin(clip.x * 0.1 * sin(t * 0.001472387) + t * 0.023193141) * 0.08 * b.x;
        clip.x += sin(clip.z * 0.15 * sin(t * 0.001284923) + t * 0.019404289) * 0.25 * a.y;
        clip.y += cos(clip.z * 0.15 * sin(t * 0.001482938) + t * 0.018491238) * 0.15 * a.y;
        clip.x += sin(clip.y * 0.05 * sin(t * 0.001283942) + t * 0.012942342) * 0.4 * b.y;
        clip.y += sin(clip.x * 0.05 * sin(t * 0.001829482) + t * 0.012981328) * 0.35 * b.y;
        clip.zw += sin(clip.y * 0.13 * sin(t * 0.02834472) + t * 0.023482934) * 0.1 * a.z;
        clip.zw += sin(clip.x * 0.124 * sin(t * 0.00184298) + t * 0.018394082) * 0.05 * b.z;
    }
}

// Sollace's geometry shaders interpolate the phase, then tint each fragment.
// Sodium supplies a section-local position and fog distance. Iris uses the camera
// position for packs without a Position attribute or a distance varying.
vec2 psBands(vec3 relative, float clipX, vec3 position, float fogDistance)
{
    if (psEffects.w <= 0.0) return vec2(0.0);
    if (!psLegacyLsd)
    {
        float time = psEffects.x * 0.1;
        return vec2(dot(position, vec3(1.0)) + time + sin(clipX + time), fogDistance);
    }
    vec3 point = relative + psPlayer;
    float phase = dot(point, vec3(1.0)) * (psTau / 6.0) + mod(psEffects.x, 60.0) * (psTau / 60.0);
    return vec2(phase, length(relative));
}

vec3 psRainbow(vec3 rgb, vec2 bands)
{
    if (psEffects.w <= 0.0 || (psClouds && !psLegacyLsd)) return rgb;
    if (!psLegacyLsd)
    {
        float angle = bands.x * 1.18;
        vec3 tint = vec3(sin(angle + 90.0 * 1.18), cos(angle), sin(angle));
        float scale = bands.y <= 0.0 ? 1.0 : bands.y / 9.0;
        float blend = psEffects.w * scale * 0.5 * sin(psEffects.x / 100.0);
        return mix(rgb, rgb * tint, blend);
    }
    float strength = clamp(psEffects.w, 0.0, 1.0) * smoothstep(0.0, 9.0, bands.y)
                   * (1.0 - smoothstep(25.0, 64.0, bands.y));
    vec3 tint = cos(bands.x + bands.y * 0.16 + vec3(0.0, 2.0943951, 4.1887902));
    return rgb * (1.0 + tint * strength * (0.5 + 0.25 * sin(psEffects.x * (psTau / 640.0))));
}

vec2 psFractalUV(vec3 relative)
{
    vec3 point = relative + psPlayer;
    return (point.xz + point.y) * 0.25;
}

vec3 psFractalTint(vec3 rgb, vec3 pattern, float strength)
{
    float amount = dot(pattern, vec3(1.0)) * clamp(strength, 0.0, 1.0);
    vec3 shifted = amount < 1.0 ? mix(rgb, rgb.brg, amount)
                 : amount < 2.0 ? mix(rgb.brg, rgb.gbr, amount - 1.0)
                 : mix(rgb.gbr, rgb, amount - 2.0);
    return mix(rgb, shifted, strength);
}

// PS_FRACTAL_SAMPLER
vec3 psFractal(vec3 rgb, vec2 uv, sampler2D atlas, vec4 rect, float strength)
{
    if (strength <= 0.0) return rgb;
    vec2 coords = mix(rect.xy, rect.zw, fract(uv));
#if __VERSION__ >= 130
    vec3 pattern = texture(atlas, coords).rgb;
#else
    vec3 pattern = texture2D(atlas, coords).rgb;
#endif
    return psFractalTint(rgb, pattern, strength);
}
