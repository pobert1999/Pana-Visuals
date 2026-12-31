package fun.enoughvisuals.utils.render;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ShaderManagerFailureLatchRegressionTest {

    @Test
    void failedInitializationCleansResourcesAndKeepsFailureLatched() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/ShaderManager.java"));

        int initStart = source.indexOf("public static void init()");
        int catchStart = source.indexOf("} catch (Exception e) {", initStart);
        int catchEnd = source.indexOf("\n        }\n    }", catchStart);
        assertTrue(catchStart >= 0 && catchEnd > catchStart, "Shader init catch block must exist");

        String failurePath = source.substring(catchStart, catchEnd);
        assertTrue(failurePath.contains("cleanupInternal();"));
        assertTrue(failurePath.contains("failed = true;"));
        assertFalse(failurePath.contains("cleanup();"),
                "Public cleanup resets the failure latch and would cause per-frame retries");
    }

    @Test
    void quadDrawPathsRestorePreviousGlBindingsEvenAfterFailure() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/ShaderManager.java"));

        assertGlBindingsRestored(source, "drawQuad(", "public static void setUniform1f(");
        assertGlBindingsRestored(source, "drawTexturedQuad(", "private static void initTexQuad()");
    }

    @Test
    void quadInitializationRestoresPreviousArrayBufferAndVao() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/ShaderManager.java"));

        assertInitBindingsRestored(source, "private static void initQuad()", "public static void useProgram(");
        assertInitBindingsRestored(source, "private static void initTexQuad()", "private static void linkProgram(");
    }

    private static void assertInitBindingsRestored(String source, String methodName,
                                                   String nextMethodName) {
        int start = source.indexOf(methodName);
        int end = source.indexOf(nextMethodName, start);
        assertTrue(start >= 0 && end > start, "Shader init method must exist: " + methodName);

        String method = source.substring(start, end);
        assertTrue(method.contains("finally"), "GL bindings must be restored in finally: " + methodName);
        assertTrue(method.contains("GL20.GL_ARRAY_BUFFER_BINDING"),
                "Previous array-buffer binding must be captured: " + methodName);
        assertTrue(method.contains("GL30.GL_VERTEX_ARRAY_BINDING"),
                "Previous VAO binding must be captured: " + methodName);
        assertTrue(method.contains("GL20.glBindBuffer(GL20.GL_ARRAY_BUFFER, prevArrayBuffer)"),
                "Previous array-buffer binding must be restored: " + methodName);
        assertTrue(method.contains("GL30.glBindVertexArray(prevVAO)"),
                "Previous VAO binding must be restored: " + methodName);
    }

    private static void assertGlBindingsRestored(String source, String methodName,
                                                 String nextMethodName) {
        int start = source.indexOf(methodName);
        int end = source.indexOf(nextMethodName, start);
        assertTrue(start >= 0 && end > start, "Shader draw method must exist: " + methodName);

        String method = source.substring(start, end);
        assertTrue(method.contains("finally"), "GL bindings must be restored in finally: " + methodName);
        assertTrue(method.contains("GL20.GL_ARRAY_BUFFER_BINDING"),
                "Previous array-buffer binding must be captured: " + methodName);
        assertTrue(method.contains("GL30.GL_VERTEX_ARRAY_BINDING"),
                "Previous VAO binding must be captured: " + methodName);
        assertTrue(method.contains("GL20.glBindBuffer(GL20.GL_ARRAY_BUFFER, previousArrayBuffer)"),
                "Previous array-buffer binding must be restored: " + methodName);
        assertTrue(method.contains("GL30.glBindVertexArray(previousVao)"),
                "Previous VAO binding must be restored: " + methodName);
    }
}
