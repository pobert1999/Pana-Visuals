package fun.enoughvisuals.systems.modules.settings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class StringSettingUnicodeTest {

    @Test
    void maximumLengthCountsUnicodeCodePointsRatherThanUtf16Units() {
        String rocket = new String(Character.toChars(0x1F680));
        StringSetting setting = new StringSetting(
                "Text", "text", "One code point", "", 1, "");

        setting.set(rocket + "A");

        assertEquals(rocket, setting.get());
        assertEquals(1, setting.get().codePointCount(0, setting.get().length()));
    }

    @Test
    void lettersModeAcceptsSupplementaryPlaneLetters() {
        String deseretLetter = new String(Character.toChars(0x10400));
        StringSetting setting = new StringSetting(
                "Name", "name", "Letters only", "", 8, "",
                StringSetting.InputMode.LETTERS);

        setting.set(deseretLetter + "7");

        assertEquals(deseretLetter, setting.get());
        assertEquals(true, setting.isCharAllowed(0x10400));
    }

    @Test
    void backspaceHelperInputsCanBeRemovedWithoutLeavingSurrogateHalves() {
        String rocket = new String(Character.toChars(0x1F680));
        StringSetting setting = new StringSetting(
                "Text", "text", "Text", "A" + rocket, 8, "");

        String value = setting.get();
        String withoutRocket = value.substring(0, value.offsetByCodePoints(value.length(), -1));

        setting.set(withoutRocket);

        assertEquals("A", setting.get());
        assertEquals(1, setting.get().length());
    }
}
