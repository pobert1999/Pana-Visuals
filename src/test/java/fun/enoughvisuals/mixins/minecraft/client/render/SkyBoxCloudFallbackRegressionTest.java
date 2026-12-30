package fun.enoughvisuals.mixins.minecraft.client.render;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SkyBoxCloudFallbackRegressionTest {

    @Test
    void enablingSkyBoxDoesNotCancelVanillaCloudsWithoutAReplacementPass() throws Exception {
        String mixin = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/render/MixinWorldRenderer.java"));
        String skyBox = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/SkyBox.java"));
        String renderer = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/SkyBoxRenderer.java"));

        assertFalse(mixin.contains("SkyBox.active()"));
        assertFalse(mixin.contains("enough$customWorldClouds"));
        assertTrue(skyBox.contains("Disabled on Minecraft 26.3"));
        assertTrue(renderer.contains("public static void drawOverlay()"));
    }
}
