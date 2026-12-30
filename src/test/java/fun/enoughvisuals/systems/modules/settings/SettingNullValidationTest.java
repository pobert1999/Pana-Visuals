package fun.enoughvisuals.systems.modules.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SettingNullValidationTest {

    @Test
    void booleanSettingRestoresItsDefaultValue() {
        BooleanSetting setting = new BooleanSetting("Enabled", "enabled", true);

        setting.set(null);

        assertTrue(setting.get());
    }

    @Test
    void bindSettingRestoresItsDefaultValue() {
        BindSetting setting = new BindSetting("Bind", "bind", 42);

        setting.set(null);

        assertEquals(42, setting.get());
    }

    @Test
    void opaqueColorRestoresItsDefaultWhenSetToNull() {
        ColorSetting setting = new ColorSetting(
                "Color", "color", "Opaque color", 0xFF123456, false);

        setting.set(null);

        assertEquals(0xFF123456, setting.get());
    }

    @Test
    void nonFiniteBezierControlPointsRestoreTheDefaultCurve() {
        BezierSetting setting = BezierSetting.linear("Curve", "curve");
        BezierSetting.BezierCurve defaults = setting.get();

        setting.set(new BezierSetting.BezierCurve(
                0.2f, Float.NaN, 0.8f, 1.0f));

        assertEquals(defaults, setting.get());
    }

    @Test
    void nullBezierCurveRestoresTheDefaultCurve() {
        BezierSetting setting = BezierSetting.easeInOut("Curve", "curve");
        BezierSetting.BezierCurve defaults = setting.get();

        setting.set(null);

        assertEquals(defaults, setting.get());
    }
}
