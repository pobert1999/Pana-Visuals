package fun.enoughvisuals.systems.modules.modules.visual;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

final class HitRangeRenderCoverageTest {
    @Test
    void firstPersonSelfMarkerHasLivePositionFallback() throws IOException {
        String hook = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/mixins/minecraft/client/render/WorldRendererMixin.java"));
        String renderer = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/utils/render/HitRangeCircleRenderer.java"));

        assertTrue(hook.contains("boolean selfRendered = false"));
        assertTrue(hook.contains("config.showSelf.get() && !selfRendered"));
        assertTrue(hook.contains("(nearest == null || target.getId() != nearest.getId())"),
                "No nearest target must hide remote circles without suppressing the local self marker");
        assertFalse(hook.contains("config.nearestOnly.get() && nearest == null) return;"));
        assertTrue(hook.contains("client.player.getDeltaTracker()") || hook.contains("client.getDeltaTracker()"));
        assertTrue(hook.contains("HitRangeCircleRenderer.drawCircleAt("));
        assertTrue(renderer.contains("public static void drawCircleAt("));
    }
}
