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
    void searchHighlightAlphaIsBoundedForTransitionInputs() {
        assertEquals(0.0f, ModuleCard.searchHighlightAlpha(-1.0f, 1.0f, 1.0f), 0.00001f);
        assertEquals(0.0504f, ModuleCard.searchHighlightAlpha(2.0f, 2.0f, 2.0f), 0.00001f);
    }
}
