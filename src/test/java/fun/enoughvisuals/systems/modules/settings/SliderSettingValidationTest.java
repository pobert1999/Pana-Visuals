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

    private static SliderSetting aspectRatioSetting() {
        return new SliderSetting("Ratio", "ratio", "Aspect ratio", 1.77, 0.1, 4.0, 0.01);
    }
}
