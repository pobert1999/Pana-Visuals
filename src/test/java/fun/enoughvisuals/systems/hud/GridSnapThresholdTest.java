package fun.enoughvisuals.systems.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GridSnapThresholdTest {

    @Test
    void configuredThresholdControlsScreenAndElementAlignment() {
        assertTrue(Grid.isWithinSnapThreshold(7f, 8f));
        assertFalse(Grid.isWithinSnapThreshold(7f, 6f));
    }

    @Test
    void thresholdBoundaryRemainsExclusive() {
        assertTrue(Grid.isWithinSnapThreshold(5.49f, 5.5f));
        assertFalse(Grid.isWithinSnapThreshold(5.5f, 5.5f));
    }

    @Test
    void malformedThresholdsNeverTriggerSnapping() {
        assertFalse(Grid.isWithinSnapThreshold(Float.NaN, 5.5f));
        assertFalse(Grid.isWithinSnapThreshold(1f, Float.NaN));
        assertFalse(Grid.isWithinSnapThreshold(1f, Float.POSITIVE_INFINITY));
        assertFalse(Grid.isWithinSnapThreshold(1f, 0f));
    }
}
