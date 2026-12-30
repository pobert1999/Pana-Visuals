package fun.enoughvisuals.utils.render;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ShaderHandsRendererBudgetTest {

    private static final Path RENDERER = Path.of(
            "src/main/java/fun/enoughvisuals/utils/render/ShaderHandsRenderer.java");

    @Test
    void rendererIsCalledFromTheActiveDeferredSubmitStage() throws Exception {
        String core = Files.readString(Path.of("src/main/java/fun/enoughvisuals/EnoughCore.java"));
        String renderer = Files.readString(RENDERER);

        assertTrue(core.contains("safeRender(\"shader-hands\", () -> ShaderHandsRenderer.renderInWorld(context));"));
        assertTrue(renderer.contains("public static void renderInWorld(LevelRenderContext context)"));
    }

    @Test
    void perFrameListsReserveTheExactMaximumForEachMode() throws Exception {
        String source = Files.readString(RENDERER);

        // Stars: 22 particles x 2 hands x 4 vertices. Glass: 20 vertices x 2 hands.
        assertTrue(source.contains("new ArrayList<>(176)"));
        assertTrue(source.contains("new ArrayList<>(40)"));
        assertFalse(source.contains("new ArrayList<>(96)"));
        assertFalse(source.contains("List.copyOf("));
    }

    @Test
    void particleAndBillboardGenerationDoNotAllocateTemporaryVectors() throws Exception {
        String source = Files.readString(RENDERER);
        String particles = methodBody(source, "private static void appendParticles(");
        String billboard = methodBody(source, "private static void billboard(");

        assertFalse(particles.contains("new Vector3f"));
        assertFalse(particles.contains("point("));
        assertFalse(billboard.contains("new Vector3f"));
        assertFalse(billboard.contains("point("));
        assertTrue(particles.contains("float px = center.x + right.x * x + up.x * y;"));
    }

    @Test
    void glassBorderUsesTheCameraAlignedPlaneNormal() throws Exception {
        String source = Files.readString(RENDERER);

        assertTrue(source.contains("Vector3f normal = new Vector3f(right).cross(up).normalize();"));
        assertTrue(source.contains("sub(a).cross(normal).normalize().mul(width)"));
        assertFalse(source.contains(".cross(0,0,1)"));
    }

    private static String methodBody(String source, String signature) {
        int start = source.indexOf(signature);
        if (start < 0) throw new AssertionError("Missing method: " + signature);

        int open = source.indexOf('{', start);
        if (open < 0) throw new AssertionError("Missing method body: " + signature);

        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            char ch = source.charAt(i);
            if (ch == '{') depth++;
            else if (ch == '}' && --depth == 0) {
                return source.substring(open, i + 1);
            }
        }
        throw new AssertionError("Unbalanced method body: " + signature);
    }
}
