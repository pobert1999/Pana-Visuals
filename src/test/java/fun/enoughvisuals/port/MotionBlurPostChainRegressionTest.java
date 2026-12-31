package fun.enoughvisuals.port;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guards the complete removal of the full-screen temporal blur feature. */
final class MotionBlurPostChainRegressionTest {
    private static final Path MAIN = Path.of("src/main");
    private static final Path ASSETS = MAIN.resolve("resources/assets/enoughvisuals");

    @Test
    void motionBlurModulesRendererAndPostEffectAssetsAreNotPackaged() {
        assertFalse(Files.exists(MAIN.resolve(
                "java/fun/enoughvisuals/systems/modules/modules/visual/MotionBlur.java")));
        assertFalse(Files.exists(MAIN.resolve("java/fun/enoughvisuals/port/MotionBlur.java")));
        assertFalse(Files.exists(MAIN.resolve("java/fun/enoughvisuals/port/MotionBlurRenderer.java")));

        for (int tier = 10; tier <= 100; tier += 10) {
            assertFalse(Files.exists(ASSETS.resolve("post_effect/motion_blur_" + tier + ".json")),
                    "Motion Blur tier " + tier + " must be removed");
        }
        assertFalse(Files.exists(ASSETS.resolve("shaders/post/motion_blur_accumulate.fsh")));
        assertFalse(Files.exists(ASSETS.resolve("shaders/post/motion_blur_copy.fsh")));
    }

    @Test
    void gameRendererNoLongerRequestsMotionBlur() throws Exception {
        String mixin = Files.readString(MAIN.resolve(
                "java/fun/enoughvisuals/mixins/minecraft/client/render/GameRendererMixin.java"));

        assertTrue(mixin.contains("ColorPlus.active()"));
        assertFalse(mixin.contains("MotionBlur"));
        assertFalse(mixin.contains("motion_blur_"));
    }
}
