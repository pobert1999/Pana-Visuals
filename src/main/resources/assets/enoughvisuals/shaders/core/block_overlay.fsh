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

void main() {
    vec4 color = texture(Sampler0, texCoord0);

#ifdef ALPHA_CUTOUT
    if (color.a < ALPHA_CUTOUT) {
        discard;
    }
#endif

    // Restrained spectral refraction-like coloration: preserve the source
    // texture and alpha, adding only a moving pearlescent color response.
    float phase = (texCoord0.x * 2.35
            + texCoord0.y * 1.72
            + sin(texCoord0.y * 2.7) * 0.12) * 6.2831853;
    vec3 spectrum = 0.5 + 0.5 * cos(phase + vec3(0.0, 2.0943951, 4.1887902));
    float prismAmount = 0.10 + 0.18 * (0.5 + 0.5 * sin(phase * 0.31 + texCoord0.y * 5.3));
    color.rgb = mix(color.rgb, color.rgb * (0.72 + spectrum * 0.52), prismAmount);

    float glint = pow(max(0.0, sin(phase * 0.41 + texCoord0.y * 4.3)), 20.0);
    color.rgb += vec3(0.17, 0.24, 0.31) * glint * 0.12;

    color *= vertexColor * ColorModulator;

#ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
#else
    fragColor = calculateFinalColor(color);
#endif
}
