package fun.enoughvisuals.utils.system;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class HudEditorInputTest {

    @Test
    void convertsLogicalWindowCoordinatesToScaledGuiCoordinates() {
        // A 960x540 logical window backed by a 1920x1080 framebuffer.
        // With GUI scale 2, the GUI size is 960x540, so cursor positions
        // must be scaled against the logical window dimensions.
        assertEquals(480f, HudEditorInput.scaleCoordinate(480d, 960, 960), 0.0001f);
        assertEquals(270f, HudEditorInput.scaleCoordinate(270d, 540, 540), 0.0001f);
    }

    @Test
    void pointerUsesLogicalWindowSizeRatherThanFramebufferSize() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/system/HudEditorInput.java"));

        assertTrue(source.contains("window.getScreenWidth()"));
        assertTrue(source.contains("window.getScreenHeight()"));
        assertFalse(source.contains("window.getWidth()"));
        assertFalse(source.contains("window.getHeight()"));
    }

    @Test
    void invalidDimensionsAndCoordinatesReturnSafeZero() {
        assertEquals(0f, HudEditorInput.scaleCoordinate(100d, 0, 1920), 0.0001f);
        assertEquals(0f, HudEditorInput.scaleCoordinate(100d, 960, 0), 0.0001f);
        assertEquals(0f, HudEditorInput.scaleCoordinate(Double.NaN, 960, 1920), 0.0001f);
    }
}
