package fun.enoughvisuals.systems.modules.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class SliderSettingValidationTest {

    @Test
    void nanProgressRestoresTheDefaultValue() {
        SliderSetting setting = aspectRatioSetting();

        setting.setFromProgress(Float.NaN);

        assertEquals(1.77, setting.get(), 0.000001);
    }

    @Test
    void nanStringFromConfigRestoresTheDefaultValue() {
        SliderSetting setting = aspectRatioSetting();

        setting.deserialize("NaN");

        assertEquals(1.77, setting.get(), 0.000001);
    }

    @Test
    void infiniteValuesAreClampedToTheSliderBounds() {
        SliderSetting setting = aspectRatioSetting();

        setting.set(Double.POSITIVE_INFINITY);
        assertEquals(4.0, setting.get(), 0.000001);

        setting.set(Double.NEGATIVE_INFINITY);
        assertEquals(0.1, setting.get(), 0.000001);
    }

    @Test
    void minimumAndMaximumRemainWithinBoundsAfterStepRounding() {
        SliderSetting setting = new SliderSetting(
                "Intensity", "intensity", "Test slider", 1.0, 0.01, 2.0, 0.05);

        setting.setFromProgress(0.0f);
        assertEquals(0.01, setting.get(), 0.000001);
        assertEquals(0.0f, setting.getProgress(), 0.000001f);

        setting.setFromProgress(1.0f);
        assertEquals(2.0, setting.get(), 0.000001);
        assertEquals(1.0f, setting.getProgress(), 0.000001f);
    }

    @Test
    void stepIsAnchoredToTheConfiguredMinimum() {
        SliderSetting setting = new SliderSetting(
                "Transparency", "transparency", "Test slider", 68.0, 35.0, 92.0, 3.0);

        setting.set(68.0);

        assertEquals(68.0, setting.get(), 0.000001);
    }

    @Test
    void displayValueUsesTheExactStepPrecision() {
        SliderSetting quarterStep = new SliderSetting(
                "Offset", "offset", "Test slider", 2.25, 0.0, 4.0, 0.25);
        SliderSetting milliStep = new SliderSetting(
                "Refraction", "refraction", "Test slider", 0.065, 0.01, 0.16, 0.001);

        assertEquals("2.25", quarterStep.getDisplayValue());
        assertEquals("0.065", milliStep.getDisplayValue());
    }

    @Test
    void nullValueRestoresTheDefault() {
        SliderSetting setting = aspectRatioSetting();

        setting.set(null);

        assertEquals(1.77, setting.get(), 0.000001);
    }

    private static SliderSetting aspectRatioSetting() {
        return new SliderSetting("Ratio", "ratio", "Aspect ratio", 1.77, 0.1, 4.0, 0.01);
    }
}
