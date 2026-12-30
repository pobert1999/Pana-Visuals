package fun.enoughvisuals.port;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Source-level regression guards for custom render types whose vertex formats
 * require attributes beyond position and color.
 */
final class RenderVertexContractTest {
    private static final Path ROOT = Path.of("src/main/java");

    @Test
    void customLineRenderersPopulateNormalAndLineWidth() throws IOException {
        assertContains(
                "fun/enoughvisuals/systems/modules/modules/visual/CustomHitbox.java",
                ".setNormal(0.0f, 1.0f, 0.0f)",
                ".setLineWidth(lineWidth)");
        assertContains(
                "fun/enoughvisuals/utils/render/ShaderEspRenderer.java",
                ".setNormal(0.0f, 1.0f, 0.0f)",
                ".setLineWidth(1.0f)");
    }


    @Test
    void customHitboxesUseTheCurrentRenderTickDelta() throws IOException {
        String source = Files.readString(ROOT.resolve(
                "fun/enoughvisuals/systems/modules/modules/visual/CustomHitbox.java"));

        assertTrue(source.contains("getGameTimeDeltaPartialTick(true)"),
                "Hitbox geometry must use the current frame's partial tick");
        assertTrue(source.contains("entity.getEyePosition(tickDelta)"),
                "Look-line origin must use the same interpolated entity position as its box");
        assertTrue(source.contains("entity.getViewVector(tickDelta)"),
                "Look-line direction must use the same partial tick");
        assertFalse(source.contains("float tickDelta = 1.0F;"),
                "A fixed end-of-tick sample makes moving hitboxes visibly step");
    }

    @Test
    void trailsPopulateEntityTranslucentVertexAttributes() throws IOException {
        String source = Files.readString(ROOT.resolve(
                "fun/enoughvisuals/systems/modules/modules/visual/Trails.java"));
        assertTrue(count(source, ".setUv1(0, 0)") >= 8,
                "Every Trail quad vertex must provide overlay coordinates");
        assertTrue(count(source, ".setUv2(0xF000, 0xF000)") >= 8,
                "Every Trail quad vertex must provide full-bright light coordinates");
        assertTrue(count(source, ".setNormal(0.0f, 0.0f, 1.0f)") >= 8,
                "Every Trail quad vertex must provide a normal");
    }

    @Test
    void chinaHatTranslucentVerticesPopulateEntityAttributes() throws IOException {
        String source = Files.readString(ROOT.resolve(
                "fun/enoughvisuals/port/ChinaHat.java"));
        assertTrue(source.contains(".setUv1(0, 0)"),
                "China Hat vertices must provide overlay coordinates");
        assertTrue(source.contains(".setUv2(0xF000, 0xF000)"),
                "China Hat vertices must provide full-bright light coordinates");
        assertTrue(source.contains(".setNormal("),
                "China Hat vertices must provide normals");
    }

    @Test
    void chinaHatUsesSeparateShellAndAdditiveCoronaSubmissionsAndGuardsBothCallbacks() throws IOException {
        String source = Files.readString(ROOT.resolve("fun/enoughvisuals/port/ChinaHat.java"));
        String layer = Files.readString(ROOT.resolve("fun/enoughvisuals/port/ChinaHatRenderLayer.java"));
        String wrapper = Files.readString(ROOT.resolve(
                "fun/enoughvisuals/systems/modules/modules/visual/ChinaHat.java"));

        assertTrue(count(source, "submitCustomGeometry(matrixStack") == 2,
                "The pearlescent shell and additive corona need separate deferred geometry nodes");
        assertTrue(source.contains("ChinaHatRenderLayer.getRENDER_LAYER()"));
        assertTrue(source.contains("ChinaHatRenderLayer.getRENDER_LAYER_2()"));
        assertTrue(count(source, "catch (RuntimeException | LinkageError error)") == 2,
                "Both deferred callbacks must guard render failures");
        assertTrue(count(source, "disableAfterRenderFailure(error)") == 2);
        assertTrue(layer.contains("BlendFunction.TRANSLUCENT"));
        assertTrue(layer.contains("BlendFunction.ADDITIVE"));
        assertTrue(layer.contains("withCull(false)"));
        assertTrue(layer.contains("new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false)"));
        assertTrue(layer.contains("withVertexShader(CHINA_HAT_SHADER)"));
        assertTrue(layer.contains("withFragmentShader(CHINA_HAT_SHADER)"));

        Path shaderRoot = Path.of("src/main/resources/assets/enoughfx/shaders/core");
        String vertexShader = Files.readString(shaderRoot.resolve("chinahat.vsh"));
        String fragmentShader = Files.readString(shaderRoot.resolve("chinahat.fsh"));
        assertTrue(vertexShader.contains("layout(location = 2) in vec2 UV0"));
        assertTrue(vertexShader.contains("vViewPos = view.xyz"));
        assertTrue(fragmentShader.contains("float pass = floor(vUv.y)"));
        assertTrue(fragmentShader.contains("if (pass < 0.5)"));
        assertTrue(fragmentShader.contains("else if (pass < 1.5)"));
        assertTrue(fragmentShader.contains("else if (pass < 2.5)"),
                "All three geometric lanes (glass shell, spectral edge and additive corona) must be shaded");
        assertTrue(wrapper.contains("public static void disableAfterRenderFailure(Throwable error)"));
    }

    private static void assertContains(String relativePath, String... required) throws IOException {
        String source = Files.readString(ROOT.resolve(relativePath));
        for (String token : required) {
            assertTrue(source.contains(token),
                    () -> relativePath + " is missing required vertex attribute: " + token);
        }
    }

    private static int count(String source, String token) {
        int count = 0;
        int offset = 0;
        while ((offset = source.indexOf(token, offset)) >= 0) {
            count++;
            offset += token.length();
        }
        return count;
    }
}
