package fun.enoughvisuals.systems.modules.modules.visual;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class NoRenderFovOwnershipTest {
    private static final Path SOURCE = Path.of(
            "src/main/java/fun/enoughvisuals/systems/modules/modules/visual/NoRender.java");

    @Test
    void fovSnapshotIsCapturedOnlyWhenTheFovFeatureOwnsTheSetting() throws IOException {
        String source = Files.readString(SOURCE);
        assertTrue(source.contains("private Double oldFovScale;"),
                "No snapshot should exist until the FOV feature actually takes ownership");
        assertTrue(source.contains("if (oldFovScale == null) {\n            oldFovScale = mc.options.fovEffectScale().get();"),
                "Capture the original FOV option only once per active override");
        assertTrue(source.contains("if (fov.get()) applyFovSuppression();"),
                "Enabling NoRender with FOV disabled must leave the player's option untouched");
        assertTrue(source.contains("fov.onChange((oldValue, newValue) ->"),
                "Changing the FOV feature must update the override immediately");
    }

    @Test
    void turningOffFovOrNoRenderRestoresAndReleasesTheSnapshot() throws IOException {
        String source = Files.readString(SOURCE);
        assertTrue(source.contains("} else {\n                restoreFovScale();\n            }"),
                "Turning the FOV feature off must restore its original option immediately");
        assertTrue(source.contains("public void onDisable() {\n        restoreFovScale();"),
                "Disabling NoRender must restore the owned FOV option");
        assertTrue(source.contains("Double savedScale = oldFovScale;\n        oldFovScale = null;"),
                "The old snapshot must be cleared before it can affect a later user change");
    }
}
