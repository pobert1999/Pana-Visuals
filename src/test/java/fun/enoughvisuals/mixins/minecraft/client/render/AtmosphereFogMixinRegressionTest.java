package fun.enoughvisuals.mixins.minecraft.client.render;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class AtmosphereFogMixinRegressionTest {

    @Test
    void fogPaletteIsConnectedThroughAnActiveMinecraft26Point3Mixin() throws Exception {
        String mixinConfig = Files.readString(Path.of(
                "src/main/resources/enoughvisuals.mixins.json"));
        String fogMixin = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/render/BackgroundRendererMixin.java"));
        String atmosphere = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/AtmoDawnFog.java"));

        assertTrue(mixinConfig.contains("\"minecraft.client.render.BackgroundRendererMixin\""));
        assertTrue(fogMixin.contains("@Inject(method = \"setupFog\", at = @At(\"RETURN\"))"));
        assertTrue(fogMixin.contains("AtmoDawnFog.applyFog(fog, camera);"));
        assertTrue(atmosphere.contains("AtmosphereFogRange.constrain("));
    }
}
