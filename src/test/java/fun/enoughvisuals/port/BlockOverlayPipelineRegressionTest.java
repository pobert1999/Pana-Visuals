package fun.enoughvisuals.port;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class BlockOverlayPipelineRegressionTest {
    private static final Path JAVA = Path.of("src/main/java/fun/enoughvisuals");
    private static final Path RESOURCES = Path.of("src/main/resources");

    @Test
    void shaderModeUsesARegisteredCustomRenderPearlPipelineAndCachesTypes() throws IOException {
        String overlay = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/BlockOverlay.java"));
        String pipelines = Files.readString(JAVA.resolve(
                "utils/render/BlockOverlayRenderPipelines.java"));

        assertTrue(overlay.contains("BlockOverlayRenderPipelines.shader(selectedTexture, throughWalls.get())"),
                "Shader mode must use its dedicated RenderPearl pipeline");
        assertTrue(overlay.contains("BlockOverlayRenderPipelines.outline(throughWalls.get())"),
                "Shader outlines must use the same depth mode as the fill");
        assertTrue(pipelines.contains("RenderPipelines.register("),
                "Custom pipelines must be registered with Minecraft");
        assertTrue(pipelines.contains("RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)"),
                "The regular pipeline must be built from the Minecraft 26.3 entity snippet");
        assertTrue(pipelines.contains("RenderPipeline.builder(RenderPipelines.OIT_ENTITY_SNIPPET)"),
                "The OIT pipeline must use the Minecraft entity OIT contract");
        assertTrue(pipelines.contains("RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)"),
                "The through-walls outline must use the Minecraft line vertex contract");
        assertTrue(pipelines.contains("RenderPipeline.builder(RenderPipelines.OIT_LINES_SNIPPET)"),
                "The through-walls outline OIT path must use the line OIT contract");
        assertTrue(pipelines.contains(".withFragmentShader(FRAGMENT_SHADER)"),
                "Both entity paths must use the custom Block Overlay fragment shader");
        assertTrue(pipelines.contains(".withAccumulateModifier(accumulate -> accumulate"),
                "The OIT accumulation path must declare the entity lightmap and overlay bindings");
        assertTrue(pipelines.contains("computeIfAbsent(texture"),
                "RenderTypes must be cached rather than recreated every frame");
        assertFalse(pipelines.contains(".toBuilder()"),
                "Minecraft 26.3 RenderPipeline has builder(snippet), not toBuilder()");
    }

    @Test
    void throughWallsIsARealShaderModeSettingWithDepthDisabledForAllPhases() throws IOException {
        String overlay = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/BlockOverlay.java"));
        String pipelines = Files.readString(JAVA.resolve(
                "utils/render/BlockOverlayRenderPipelines.java"));

        assertTrue(overlay.contains("throughWalls.visibleWhen(this::isShaderMode)"),
                "Through Walls must be exposed only for the shader mode");
        assertTrue(pipelines.contains(".withDepthStencilState(Optional.empty())"),
                "The non-OIT pipeline must not test depth through walls");
        assertTrue(pipelines.contains(".withoutDepthTest()"),
                "All OIT phases must also disable depth testing");
        assertTrue(pipelines.contains("RenderSetup.builder(pipeline)"));
        assertTrue(pipelines.contains(".setOitPipelines(oit)"));
    }

    @Test
    void customPipelineRegistrationIsEnabledByTheClientEntrypoint() throws IOException {
        String initializer = Files.readString(JAVA.resolve("Enough.java"));
        String gradle = Files.readString(Path.of("build.gradle"));
        String tweaker = Files.readString(RESOURCES.resolve("enoughvisuals.classtweaker"));
        JsonObject metadata = JsonParser.parseString(
                Files.readString(RESOURCES.resolve("fabric.mod.json"))).getAsJsonObject();

        assertTrue(initializer.contains("BlockOverlayRenderPipelines.initialize()"),
                "Pipelines must initialize before the renderer is constructed");
        assertTrue(gradle.contains("accessWidenerPath = file(")\n                && gradle.contains("src/main/resources/enoughvisuals.classtweaker"));
        assertTrue(metadata.get("accessWidener").getAsString().equals("enoughvisuals.classtweaker"));
        assertTrue(tweaker.startsWith("classTweaker v1 official"));
        assertTrue(tweaker.contains("register (Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;)"));
        assertTrue(tweaker.contains("register (Lnet/minecraft/client/renderer/oit/OitPipelineSet;)"));
    }

    @Test
    void fragmentShaderUsesTheMinecraft26Point3EntityAndOitContract() throws IOException {
        String shader = Files.readString(RESOURCES.resolve(
                "assets/enoughvisuals/shaders/core/block_overlay.fsh"));

        assertTrue(shader.startsWith("#version 330"));
        assertTrue(shader.contains("#include <minecraft:oit.glsl>"));
        assertTrue(shader.contains("sampleColorForAccumulation(color)"));
        assertTrue(shader.contains("executeAlphaOnlyPhase(gl_FragCoord.z, color.a)"));
        assertTrue(shader.contains("apply_fog("));
        assertTrue(shader.contains("ColorModulator"));
        assertTrue(shader.contains("layout(location = 6) in vec2 texCoord0"));
    }
}
