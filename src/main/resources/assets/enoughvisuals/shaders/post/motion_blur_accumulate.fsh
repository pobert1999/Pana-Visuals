#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
uniform sampler2D HistorySampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
    vec2 HistorySize;
};

layout(std140) uniform MotionBlurConfig {
    float Blend;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec4 currentFrame = texture(InSampler, texCoord);
    vec4 previousFrame = texture(HistorySampler, texCoord);

    // A freshly allocated persistent target is transparent black. Its alpha
    // marks that no previous frame has been stored yet.
    float historyValid = step(0.5, previousFrame.a);
    float weight = clamp(Blend, 0.0, 0.20) * historyValid;
    fragColor = vec4(mix(currentFrame.rgb, previousFrame.rgb, weight), 1.0);
}
