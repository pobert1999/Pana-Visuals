package fun.enoughvisuals.systems.modules.modules.visual;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class AspectRatioProjectionTest {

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
    void invalidAspectValuesLeaveProjectionUnchanged() {
        assertEquals(1.0f, AspectRatio.projectionScale(Float.NaN, 1.77f));
        assertEquals(1.0f, AspectRatio.projectionScale(1.77f, Float.POSITIVE_INFINITY));
        assertEquals(1.0f, AspectRatio.projectionScale(0.0f, 1.77f));
        assertEquals(1.0f, AspectRatio.projectionScale(1.77f, 0.0f));
    }
}
