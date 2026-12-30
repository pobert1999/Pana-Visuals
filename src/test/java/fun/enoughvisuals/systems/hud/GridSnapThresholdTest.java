package fun.enoughvisuals.systems.hud;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    void everySnapAlignmentUsesTheConfiguredThreshold() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/fun/enoughvisuals/systems/hud/Grid.java"));
        int start = source.indexOf("private static AxisSnap snapAxis(");
        int end = source.indexOf("static boolean isWithinSnapThreshold", start);

        assertTrue(start >= 0 && end > start);
        String snapAxis = source.substring(start, end);
        assertEquals(6L, snapAxis.lines()
                .filter(line -> line.contains("isWithinSnapThreshold("))
                .count());
        assertFalse(snapAxis.contains("SNAP_THRESHOLD"));
    }

    @Test
    void malformedThresholdsNeverTriggerSnapping() {
        assertFalse(Grid.isWithinSnapThreshold(Float.NaN, 5.5f));
        assertFalse(Grid.isWithinSnapThreshold(1f, Float.NaN));
        assertFalse(Grid.isWithinSnapThreshold(1f, Float.POSITIVE_INFINITY));
        assertFalse(Grid.isWithinSnapThreshold(1f, 0f));
    }
}
