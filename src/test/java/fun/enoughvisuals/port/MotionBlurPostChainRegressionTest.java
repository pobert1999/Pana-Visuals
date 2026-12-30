package fun.enoughvisuals.port;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guards the removal of the full-screen temporal blur effect. */
final class MotionBlurPostChainRegressionTest {
    private static final Path JAVA = Path.of("src/main/java/fun/enoughvisuals");

    @Test
    void motionBlurIsNoLongerRegisteredAsAVisualModule() throws Exception {
        String module = Files.readString(JAVA.resolve(
                "systems/modules/modules/visual/MotionBlur.java"));

        assertFalse(module.contains("@Register"));
        assertFalse(module.contains("category = Category.VISUAL"));

        String legacyPortModule = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/port/MotionBlur.java"));
        assertFalse(legacyPortModule.contains("@ModuleRegister"),
                "The old compatibility module must not register Motion Blur either");
    }

    @Test
    void gameRendererNoLongerRequestsMotionBlur() throws Exception {
        String mixin = Files.readString(JAVA.resolve(
                "mixins/minecraft/client/render/GameRendererMixin.java"));

        assertTrue(mixin.contains("ColorPlus.active()"));
        assertFalse(mixin.contains("MotionBlur"));
        assertFalse(mixin.contains("motion_blur_"));
    }
}
