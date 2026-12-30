package fun.enoughvisuals.ui.clickgui.components;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ModuleCardVisualStateTest {

    @Test
    void hoverReducesTheSecondarySearchHighlightOverlay() {
        float searchOnly = ModuleCard.searchHighlightAlpha(1.0f, 0.0f, 1.0f);
        float searchAndHover = ModuleCard.searchHighlightAlpha(1.0f, 1.0f, 1.0f);

        assertEquals(0.18f, searchOnly, 0.00001f);
        assertEquals(0.0504f, searchAndHover, 0.00001f);
        assertTrue(searchAndHover < searchOnly);
    }

    @Test
    void focusedCardUsesASeparateSubtleAccentOutline() {
        assertEquals(0.0f, ModuleCard.focusedOutlineAlpha(1.0f, 0.0f), 0.00001f);
        assertEquals(0.28f, ModuleCard.focusedOutlineAlpha(1.0f, 1.0f), 0.00001f);
        assertEquals(0.07f, ModuleCard.focusedOutlineAlpha(0.5f, 0.5f), 0.00001f);
    }

    @Test
    void focusedOutlineAlphaIsBounded() {
        assertEquals(0.0f, ModuleCard.focusedOutlineAlpha(-1.0f, 2.0f), 0.00001f);
        assertEquals(0.28f, ModuleCard.focusedOutlineAlpha(2.0f, 2.0f), 0.00001f);
    }

    @Test
    void unavailableModuleToggleUsesASeparateDisabledOpacity() {
        assertEquals(1.0f, ModuleCard.toggleVisualAlpha(1.0f, false), 0.00001f);
        assertEquals(0.46f, ModuleCard.toggleVisualAlpha(1.0f, true), 0.00001f);
        assertEquals(0.23f, ModuleCard.toggleVisualAlpha(0.5f, true), 0.00001f);
    }

    @Test
    void disabledToggleOpacityIsBounded() {
        assertEquals(0.0f, ModuleCard.toggleVisualAlpha(-1.0f, true), 0.00001f);
        assertEquals(0.46f, ModuleCard.toggleVisualAlpha(2.0f, true), 0.00001f);
    }

    @Test
    void searchHighlightAlphaIsBoundedForTransitionInputs() {
        assertEquals(0.0f, ModuleCard.searchHighlightAlpha(-1.0f, 1.0f, 1.0f), 0.00001f);
        assertEquals(0.0504f, ModuleCard.searchHighlightAlpha(2.0f, 2.0f, 2.0f), 0.00001f);
    }
}
