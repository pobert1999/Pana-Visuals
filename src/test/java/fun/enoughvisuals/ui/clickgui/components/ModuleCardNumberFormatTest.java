package fun.enoughvisuals.ui.clickgui.components;

import fun.enoughvisuals.systems.modules.settings.RangeSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class ModuleCardNumberFormatTest {

    @Test
    void clickGuiPreservesQuarterStepValues() {
        SliderSetting setting = new SliderSetting(
                "Offset", "offset", "Test slider", 2.25, 0.0, 4.0, 0.25);

        assertEquals("2.25", ModuleCard.format(setting.get(), setting.getDisplayDecimals()));
    }

    @Test
    void clickGuiPreservesThousandthStepValues() {
        SliderSetting setting = new SliderSetting(
                "Refraction", "refraction", "Test slider", 0.065, 0.01, 0.16, 0.001);

        assertEquals("0.065", ModuleCard.format(setting.get(), setting.getDisplayDecimals()));
    }

    @Test
    void rangeValuesUseTheSameCachedPrecision() {
        RangeSetting setting = new RangeSetting(
                "Range", "range", "Test range", 0.25, 0.75, 0.0, 2.0, 0.25, "");

        assertEquals("0.25", ModuleCard.format(setting.getLow(), setting.getDisplayDecimals()));
        assertEquals("0.75", ModuleCard.format(setting.getHigh(), setting.getDisplayDecimals()));
    }

    @Test
    void integerStepsRemainIntegerFormatted() {
        SliderSetting setting = new SliderSetting(
                "Count", "count", "Test slider", 12.0, 1.0, 32.0, 1.0);

        assertEquals("12", ModuleCard.format(setting.get(), setting.getDisplayDecimals()));
    }
}
