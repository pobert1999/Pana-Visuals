package fun.enoughvisuals.ui.clickgui.components;

import com.mojang.blaze3d.platform.InputConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ModuleCardKeyInputTest {

    @Test
    void escapeAndEnterFinishAnEditor() {
        assertTrue(ModuleCard.isEditFinishKey(InputConstants.KEY_ESCAPE));
        assertTrue(ModuleCard.isEditFinishKey(InputConstants.KEY_RETURN));
    }

    @Test
    void editingKeysDoNotAccidentallyFinishAnEditor() {
        assertFalse(ModuleCard.isEditFinishKey(InputConstants.KEY_BACKSPACE));
        assertFalse(ModuleCard.isEditFinishKey(InputConstants.KEY_DELETE));
        assertFalse(ModuleCard.isEditFinishKey(InputConstants.KEY_SPACE));
    }
}
