package fun.enoughvisuals.systems.modules.modules.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class OptimizationRenderDistanceTest {

    @Test
    void neverRaisesAPlayerValueBelowTheConfiguredMaximum() {
        assertEquals(6, Optimization.capRenderDistance(6, 8));
    }

    @Test
    void capsAPlayerValueAboveTheConfiguredMaximum() {
        assertEquals(8, Optimization.capRenderDistance(12, 8));
    }

    @Test
    void preservesAPlayerValueEqualToTheConfiguredMaximum() {
        assertEquals(8, Optimization.capRenderDistance(8, 8));
    }
}
