package fun.enoughvisuals.ui.clickgui.components;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class ModuleCardUnicodeInputTest {

    @Test
    void backspaceRemovesOneSupplementaryCharacter() {
        String rocket = new String(Character.toChars(0x1F680));

        assertEquals("A", ModuleCard.removeLastCodePoint("A" + rocket));
        assertEquals("", ModuleCard.removeLastCodePoint(rocket));
    }

    @Test
    void backspaceRemovesOneCodePointFromMixedText() {
        String smile = new String(Character.toChars(0x1F642));

        assertEquals("тест", ModuleCard.removeLastCodePoint("тест" + smile));
        assertEquals("", ModuleCard.removeLastCodePoint(""));
    }
}
