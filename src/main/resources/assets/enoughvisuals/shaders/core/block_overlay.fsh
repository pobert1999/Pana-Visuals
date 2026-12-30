#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:oit.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec4 vertexColor;

#ifndef EMISSIVE
layout(location = 4) in vec4 lightMapColor;
#endif

#ifndef NO_OVERLAY
layout(location = 5) in vec4 overlayColor;
#endif

layout(location = 6) in vec2 texCoord0;

#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

vec4 calculateFinalColor(vec4 color) {
#ifndef NO_OVERLAY
    color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);
#endif

#ifndef EMISSIVE
    color *= lightMapColor;
#endif

#ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    vec4 fogColor = vec4(FogColor.rgb * color.a, FogColor.a);
#else
    vec4 fogColor = FogColor;
#endif

    return apply_fog(
        color,
        sphericalVertexDistance,
        cylindricalVertexDistance,
        FogEnvironmentalStart,
        FogEnvironmentalEnd,
        FogRenderDistanceStart,
        FogRenderDistanceEnd,
        fogColor
    );
}

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 34.345);
    return fract(p.x * p.y);
}

float valueNoise(vec2 p) {
    vec2 cell = floor(p);
    vec2 local = fract(p);
    local = local * local * (3.0 - 2.0 * local);
    float a = hash21(cell);
    float b = hash21(cell + vec2(1.0, 0.0));
    float c = hash21(cell + vec2(0.0, 1.0));
    float d = hash21(cell + vec2(1.0, 1.0));
    return mix(mix(a, b, local.x), mix(c, d, local.x), local.y);
}

float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int octave = 0; octave < 3; ++octave) {
        value += valueNoise(p) * amplitude;
        p = p * 2.03 + vec2(17.1, 9.2);
        amplitude *= 0.5;
    }
    return value;
}

void main() {
    vec4 color = texture(Sampler0, texCoord0);

#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif

    // Animated UVs are shifted by the module each frame. Build a procedural
    // liquid-nebula response over the source texture instead of merely tinting it.
    vec2 uv = texCoord0;
    vec2 p = uv * vec2(4.2, 3.4);
    float cloud = fbm(p + vec2(uv.y * 0.9, -uv.x * 0.55));
    float warp = fbm(p * 1.72 + vec2(cloud * 2.4, -cloud * 1.6));
    float radius = length(uv - vec2(0.5));
    float angle = atan(uv.y - 0.5, uv.x - 0.5);

    float spiral = sin(angle * 5.0 + radius * 39.0 + warp * 7.2 + uv.y * 8.0);
    float filaments = pow(max(0.0, 1.0 - abs(spiral)), 8.0);
    float ringWave = sin((radius * 10.5 - cloud * 2.3 + warp * 0.8) * 6.2831853);
    float rings = pow(max(0.0, 1.0 - abs(ringWave)), 10.0);
    float scan = pow(max(0.0, sin((uv.x * 8.0 + uv.y * 13.0 + warp * 2.8) * 3.1415926)), 14.0);
    float glint = pow(max(0.0, sin((uv.x * 17.0 - uv.y * 11.0 + warp * 5.4) * 3.1415926)), 22.0);

    vec3 spectral = 0.5 + 0.5 * cos(
            (warp * 4.2 + radius * 5.3 + angle * 0.42) * 6.2831853
            + vec3(0.0, 2.0943951, 4.1887902));
    vec3 deepNebula = mix(vec3(0.018, 0.045, 0.19),
                          vec3(0.18, 0.055, 0.34), smoothstep(0.18, 0.82, cloud));
    vec3 energyColor = mix(deepNebula,
                           vec3(0.045, 0.62, 0.86),
                           clamp(filaments * 0.92 + rings * 0.22, 0.0, 1.0));
    energyColor = mix(energyColor, spectral, 0.34 + filaments * 0.31);

    float shaderStrength = clamp(0.48 + cloud * 0.20
            + filaments * 0.30 + rings * 0.22 + scan * 0.14, 0.0, 1.0);
    vec3 source = color.rgb;
    color.rgb = mix(source, energyColor, 0.54 + shaderStrength * 0.34);
    color.rgb += vec3(0.055, 0.34, 0.52) * filaments * 0.42;
    color.rgb += vec3(0.34, 0.13, 0.72) * rings * 0.24;
    color.rgb += vec3(0.62, 0.86, 1.0) * glint * 0.32;
    color.rgb += vec3(0.04, 0.18, 0.34) * scan * 0.18;

    color *= vertexColor * ColorModulator;

#ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
#else
    fragColor = calculateFinalColor(color);
#endif
}
