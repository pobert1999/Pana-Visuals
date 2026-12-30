package fun.enoughvisuals.systems.modules.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class RangeSettingValidationTest {

    @Test
    void nanLowRestoresOnlyTheDefaultLowBound() {
        RangeSetting setting = rangeSetting();

        setting.setLow(Double.NaN);

        assertEquals(10.0, setting.getLow(), 0.000001);
        assertEquals(20.0, setting.getHigh(), 0.000001);
    }

    @Test
    void nanHighRestoresOnlyTheDefaultHighBound() {
        RangeSetting setting = rangeSetting();

        setting.setHigh(Double.NaN);

        assertEquals(10.0, setting.getLow(), 0.000001);
        assertEquals(20.0, setting.getHigh(), 0.000001);
    }

    @Test
    void nanValuesFromConfigRestoreBothDefaultBounds() {
        RangeSetting setting = rangeSetting();

        setting.deserialize("NaN:NaN");

        assertEquals(10.0, setting.getLow(), 0.000001);
        assertEquals(20.0, setting.getHigh(), 0.000001);
    }

    @Test
    void infiniteValuesRemainClampedToConfiguredBounds() {
        RangeSetting setting = rangeSetting();

        setting.set(new RangeSetting.Range(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY));

        assertEquals(0.0, setting.getLow(), 0.000001);
        assertEquals(100.0, setting.getHigh(), 0.000001);
    }

    @Test
    void minimumAndMaximumRemainWithinBoundsAfterStepRounding() {
        RangeSetting setting = new RangeSetting(
                "Range", "range", "Test range", 0.1, 0.15, 0.01, 2.0, 0.05, "");

        setting.setLow(0.01);
        setting.setHigh(2.0);

        assertEquals(0.01, setting.getLow(), 0.000001);
        assertEquals(2.0, setting.getHigh(), 0.000001);
        assertEquals(0.0f, setting.getLowProgress(), 0.000001f);
        assertEquals(1.0f, setting.getHighProgress(), 0.000001f);
    }

    @Test
    void stepIsAnchoredToTheConfiguredMinimum() {
        RangeSetting setting = new RangeSetting(
                "Range", "range", "Test range", 68.0, 80.0, 35.0, 92.0, 3.0, "");

        setting.set(new RangeSetting.Range(68.0, 80.0));

        assertEquals(68.0, setting.getLow(), 0.000001);
        assertEquals(80.0, setting.getHigh(), 0.000001);
    }

    @Test
    void nullRangeRestoresBothDefaultBounds() {
        RangeSetting setting = rangeSetting();

        setting.set(null);

        assertEquals(10.0, setting.getLow(), 0.000001);
        assertEquals(20.0, setting.getHigh(), 0.000001);
    }

    private static RangeSetting rangeSetting() {
        return new RangeSetting("Range", "range", "Test range",
                10.0, 20.0, 0.0, 100.0, 1.0, "");
    }
}
