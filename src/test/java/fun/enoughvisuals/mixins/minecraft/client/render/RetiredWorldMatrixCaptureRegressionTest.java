package fun.enoughvisuals.mixins.minecraft.client.render;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RetiredWorldMatrixCaptureRegressionTest {

    @Test
    void renderLevelDoesNotCopyMatricesForRetiredNoOpConsumers() throws Exception {
        String mixin = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/render/MixinWorldRenderer.java"));
        String atmosphere = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/AtmoDawnFog.java"));
        String attackEffect = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/AttackEffect.java"));

        assertFalse(mixin.contains("enough$captureStableWorldMatrices"));
        assertFalse(mixin.contains("AtmoDawnFog.captureWorldMatrices"));
        assertFalse(mixin.contains("AttackEffect.captureWorldMatrices"));
        assertFalse(atmosphere.contains("WORLD_POSITION"));
        assertFalse(atmosphere.contains("WORLD_PROJECTION"));
        assertFalse(atmosphere.contains("matricesReady"));
        assertFalse(atmosphere.contains("captureWorldMatrices("));
        assertTrue(mixin.contains("onRenderWeather("));
        assertTrue(attackEffect.contains("public static void captureWorldMatrices(Matrix4f position, Matrix4f projection)"));
    }
}
