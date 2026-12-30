package fun.enoughvisuals.systems.modules.modules.visual;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ItemLightSelectionTest {

    @Test
    void emptySelectionMeansShowAllForLegacyConfigs() {
        assertFalse(ItemLight.shouldFilterSelection(false, Set.of()));
        assertFalse(ItemLight.shouldFilterSelection(false, null));
    }

    @Test
    void explicitSelectionFiltersOnlyWhenShowAllIsOff() {
        assertTrue(ItemLight.shouldFilterSelection(false, Set.of("minecraft:diamond")));
        assertFalse(ItemLight.shouldFilterSelection(true, Set.of("minecraft:diamond")));
    }
}
