package fun.enoughvisuals.systems.modules.modules.visual;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class FullbrightEffectOwnershipTest {

    @Test
    void removesOnlyTheShortBaseEffectAddedByFullbright() {
        assertTrue(Fullbright.shouldRemoveModuleEffect(true, 20, 0, false));
        assertTrue(Fullbright.shouldRemoveModuleEffect(true, 1, 0, false));
    }

    @Test
    void preservesEffectsNotOwnedByFullbright() {
        assertFalse(Fullbright.shouldRemoveModuleEffect(false, 20, 0, false));
        assertFalse(Fullbright.shouldRemoveModuleEffect(true, 21, 0, false));
        assertFalse(Fullbright.shouldRemoveModuleEffect(true, 20, 1, false));
        assertFalse(Fullbright.shouldRemoveModuleEffect(true, -1, 0, true));
    }
}
