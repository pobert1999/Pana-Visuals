package fun.enoughvisuals.ui.clickgui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ModuleSearchMatcherTest {
    @Test
    void matchesLocalizedEnglishAndIdentifierMetadata() {
        assertTrue(ModuleSearchMatcher.matches("оптимизация",
                "Оптимизация", "Optimization", "performance options", "optimization"));
        assertTrue(ModuleSearchMatcher.matches("fast search",
                "Быстрый поиск", "Fast Search", "Поиск предмета на аукционе", "fast_search"));
        assertTrue(ModuleSearchMatcher.matches("fast_search",
                "Быстрый поиск", "Fast Search", "Поиск предмета", "fast_search"));
    }

    @Test
    void queryTermsMayMatchAcrossDifferentMetadataFields() {
        assertTrue(ModuleSearchMatcher.matches("client render",
                "Render helper", "Client side visual utility"));
    }

    @Test
    void unrelatedQueriesDoNotMatch() {
        assertFalse(ModuleSearchMatcher.matches("weather",
                "Оптимизация", "Fast Search", "optimization"));
    }

    @Test
    void blankQueryMatchesAllModules() {
        assertTrue(ModuleSearchMatcher.matches("   ", "Any Module"));
        assertTrue(ModuleSearchMatcher.matches(null, "Any Module"));
    }
}
