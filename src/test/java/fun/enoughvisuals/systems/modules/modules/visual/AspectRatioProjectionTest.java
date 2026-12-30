package fun.enoughvisuals.systems.modules.modules.visual;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class AspectRatioProjectionTest {
    private static final Path CAMERA_MIXIN = Path.of(
            "src/main/java/fun/enoughvisuals/mixins/minecraft/client/render/CameraMixin.java");

    @Test
    void convertsSixteenByNineWindowToFourByThreeProjection() {
        assertEquals(4.0f / 3.0f,
                AspectRatio.projectionScale(16.0f / 9.0f, 4.0f / 3.0f),
                0.00001f);
    }

    @Test
    void convertsSixteenByNineWindowToTwentyOneByNineProjection() {
        assertEquals(16.0f / 21.0f,
                AspectRatio.projectionScale(16.0f / 9.0f, 21.0f / 9.0f),
                0.00001f);
    }


    @Test
    void clampsLegacyExtremeRatiosToPracticalDisplayFormats() {
        assertEquals(4.0f / 3.0f, AspectRatio.clampDesiredRatio(0.1f), 0.00001f);
        assertEquals(21.0f / 9.0f, AspectRatio.clampDesiredRatio(4.0f), 0.00001f);
        assertEquals(16.0f / 9.0f,
                AspectRatio.clampDesiredRatio(Float.NaN), 0.00001f);
    }

    @Test
    void invalidAspectValuesLeaveProjectionUnchanged() {
        assertEquals(1.0f, AspectRatio.projectionScale(Float.NaN, 1.77f));
        assertEquals(1.0f, AspectRatio.projectionScale(1.77f, Float.POSITIVE_INFINITY));
        assertEquals(1.0f, AspectRatio.projectionScale(0.0f, 1.77f));
        assertEquals(1.0f, AspectRatio.projectionScale(1.77f, 0.0f));
    }

    @Test
    void renderAndCullingMatricesBothUseTheSameAspectCorrection() throws IOException {
        String source = Files.readString(CAMERA_MIXIN);

        assertTrue(source.contains("enough$applyAspectProjection(cameraState.projectionMatrix)"),
                "World rendering must use the selected aspect ratio");
        assertTrue(source.contains("@Inject(method = \"createProjectionMatrixForCulling\", at = @At(\"RETURN\"))"),
                "The camera culling projection must be adjusted independently");
        assertTrue(source.contains("enough$applyAspectProjection(cir.getReturnValue())"),
                "Culling and visible rendering must use the same projection scale");
    }
}
