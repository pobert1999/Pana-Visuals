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
    void chinaHatUsesOneDeferredTranslucentSubmissionAndGuardsCallbackFailure() throws IOException {
        String source = Files.readString(ROOT.resolve("fun/enoughvisuals/port/ChinaHat.java"));
        String wrapper = Files.readString(ROOT.resolve(
                "fun/enoughvisuals/systems/modules/modules/visual/ChinaHat.java"));
        assertTrue(count(source, "submitCustomGeometry(matrixStack") == 1,
                "The layered translucent hat should be submitted as one ordered geometry node");
        assertTrue(source.contains("catch (RuntimeException | LinkageError error)"));
        assertTrue(source.contains("disableAfterRenderFailure(error)"));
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
