#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform ColorPlusConfig {
    vec4 Primary;   // exposure, contrast, saturation, vibrance
    vec4 Secondary; // gamma, temperature, tint, vignette
    vec4 Lift;
    vec4 GammaRgb;
    vec4 Gain;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float luminance(vec3 color) {
    return dot(color, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    vec3 color = texture(InSampler, texCoord).rgb;
    color *= exp2(Primary.x * 1.25);
    color = (color - vec3(0.18)) * (1.0 + Primary.y * 1.75) + vec3(0.18);

    float luma = luminance(color);
    float chroma = max(color.r, max(color.g, color.b)) - min(color.r, min(color.g, color.b));
    float vibranceFactor = 1.0 + Primary.w * 1.9 * (1.0 - clamp(chroma, 0.0, 1.0));
    color = mix(vec3(luma), color, max(0.0, 1.0 + Primary.z * 1.75) * vibranceFactor);

    color += vec3(
        Secondary.y * 0.095 + Secondary.z * 0.045,
        -Secondary.z * 0.082,
        -Secondary.y * 0.095 + Secondary.z * 0.045
    );

    color = max(color + Lift.rgb, vec3(0.0));
    vec3 gamma = max(vec3(0.25), vec3(1.0) + GammaRgb.rgb * 1.2 + vec3(Secondary.x * 1.25));
    color = pow(max(color, vec3(0.0001)), vec3(1.0) / gamma);
    color *= max(vec3(0.0), vec3(1.0) + Gain.rgb * 1.2);

    float vignetteMask = smoothstep(0.28, 0.78, distance(texCoord, vec2(0.5)));
    color *= max(0.0, 1.0 - Secondary.w * vignetteMask);

    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
