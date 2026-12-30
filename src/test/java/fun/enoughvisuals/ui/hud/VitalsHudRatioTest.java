package fun.enoughvisuals.ui.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VitalsHudRatioTest {
    @Test
    void clampsBarsToValidRange() {
        assertEquals(0f, VitalsHud.ratio(-2f, 20f), 1.0e-6f);
        assertEquals(0.5f, VitalsHud.ratio(10f, 20f), 1.0e-6f);
        assertEquals(1f, VitalsHud.ratio(25f, 20f), 1.0e-6f);
    }

    @Test
    void handlesInvalidMaximumAndNonFiniteValues() {
        assertEquals(0f, VitalsHud.ratio(10f, 0f), 1.0e-6f);
        assertEquals(0f, VitalsHud.ratio(Float.NaN, 20f), 1.0e-6f);
        assertEquals(0f, VitalsHud.ratio(10f, Float.POSITIVE_INFINITY), 1.0e-6f);
    }
}
