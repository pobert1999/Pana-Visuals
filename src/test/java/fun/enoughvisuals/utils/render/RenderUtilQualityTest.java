package fun.enoughvisuals.utils.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class RenderUtilQualityTest {

    @Test
    void tinyCrosshairRingsUseHigherCoverageSampling() {
        assertEquals(8, RenderUtil.antialiasSamplesForRadius(3.35f));
        assertEquals(8, RenderUtil.antialiasSamplesForRadius(5.0f));
    }

    @Test
    void largerHudArcsKeepBoundedSamplingCost() {
        assertEquals(6, RenderUtil.antialiasSamplesForRadius(10.0f));
        assertEquals(4, RenderUtil.antialiasSamplesForRadius(16.0f));
        assertEquals(4, RenderUtil.antialiasSamplesForRadius(Float.NaN));
    }

    @Test
    void shadowsUseHalfAsManyLayersWithAnEightPassUpperBound() {
        assertEquals(1, RenderUtil.shadowLayerCount(0f));
        assertEquals(3, RenderUtil.shadowLayerCount(4.5f));
        assertEquals(8, RenderUtil.shadowLayerCount(15f));
        assertEquals(8, RenderUtil.shadowLayerCount(30f));
        assertEquals(1, RenderUtil.shadowLayerCount(Float.NaN));
    }
}
