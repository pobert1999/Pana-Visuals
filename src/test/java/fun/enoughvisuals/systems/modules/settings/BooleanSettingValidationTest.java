package fun.enoughvisuals.systems.modules.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class BooleanSettingValidationTest {

    @Test
    void malformedStringDoesNotSilentlyDisableASetting() {
        BooleanSetting setting = new BooleanSetting("Enabled", "enabled", true);

        setting.deserialize("tru");
        assertTrue(setting.get());

        setting.deserialize("not-a-boolean");
        assertTrue(setting.get());
    }

    @Test
    void validBooleanStringsAreTrimmedAndCaseInsensitive() {
        BooleanSetting setting = new BooleanSetting("Enabled", "enabled", true);

        setting.deserialize(" FALSE ");
        assertFalse(setting.get());

        setting.deserialize(" TrUe ");
        assertTrue(setting.get());
    }
}
