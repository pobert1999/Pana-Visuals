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
}
